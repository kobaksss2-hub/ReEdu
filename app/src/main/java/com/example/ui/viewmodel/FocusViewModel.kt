package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.FocusSoundSynthesizer
import com.example.data.local.StudyRepository
import com.example.model.NoiseType
import com.example.model.ParkingLotItem
import com.example.model.PomodoroPreset
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class FocusUiState(
    val selectedPreset: PomodoroPreset = PomodoroPreset.CLASSIC,
    val customFocusMinutes: Int = 35,
    val customBreakMinutes: Int = 7,
    val selectedSubject: String = "Matematika",
    val isFocusPhase: Boolean = true,
    val remainingSeconds: Int = 25 * 60,
    val totalPhaseSeconds: Int = 25 * 60,
    val isRunning: Boolean = false,
    val noiseType: NoiseType = NoiseType.NONE,
    val volume: Float = 0.55f,
    val parkingInput: String = "",
    val parkingItems: List<ParkingLotItem> = emptyList(),
    val terrariumPoints: Int = 2
)

private data class FocusLocalState(
    val selectedPreset: PomodoroPreset = PomodoroPreset.CLASSIC,
    val customFocusMinutes: Int = 35,
    val customBreakMinutes: Int = 7,
    val selectedSubject: String = "Matematika",
    val isFocusPhase: Boolean = true,
    val remainingSeconds: Int = 25 * 60,
    val totalPhaseSeconds: Int = 25 * 60,
    val isRunning: Boolean = false,
    val noiseType: NoiseType = NoiseType.NONE,
    val volume: Float = 0.55f,
    val parkingInput: String = ""
)

