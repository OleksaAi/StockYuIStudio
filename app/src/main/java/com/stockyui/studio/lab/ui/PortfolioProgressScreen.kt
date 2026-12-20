package com.stockyui.studio.lab.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.stockyui.studio.lab.LabState
import com.stockyui.studio.lab.data.LabContentLibrary
import com.stockyui.studio.lab.domain.ProjectStatus

@Composable
fun PortfolioProgressScreen(
    labState: LabState,
    onOpenSeries: (String) -> Unit,
    onBack: () -> Unit
) {
    val clipboard = LocalClipboardManager.current
    var showBackupDialog by remember { mutableStateOf(false) }
    var restoreText by remember { mutableStateOf("") }
    var goalInput by remember { mutableStateOf(labState.persisted.personalGoalShots.toString()) }
    var onlyFavorites by remember { mutableStateOf(false) }

    val projects = remember(labState.persisted.projects, onlyFavorites) {
        if (onlyFavorites) labState.persisted.projects.filter { it.isFavorite }
        else labState.persisted.projects
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        LabTopHeader(
            title = "Портфоліо і прогрес",
            subtitle = "Локальні серії, цілі та резервне копіювання JSON",
            onBack = onBack
        )

        LabCard {
            Text("МІЙ ПРОГРЕС", color = LabColors.Cyan, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                ProgressMetric("Серій", "${labState.persisted.projects.size}")
                ProgressMetric("Кадрів", "${labState.totalCompletedShots}/${labState.totalPlannedShots}")
                ProgressMetric("Уроків", "${labState.persisted.completedLessonIds.size}/${LabContentLibrary.lessons.size}")
                ProgressMetric("Завдань", "${labState.persisted.completedTaskIds.size}")
            }
            LinearProgressIndicator(
                progress = { labState.overallProgressFraction },
                modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)),
                color = LabColors.Cyan,
                trackColor = LabColors.CardSoft
            )
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = goalInput,
                    onValueChange = { goalInput = it.filter { ch -> ch.isDigit() } },
                    label = { Text("Особиста ціль (кадрів)") },
                    singleLine = true,
                    colors = LabFieldColors(),
                    modifier = Modifier.weight(1f)
                )
                LabPrimaryButton(
                    text = "Зберегти",
                    onClick = { goalInput.toIntOrNull()?.let { labState.updatePersonalGoal(it) } }
                )
            }
        }

        LabCard {
            Text("Резервна копія (офлайн JSON)", color = LabColors.Magenta, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = {
                        val json = labState.exportBackupJson()
                        clipboard.setText(AnnotatedString(json))
                        restoreText = json
                        showBackupDialog = true
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Експорт JSON", color = LabColors.Cyan, fontSize = 12.sp)
                }
                OutlinedButton(
                    onClick = {
                        restoreText = ""
                        showBackupDialog = true
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Відновити", color = LabColors.Magenta, fontSize = 12.sp)
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("МІЙ ПОРТФОЛІО (${projects.size})", color = LabColors.TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold)
            FilterChip(
                selected = onlyFavorites,
                onClick = { onlyFavorites = !onlyFavorites },
                label = { Text("Лише обрані", fontSize = 11.sp) }
            )
        }

        if (projects.isEmpty()) {
            LabCard {
                Text("Проєктів поки немає. Створи першу серію в «Галереї ідей» або «Конструкторі серій».", color = LabColors.TextSecondary, fontSize = 12.sp)
            }
        } else {
            projects.forEach { p ->
                var noteDraft by remember(p.id, p.notes) { mutableStateOf(p.notes) }
                var expanded by remember(p.id) { mutableStateOf(false) }

                LabCard(modifier = Modifier.clickable { expanded = !expanded }) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(p.title, color = LabColors.TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                            Text(
                                "${p.category.titleUa} • ${p.createdAtIso} • ${p.completedShotsCount}/${p.shots.size} кадрів",
                                color = LabColors.TextSecondary,
                                fontSize = 11.sp
                            )
                        }
                        IconButton(onClick = { labState.toggleProjectFavorite(p.id) }) {
                            Icon(
                                if (p.isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                                contentDescription = "Обране",
                                tint = if (p.isFavorite) LabColors.Magenta else LabColors.TextMuted
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        LabBadge(p.status.titleUa, LabColors.Cyan)
                        if (p.metadata.title.isNotBlank()) LabBadge("Є метадані", LabColors.Success)
                    }

                    if (expanded) {
                        OutlinedTextField(
                            value = noteDraft,
                            onValueChange = { noteDraft = it },
                            label = { Text("Локальні нотатки / релізи") },
                            colors = LabFieldColors(),
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            OutlinedButton(
                                onClick = { labState.updateProjectNotesAndStatus(p.id, noteDraft, p.status) },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Зберегти нотатку", color = LabColors.Cyan, fontSize = 11.sp)
                            }
                            LabPrimaryButton(
                                text = "Відкрити серію",
                                onClick = { onOpenSeries(p.id) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            TextButton(
                                onClick = {
                                    val nextIdx = (ProjectStatus.entries.indexOf(p.status) + 1) % ProjectStatus.entries.size
                                    labState.updateProjectNotesAndStatus(p.id, noteDraft, ProjectStatus.entries[nextIdx])
                                }
                            ) {
                                Text("Змінити статус →", color = LabColors.Magenta, fontSize = 12.sp)
                            }
                            IconButton(onClick = { labState.deleteProject(p.id) }) {
                                Icon(Icons.Default.Delete, contentDescription = "Видалити", tint = LabColors.Danger)
                            }
                        }
                    }
                }
            }
        }

        if (labState.persisted.history.isNotEmpty()) {
            LabCard {
                Text("Історія роботи", color = LabColors.Cyan, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                labState.persisted.history.take(8).forEach { h ->
                    Text("${h.timestampIso} — ${h.label}", color = LabColors.TextSecondary, fontSize = 11.sp)
                }
            }
        }
    }

    if (showBackupDialog) {
        AlertDialog(
            onDismissRequest = { showBackupDialog = false },
            containerColor = LabColors.Card,
            title = { Text("JSON-бекап Stock Creator Lab", color = LabColors.TextPrimary) },
            text = {
                OutlinedTextField(
                    value = restoreText,
                    onValueChange = { restoreText = it },
                    label = { Text("Встав JSON для відновлення або скопіюй") },
                    maxLines = 8,
                    colors = LabFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    if (restoreText.isNotBlank()) labState.importBackupJson(restoreText)
                    showBackupDialog = false
                }) {
                    Text("Відновити з JSON", color = LabColors.Cyan)
                }
            },
            dismissButton = {
                TextButton(onClick = { showBackupDialog = false }) {
                    Text("Закрити", color = LabColors.TextSecondary)
                }
            }
        )
    }
}

@Composable
private fun ProgressMetric(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, color = LabColors.TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold)
        Text(label, color = LabColors.TextMuted, fontSize = 11.sp)
    }
}
