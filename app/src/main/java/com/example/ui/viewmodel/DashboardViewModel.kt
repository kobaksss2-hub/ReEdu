package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.StudyAiService
import com.example.data.local.StudyRepository
import com.example.model.AsyncUiState
import com.example.model.CognitiveLoad
import com.example.model.EnergyLevel
import com.example.model.StudyTask
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

private const val TAG = "DashboardViewModel"

data class DashboardUiState(
    val isDarkMode: Boolean = true,
    val energyLevel: EnergyLevel = EnergyLevel.MEDIUM,
    val tasks: List<StudyTask> = emptyList(),
    val streakDays: Int = 4,
    val todayFocusMinutes: Int = 0,
    val overallMasteryPercent: Int = 0,
    val aiSortState: AsyncUiState<String> = AsyncUiState.Idle
)

class DashboardViewModel(
    private val repository: StudyRepository,
    private val aiService: StudyAiService
) : ViewModel() {

    private val _aiSortState = MutableStateFlow<AsyncUiState<String>>(AsyncUiState.Idle)
    private val _toastEvents = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val toastEvents: SharedFlow<String> = _toastEvents.asSharedFlow()

    val uiState: StateFlow<DashboardUiState> = combine(
        repository.preferences,
        repository.tasks,
        repository.focusSessions,
        repository.decks,
        _aiSortState
    ) { prefs, tasks, sessions, decks, sortState ->
        val todayMinutes = sessions.filter { it.dayOffsetFromToday == 0 }.sumOf { it.minutes }
        val allCards = decks.flatMap { it.cards }
        val mastery = if (allCards.isEmpty()) 0 else allCards.map { it.masteryScore }.average().toInt()
        DashboardUiState(
            isDarkMode = prefs.isDarkMode,
            energyLevel = prefs.energyLevel,
            tasks = tasks,
            streakDays = prefs.streakDays,
            todayFocusMinutes = todayMinutes,
            overallMasteryPercent = mastery,
            aiSortState = sortState
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = DashboardUiState()
    )

    init {
        viewModelScope.launch {
            repository.ensureSeeded()
        }
    }

    fun toggleTheme() {
        val next = !uiState.value.isDarkMode
        viewModelScope.launch {
            repository.setDarkMode(next)
        }
    }

    fun selectEnergyLevel(level: EnergyLevel) {
        viewModelScope.launch {
            repository.setEnergyLevel(level)
        }
    }

    fun addTask(title: String, subject: String, deadline: String, load: CognitiveLoad) {
        if (title.isBlank()) {
            _toastEvents.tryEmit("Judul tugas tidak boleh kosong.")
            return
        }
        viewModelScope.launch {
            repository.addTask(title, subject, deadline, load)
            _toastEvents.tryEmit("Tugas berhasil ditambahkan ke rencana belajar.")
        }
    }

    fun toggleTaskCompleted(task: StudyTask) {
        viewModelScope.launch {
            repository.toggleTaskCompleted(task.id, !task.isCompleted)
        }
    }

    fun deleteTask(taskId: Long) {
        viewModelScope.launch {
            repository.deleteTask(taskId)
        }
    }

    fun sortTasksWithAi() {
        val snapshot = uiState.value
        val activeTasks = snapshot.tasks.filter { !it.isCompleted }
        if (activeTasks.isEmpty()) {
            _toastEvents.tryEmit("Semua tugas sudah selesai! Tambahkan tugas baru untuk diurutkan.")
            return
        }
        viewModelScope.launch {
            _aiSortState.value = AsyncUiState.Loading
            try {
                val ranked = aiService.sortTasksByEnergy(activeTasks, snapshot.energyLevel)
                repository.applyAiPriorities(ranked)
                _aiSortState.value = AsyncUiState.Success("Prioritas disusun ulang sesuai level ${snapshot.energyLevel.title}.")
                _toastEvents.tryEmit("Prioritas tugas cerdas berhasil diperbarui oleh AI!")
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Smart task sort timed out", e)
                val msg = "Waktu tunggu AI habis. Periksa koneksi internet dan coba lagi."
                _aiSortState.value = AsyncUiState.Error(msg)
                _toastEvents.tryEmit(msg)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Smart task sort failed", e)
                val msg = e.localizedMessage ?: "Gagal mengurutkan tugas dengan AI."
                _aiSortState.value = AsyncUiState.Error(msg)
                _toastEvents.tryEmit(msg)
            }
        }
    }
}
