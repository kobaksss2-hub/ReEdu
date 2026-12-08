package com.example.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.model.CognitiveLoad
import com.example.model.FlashcardItem
import com.example.model.FocusSession
import com.example.model.ParkingLotItem
import com.example.model.QuizQuestion
import com.example.model.StudyTask
import com.example.model.TutorMessage

@Entity(tableName = "tasks")
data class TaskEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val subject: String,
    val deadline: String,
    val cognitiveLoad: String,
    val isCompleted: Boolean = false,
    val aiPriorityRank: Int? = null,
    val aiReason: String? = null,
    val createdAt: Long = System.currentTimeMillis()
) {
    fun toDomain() = StudyTask(
        id = id,
        title = title,
        subject = subject,
        deadline = deadline,
        cognitiveLoad = CognitiveLoad.entries.firstOrNull { it.name == cognitiveLoad } ?: CognitiveLoad.SEDANG,
        isCompleted = isCompleted,
        aiPriorityRank = aiPriorityRank,
        aiReason = aiReason,
        createdAt = createdAt
    )
}

@Entity(tableName = "flashcard_decks")
data class FlashcardDeckEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val subject: String,
    val sourceText: String,
    val lastQuizScore: Int? = null,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "flashcards",
    foreignKeys = [
        ForeignKey(
            entity = FlashcardDeckEntity::class,
            parentColumns = ["id"],
            childColumns = ["deckId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("deckId")]
)
data class FlashcardEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val deckId: Long,
    val front: String,
    val back: String,
    val masteryScore: Int = 50,
    val reviewCount: Int = 0
) {
    fun toDomain() = FlashcardItem(
        id = id,
        deckId = deckId,
        front = front,
        back = back,
        masteryScore = masteryScore,
        reviewCount = reviewCount
    )
}

@Entity(
    tableName = "quiz_questions",
    foreignKeys = [
        ForeignKey(
            entity = FlashcardDeckEntity::class,
            parentColumns = ["id"],
            childColumns = ["deckId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("deckId")]
)
data class QuizQuestionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val deckId: Long,
    val question: String,
    val optionA: String,
    val optionB: String,
    val optionC: String,
    val optionD: String,
    val correctIndex: Int,
    val explanation: String
) {
    fun toDomain() = QuizQuestion(
        id = id,
        deckId = deckId,
        question = question,
        options = listOf(optionA, optionB, optionC, optionD),
        correctIndex = correctIndex,
        explanation = explanation
    )
}

@Entity(tableName = "tutor_messages")
data class TutorMessageEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val isFromUser: Boolean,
    val text: String,
    val imageUri: String? = null,
    val timestamp: Long = System.currentTimeMillis()
) {
    fun toDomain() = TutorMessage(
        id = id,
        isFromUser = isFromUser,
        text = text,
        imageUri = imageUri,
        timestamp = timestamp
    )
}

@Entity(tableName = "parking_lot_items")
data class ParkingLotEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val text: String,
    val convertedToTask: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
) {
    fun toDomain() = ParkingLotItem(
        id = id,
        text = text,
        convertedToTask = convertedToTask,
        createdAt = createdAt
    )
}

@Entity(tableName = "focus_sessions")
data class FocusSessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val subject: String,
    val minutes: Int,
    val presetLabel: String,
    val completedAt: Long = System.currentTimeMillis()
) {
    fun toDomain(dayOffset: Int = 0) = FocusSession(
        id = id,
        subject = subject,
        minutes = minutes,
        presetLabel = presetLabel,
        dayOffsetFromToday = dayOffset,
        completedAt = completedAt
    )
}
