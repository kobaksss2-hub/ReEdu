package com.example.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Park
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.NoiseType
import com.example.model.ParkingLotItem
import com.example.model.PomodoroPreset
import com.example.ui.components.FocusTerrariumCanvas
import com.example.ui.components.StudySectionCard
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.LocalStudyPulseColors
import com.example.ui.viewmodel.FocusUiState
import java.util.Locale

@Composable
fun FocusScreen(
    uiState: FocusUiState,
    onSelectSubject: (String) -> Unit,
    onSelectPreset: (PomodoroPreset) -> Unit,
    onSetCustomDurations: (Int, Int) -> Unit,
    onToggleStartPause: () -> Unit,
    onResetTimer: () -> Unit,
    onCompleteEarly: () -> Unit,
    onSelectNoise: (NoiseType) -> Unit,
    onVolumeChange: (Float) -> Unit,
    onParkingInputChange: (String) -> Unit,
    onAddParkingItem: () -> Unit,
    onConvertParkingToTask: (ParkingLotItem) -> Unit,
    onDeleteParkingItem: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = LocalStudyPulseColors.current
    var showCustomDialog by remember { mutableStateOf(false) }

    val progressFraction = if (uiState.totalPhaseSeconds > 0) {
        uiState.remainingSeconds.toFloat() / uiState.totalPhaseSeconds.toFloat()
    } else 1f

    val animatedProgress by animateFloatAsState(
        targetValue = progressFraction,
        animationSpec = tween(durationMillis = 450),
        label = "pomodoro_ring"
    )

    val mins = uiState.remainingSeconds / 60
    val secs = uiState.remainingSeconds % 60
    val timeText = String.format(Locale.US, "%02d:%02d", mins, secs)

    val subjects = listOf("Matematika", "Informatika", "Biologi", "Fisika", "Bahasa Inggris", "Sejarah")

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 1. Pomodoro Timer Card
            item {
                StudySectionCard {
                    Text(
                        text = "Deep Focus Room",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Pilih mata pelajaran dan durasi fokus untuk menumbuhkan terarium belajarmu.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(10.dp))

                    // Subject Tags
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        subjects.forEach { subj ->
                            FilterChip(
                                selected = uiState.selectedSubject == subj,
                                onClick = { onSelectSubject(subj) },
                                label = { Text(subj) }
                            )
                        }
                    }

                    Spacer(Modifier.height(8.dp))

                    // Preset Selector
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        PomodoroPreset.entries.forEach { preset ->
                            FilterChip(
                                selected = uiState.selectedPreset == preset,
                                onClick = {
                                    if (preset == PomodoroPreset.CUSTOM) {
                                        showCustomDialog = true
                                    } else {
                                        onSelectPreset(preset)
                                    }
                                },
                                label = {
                                    val labelText = if (preset == PomodoroPreset.CUSTOM) {
                                        "Kustom (${uiState.customFocusMinutes}/${uiState.customBreakMinutes})"
                                    } else preset.label
                                    Text(labelText)
                                }
                            )
                        }
                    }

                    Spacer(Modifier.height(18.dp))

                    // Circular Progress Ring
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(210.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        val ringColor = if (uiState.isFocusPhase) MaterialTheme.colorScheme.primary else ext.emerald
                        val trackColor = MaterialTheme.colorScheme.surfaceVariant
                        Canvas(modifier = Modifier.size(196.dp)) {
                            val strokeWidth = 14.dp.toPx()
                            drawArc(
                                color = trackColor,
                                startAngle = 0f,
                                sweepAngle = 360f,
                                useCenter = false,
                                style = Stroke(width = strokeWidth)
                            )
                            drawArc(
                                color = ringColor,
                                startAngle = -90f,
                                sweepAngle = 360f * animatedProgress,
                                useCenter = false,
                                style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                            )
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = if (uiState.isFocusPhase) "SESI FOKUS" else "ISTIRAHAT",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (uiState.isFocusPhase) ext.indigo else ext.emerald,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = timeText,
                                fontFamily = JetBrainsMono,
                                fontWeight = FontWeight.Bold,
                                fontSize = 38.sp,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = uiState.selectedSubject,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Spacer(Modifier.height(16.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = onToggleStartPause,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("pomodoro_toggle_button"),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(
                                imageVector = if (uiState.isRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = if (uiState.isRunning) "Jeda timer" else "Mulai timer"
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(if (uiState.isRunning) "Jeda" else "Mulai Fokus")
                        }

                        OutlinedButton(
                            onClick = onResetTimer,
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("pomodoro_reset_button"),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Rounded.Refresh, contentDescription = "Reset timer")
                        }
                    }

                    if (uiState.isFocusPhase) {
                        Spacer(Modifier.height(8.dp))
                        OutlinedButton(
                            onClick = onCompleteEarly,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(44.dp)
                                .testTag("pomodoro_complete_now_button"),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = ext.emerald)
                        ) {
                            Icon(Icons.Rounded.CheckCircle, contentDescription = "Selesaikan sesi sekarang", modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Selesaikan & Catat Sesi ke Terarium")
                        }
                    }
                }
            }

            // 2. Ambient Sound Synthesizer Card
            item {
                StudySectionCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.GraphicEq, contentDescription = "Suara ambient", tint = ext.indigo)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "Ambient Sound Synthesizer (Offline)",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Suara fokus sintetis langsung di perangkat tanpa perlu koneksi atau file eksternal.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        NoiseType.entries.forEach { noise ->
                            FilterChip(
                                selected = uiState.noiseType == noise,
                                onClick = { onSelectNoise(noise) },
                                label = { Text(noise.label) },
                                modifier = Modifier.testTag("noise_chip_${noise.name.lowercase()}")
                            )
                        }
                    }

                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Volume",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.width(12.dp))
                        Slider(
                            value = uiState.volume,
                            onValueChange = onVolumeChange,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "${(uiState.volume * 100).toInt()}%",
                            fontFamily = JetBrainsMono,
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }

            // 3. Visual Focus Terrarium Card
            item {
                val stageTitle = when {
                    uiState.terrariumPoints <= 1 -> "Tahap 1: Tunas Baru"
                    uiState.terrariumPoints <= 3 -> "Tahap 2: Tanaman Berdaun"
                    uiState.terrariumPoints <= 6 -> "Tahap 3: Terarium Berbunga"
                    else -> "Tahap 4: Ekosistem Penuh"
                }
                StudySectionCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Park, contentDescription = "Terarium Fokus", tint = ext.emerald)
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "Focus Terrarium",
                                style = MaterialTheme.typography.titleMedium
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = ext.emeraldContainer
                        ) {
                            Text(
                                text = "${uiState.terrariumPoints} Sesi",
                                fontFamily = JetBrainsMono,
                                style = MaterialTheme.typography.labelSmall,
                                color = ext.emerald,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = stageTitle,
                        style = MaterialTheme.typography.labelLarge,
                        color = ext.emerald
                    )
                    Spacer(Modifier.height(8.dp))
                    FocusTerrariumCanvas(points = uiState.terrariumPoints)
                }
            }

            // 4. Distraction Parking Lot
            item {
                StudySectionCard {
                    Text(
                        text = "Distraction Parking Lot",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Tulis pikiran acak yang muncul saat belajar agar tidak membuka aplikasi lain. Konversi menjadi Tugas setelah selesai!",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = uiState.parkingInput,
                            onValueChange = onParkingInputChange,
                            placeholder = { Text("Contoh: Cek kuota internet / balas chat...") },
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("parking_lot_input")
                        )
                        Button(
                            onClick = onAddParkingItem,
                            enabled = uiState.parkingInput.isNotBlank(),
                            modifier = Modifier
                                .height(52.dp)
                                .testTag("parking_lot_add_button"),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = "Parkirkan pikiran")
                        }
                    }

                    Spacer(Modifier.height(12.dp))
                    if (uiState.parkingItems.isEmpty()) {
                        Text(
                            text = "Belum ada distraksi yang diparkir. Tetap fokus!",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            uiState.parkingItems.forEach { item ->
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                    border = BorderStroke(1.dp, ext.border)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 12.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = item.text,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.weight(1f)
                                        )
                                        if (!item.convertedToTask) {
                                            TextButton(
                                                onClick = { onConvertParkingToTask(item) },
                                                modifier = Modifier.testTag("convert_parking_${item.id}")
                                            ) {
                                                Icon(Icons.Rounded.TaskAlt, contentDescription = "Jadikan tugas", modifier = Modifier.size(16.dp))
                                                Spacer(Modifier.width(4.dp))
                                                Text("Jadikan Tugas")
                                            }
                                        } else {
                                            Text(
                                                text = "Tersimpan",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = ext.emerald,
                                                modifier = Modifier.padding(horizontal = 8.dp)
                                            )
                                        }
                                        IconButton(onClick = { onDeleteParkingItem(item.id) }) {
                                            Icon(
                                                imageVector = Icons.Rounded.DeleteOutline,
                                                contentDescription = "Hapus catatan parking lot",
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(12.dp)) }
        }
    }

    if (showCustomDialog) {
        CustomPomodoroDialog(
            initialFocus = uiState.customFocusMinutes,
            initialBreak = uiState.customBreakMinutes,
            onDismiss = { showCustomDialog = false },
            onConfirm = { focusM, breakM ->
                onSetCustomDurations(focusM, breakM)
                showCustomDialog = false
            }
        )
    }
}

@Composable
private fun CustomPomodoroDialog(
    initialFocus: Int,
    initialBreak: Int,
    onDismiss: () -> Unit,
    onConfirm: (Int, Int) -> Unit
) {
    var focusText by remember { mutableStateOf(initialFocus.toString()) }
    var breakText by remember { mutableStateOf(initialBreak.toString()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Durasi Pomodoro Kustom") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = focusText,
                    onValueChange = { focusText = it.filter { ch -> ch.isDigit() } },
                    label = { Text("Menit Fokus (5-120)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = breakText,
                    onValueChange = { breakText = it.filter { ch -> ch.isDigit() } },
                    label = { Text("Menit Istirahat (1-30)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(onClick = {
                val f = focusText.toIntOrNull() ?: 35
                val b = breakText.toIntOrNull() ?: 7
                onConfirm(f, b)
            }) {
                Text("Terapkan")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Batal")
            }
        }
    )
}
