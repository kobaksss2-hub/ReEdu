package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Flip
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.Style
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.model.AsyncUiState
import com.example.model.FeynmanEvaluation
import com.example.model.FlashcardDeck
import com.example.model.FlashcardItem
import com.example.model.QuizQuestion
import com.example.model.SpacedRating
import com.example.model.StudioMode
import com.example.ui.components.StudySectionCard
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.LocalStudyPulseColors
import com.example.ui.viewmodel.StudioUiState

@Composable
fun StudioScreen(
    uiState: StudioUiState,
    onInputTextChange: (String) -> Unit,
    onSelectSampleOop: () -> Unit,
    onSelectSampleSriwijaya: () -> Unit,
    onSelectImageUri: (android.net.Uri?) -> Unit,
    onGeneratePackage: () -> Unit,
    onSelectDeck: (Long) -> Unit,
    onSelectMode: (StudioMode) -> Unit,
    onToggleCardFlip: () -> Unit,
    onMoveCard: (Int, Int) -> Unit,
    onRateCard: (FlashcardItem, SpacedRating, Int) -> Unit,
    onSelectQuizAnswer: (Int, Int) -> Unit,
    onSubmitQuiz: (FlashcardDeck) -> Unit,
    onResetQuiz: () -> Unit,
    onFeynmanInputChange: (String) -> Unit,
    onEvaluateFeynman: (FlashcardDeck) -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = LocalStudyPulseColors.current
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
        onResult = { uri -> if (uri != null) onSelectImageUri(uri) }
    )

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 1. Multimodal Material Input Card
            item {
                StudySectionCard {
                    Text(
                        text = "Active Recall & Feynman Studio",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Tempel catatan atau unggah foto halaman buku untuk menghasilkan Flashcard 3D, Kuis Adaptif, dan Sesi Ajari AI.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(12.dp))

                    // Sample Material Buttons
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = onSelectSampleOop,
                            modifier = Modifier.testTag("sample_oop_button"),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text("Coba Contoh: OOP")
                        }
                        OutlinedButton(
                            onClick = onSelectSampleSriwijaya,
                            modifier = Modifier.testTag("sample_sriwijaya_button"),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text("Coba Contoh: Sriwijaya")
                        }
                    }

                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = uiState.inputText,
                        onValueChange = onInputTextChange,
                        label = { Text("Catatan atau Ringkasan Materi") },
                        placeholder = { Text("Tempel ringkasan materi pelajaran di sini...") },
                        minLines = 3,
                        maxLines = 6,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("studio_material_input")
                    )

                    if (uiState.selectedImageUri != null) {
                        Spacer(Modifier.height(10.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(140.dp)
                                .clip(RoundedCornerShape(12.dp))
                        ) {
                            AsyncImage(
                                model = uiState.selectedImageUri,
                                contentDescription = "Foto catatan terlampir",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                            IconButton(
                                onClick = { onSelectImageUri(null) },
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(6.dp)
                                    .background(Color.Black.copy(alpha = 0.6f), RoundedCornerShape(50))
                            ) {
                                Icon(Icons.Rounded.Close, contentDescription = "Hapus gambar", tint = Color.White)
                            }
                        }
                    }

                    Spacer(Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                photoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("studio_pick_image_button"),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Rounded.Image, contentDescription = "Unggah foto catatan", modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Foto Catatan")
                        }

                        val isLoading = uiState.generationState is AsyncUiState.Loading
                        Button(
                            onClick = onGeneratePackage,
                            enabled = !isLoading,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("studio_generate_button"),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            if (isLoading) {
                                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = Color.White)
                                Spacer(Modifier.width(8.dp))
                                Text("Memproses...")
                            } else {
                                Icon(Icons.Rounded.AutoAwesome, contentDescription = "Generate materi", modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Buat Materi Belajar")
                            }
                        }
                    }
                }
            }

            // 2. Deck Selector
            if (uiState.decks.isNotEmpty()) {
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        uiState.decks.forEach { deck ->
                            FilterChip(
                                selected = uiState.activeDeck?.id == deck.id,
                                onClick = { onSelectDeck(deck.id) },
                                label = { Text("${deck.title} (${deck.averageMastery}%)") }
                            )
                        }
                    }
                }
            }

            // 3. Mode Tabs + Active Studio Content
            val activeDeck = uiState.activeDeck
            if (activeDeck != null) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        StudioMode.entries.forEach { mode ->
                            val selected = uiState.selectedMode == mode
                            val icon = when (mode) {
                                StudioMode.FLASHCARDS -> Icons.Rounded.Style
                                StudioMode.QUIZ -> Icons.Rounded.Quiz
                                StudioMode.FEYNMAN -> Icons.Rounded.Psychology
                            }
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { onSelectMode(mode) }
                                    .testTag("studio_tab_${mode.name.lowercase()}"),
                                shape = RoundedCornerShape(12.dp),
                                color = if (selected) ext.indigoContainer else MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, if (selected) ext.indigo else ext.border)
                            ) {
                                Row(
                                    modifier = Modifier.padding(vertical = 12.dp, horizontal = 6.dp),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = icon,
                                        contentDescription = mode.label,
                                        tint = if (selected) ext.indigo else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        text = mode.label,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (selected) ext.indigo else MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }

                item {
                    when (uiState.selectedMode) {
                        StudioMode.FLASHCARDS -> FlashcardStudioSection(
                            deck = activeDeck,
                            cardIndex = uiState.currentCardIndex,
                            isFlipped = uiState.isCardFlipped,
                            onFlip = onToggleCardFlip,
                            onMove = { delta -> onMoveCard(delta, activeDeck.cards.size) },
                            onRate = { card, rating -> onRateCard(card, rating, activeDeck.cards.size) }
                        )
                        StudioMode.QUIZ -> QuizStudioSection(
                            deck = activeDeck,
                            answers = uiState.quizAnswers,
                            submitted = uiState.quizSubmitted,
                            onSelectAnswer = onSelectQuizAnswer,
                            onSubmit = { onSubmitQuiz(activeDeck) },
                            onReset = onResetQuiz
                        )
                        StudioMode.FEYNMAN -> FeynmanStudioSection(
                            deck = activeDeck,
                            input = uiState.feynmanInput,
                            evalState = uiState.feynmanState,
                            onInputChange = onFeynmanInputChange,
                            onEvaluate = { onEvaluateFeynman(activeDeck) }
                        )
                    }
                }
            }

            item { Spacer(Modifier.height(12.dp)) }
        }
    }
}

