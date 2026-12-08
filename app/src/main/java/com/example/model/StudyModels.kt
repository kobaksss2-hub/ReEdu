package com.example.model

enum class StudyTab(val label: String) {
    DASHBOARD("Dashboard"),
    STUDIO("Studio"),
    TUTOR("Tutor AI"),
    FOKUS("Fokus"),
    ANALITIK("Analitik")
}

enum class EnergyLevel(
    val title: String,
    val subtitle: String,
    val apiLabel: String
) {
    HIGH(
        title = "Fokus Tinggi",
        subtitle = "Siap untuk materi berat, hitungan, atau pemecahan masalah kompleks",
        apiLabel = "Fokus Tinggi (siap materi berat dan analisis mendalam)"
    ),
    MEDIUM(
        title = "Energi Sedang",
        subtitle = "Cocok untuk meringkas catatan, latihan soal rutin, atau diskusi konsep",
        apiLabel = "Energi Sedang (cocok untuk latihan rutin dan merangkum)"
    ),
    LOW(
        title = "Baterai Rendah",
        subtitle = "Cocok untuk review flashcard ringan, merapikan jadwal, atau baca inti materi",
        apiLabel = "Lelah / Baterai Rendah (cocok untuk tugas ringan dan review singkat)"
    )
}

enum class CognitiveLoad(val label: String) {
    BERAT("Berat"),
    SEDANG("Sedang"),
    RINGAN("Ringan")
}

enum class StudioMode(val label: String) {
    FLASHCARDS("Flashcards"),
    QUIZ("Kuis Adaptif"),
    FEYNMAN("Ajari AI")
}

enum class SpacedRating(val label: String, val deltaMastery: Int, val nextIntervalHours: Int) {
    ULANGI("Ulangi", -20, 1),
    SULIT("Sulit", -5, 6),
    LUMAYAN("Lumayan", 15, 24),
    MUDAH("Mudah", 30, 72)
}

enum class NoiseType(val label: String) {
    NONE("Mati"),
    BROWN("Hujan Lembut (Brown)"),
    WHITE("White Noise")
}

enum class PomodoroPreset(val label: String, val focusMinutes: Int, val breakMinutes: Int) {
    CLASSIC("25/5 Klasik", 25, 5),
    DEEP_WORK("50/10 Deep Work", 50, 10),
    CUSTOM("Kustom", 35, 7)
}

data class StudyTask(
    val id: Long = 0,
    val title: String,
    val subject: String,
    val deadline: String,
    val cognitiveLoad: CognitiveLoad,
    val isCompleted: Boolean = false,
    val aiPriorityRank: Int? = null,
    val aiReason: String? = null,
    val createdAt: Long = System.currentTimeMillis()
)

data class FlashcardItem(
    val id: Long = 0,
    val deckId: Long = 0,
    val front: String,
    val back: String,
    val masteryScore: Int = 50,
    val reviewCount: Int = 0
)

data class QuizQuestion(
    val id: Long = 0,
    val deckId: Long = 0,
    val question: String,
    val options: List<String>,
    val correctIndex: Int,
    val explanation: String
)

data class FlashcardDeck(
    val id: Long = 0,
    val title: String,
    val subject: String,
    val sourceText: String,
    val lastQuizScore: Int? = null,
    val cards: List<FlashcardItem> = emptyList(),
    val quizQuestions: List<QuizQuestion> = emptyList(),
    val createdAt: Long = System.currentTimeMillis()
) {
    val averageMastery: Int
        get() = if (cards.isEmpty()) 0 else cards.map { it.masteryScore }.average().toInt()
}

data class FeynmanEvaluation(
    val score: Int,
    val praise: String,
    val corrections: String,
    val nextTip: String
)

data class TutorMessage(
    val id: Long = 0,
    val isFromUser: Boolean,
    val text: String,
    val imageUri: String? = null,
    val timestamp: Long = System.currentTimeMillis()
)

data class ParkingLotItem(
    val id: Long = 0,
    val text: String,
    val convertedToTask: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

data class FocusSession(
    val id: Long = 0,
    val subject: String,
    val minutes: Int,
    val presetLabel: String,
    val dayOffsetFromToday: Int = 0,
    val completedAt: Long = System.currentTimeMillis()
)

data class WeeklyStrategy(
    val title: String,
    val action: String,
    val impact: String
)

data class WeeklyEvaluationResult(
    val summary: String,
    val strategies: List<WeeklyStrategy>
)

data class AiPriorityItem(
    val taskId: Long,
    val rank: Int,
    val reason: String
)

sealed interface AsyncUiState<out T> {
    data object Idle : AsyncUiState<Nothing>
    data object Loading : AsyncUiState<Nothing>
    data class Success<T>(val data: T) : AsyncUiState<T>
    data class Error(val message: String) : AsyncUiState<Nothing>
}
