package com.stockyui.studio.lab.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.stockyui.studio.lab.LabState
import com.stockyui.studio.lab.data.LabContentLibrary

@Composable
fun StockAcademyScreen(
    labState: LabState,
    onBack: () -> Unit
) {
    val lessons = LabContentLibrary.lessons
    val topics = remember { listOf("Усі") + lessons.map { it.topic }.distinct() }
    var selectedTopic by remember { mutableStateOf("Усі") }
    var expandedId by remember { mutableStateOf<String?>(lessons.firstOrNull()?.id) }

    val completedLessons = labState.persisted.completedLessonIds
    val completedTasks = labState.persisted.completedTaskIds
    val progress = completedLessons.size.toFloat() / lessons.size.coerceAtLeast(1)

    val visible = remember(selectedTopic) {
        if (selectedTopic == "Усі") lessons else lessons.filter { it.topic == selectedTopic }
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        LabTopHeader(
            title = "Stock Academy",
            subtitle = "Офлайн-навчання • Пройдено ${completedLessons.size}/${lessons.size} уроків",
            onBack = onBack
        )

        LabCard {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Прогрес навчання", color = LabColors.TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                Text("${(progress * 100).toInt()}%", color = LabColors.Success, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold)
            }
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)),
                color = LabColors.Success,
                trackColor = LabColors.CardSoft
            )
            Text("Виконано практичних завдань: ${completedTasks.size}/${lessons.size}", color = LabColors.TextSecondary, fontSize = 11.sp)
        }

        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            topics.forEach { t ->
                FilterChip(
                    selected = selectedTopic == t,
                    onClick = { selectedTopic = t },
                    label = { Text(t, fontSize = 11.sp) }
                )
            }
        }

        visible.forEach { lesson ->
            val isDone = lesson.id in completedLessons
            val taskDone = lesson.id in completedTasks
            val checkedItems = labState.persisted.lessonChecklistDone[lesson.id].orEmpty()
            val expanded = expandedId == lesson.id

            LabCard(modifier = Modifier.clickable { expandedId = if (expanded) null else lesson.id }) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        if (isDone) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
                        contentDescription = "Урок пройдено",
                        tint = if (isDone) LabColors.Success else LabColors.TextMuted,
                        modifier = Modifier
                            .size(24.dp)
                            .clickable { labState.toggleLessonCompleted(lesson.id) }
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(lesson.topic.uppercase(), color = LabColors.Cyan, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        Text(lesson.title, color = LabColors.TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    }
                    if (isDone) LabBadge("ГОТОВО", LabColors.Success)
                }

                Text(lesson.summary, color = LabColors.TextSecondary, fontSize = 12.sp)

                if (expanded) {
                    Text("Ключові тези", color = LabColors.Magenta, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    lesson.keyPoints.forEach { pt ->
                        Text("• $pt", color = LabColors.TextPrimary, fontSize = 12.sp)
                    }

                    Text("Практичне завдання", color = LabColors.Cyan, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { labState.toggleTaskCompleted(lesson.id) }
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            if (taskDone) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
                            contentDescription = null,
                            tint = if (taskDone) LabColors.Success else LabColors.Warning,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(lesson.practicalTask, color = LabColors.TextPrimary, fontSize = 12.sp)
                    }

                    Text("Чекліст уроку", color = LabColors.Cyan, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    lesson.checklist.forEach { item ->
                        val itemChecked = item in checkedItems
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { labState.toggleLessonChecklistItem(lesson.id, item) }
                                .padding(vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                if (itemChecked) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
                                contentDescription = null,
                                tint = if (itemChecked) LabColors.Success else LabColors.TextMuted,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(item, color = if (itemChecked) LabColors.TextMuted else LabColors.TextPrimary, fontSize = 12.sp)
                        }
                    }
                }
            }
        }
    }
}