@Composable
private fun FlashcardStudioSection(
    deck: FlashcardDeck,
    cardIndex: Int,
    isFlipped: Boolean,
    onFlip: () -> Unit,
    onMove: (Int) -> Unit,
    onRate: (FlashcardItem, SpacedRating) -> Unit
) {
    val ext = LocalStudyPulseColors.current
    if (deck.cards.isEmpty()) return
    val safeIdx = cardIndex.coerceIn(0, deck.cards.lastIndex)
    val card = deck.cards[safeIdx]

    val rotation by animateFloatAsState(
        targetValue = if (isFlipped) 180f else 0f,
        animationSpec = tween(durationMillis = 420, easing = FastOutSlowInEasing),
        label = "flashcard_flip"
    )

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Kartu ${safeIdx + 1} dari ${deck.cards.size}",
                fontFamily = JetBrainsMono,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = "Penguasaan Dek: ${deck.averageMastery}%",
                fontFamily = JetBrainsMono,
                style = MaterialTheme.typography.labelLarge,
                color = ext.emerald
            )
        }

        LinearProgressIndicator(
            progress = { deck.averageMastery / 100f },
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(3.dp)),
            color = ext.emerald,
            trackColor = MaterialTheme.colorScheme.surfaceVariant
        )

        // 3D Flip Card
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .height(220.dp)
                .graphicsLayer {
                    rotationY = rotation
                    cameraDistance = 12f * density
                }
                .clip(RoundedCornerShape(22.dp))
                .clickable(onClick = onFlip)
                .testTag("flashcard_flip_surface"),
            shape = RoundedCornerShape(22.dp),
            color = if (rotation <= 90f) MaterialTheme.colorScheme.surface else ext.cardElevated,
            border = BorderStroke(1.5.dp, if (rotation <= 90f) ext.indigo.copy(alpha = 0.5f) else ext.emerald.copy(alpha = 0.6f))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(20.dp)
                    .graphicsLayer {
                        if (rotation > 90f) rotationY = 180f
                    },
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = if (rotation <= 90f) "PERTANYAAN ACTIVE RECALL" else "JAWABAN INTI",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (rotation <= 90f) ext.indigo else ext.emerald,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = if (rotation <= 90f) card.front else card.back,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(16.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.Flip,
                            contentDescription = "Balik kartu",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = "Ketuk kartu untuk membalik",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // Spaced Repetition Rating Buttons (shown prominently when flipped)
        if (isFlipped) {
            Text(
                text = "Seberapa mudah kamu mengingat kartu ini?",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SpacedRating.entries.forEach { rating ->
                    val btnColor = when (rating) {
                        SpacedRating.ULANGI -> MaterialTheme.colorScheme.error
                        SpacedRating.SULIT -> ext.amber
                        SpacedRating.LUMAYAN -> ext.indigo
                        SpacedRating.MUDAH -> ext.emerald
                    }
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onRate(card, rating) }
                            .testTag("rate_card_${rating.name.lowercase()}"),
                        shape = RoundedCornerShape(12.dp),
                        color = btnColor.copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, btnColor.copy(alpha = 0.5f))
                    ) {
                        Text(
                            text = rating.label,
                            style = MaterialTheme.typography.labelLarge,
                            color = btnColor,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(vertical = 12.dp)
                        )
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            OutlinedButton(onClick = { onMove(-1) }) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Kartu sebelumnya", modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Sebelumnya")
            }
            OutlinedButton(onClick = { onMove(1) }) {
                Text("Berikutnya")
                Spacer(Modifier.width(4.dp))
                Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = "Kartu berikutnya", modifier = Modifier.size(16.dp))
            }
        }
    }
}

