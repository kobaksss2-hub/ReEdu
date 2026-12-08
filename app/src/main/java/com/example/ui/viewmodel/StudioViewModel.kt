package com.example.ui.viewmodel

import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.StudyAiService
import com.example.data.local.SampleDataSeeder
import com.example.data.local.StudyRepository
import com.example.model.AsyncUiState
import com.example.model.FeynmanEvaluation
import com.example.model.FlashcardDeck
import com.example.model.FlashcardItem
import com.example.model.SpacedRating
import com.example.model.StudioMode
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

private const val TAG = "StudioViewModel"

data class StudioUiState(
    val decks: List<FlashcardDeck> = emptyList(),
    val selectedDeckId: Long? = null,
    val selectedMode: StudioMode = StudioMode.FLASHCARDS,
    val inputText: String = "",
    val selectedImageUri: Uri? = null,
    val generationState: AsyncUiState<String> = AsyncUiState.Idle,
    val currentCardIndex: Int = 0,
    val isCardFlipped: Boolean = false,
    val quizAnswers: Map<Int, Int> = emptyMap(),
    val quizSubmitted: Boolean = false,
    val feynmanInput: String = "",
    val feynmanState: AsyncUiState<FeynmanEvaluation> = AsyncUiState.Idle
) {
    val activeDeck: FlashcardDeck?
        get() = decks.firstOrNull { it.id == selectedDeckId } ?: decks.firstOrNull()
}

private data class StudioLocalState(
    val selectedDeckId: Long? = null,
    val selectedMode: StudioMode = StudioMode.FLASHCARDS,
    val inputText: String = "",
    val selectedImageUri: Uri? = null,
    val generationState: AsyncUiState<String> = AsyncUiState.Idle,
    val currentCardIndex: Int = 0,
    val isCardFlipped: Boolean = false,
    val quizAnswers: Map<Int, Int> = emptyMap(),
    val quizSubmitted: Boolean = false,
    val feynmanInput: String = "",
    val feynmanState: AsyncUiState<FeynmanEvaluation> = AsyncUiState.Idle
)

