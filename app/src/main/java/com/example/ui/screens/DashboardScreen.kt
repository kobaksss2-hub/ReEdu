package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Battery2Bar
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.AsyncUiState
import com.example.model.CognitiveLoad
import com.example.model.EnergyLevel
import com.example.model.StudyTask
import com.example.ui.components.AnimatedStatTile
import com.example.ui.components.CognitiveLoadBadge
import com.example.ui.components.StudySectionCard
import com.example.ui.theme.LocalStudyPulseColors
import com.example.ui.viewmodel.DashboardUiState

@Composable
fun DashboardScreen(
    uiState: DashboardUiState,
    onSelectEnergy: (EnergyLevel) -> Unit,
    onAddTask: (String, String, String, CognitiveLoad) -> Unit,
    onToggleTask: (StudyTask) -> Unit,
    onDeleteTask: (Long) -> Unit,
    onSortTasksAi: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = LocalStudyPulseColors.current
    var showAddDialog by remember { mutableStateOf(false) }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 1. Energy Check-In Card
            item {
                StudySectionCard {
                    Text(
                        text = "Cek Energi Belajarmu Sekarang",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Pilih kondisi mentalmu saat ini agar AI merekomendasikan tugas yang realistis.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(14.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        EnergyLevel.entries.forEach { level ->
                            val selected = uiState.energyLevel == level
                            val (icon, tint, container) = when (level) {
                                EnergyLevel.HIGH -> Triple(Icons.Rounded.Bolt, ext.emerald, ext.emeraldContainer)
                                EnergyLevel.MEDIUM -> Triple(Icons.Rounded.WbSunny, ext.amber, ext.amberContainer)
                                EnergyLevel.LOW -> Triple(Icons.Rounded.Battery2Bar, ext.indigo, ext.indigoContainer)
                            }
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable { onSelectEnergy(level) }
                                    .testTag("energy_chip_${level.name.lowercase()}"),
                                shape = RoundedCornerShape(14.dp),
                                color = if (selected) container else MaterialTheme.colorScheme.surfaceVariant,
                                border = BorderStroke(
                                    width = if (selected) 1.5.dp else 1.dp,
                                    color = if (selected) tint else ext.border
                                )
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 12.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = icon,
                                        contentDescription = level.title,
                                        tint = if (selected) tint else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(22.dp)
                                    )
                                    Text(
                                        text = level.title,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = uiState.energyLevel.subtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = ext.amber
                    )
                }
            }

            // 2. Daily Progress Stats Row
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    AnimatedStatTile(
                        label = "Streak Belajar",
                        targetValue = uiState.streakDays,
                        suffix = " hr",
                        icon = Icons.Rounded.LocalFireDepartment,
                        accentColor = ext.amber,
                        accentContainer = ext.amberContainer,
                        modifier = Modifier.weight(1f)
                    )
                    AnimatedStatTile(
                        label = "Fokus Hari Ini",
                        targetValue = uiState.todayFocusMinutes,
                        suffix = " m",
                        icon = Icons.Rounded.Timer,
                        accentColor = ext.indigo,
                        accentContainer = ext.indigoContainer,
                        modifier = Modifier.weight(1f)
                    )
                    AnimatedStatTile(
                        label = "Mastery Kartu",
                        targetValue = uiState.overallMasteryPercent,
                        suffix = "%",
                        icon = Icons.Rounded.Psychology,
                        accentColor = ext.emerald,
                        accentContainer = ext.emeraldContainer,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // 3. Smart Task Manager Header & Actions
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "Manajemen Tugas Cerdas",
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Text(
                                text = "${uiState.tasks.count { !it.isCompleted }} tugas aktif",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        OutlinedButton(
                            onClick = { showAddDialog = true },
                            modifier = Modifier.testTag("add_task_button"),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = "Tambah tugas", modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Tambah")
                        }
                    }

                    val isSorting = uiState.aiSortState is AsyncUiState.Loading
                    Button(
                        onClick = onSortTasksAi,
                        enabled = !isSorting,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("ai_sort_tasks_button"),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                    ) {
                        if (isSorting) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = Color.White
                            )
                            Spacer(Modifier.width(10.dp))
                            Text("Menyusun Prioritas AI...")
                        } else {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = "Urutkan cerdas", modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Urutkan Cerdas dengan AI")
                        }
                    }

                    AnimatedVisibility(visible = uiState.aiSortState is AsyncUiState.Success) {
                        val successMsg = (uiState.aiSortState as? AsyncUiState.Success)?.data.orEmpty()
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = ext.emeraldContainer,
                            border = BorderStroke(1.dp, ext.emerald.copy(alpha = 0.4f))
                        ) {
                            Text(
                                text = successMsg,
                                style = MaterialTheme.typography.bodyMedium,
                                color = ext.emerald,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            )
                        }
                    }
                }
            }

            // 4. Task Items List
            if (uiState.tasks.isEmpty()) {
                item {
                    StudySectionCard {
                        Text(
                            text = "Belum ada tugas terjadwal",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Ketuk tombol Tambah di atas untuk mulai menyusun target belajarmu.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                items(uiState.tasks, key = { it.id }) { task ->
                    TaskItemCard(
                        task = task,
                        onToggle = { onToggleTask(task) },
                        onDelete = { onDeleteTask(task.id) }
                    )
                }
            }

            item { Spacer(Modifier.height(12.dp)) }
        }
    }

    if (showAddDialog) {
        AddTaskDialog(
            onDismiss = { showAddDialog = false },
            onConfirm = { title, subject, deadline, load ->
                onAddTask(title, subject, deadline, load)
                showAddDialog = false
            }
        )
    }
}