class FocusViewModel(
    private val repository: StudyRepository,
    private val soundSynthesizer: FocusSoundSynthesizer
) : ViewModel() {

    private val localState = MutableStateFlow(FocusLocalState())
    private val _toastEvents = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val toastEvents: SharedFlow<String> = _toastEvents.asSharedFlow()

    private var timerJob: Job? = null

    val uiState: StateFlow<FocusUiState> = combine(
        localState,
        repository.parkingItems,
        repository.preferences
    ) { local, parking, prefs ->
        FocusUiState(
            selectedPreset = local.selectedPreset,
            customFocusMinutes = local.customFocusMinutes,
            customBreakMinutes = local.customBreakMinutes,
            selectedSubject = local.selectedSubject,
            isFocusPhase = local.isFocusPhase,
            remainingSeconds = local.remainingSeconds,
            totalPhaseSeconds = local.totalPhaseSeconds,
            isRunning = local.isRunning,
            noiseType = local.noiseType,
            volume = local.volume,
            parkingInput = local.parkingInput,
            parkingItems = parking,
            terrariumPoints = prefs.terrariumPoints
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = FocusUiState()
    )

    fun selectSubject(subject: String) {
        localState.value = localState.value.copy(selectedSubject = subject)
    }

    fun selectPreset(preset: PomodoroPreset) {
        timerJob?.cancel()
        val mins = if (preset == PomodoroPreset.CUSTOM) localState.value.customFocusMinutes else preset.focusMinutes
        val secs = mins * 60
        localState.value = localState.value.copy(
            selectedPreset = preset,
            isFocusPhase = true,
            remainingSeconds = secs,
            totalPhaseSeconds = secs,
            isRunning = false
        )
    }

    fun setCustomDurations(focusMinutes: Int, breakMinutes: Int) {
        val safeFocus = focusMinutes.coerceIn(5, 120)
        val safeBreak = breakMinutes.coerceIn(1, 30)
        timerJob?.cancel()
        val secs = safeFocus * 60
        localState.value = localState.value.copy(
            selectedPreset = PomodoroPreset.CUSTOM,
            customFocusMinutes = safeFocus,
            customBreakMinutes = safeBreak,
            isFocusPhase = true,
            remainingSeconds = secs,
            totalPhaseSeconds = secs,
            isRunning = false
        )
    }

    fun toggleStartPause() {
        val current = localState.value
        if (current.isRunning) {
            timerJob?.cancel()
            localState.value = current.copy(isRunning = false)
        } else {
            localState.value = current.copy(isRunning = true)
            startCountdownLoop()
        }
    }

    private fun startCountdownLoop() {
        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            while (localState.value.isRunning && localState.value.remainingSeconds > 0) {
                delay(1000L)
                val nextRem = (localState.value.remainingSeconds - 1).coerceAtLeast(0)
                localState.value = localState.value.copy(remainingSeconds = nextRem)
                if (nextRem == 0) {
                    onPhaseFinished()
                }
            }
        }
    }

    private suspend fun onPhaseFinished() {
        val current = localState.value
        if (current.isFocusPhase) {
            val completedMins = (current.totalPhaseSeconds / 60).coerceAtLeast(1)
            repository.recordFocusCompletion(
                subject = current.selectedSubject,
                minutes = completedMins,
                presetLabel = current.selectedPreset.label
            )
            val breakMins = if (current.selectedPreset == PomodoroPreset.CUSTOM) {
                current.customBreakMinutes
            } else {
                current.selectedPreset.breakMinutes
            }
            val breakSecs = breakMins * 60
            localState.value = current.copy(
                isFocusPhase = false,
                remainingSeconds = breakSecs,
                totalPhaseSeconds = breakSecs,
                isRunning = false
            )
            _toastEvents.tryEmit("Sesi fokus selesai! Terarium kamu tumbuh dan waktu istirahat dimulai.")
        } else {
            val focusMins = if (current.selectedPreset == PomodoroPreset.CUSTOM) {
                current.customFocusMinutes
            } else {
                current.selectedPreset.focusMinutes
            }
            val focusSecs = focusMins * 60
            localState.value = current.copy(
                isFocusPhase = true,
                remainingSeconds = focusSecs,
                totalPhaseSeconds = focusSecs,
                isRunning = false
            )
            _toastEvents.tryEmit("Istirahat selesai! Siap lanjut ke sesi fokus berikutnya.")
        }
    }

    fun completeSessionEarlyForDemo() {
        timerJob?.cancel()
        val current = localState.value
        if (!current.isFocusPhase) return
        val elapsedMins = ((current.totalPhaseSeconds - current.remainingSeconds) / 60)
            .coerceAtLeast(current.totalPhaseSeconds / 60)
        viewModelScope.launch {
            repository.recordFocusCompletion(
                subject = current.selectedSubject,
                minutes = elapsedMins,
                presetLabel = current.selectedPreset.label
            )
            val breakMins = if (current.selectedPreset == PomodoroPreset.CUSTOM) {
                current.customBreakMinutes
            } else {
                current.selectedPreset.breakMinutes
            }
            localState.value = current.copy(
                isFocusPhase = false,
                remainingSeconds = breakMins * 60,
                totalPhaseSeconds = breakMins * 60,
                isRunning = false
            )
            _toastEvents.tryEmit("Sesi dicatat (+${elapsedMins}m)! Tanaman terariummu tumbuh.")
        }
    }

    fun resetTimer() {
        timerJob?.cancel()
        val current = localState.value
        val mins = if (current.isFocusPhase) {
            if (current.selectedPreset == PomodoroPreset.CUSTOM) current.customFocusMinutes else current.selectedPreset.focusMinutes
        } else {
            if (current.selectedPreset == PomodoroPreset.CUSTOM) current.customBreakMinutes else current.selectedPreset.breakMinutes
        }
        localState.value = current.copy(
            remainingSeconds = mins * 60,
            totalPhaseSeconds = mins * 60,
            isRunning = false
        )
    }

    fun setNoiseType(type: NoiseType) {
        localState.value = localState.value.copy(noiseType = type)
        if (type == NoiseType.NONE) {
            soundSynthesizer.stop()
        } else {
            soundSynthesizer.start(type, localState.value.volume)
        }
    }

    fun setVolume(volume: Float) {
        val clamped = volume.coerceIn(0f, 1f)
        localState.value = localState.value.copy(volume = clamped)
        soundSynthesizer.setVolume(clamped)
    }

    fun updateParkingInput(text: String) {
        localState.value = localState.value.copy(parkingInput = text)
    }

    fun addParkingItem() {
        val text = localState.value.parkingInput.trim()
        if (text.isBlank()) return
        localState.value = localState.value.copy(parkingInput = "")
        viewModelScope.launch {
            repository.addParkingItem(text)
        }
    }

    fun convertParkingToTask(item: ParkingLotItem) {
        viewModelScope.launch {
            repository.convertParkingItemToTask(item)
            _toastEvents.tryEmit("'${item.text}' dipindahkan ke Tugas Dashboard!")
        }
    }

    fun deleteParkingItem(id: Long) {
        viewModelScope.launch {
            repository.deleteParkingItem(id)
        }
    }

    override fun onCleared() {
        super.onCleared()
        timerJob?.cancel()
        soundSynthesizer.stop()
    }
}
