package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.StudyAiService
import com.example.data.local.StudyRepository
import com.example.model.AsyncUiState
import com.example.model.FocusSession
import com.example.model.WeeklyEvaluationResult
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

private const val TAG = "AnalyticsViewModel"

data class DayStudyBar(
    val dayLabel: String,
    val totalMinutes: Int,
    val bySubject: Map<String, Int>
)

data class AnalyticsUiState(
    val weeklyBars: List<DayStudyBar> = emptyList(),
    val subjectTotals: Map<String, Int> = emptyMap(),
    val totalWeeklyMinutes: Int = 0,
    val averageQuizScore: Int? = null,
    val averageMastery: Int = 0,
    val evaluationState: AsyncUiState<WeeklyEvaluationResult> = AsyncUiState.Idle,
    val rawSessions: List<FocusSession> = emptyList()
)

class AnalyticsViewModel(
    private val repository: StudyRepository,
    private val aiService: StudyAiService
) : ViewModel() {

    private val _evaluationState = MutableStateFlow<AsyncUiState<WeeklyEvaluationResult>>(AsyncUiState.Idle)
    private val _toastEvents = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val toastEvents: SharedFlow<String> = _toastEvents.asSharedFlow()

    val uiState: StateFlow<AnalyticsUiState> = combine(
        repository.focusSessions,
        repository.decks,
        _evaluationState
    ) { sessions, decks, evalState ->
        val recent = sessions.filter { it.dayOffsetFromToday in 0..6 }
        val dayFormatter = SimpleDateFormat("EEE", Locale("id", "ID"))

        val bars = (6 downTo 0).map { offset ->
            val cal = Calendar.getInstance()
            cal.add(Calendar.DAY_OF_YEAR, -offset)
            val label = dayFormatter.format(cal.time).take(3)
            val daySessions = recent.filter { it.dayOffsetFromToday == offset }
            val bySub = daySessions.groupBy { it.subject }
                .mapValues { (_, list) -> list.sumOf { it.minutes } }
            DayStudyBar(
                dayLabel = if (offset == 0) "Hari Ini" else label,
                totalMinutes = daySessions.sumOf { it.minutes },
                bySubject = bySub
            )
        }

        val subjectTotals = recent.groupBy { it.subject }
            .mapValues { (_, list) -> list.sumOf { it.minutes } }

        val quizScores = decks.mapNotNull { it.lastQuizScore }
        val avgQuiz = if (quizScores.isEmpty()) null else quizScores.average().toInt()
        val cards = decks.flatMap { it.cards }
        val avgMastery = if (cards.isEmpty()) 0 else cards.map { it.masteryScore }.average().toInt()

        AnalyticsUiState(
            weeklyBars = bars,
            subjectTotals = subjectTotals,
            totalWeeklyMinutes = recent.sumOf { it.minutes },
            averageQuizScore = avgQuiz,
            averageMastery = avgMastery,
            evaluationState = evalState,
            rawSessions = recent
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = AnalyticsUiState()
    )

    fun generateWeeklyEvaluation() {
        val current = uiState.value
        viewModelScope.launch {
            _evaluationState.value = AsyncUiState.Loading
            try {
                val result = aiService.evaluateWeeklyAnalytics(
                    sessions = current.rawSessions,
                    averageQuizScore = current.averageQuizScore,
                    averageMastery = current.averageMastery
                )
                _evaluationState.value = AsyncUiState.Success(result)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Weekly evaluation timed out", e)
                val msg = "Evaluasi mingguan kehabisan waktu. Coba lagi sebentar."
                _evaluationState.value = AsyncUiState.Error(msg)
                _toastEvents.tryEmit(msg)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Weekly evaluation failed", e)
                val msg = e.localizedMessage ?: "Gagal membuat evaluasi belajar AI."
                _evaluationState.value = AsyncUiState.Error(msg)
                _toastEvents.tryEmit(msg)
            }
        }
    }
}