class StudioViewModel(
    private val repository: StudyRepository,
    private val aiService: StudyAiService
) : ViewModel() {

    private val localState = MutableStateFlow(StudioLocalState())
    private val _toastEvents = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val toastEvents: SharedFlow<String> = _toastEvents.asSharedFlow()

    val uiState: StateFlow<StudioUiState> = combine(
        repository.decks,
        localState
    ) { decks, local ->
        StudioUiState(
            decks = decks,
            selectedDeckId = local.selectedDeckId ?: decks.firstOrNull()?.id,
            selectedMode = local.selectedMode,
            inputText = local.inputText,
            selectedImageUri = local.selectedImageUri,
            generationState = local.generationState,
            currentCardIndex = local.currentCardIndex,
            isCardFlipped = local.isCardFlipped,
            quizAnswers = local.quizAnswers,
            quizSubmitted = local.quizSubmitted,
            feynmanInput = local.feynmanInput,
            feynmanState = local.feynmanState
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = StudioUiState()
    )

    fun updateInputText(text: String) {
        localState.value = localState.value.copy(inputText = text)
    }

    fun selectSampleOop() {
        localState.value = localState.value.copy(
            inputText = SampleDataSeeder.SAMPLE_MATERIAL_OOP,
            selectedImageUri = null
        )
    }

    fun selectSampleSriwijaya() {
        localState.value = localState.value.copy(
            inputText = SampleDataSeeder.SAMPLE_MATERIAL_SRIWIJAYA,
            selectedImageUri = null
        )
    }

    fun setSelectedImage(uri: Uri?) {
        localState.value = localState.value.copy(selectedImageUri = uri)
    }

    fun selectDeck(deckId: Long) {
        localState.value = localState.value.copy(
            selectedDeckId = deckId,
            currentCardIndex = 0,
            isCardFlipped = false,
            quizAnswers = emptyMap(),
            quizSubmitted = false,
            feynmanState = AsyncUiState.Idle
        )
    }

    fun selectMode(mode: StudioMode) {
        localState.value = localState.value.copy(selectedMode = mode)
    }

    fun toggleCardFlip() {
        localState.value = localState.value.copy(isCardFlipped = !localState.value.isCardFlipped)
    }

    fun moveCard(delta: Int, deckSize: Int) {
        if (deckSize <= 0) return
        val current = localState.value.currentCardIndex
        val next = ((current + delta) % deckSize + deckSize) % deckSize
        localState.value = localState.value.copy(
            currentCardIndex = next,
            isCardFlipped = false
        )
    }

    fun rateFlashcard(card: FlashcardItem, rating: SpacedRating, deckSize: Int) {
        viewModelScope.launch {
            repository.rateFlashcard(card.id, card.masteryScore, rating)
            moveCard(1, deckSize)
        }
    }

    fun selectQuizAnswer(questionIndex: Int, optionIndex: Int) {
        if (localState.value.quizSubmitted) return
        val updated = localState.value.quizAnswers.toMutableMap()
        updated[questionIndex] = optionIndex
        localState.value = localState.value.copy(quizAnswers = updated)
    }

    fun submitQuiz(deck: FlashcardDeck) {
        if (deck.quizQuestions.isEmpty()) return
        val correctCount = deck.quizQuestions.indices.count { idx ->
            localState.value.quizAnswers[idx] == deck.quizQuestions[idx].correctIndex
        }
        val scorePercent = (correctCount * 100) / deck.quizQuestions.size
        localState.value = localState.value.copy(quizSubmitted = true)
        viewModelScope.launch {
            repository.saveQuizScore(deck.id, scorePercent)
            _toastEvents.tryEmit("Skor kuis tersimpan: $scorePercent%")
        }
    }

    fun resetQuiz() {
        localState.value = localState.value.copy(
            quizAnswers = emptyMap(),
            quizSubmitted = false
        )
    }

    fun updateFeynmanInput(text: String) {
        localState.value = localState.value.copy(feynmanInput = text)
    }

    fun generateStudyPackage(context: Context) {
        val current = localState.value
        if (current.inputText.isBlank() && current.selectedImageUri == null) {
            _toastEvents.tryEmit("Tempel catatan materi atau unggah foto halaman buku terlebih dahulu.")
            return
        }
        viewModelScope.launch {
            localState.value = localState.value.copy(generationState = AsyncUiState.Loading)
            try {
                val bitmap = current.selectedImageUri?.let { uri ->
                    ImageUtils.decodeScaledBitmap(context, uri)
                }
                val generated = aiService.generateStudyPackage(
                    textMaterial = current.inputText,
                    imageBitmap = bitmap
                )
                val newDeckId = repository.saveGeneratedDeck(
                    title = generated.title,
                    subject = generated.subject,
                    sourceText = generated.extractedSummary.ifBlank { current.inputText },
                    cards = generated.flashcards,
                    questions = generated.quizQuestions
                )
                localState.value = localState.value.copy(
                    selectedDeckId = newDeckId,
                    selectedMode = StudioMode.FLASHCARDS,
                    currentCardIndex = 0,
                    isCardFlipped = false,
                    quizAnswers = emptyMap(),
                    quizSubmitted = false,
                    feynmanState = AsyncUiState.Idle,
                    generationState = AsyncUiState.Success("Dek '${generated.title}' siap dipelajari!")
                )
                _toastEvents.tryEmit("Flashcard & Kuis Adaptif berhasil dibuat!")
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Study generation timed out", e)
                val msg = "Pembuatan materi melebihi batas waktu. Coba kurangi panjang teks atau coba lagi."
                localState.value = localState.value.copy(generationState = AsyncUiState.Error(msg))
                _toastEvents.tryEmit(msg)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Study generation failed", e)
                val msg = e.localizedMessage ?: "Gagal memproses materi dengan AI."
                localState.value = localState.value.copy(generationState = AsyncUiState.Error(msg))
                _toastEvents.tryEmit(msg)
            }
        }
    }

    fun evaluateFeynman(deck: FlashcardDeck) {
        val explanation = localState.value.feynmanInput.trim()
        if (explanation.length < 15) {
            _toastEvents.tryEmit("Tuliskan penjelasan minimal 1-2 kalimat agar AI bisa mengevaluasi.")
            return
        }
        viewModelScope.launch {
            localState.value = localState.value.copy(feynmanState = AsyncUiState.Loading)
            try {
                val contextText = deck.sourceText.ifBlank {
                    deck.cards.joinToString("\n") { "${it.front}: ${it.back}" }
                }
                val eval = aiService.evaluateFeynmanExplanation(contextText, explanation)
                localState.value = localState.value.copy(feynmanState = AsyncUiState.Success(eval))
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Feynman eval timed out", e)
                val msg = "Evaluasi Feynman kehabisan waktu. Silakan coba lagi."
                localState.value = localState.value.copy(feynmanState = AsyncUiState.Error(msg))
                _toastEvents.tryEmit(msg)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Feynman eval failed", e)
                val msg = e.localizedMessage ?: "Gagal mengevaluasi penjelasan."
                localState.value = localState.value.copy(feynmanState = AsyncUiState.Error(msg))
                _toastEvents.tryEmit(msg)
            }
        }
    }
}
