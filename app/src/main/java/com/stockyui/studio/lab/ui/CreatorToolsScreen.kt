package com.stockyui.studio.lab.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.stockyui.studio.engine.StudioState
import com.stockyui.studio.lab.LabState
import com.stockyui.studio.lab.domain.CreatorMetadataDraft
import com.stockyui.studio.lab.domain.CreatorToolsEngine
import com.stockyui.studio.lab.domain.LabCategory

@Composable
fun CreatorToolsScreen(
    labState: LabState,
    studioState: StudioState,
    onOpenExport: () -> Unit,
    onBack: () -> Unit
) {
    val clipboard = LocalClipboardManager.current
    val initialDraft = labState.persisted.metadataDraft

    var subject by remember { mutableStateOf(studioState.photoName.takeIf { it != "photo" }.orEmpty()) }
    var style by remember { mutableStateOf("minimalist studio") }
    var mood by remember { mutableStateOf("calm clean") }
    var lighting by remember { mutableStateOf("soft natural window light") }
    var extraWords by remember { mutableStateOf("") }
    var hasCopySpace by remember { mutableStateOf(true) }
    var category by remember { mutableStateOf(LabCategory.LIFESTYLE) }

    var titleText by remember { mutableStateOf(initialDraft.title) }
    var descText by remember { mutableStateOf(initialDraft.description) }
    var keywordsText by remember { mutableStateOf(initialDraft.keywords) }
    var categoryText by remember { mutableStateOf(initialDraft.category) }
    var seriesName by remember { mutableStateOf(initialDraft.seriesName) }
    var checked by remember { mutableStateOf(initialDraft.checkedItems.toSet()) }

    var suggestedTitles by remember { mutableStateOf<List<String>>(emptyList()) }
    var suggestedSeries by remember { mutableStateOf<List<String>>(emptyList()) }
    var copiedMsg by remember { mutableStateOf<String?>(null) }

    fun currentDraft() = CreatorMetadataDraft(
        title = titleText,
        description = descText,
        keywords = keywordsText,
        category = categoryText,
        seriesName = seriesName,
        checkedItems = checked.toList()
    )

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        LabTopHeader(
            title = "Інструменти автора",
            subtitle = "Локальні шаблонні й евристичні помічники (без вигаданих фактів)",
            onBack = onBack
        )

        copiedMsg?.let { LabBadge(it, LabColors.Success) }

        LabCard {
            LabBadge("ШАБЛОННИЙ ПОМІЧНИК • ОФЛАЙН", LabColors.Warning)
            Text(
                "Описуй лише те, що реально видно на твоєму фото. Інструмент не додає брендів, людей чи об’єктів від себе.",
                color = LabColors.TextSecondary,
                fontSize = 11.sp
            )
            OutlinedTextField(
                value = subject,
                onValueChange = { subject = it },
                label = { Text("Головний об’єкт (англійською для стоків)") },
                singleLine = true,
                colors = LabFieldColors(),
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = style,
                onValueChange = { style = it },
                label = { Text("Стиль (напр., minimalist, bright, dark)") },
                singleLine = true,
                colors = LabFieldColors(),
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = extraWords,
                onValueChange = { extraWords = it },
                label = { Text("Додаткові реальні деталі (через кому)") },
                singleLine = true,
                colors = LabFieldColors(),
                modifier = Modifier.fillMaxWidth()
            )
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                LabCategory.entries.forEach { cat ->
                    FilterChip(
                        selected = category == cat,
                        onClick = { category = cat },
                        label = { Text(cat.titleUa, fontSize = 11.sp) }
                    )
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Checkbox(checked = hasCopySpace, onCheckedChange = { hasCopySpace = it })
                Text("У кадрі є місце під текст (copy space)", color = LabColors.TextPrimary, fontSize = 12.sp)
            }
            LabPrimaryButton(
                text = "Згенерувати чернетки (Title / Desc / Keywords / Category)",
                onClick = {
                    val titles = CreatorToolsEngine.generateTitles(subject, category, style, mood)
                    suggestedTitles = titles
                    titleText = titles.first()
                    descText = CreatorToolsEngine.generateDescription(subject, category, style, lighting, hasCopySpace)
                    keywordsText = CreatorToolsEngine.suggestKeywords(subject, category, extraWords).joinToString(", ")
                    categoryText = CreatorToolsEngine.suggestCategory(subject, category)
                    suggestedSeries = CreatorToolsEngine.suggestSeriesNames(subject.ifBlank { category.titleUa }, category)
                    seriesName = suggestedSeries.first()
                    labState.updateMetadataDraft(currentDraft())
                },
                modifier = Modifier.fillMaxWidth()
            )
        }

        LabCard {
            Text("Metadata Builder (ручне редагування)", color = LabColors.Cyan, fontSize = 13.sp, fontWeight = FontWeight.Bold)
            if (suggestedTitles.isNotEmpty()) {
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    suggestedTitles.forEachIndexed { idx, t ->
                        FilterChip(
                            selected = titleText == t,
                            onClick = { titleText = t },
                            label = { Text("Назва ${idx + 1}", fontSize = 11.sp) }
                        )
                    }
                }
            }
            OutlinedTextField(value = titleText, onValueChange = { titleText = it }, label = { Text("1. Title Generator (Назва фото)") }, colors = LabFieldColors(), modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = descText, onValueChange = { descText = it }, label = { Text("2. Description Generator (Опис)") }, minLines = 2, colors = LabFieldColors(), modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = keywordsText, onValueChange = { keywordsText = it }, label = { Text("3. Keyword Assistant (Ключові слова)") }, minLines = 2, colors = LabFieldColors(), modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = categoryText, onValueChange = { categoryText = it }, label = { Text("4. Category Assistant (Категорія)") }, singleLine = true, colors = LabFieldColors(), modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = seriesName, onValueChange = { seriesName = it }, label = { Text("5. Series Naming (Назва серії)") }, singleLine = true, colors = LabFieldColors(), modifier = Modifier.fillMaxWidth())

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = {
                        val bundle = "Title: $titleText\nDescription: $descText\nCategory: $categoryText\nSeries: $seriesName\nKeywords: $keywordsText"
                        clipboard.setText(AnnotatedString(bundle))
                        copiedMsg = "Скопійовано в буфер обміну"
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.ContentCopy, contentDescription = null, tint = LabColors.Cyan, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Копіювати", color = LabColors.Cyan, fontSize = 12.sp)
                }
                LabPrimaryButton(
                    text = "Передати в Експорт",
                    onClick = {
                        val d = currentDraft()
                        studioState.metaTitle = d.title
                        studioState.metaDescription = d.description
                        studioState.metaKeywords = d.keywords
                        labState.updateMetadataDraft(d)
                        labState.activeProject?.let { labState.attachMetadataToProject(it.id, d) }
                        onOpenExport()
                    },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        LabCard {
            Text(
                "7. Content Checklist (${checked.size}/${CreatorToolsEngine.standardChecklist.size})",
                color = LabColors.Magenta,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold
            )
            CreatorToolsEngine.standardChecklist.forEach { item ->
                val done = item in checked
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            checked = if (done) checked - item else checked + item
                            labState.updateMetadataDraft(currentDraft())
                        }
                        .padding(vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        if (done) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
                        contentDescription = null,
                        tint = if (done) LabColors.Success else LabColors.TextMuted,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(item, color = if (done) LabColors.TextMuted else LabColors.TextPrimary, fontSize = 12.sp)
                }
            }
        }
    }
}
