package com.example.data.local

import androidx.room.Dao
import androidx.room.Embedded
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Relation
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

data class DeckWithContent(
    @Embedded val deck: FlashcardDeckEntity,
    @Relation(parentColumn = "id", entityColumn = "deckId")
    val cards: List<FlashcardEntity>,
    @Relation(parentColumn = "id", entityColumn = "deckId")
    val questions: List<QuizQuestionEntity>
)

@Dao
interface TaskDao {
    @Query("SELECT * FROM tasks ORDER BY isCompleted ASC, COALESCE(aiPriorityRank, 999) ASC, createdAt DESC")
    fun observeAllTasks(): Flow<List<TaskEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTask(task: TaskEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTasks(tasks: List<TaskEntity>)

    @Query("UPDATE tasks SET isCompleted = :completed WHERE id = :id")
    suspend fun updateTaskCompleted(id: Long, completed: Boolean)

    @Query("UPDATE tasks SET aiPriorityRank = :rank, aiReason = :reason WHERE id = :id")
    suspend fun updateTaskAiPriority(id: Long, rank: Int, reason: String)

    @Query("DELETE FROM tasks WHERE id = :id")
    suspend fun deleteTaskById(id: Long)
}

@Dao
interface FlashcardDao {
    @Transaction
    @Query("SELECT * FROM flashcard_decks ORDER BY createdAt DESC")
    fun observeDecksWithContent(): Flow<List<DeckWithContent>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDeck(deck: FlashcardDeckEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCards(cards: List<FlashcardEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertQuestions(questions: List<QuizQuestionEntity>)

    @Query("UPDATE flashcards SET masteryScore = :masteryScore, reviewCount = reviewCount + 1 WHERE id = :cardId")
    suspend fun updateCardMastery(cardId: Long, masteryScore: Int)

    @Query("UPDATE flashcard_decks SET lastQuizScore = :score WHERE id = :deckId")
    suspend fun updateDeckQuizScore(deckId: Long, score: Int)
}

@Dao
interface TutorDao {
    @Query("SELECT * FROM tutor_messages ORDER BY timestamp ASC, id ASC")
    fun observeMessages(): Flow<List<TutorMessageEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMessage(message: TutorMessageEntity): Long

    @Query("DELETE FROM tutor_messages")
    suspend fun clearMessages()
}

@Dao
interface ParkingLotDao {
    @Query("SELECT * FROM parking_lot_items ORDER BY convertedToTask ASC, createdAt DESC")
    fun observeParkingItems(): Flow<List<ParkingLotEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertItem(item: ParkingLotEntity): Long

    @Query("UPDATE parking_lot_items SET convertedToTask = 1 WHERE id = :id")
    suspend fun markConverted(id: Long)

    @Query("DELETE FROM parking_lot_items WHERE id = :id")
    suspend fun deleteItemById(id: Long)
}

@Dao
interface FocusSessionDao {
    @Query("SELECT * FROM focus_sessions ORDER BY completedAt DESC")
    fun observeAllSessions(): Flow<List<FocusSessionEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSession(session: FocusSessionEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSessions(sessions: List<FocusSessionEntity>)
}
