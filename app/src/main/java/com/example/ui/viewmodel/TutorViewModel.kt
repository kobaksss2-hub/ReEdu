package com.example.ui.viewmodel

import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.StudyAiService
import com.example.data.local.StudyRepository
import com.example.model.TutorMessage
import com.example.util.ImageUtils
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

private const val TAG = "TutorViewModel"

data class TutorUiState(
    val messages: List<TutorMessage> = emptyList(),
    val inputText: String = "",
    val attachedImageUri: Uri? = null,
    val isResponding: Boolean = false,
    val errorMessage: String? = null
)

private data class TutorLocalState(
    val inputText: String = "",
    val attachedImageUri: Uri? = null,
    val isResponding: Boolean = false,
    val errorMessage: String? = null
)

class TutorViewModel(
    private val repository: StudyRepository,
    private val aiService: StudyAiService
) : ViewModel() {

    private val localState = MutableStateFlow(TutorLocalState())
    private val _toastEvents = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val toastEvents: SharedFlow<String> = _toastEvents.asSharedFlow()

    val uiState: StateFlow<TutorUiState> = combine(
        repository.tutorMessages,
        localState
    ) { messages, local ->
        TutorUiState(
            messages = messages,
            inputText = local.inputText,
            attachedImageUri = local.attachedImageUri,
            isResponding = local.isResponding,
            errorMessage = local.errorMessage
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = TutorUiState()
    )

    fun updateInputText(text: String) {
        localState.value = localState.value.copy(inputText = text, errorMessage = null)
    }

    fun setAttachedImage(uri: Uri?) {
        localState.value = localState.value.copy(attachedImageUri = uri)
    }

    fun applyQuickPrompt(prompt: String, context: Context) {
        sendMessage(context, overrideMessage = prompt)
    }

    fun sendMessage(context: Context, overrideMessage: String? = null) {
        val state = localState.value
        val textToSend = (overrideMessage ?: state.inputText).trim()
        val imageUri = state.attachedImageUri

        if (textToSend.isBlank() && imageUri == null) {
            _toastEvents.tryEmit("Tulis soal atau lampirkan foto soal terlebih dahulu.")
            return
        }
        if (state.isResponding) return

        val historySnapshot = uiState.value.messages
        val displayUserText = textToSend.ifBlank { "[Foto Soal Terlampir]" }

        localState.value = state.copy(
            inputText = if (overrideMessage == null) "" else state.inputText,
            attachedImageUri = null,
            isResponding = true,
            errorMessage = null
        )

        viewModelScope.launch {
            try {
                repository.addTutorMessage(
                    isFromUser = true,
                    text = displayUserText,
                    imageUri = imageUri?.toString()
                )
                val bitmap = imageUri?.let { ImageUtils.decodeScaledBitmap(context, it) }
                val replyBuffer = StringBuilder()
                aiService.streamSocraticReply(
                    priorHistory = historySnapshot,
                    userText = textToSend,
                    imageBitmap = bitmap
                ).collect { chunk ->
                    replyBuffer.append(chunk)
                }
                val finalReply = replyBuffer.toString().trim()
                if (finalReply.isNotEmpty()) {
                    repository.addTutorMessage(isFromUser = false, text = finalReply)
                }
                localState.value = localState.value.copy(isResponding = false)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Socratic tutor timed out", e)
                val msg = "Tutor AI kehabisan waktu. Silakan kirim ulang."
                localState.value = localState.value.copy(isResponding = false, errorMessage = msg)
                _toastEvents.tryEmit(msg)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Socratic tutor error", e)
                val msg = e.localizedMessage ?: "Gagal menghubungi Tutor Socratic."
                localState.value = localState.value.copy(isResponding = false, errorMessage = msg)
                _toastEvents.tryEmit(msg)
            }
        }
    }

    fun resetSession() {
        viewModelScope.launch {
            repository.resetTutorSession()
            localState.value = TutorLocalState()
            _toastEvents.tryEmit("Percakapan tutor direset.")
        }
    }
}