@Composable
private fun QuizStudioSection(
    deck: FlashcardDeck,
    answers: Map<Int, Int>,
    submitted: Boolean,
    onSelectAnswer: (Int, Int) -> Unit,
    onSubmit: () -> Unit,
    onReset: () -> Unit
) {
    val ext = LocalStudyPulseColors.current
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (submitted && deck.quizQuestions.isNotEmpty()) {
            val score = (deck.quizQuestions.indices.count { answers[it] == deck.quizQuestions[it].correctIndex } * 100) / deck.quizQuestions.size
            StudySectionCard(containerColor = ext.indigoContainer) {
                Text(
                    text = "Hasil Kuis Adaptif: $score%",
                    fontFamily = JetBrainsMono,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = if (score >= 80) "Pemahaman konsep sangat solid!" else "Tinjau penjelasan di bawah untuk memperkuat konsep yang masih keliru.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        deck.quizQuestions.forEachIndexed { qIdx, question ->
            QuizQuestionCard(
                index = qIdx,
                question = question,
                selectedOption = answers[qIdx],
                submitted = submitted,
                onSelect = { optIdx -> onSelectAnswer(qIdx, optIdx) }
            )
        }

        if (!submitted) {
            Button(
                onClick = onSubmit,
                enabled = answers.size == deck.quizQuestions.size && deck.quizQuestions.isNotEmpty(),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("quiz_submit_button"),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text("Periksa Jawaban (${answers.size}/${deck.quizQuestions.size})")
            }
        } else {
            OutlinedButton(
                onClick = onReset,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            ) {
                Text("Ulangi Kuis")
            }
        }
    }
}

@Composable
private fun QuizQuestionCard(
    index: Int,
    question: QuizQuestion,
    selectedOption: Int?,
    submitted: Boolean,
    onSelect: (Int) -> Unit
) {
    val ext = LocalStudyPulseColors.current
    StudySectionCard {
        Text(
            text = "Soal ${index + 1}",
            style = MaterialTheme.typography.labelSmall,
            color = ext.indigo,
            fontWeight = FontWeight.Bold
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = question.question,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(Modifier.height(10.dp))

        question.options.forEachIndexed { optIdx, optionText ->
            val isSelected = selectedOption == optIdx
            val isCorrect = optIdx == question.correctIndex
            val (bg, border) = when {
                submitted && isCorrect -> ext.emeraldContainer to ext.emerald
                submitted && isSelected && !isCorrect -> MaterialTheme.colorScheme.error.copy(alpha = 0.16f) to MaterialTheme.colorScheme.error
                isSelected -> ext.indigoContainer to ext.indigo
                else -> MaterialTheme.colorScheme.surfaceVariant to ext.border
            }

            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(enabled = !submitted) { onSelect(optIdx) },
                shape = RoundedCornerShape(12.dp),
                color = bg,
                border = BorderStroke(1.dp, border)
            ) {
                Text(
                    text = "${'A' + optIdx}. $optionText",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(12.dp)
                )
            }
        }

        if (submitted) {
            Spacer(Modifier.height(8.dp))
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surfaceVariant
            ) {
                Text(
                    text = "Penjelasan: ${question.explanation}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(10.dp)
                )
            }
        }
    }
}

