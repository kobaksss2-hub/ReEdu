package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.model.AsyncUiState
import com.example.ui.components.AnimatedStatTile
import com.example.ui.components.StudySectionCard
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.LocalStudyPulseColors
import com.example.ui.viewmodel.AnalyticsUiState
import com.example.ui.viewmodel.DayStudyBar

@Composable
fun AnalyticsScreen(
    uiState: AnalyticsUiState,
    onGenerateEvaluation: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = LocalStudyPulseColors.current
    val subjectPalette = listOf(
        ext.indigo,
        ext.emerald,
        ext.amber,
        Color(0xFF38BDF8),
        Color(0xFFF472B6),
        Color(0xFFA78BFA)
    )
    val orderedSubjects = uiState.subjectTotals.entries
        .sortedByDescending { it.value }
        .map { it.key }
    val subjectColorMap = orderedSubjects.mapIndexed { idx, subj ->
        subj to subjectPalette[idx % subjectPalette.size]
    }.toMap()

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 1. Summary Tiles
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    AnimatedStatTile(
                        label = "Fokus 7 Hari",
                        targetValue = uiState.totalWeeklyMinutes,
                        suffix = " m",
                        icon = Icons.Rounded.Timer,
                        accentColor = ext.indigo,
                        accentContainer = ext.indigoContainer,
                        modifier = Modifier.weight(1f)
                    )
                    AnimatedStatTile(
                        label = "Skor Kuis",
                        targetValue = uiState.averageQuizScore ?: 0,
                        suffix = "%",
                        icon = Icons.Rounded.Quiz,
                        accentColor = ext.amber,
                        accentContainer = ext.amberContainer,
                        modifier = Modifier.weight(1f)
                    )
                    AnimatedStatTile(
                        label = "Penguasaan",
                        targetValue = uiState.averageMastery,
                        suffix = "%",
                        icon = Icons.Rounded.Psychology,
                        accentColor = ext.emerald,
                        accentContainer = ext.emeraldContainer,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // 2. 7-Day Subject Bar Chart Card
            item {
                StudySectionCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Insights, contentDescription = "Grafik analitik", tint = ext.indigo)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "Distribusi Belajar 7 Hari Terakhir",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Total menit fokus per hari dibagi berdasarkan mata pelajaran.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(16.dp))

                    WeeklySubjectBarChart(
                        bars = uiState.weeklyBars,
                        subjectColorMap = subjectColorMap
                    )

                    if (uiState.subjectTotals.isNotEmpty()) {
                        Spacer(Modifier.height(14.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            uiState.subjectTotals.entries.sortedByDescending { it.value }.forEach { (subj, mins) ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Box(
                                            modifier = Modifier
                                                .size(10.dp)
                                                .clip(CircleShape)
                                                .background(subjectColorMap[subj] ?: ext.indigo)
                                        )
                                        Spacer(Modifier.width(8.dp))
                                        Text(
                                            text = subj,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                    Text(
                                        text = "$mins menit",
                                        fontFamily = JetBrainsMono,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 3. AI Weekly Evaluation Card
            item {
                StudySectionCard {
                    Text(
                        text = "Refleksi & Strategi Belajar AI",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "AI menganalisis pola fokus, mata pelajaran dominan, dan skor kuismu untuk menyusun 3 strategi minggu depan.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(12.dp))

                    val isLoading = uiState.evaluationState is AsyncUiState.Loading
                    Button(
                        onClick = onGenerateEvaluation,
                        enabled = !isLoading,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("analytics_ai_eval_button"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        if (isLoading) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = Color.White)
                            Spacer(Modifier.width(8.dp))
                            Text("Menganalisis Pola Belajarmu...")
                        } else {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = "Buat evaluasi AI", modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Buat Evaluasi Belajar AI")
                        }
                    }

                    when (val evalState = uiState.evaluationState) {
                        is AsyncUiState.Success -> {
                            val result = evalState.data
                            Spacer(Modifier.height(14.dp))
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = ext.indigoContainer,
                                border = BorderStroke(1.dp, ext.indigo.copy(alpha = 0.4f))
                            ) {
                                Text(
                                    text = result.summary,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(14.dp)
                                )
                            }
                            Spacer(Modifier.height(12.dp))
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                result.strategies.forEachIndexed { idx, strategy ->
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = MaterialTheme.colorScheme.surfaceVariant,
                                        border = BorderStroke(1.dp, ext.border)
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(14.dp),
                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Text(
                                                text = "Strategi ${idx + 1}: ${strategy.title}",
                                                style = MaterialTheme.typography.titleMedium,
                                                color = ext.emerald
                                            )
                                            Text(
                                                text = strategy.action,
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                            Text(
                                                text = "Dampak: ${strategy.impact}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = ext.amber
                                            )
                                        }
                                    }
                                }
                            }
                        }
                        is AsyncUiState.Error -> {
                            Spacer(Modifier.height(10.dp))
                            Text(
                                text = evalState.message,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                        else -> Unit
                    }
                }
            }

            item { Spacer(Modifier.height(12.dp)) }
        }
    }
}

@Composable
private fun WeeklySubjectBarChart(
    bars: List<DayStudyBar>,
    subjectColorMap: Map<String, Color>
) {
    val ext = LocalStudyPulseColors.current
    val maxMinutes = (bars.maxOfOrNull { it.totalMinutes } ?: 60).coerceAtLeast(30)
    val gridColor = ext.border

    Column {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(170.dp)
        ) {
            if (bars.isEmpty()) return@Canvas
            val w = size.width
            val h = size.height
            val slotW = w / bars.size
            val barW = (slotW * 0.52f).coerceAtMost(42.dp.toPx())

            // Horizontal reference lines
            listOf(0.25f, 0.5f, 0.75f, 1f).forEach { frac ->
                val y = h * (1f - frac)
                drawLine(
                    color = gridColor.copy(alpha = 0.65f),
                    start = Offset(0f, y),
                    end = Offset(w, y),
                    strokeWidth = 1.dp.toPx()
                )
            }

            bars.forEachIndexed { idx, day ->
                val x = idx * slotW + (slotW - barW) / 2f
                if (day.totalMinutes == 0) {
                    drawRoundRect(
                        color = gridColor.copy(alpha = 0.5f),
                        topLeft = Offset(x, h - 6.dp.toPx()),
                        size = Size(barW, 6.dp.toPx()),
                        cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                    )
                } else {
                    var currentTop = h
                    day.bySubject.entries.forEach { (subj, mins) ->
                        val segH = (mins.toFloat() / maxMinutes.toFloat()) * (h - 8.dp.toPx())
                        val segTop = currentTop - segH
                        drawRoundRect(
                            color = subjectColorMap[subj] ?: ext.indigo,
                            topLeft = Offset(x, segTop),
                            size = Size(barW, segH),
                            cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                        )
                        currentTop = segTop
                    }
                }
            }
        }

        Spacer(Modifier.height(8.dp))
        Row(modifier = Modifier.fillMaxWidth()) {
            bars.forEach { day ->
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = if (day.totalMinutes > 0) "${day.totalMinutes}m" else "-",
                        fontFamily = JetBrainsMono,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (day.totalMinutes > 0) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = day.dayLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        maxLines = 1
                    )
                }
            }
        }
    }
}
