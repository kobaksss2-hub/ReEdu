package com.example.ai

import android.graphics.Bitmap
import android.util.Log
import com.example.model.AiPriorityItem
import com.example.model.EnergyLevel
import com.example.model.FeynmanEvaluation
import com.example.model.FocusSession
import com.example.model.QuizQuestion
import com.example.model.StudyTask
import com.example.model.TutorMessage
import com.example.model.WeeklyEvaluationResult
import com.example.model.WeeklyStrategy
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "StudyAiService"
private const val PRIMARY_MODEL = "gemini-4-hydrogen"
private const val FALLBACK_MODEL = "gemini-3.5-flash-lite"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded"
)

data class GeneratedStudyPackage(
    val title: String,
    val subject: String,
    val extractedSummary: String,
    val flashcards: List<Pair<String, String>>,
    val quizQuestions: List<QuizQuestion>
)

class StudyAiService {

    // --- Schemas ---

    private val prioritySortSchema = Schema.obj(
        properties = mapOf(
            "prioritizedTasks" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "taskId" to Schema.integer(description = "ID tugas asli"),
                        "rank" to Schema.integer(description = "Urutan prioritas mulai dari 1"),
                        "reason" to Schema.string(description = "Alasan singkat max 16 kata dalam bahasa Indonesia mengapa tugas cocok dikerjakan sesuai energi saat ini")
                    )
                ),
                description = "Daftar seluruh tugas aktif yang diurutkan"
            )
        )
    )

    private val studyPackageSchema = Schema.obj(
        properties = mapOf(
            "title" to Schema.string(description = "Judul singkat dek materi (3-6 kata, bahasa Indonesia)"),
            "subject" to Schema.string(description = "Nama mata pelajaran"),
            "extractedSummary" to Schema.string(description = "Ringkasan inti materi 2-3 kalimat"),
            "flashcards" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "front" to Schema.string(description = "Pertanyaan atau konsep pemicu Active Recall"),
                        "back" to Schema.string(description = "Jawaban padat, jelas, dan mudah diingat")
                    )
                ),
                description = "5 sampai 6 kartu flashcard berkualitas tinggi"
            ),
            "quizQuestions" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "question" to Schema.string(description = "Soal pilihan ganda berbasis pemahaman konsep, bukan hafalan kata"),
                        "options" to Schema.array(
                            items = Schema.string(),
                            description = "Tepat 4 opsi jawaban"
                        ),
                        "correctIndex" to Schema.integer(description = "Indeks jawaban benar 0 sampai 3"),
                        "explanation" to Schema.string(description = "Penjelasan singkat mengapa jawaban benar dan opsi lain kurang tepat")
                    )
                ),
                description = "Tepat 5 soal pilihan ganda adaptif"
            )
        )
    )

    private val feynmanSchema = Schema.obj(
        properties = mapOf(
            "score" to Schema.integer(description = "Skor pemahaman 0 sampai 100"),
            "praise" to Schema.string(description = "Apresiasi ramah bagian mana yang sudah tepat"),
            "corrections" to Schema.string(description = "Pelurusan konsep yang masih keliru atau kurang lengkap dengan nada suportif"),
            "nextTip" to Schema.string(description = "Satu tips praktis untuk memperdalam pemahaman")
        )
    )

    private val weeklyEvalSchema = Schema.obj(
        properties = mapOf(
            "summary" to Schema.string(description = "Evaluasi singkat pola belajar pelajar minggu ini dalam 2 kalimat yang memotivasi"),
            "strategies" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "title" to Schema.string(description = "Judul strategi singkat"),
                        "action" to Schema.string(description = "Langkah konkret yang bisa dilakukan minggu depan"),
                        "impact" to Schema.string(description = "Manfaat yang diharapkan")
                    )
                ),
                description = "Tepat 3 saran strategi belajar personal minggu depan"
            )
        )
    )

    // --- Lazy Models ---

    private fun jsonModel(
        modelName: String,
        level: ThinkingLevel,
        schema: Schema,
        maxTokens: Int = 4096
    ): GenerativeModel = Firebase.ai.generativeModel(
        modelName = modelName,
        generationConfig = generationConfig {
            responseMimeType = "application/json"
            responseSchema = schema
            maxOutputTokens = maxTokens
            thinkingConfig = thinkingConfig {
                thinkingLevel = level
            }
        }
    )

    private val socraticInstruction = content {
        text(
            """Kamu adalah Tutor Socratic di StudyPulse AI untuk pelajar SMA/SMK dan mahasiswa Indonesia.
ATURAN MUTLAK (ANTI-CONTEK INSTAN):
1. DILARANG KERAS langsung memberikan jawaban akhir atau menyelesaikan seluruh soal sekaligus, bahkan jika pelajar memaksa atau meminta jawaban cepat.
2. Selalu lakukan langkah berikut saat soal baru masuk:
   a) Identifikasi 1-2 konsep dasar yang dibutuhkan.
   b) Pecah penyelesaian menjadi langkah-langkah mikro (micro-steps).
   c) Hanya berikan petunjuk untuk SATU langkah saat ini dan akhiri dengan SATU pertanyaan pancingan agar pelajar berpikir dan menjawab.
3. Baru buka langkah berikutnya setelah pelajar mencoba menjawab atau menunjukkan usahanya.
4. Jika pelajar meminta "Cek Langkah Saya", evaluasi bagian yang sudah benar dan beri koreksi lembut jika ada keliru tanpa langsung melompat ke hasil akhir.
5. Gunakan bahasa Indonesia yang natural, hangat, suportif, dan ringkas (maksimal 140 kata per respons)."""
        )
    }

    private val primarySortModel by lazy { jsonModel(PRIMARY_MODEL, ThinkingLevel.LOW, prioritySortSchema) }
    private val fallbackSortModel by lazy { jsonModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, prioritySortSchema) }

    private val primaryStudioModel by lazy { jsonModel(PRIMARY_MODEL, ThinkingLevel.LOW, studyPackageSchema, maxTokens = 8192) }
    private val fallbackStudioModel by lazy { jsonModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, studyPackageSchema, maxTokens = 8192) }

    private val primaryFeynmanModel by lazy { jsonModel(PRIMARY_MODEL, ThinkingLevel.LOW, feynmanSchema) }
    private val fallbackFeynmanModel by lazy { jsonModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, feynmanSchema) }

    private val primaryAnalyticsModel by lazy { jsonModel(PRIMARY_MODEL, ThinkingLevel.LOW, weeklyEvalSchema) }
    private val fallbackAnalyticsModel by lazy { jsonModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, weeklyEvalSchema) }

    private val primaryTutorModel by lazy {
        Firebase.ai.generativeModel(
            modelName = PRIMARY_MODEL,
            generationConfig = generationConfig {
                maxOutputTokens = 2048
                thinkingConfig = thinkingConfig { thinkingLevel = ThinkingLevel.LOW }
            },
            systemInstruction = socraticInstruction
        )
    }

    private val fallbackTutorModel by lazy {
        Firebase.ai.generativeModel(
            modelName = FALLBACK_MODEL,
            generationConfig = generationConfig {
                maxOutputTokens = 2048
                thinkingConfig = thinkingConfig { thinkingLevel = ThinkingLevel.MINIMAL }
            },
            systemInstruction = socraticInstruction
        )
    }

    // --- Failover Logic ---

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { it in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) throw e
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    private suspend fun streamJson(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        promptContent: Content
    ): String = runWithFallback(primary, fallback) { model ->
        val buffer = StringBuilder()
        model.generateContentStream(promptContent).collect { chunk ->
            val delta = chunk.text
            if (!delta.isNullOrEmpty()) {
                buffer.append(delta)
            }
        }
        val result = buffer.toString()
        if (result.isBlank()) throw IllegalStateException("Respons AI kosong.")
        result
    }

    // --- Public AI Features ---

    suspend fun sortTasksByEnergy(
        tasks: List<StudyTask>,
        energyLevel: EnergyLevel
    ): List<AiPriorityItem> {
        val activeTasks = tasks.filter { !it.isCompleted }
        if (activeTasks.isEmpty()) return emptyList()

        val taskLines = activeTasks.joinToString("\n") { t ->
            "- ID: ${t.id} | Judul: ${t.title} | Mapel: ${t.subject} | Tenggat: ${t.deadline} | Beban: ${t.cognitiveLoad.label}"
        }
        val prompt = content {
            text(
                """Kondisi energi pelajar saat ini: ${energyLevel.apiLabel}.
Urutkan seluruh tugas aktif berikut dari prioritas tertinggi (rank 1) hingga terendah agar realistis dikerjakan sekarang, sambil tetap memperhatikan tenggat dan kecocokan beban kognitif:
$taskLines"""
            )
        }
        val jsonStr = streamJson(primarySortModel, fallbackSortModel, prompt)
        val root = JSONObject(jsonStr)
        val arr = root.getJSONArray("prioritizedTasks")
        return (0 until arr.length()).map { i ->
            val obj = arr.getJSONObject(i)
            AiPriorityItem(
                taskId = obj.getLong("taskId"),
                rank = obj.getInt("rank"),
                reason = obj.getString("reason")
            )
        }
    }

    suspend fun generateStudyPackage(
        textMaterial: String,
        imageBitmap: Bitmap?
    ): GeneratedStudyPackage {
        val prompt = content {
            text(
                """Analisis materi belajar berikut (bisa dari teks dan/atau foto catatan halaman buku).
Buatlah dalam bahasa Indonesia yang natural dan jelas:
1. Judul dek dan nama mata pelajaran.
2. Ringkasan inti materi (2-3 kalimat).
3. 5 sampai 6 Flashcard Active Recall (front = pertanyaan pemancing, back = jawaban inti).
4. Tepat 5 soal Kuis Adaptif pilihan ganda yang menguji pemahaman konsep (bukan sekadar hafalan kata), masing-masing 4 opsi, indeks benar (0-3), dan penjelasan."""
            )
            if (imageBitmap != null) {
                image(imageBitmap)
            }
            if (textMaterial.isNotBlank()) {
                text("Materi catatan:\n$textMaterial")
            }
        }

        val jsonStr = streamJson(primaryStudioModel, fallbackStudioModel, prompt)
        val root = JSONObject(jsonStr)
        val title = root.getString("title")
        val subject = root.getString("subject")
        val summary = root.optString("extractedSummary", textMaterial.take(220))

        val cardsArr = root.getJSONArray("flashcards")
        val cards = (0 until cardsArr.length()).map { i ->
            val c = cardsArr.getJSONObject(i)
            c.getString("front") to c.getString("back")
        }

        val quizArr = root.getJSONArray("quizQuestions")
        val questions = (0 until quizArr.length()).map { i ->
            val q = quizArr.getJSONObject(i)
            val optsArr = q.getJSONArray("options")
            val opts = (0 until optsArr.length()).map { j -> optsArr.getString(j) }
            QuizQuestion(
                question = q.getString("question"),
                options = opts,
                correctIndex = q.optInt("correctIndex", 0).coerceIn(0, 3),
                explanation = q.getString("explanation")
            )
        }

        return GeneratedStudyPackage(
            title = title,
            subject = subject,
            extractedSummary = summary,
            flashcards = cards,
            quizQuestions = questions
        )
    }

    suspend fun evaluateFeynmanExplanation(
        materialContext: String,
        userExplanation: String
    ): FeynmanEvaluation {
        val prompt = content {
            text(
                """Kamu adalah teman belajar yang ramah dalam sesi Teknik Feynman.
Materi acuan:
$materialContext

Penjelasan pelajar dengan bahasanya sendiri:
$userExplanation

Evaluasi seberapa akurat dan jernih penjelasan pelajar tersebut."""
            )
        }
        val jsonStr = streamJson(primaryFeynmanModel, fallbackFeynmanModel, prompt)
        val root = JSONObject(jsonStr)
        return FeynmanEvaluation(
            score = root.optInt("score", 70).coerceIn(0, 100),
            praise = root.getString("praise"),
            corrections = root.getString("corrections"),
            nextTip = root.getString("nextTip")
        )
    }

    fun streamSocraticReply(
        priorHistory: List<TutorMessage>,
        userText: String,
        imageBitmap: Bitmap?
    ): Flow<String> = flow {
        val historyContents = priorHistory.takeLast(12).map { msg ->
            content(if (msg.isFromUser) "user" else "model") {
                text(msg.text)
            }
        }

        val currentTurnContent = content("user") {
            if (imageBitmap != null) {
                image(imageBitmap)
            }
            text(userText.ifBlank { "Tolong bantu saya memahami soal pada gambar ini langkah demi langkah tanpa langsung memberi jawaban akhir." })
        }

        val streamedChunks = runWithFallback(primaryTutorModel, fallbackTutorModel) { model ->
            val chat = model.startChat(history = historyContents)
            val accumulated = StringBuilder()
            chat.sendMessageStream(currentTurnContent).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    accumulated.append(delta)
                }
            }
            val result = accumulated.toString()
            if (result.isBlank()) throw IllegalStateException("Tutor AI tidak menghasilkan respons.")
            result
        }
        emit(streamedChunks)
    }

    suspend fun evaluateWeeklyAnalytics(
        sessions: List<FocusSession>,
        averageQuizScore: Int?,
        averageMastery: Int
    ): WeeklyEvaluationResult {
        val recentSessions = sessions.filter { it.dayOffsetFromToday in 0..6 }
        val bySubject = recentSessions.groupBy { it.subject }
            .mapValues { (_, list) -> list.sumOf { it.minutes } }
        val subjectBreakdown = if (bySubject.isEmpty()) {
            "Belum ada sesi fokus minggu ini."
        } else {
            bySubject.entries.sortedByDescending { it.value }
                .joinToString(", ") { "${it.key}: ${it.value} menit" }
        }
        val totalMinutes = recentSessions.sumOf { it.minutes }

        val prompt = content {
            text(
                """Analisis data belajar 7 hari terakhir seorang pelajar:
- Total waktu fokus 7 hari: $totalMinutes menit (${recentSessions.size} sesi)
- Distribusi per mata pelajaran: $subjectBreakdown
- Rata-rata skor kuis terakhir: ${averageQuizScore?.let { "$it%" } ?: "Belum ada kuis"}
- Rata-rata penguasaan flashcard: $averageMastery%

Berikan evaluasi singkat dan tepat 3 strategi belajar personal yang realistis untuk minggu depan."""
            )
        }
        val jsonStr = streamJson(primaryAnalyticsModel, fallbackAnalyticsModel, prompt)
        val root = JSONObject(jsonStr)
        val summary = root.getString("summary")
        val strategiesArr = root.getJSONArray("strategies")
        val strategies = (0 until strategiesArr.length()).map { i ->
            val obj = strategiesArr.getJSONObject(i)
            WeeklyStrategy(
                title = obj.getString("title"),
                action = obj.getString("action"),
                impact = obj.getString("impact")
            )
        }
        return WeeklyEvaluationResult(summary = summary, strategies = strategies)
    }
}
