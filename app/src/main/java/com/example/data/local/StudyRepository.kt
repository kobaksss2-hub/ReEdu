package com.example.data.local

import com.example.model.AiPriorityItem
import com.example.model.CognitiveLoad
import com.example.model.EnergyLevel
import com.example.model.FlashcardDeck
import com.example.model.FocusSession
import com.example.model.ParkingLotItem
import com.example.model.QuizQuestion
import com.example.model.SpacedRating
import com.example.model.StudyTask
import com.example.model.TutorMessage
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.util.Calendar
import java.util.concurrent.TimeUnit

class StudyRepository(
    private val db: StudyDatabase,
    private val prefsManager: AppPreferencesManager
) {
    val preferences: Flow<StudyPreferences> = prefsManager.preferencesFlow

    val tasks: Flow<List<StudyTask>> = db.taskDao().observeAllTasks()
        .map { list -> list.map { it.toDomain() } }

    val decks: Flow<List<FlashcardDeck>> = db.flashcardDao().observeDecksWithContent()
        .map { list ->
            list.map { item ->
                FlashcardDeck(
                    id = item.deck.id,
                    title = item.deck.title,
                    subject = item.deck.subject,
                    sourceText = item.deck.sourceText,
                    lastQuizScore = item.deck.lastQuizScore,
                    cards = item.cards.map { it.toDomain() },
                    quizQuestions = item.questions.map { it.toDomain() },
                    createdAt = item.deck.createdAt
                )
            }
        }

    val tutorMessages: Flow<List<TutorMessage>> = db.tutorDao().observeMessages()
        .map { list -> list.map { it.toDomain() } }

    val parkingItems: Flow<List<ParkingLotItem>> = db.parkingLotDao().observeParkingItems()
        .map { list -> list.map { it.toDomain() } }

    val focusSessions: Flow<List<FocusSession>> = db.focusSessionDao().observeAllSessions()
        .map { list ->
            val todayStart = startOfTodayMillis()
            list.map { entity ->
                val diffMillis = (todayStart - startOfDayMillis(entity.completedAt)).coerceAtLeast(0L)
                val dayOffset = TimeUnit.MILLISECONDS.toDays(diffMillis).toInt()
                entity.toDomain(dayOffset = dayOffset)
            }
        }

    suspend fun ensureSeeded() {
        val currentPrefs = prefsManager.preferencesFlow.first()
        SampleDataSeeder.seedIfNeeded(db, prefsManager, currentPrefs.isSeeded)
    }

    suspend fun setDarkMode(isDark: Boolean) = prefsManager.setDarkMode(isDark)

    suspend fun setEnergyLevel(level: EnergyLevel) = prefsManager.setEnergyLevel(level)

    suspend fun addTask(title: String, subject: String, deadline: String, load: CognitiveLoad) {
        db.taskDao().insertTask(
            TaskEntity(
                title = title.trim(),
                subject = subject.trim().ifBlank { "Umum" },
                deadline = deadline.trim().ifBlank { "Fleksibel" },
                cognitiveLoad = load.name
            )
        )
    }

    suspend fun toggleTaskCompleted(id: Long, completed: Boolean) {
        db.taskDao().updateTaskCompleted(id, completed)
    }

    suspend fun deleteTask(id: Long) {
        db.taskDao().deleteTaskById(id)
    }

    suspend fun applyAiPriorities(items: List<AiPriorityItem>) {
        items.forEach { item ->
            db.taskDao().updateTaskAiPriority(item.taskId, item.rank, item.reason)
        }
    }

    suspend fun saveGeneratedDeck(
        title: String,
        subject: String,
        sourceText: String,
        cards: List<Pair<String, String>>,
        questions: List<QuizQuestion>
    ): Long {
        val deckId = db.flashcardDao().insertDeck(
            FlashcardDeckEntity(
                title = title,
                subject = subject,
                sourceText = sourceText
            )
        )
        db.flashcardDao().insertCards(
            cards.map { (front, back) ->
                FlashcardEntity(
                    deckId = deckId,
                    front = front,
                    back = back,
                    masteryScore = 50
                )
            }
        )
        db.flashcardDao().insertQuestions(
            questions.map { q ->
                val padded = q.options + List((4 - q.options.size).coerceAtLeast(0)) { "-" }
                QuizQuestionEntity(
                    deckId = deckId,
                    question = q.question,
                    optionA = padded[0],
                    optionB = padded[1],
                    optionC = padded[2],
                    optionD = padded[3],
                    correctIndex = q.correctIndex.coerceIn(0, 3),
                    explanation = q.explanation
                )
            }
        )
        return deckId
    }

    suspend fun rateFlashcard(cardId: Long, currentMastery: Int, rating: SpacedRating) {
        val updated = (currentMastery + rating.deltaMastery).coerceIn(10, 100)
        db.flashcardDao().updateCardMastery(cardId, updated)
    }

    suspend fun saveQuizScore(deckId: Long, scorePercent: Int) {
        db.flashcardDao().updateDeckQuizScore(deckId, scorePercent.coerceIn(0, 100))
    }

    suspend fun addTutorMessage(isFromUser: Boolean, text: String, imageUri: String? = null) {
        db.tutorDao().insertMessage(
            TutorMessageEntity(
                isFromUser = isFromUser,
                text = text,
                imageUri = imageUri
            )
        )
    }

    suspend fun resetTutorSession() {
        db.tutorDao().clearMessages()
        db.tutorDao().insertMessage(
            TutorMessageEntity(
                isFromUser = false,
                text = "Sesi direset! Silakan ketik soal baru atau unggah foto soalmu. Kita akan bedah langkah pertamanya bersama."
            )
        )
    }

    suspend fun addParkingItem(text: String) {
        if (text.isNotBlank()) {
            db.parkingLotDao().insertItem(ParkingLotEntity(text = text.trim()))
        }
    }

    suspend fun convertParkingItemToTask(item: ParkingLotItem) {
        db.taskDao().insertTask(
            TaskEntity(
                title = item.text,
                subject = "Catatan Fokus",
                deadline = "Hari Ini",
                cognitiveLoad = CognitiveLoad.RINGAN.name,
                aiReason = "Dipindahkan dari Distraction Parking Lot setelah sesi fokus."
            )
        )
        db.parkingLotDao().markConverted(item.id)
    }

    suspend fun deleteParkingItem(id: Long) {
        db.parkingLotDao().deleteItemById(id)
    }

    suspend fun recordFocusCompletion(subject: String, minutes: Int, presetLabel: String) {
        db.focusSessionDao().insertSession(
            FocusSessionEntity(
                subject = subject.ifBlank { "Fokus Umum" },
                minutes = minutes,
                presetLabel = presetLabel
            )
        )
        prefsManager.incrementTerrarium()
    }

    private fun startOfTodayMillis(): Long = startOfDayMillis(System.currentTimeMillis())

    private fun startOfDayMillis(millis: Long): Long {
        val cal = Calendar.getInstance()
        cal.timeInMillis = millis
        cal.set(Calendar.HOUR_OF_DAY, 0)
        cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        return cal.timeInMillis
    }
}