@Composable
private fun TaskItemCard(
    task: StudyTask,
    onToggle: () -> Unit,
    onDelete: () -> Unit
) {
    val ext = LocalStudyPulseColors.current
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("task_item_card_${task.id}"),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, ext.border)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top
            ) {
                IconButton(
                    onClick = onToggle,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("task_toggle_${task.id}")
                ) {
                    Icon(
                        imageVector = if (task.isCompleted) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                        contentDescription = if (task.isCompleted) "Tandai belum selesai" else "Tandai selesai",
                        tint = if (task.isCompleted) ext.emerald else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(top = 6.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (task.aiPriorityRank != null && !task.isCompleted) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(ext.indigoContainer)
                                    .padding(horizontal = 7.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = "#${task.aiPriorityRank}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ext.indigo,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                        Text(
                            text = task.subject,
                            style = MaterialTheme.typography.labelSmall,
                            color = ext.indigo,
                            fontWeight = FontWeight.SemiBold
                        )
                        CognitiveLoadBadge(load = task.cognitiveLoad)
                    }

                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = task.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = if (task.isCompleted) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                        textDecoration = if (task.isCompleted) TextDecoration.LineThrough else TextDecoration.None
                    )

                    Spacer(Modifier.height(6.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.Schedule,
                            contentDescription = "Tenggat waktu",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = task.deadline,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    if (!task.aiReason.isNullOrBlank() && !task.isCompleted) {
                        Spacer(Modifier.height(8.dp))
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant
                        ) {
                            Text(
                                text = "Alasan AI: ${task.aiReason}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                }

                IconButton(
                    onClick = onDelete,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("task_delete_${task.id}")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = "Hapus tugas",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun AddTaskDialog(
    onDismiss: () -> Unit,
    onConfirm: (String, String, String, CognitiveLoad) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var subject by remember { mutableStateOf("") }
    var deadline by remember { mutableStateOf("") }
    var selectedLoad by remember { mutableStateOf(CognitiveLoad.SEDANG) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Tambah Tugas Belajar") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Judul Tugas") },
                    placeholder = { Text("Contoh: Latihan Soal Termodinamika") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dialog_task_title")
                )
                OutlinedTextField(
                    value = subject,
                    onValueChange = { subject = it },
                    label = { Text("Mata Pelajaran") },
                    placeholder = { Text("Contoh: Fisika") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = deadline,
                    onValueChange = { deadline = it },
                    label = { Text("Tenggat Waktu") },
                    placeholder = { Text("Contoh: Besok, 19:00") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Tingkat Beban Kognitif", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CognitiveLoad.entries.forEach { load ->
                        FilterChip(
                            selected = selectedLoad == load,
                            onClick = { selectedLoad = load },
                            label = { Text(load.label) }
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(title, subject, deadline, selectedLoad) },
                enabled = title.isNotBlank(),
                modifier = Modifier.testTag("dialog_task_save")
            ) {
                Text("Simpan")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Batal")
            }
        }
    )
}