@Composable
private fun FeynmanStudioSection(
    deck: FlashcardDeck,
    input: String,
    evalState: AsyncUiState<FeynmanEvaluation>,
    onInputChange: (String) -> Unit,
    onEvaluate: () -> Unit
) {
    val ext = LocalStudyPulseColors.current
    StudySectionCard {
        Text(
            text = "Mode Ajari AI (Teknik Feynman)",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = "Jelaskan kembali materi '${deck.title}' dengan bahasamu sendiri seolah sedang mengajari teman sekelas.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(12.dp))
        OutlinedTextField(
            value = input,
            onValueChange = onInputChange,
            label = { Text("Penjelasan Versimu") },
            placeholder = { Text("Jadi intinya konsep ini bekerja dengan cara...") },
            minLines = 4,
            maxLines = 8,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("feynman_input")
        )
        Spacer(Modifier.height(12.dp))
        val isLoading = evalState is AsyncUiState.Loading
        Button(
            onClick = onEvaluate,
            enabled = !isLoading,
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("feynman_evaluate_button"),
            shape = RoundedCornerShape(12.dp)
        ) {
            if (isLoading) {
                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = Color.White)
                Spacer(Modifier.width(8.dp))
                Text("AI Sedang Menyimak...")
            } else {
                Text("Evaluasi Pemahaman Saya")
            }
        }

        if (evalState is AsyncUiState.Success) {
            val eval = evalState.data
            Spacer(Modifier.height(14.dp))
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                border = BorderStroke(1.dp, ext.emerald.copy(alpha = 0.5f))
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Skor Pemahaman Feynman", style = MaterialTheme.typography.labelLarge)
                        Text(
                            text = "${eval.score}%",
                            fontFamily = JetBrainsMono,
                            fontWeight = FontWeight.Bold,
                            fontSize = 22.sp,
                            color = if (eval.score >= 75) ext.emerald else ext.amber
                        )
                    }
                    Text("Yang Sudah Tepat:", style = MaterialTheme.typography.labelLarge, color = ext.emerald)
                    Text(eval.praise, style = MaterialTheme.typography.bodyMedium)
                    Text("Pelurusan Konsep:", style = MaterialTheme.typography.labelLarge, color = ext.amber)
                    Text(eval.corrections, style = MaterialTheme.typography.bodyMedium)
                    Text("Tips Berikutnya:", style = MaterialTheme.typography.labelLarge, color = ext.indigo)
                    Text(eval.nextTip, style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
    }
}
