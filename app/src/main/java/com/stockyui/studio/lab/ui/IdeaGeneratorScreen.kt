package com.stockyui.studio.lab.ui

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.stockyui.studio.lab.LabState
import com.stockyui.studio.lab.domain.LabCategory

@Composable
fun IdeaGeneratorScreen(
    labState: LabState,
    onBack: () -> Unit
) {
    val req = labState.conceptRequest
    val concept = labState.latestConcept

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        LabTopHeader(
            title = "Генератор ідей",
            subtitle = "Локальний шаблонний рушій (без AI-API та інтернету)",
            onBack = onBack
        )

        LabCard {
            Text("Категорія", color = LabColors.Cyan, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                LabCategory.entries.forEach { cat ->
                    FilterChip(
                        selected = req.category == cat,
                        onClick = { labState.conceptRequest = req.copy(category = cat) },
                        label = { Text(cat.titleUa, fontSize = 11.sp) }
                    )
                }
            }

            OutlinedTextField(
                value = req.theme,
                onValueChange = { labState.conceptRequest = req.copy(theme = it) },
                label = { Text("Тематика") },
                singleLine = true,
                colors = LabFieldColors(),
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = req.subject,
                onValueChange = { labState.conceptRequest = req.copy(subject = it) },
                label = { Text("Об’єкт зйомки (напр., керамічна чашка, смартфон)") },
                singleLine = true,
                colors = LabFieldColors(),
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = req.style,
                onValueChange = { labState.conceptRequest = req.copy(style = it) },
                label = { Text("Стиль (світлий студійний / темний / неон / органік)") },
                singleLine = true,
                colors = LabFieldColors(),
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = req.audience,
                onValueChange = { labState.conceptRequest = req.copy(audience = it) },
                label = { Text("Цільова аудиторія") },
                singleLine = true,
                colors = LabFieldColors(),
                modifier = Modifier.fillMaxWidth()
            )

            LabPrimaryButton(
                text = "Сформувати комерційну концепцію",
                onClick = { labState.generateConceptNow() },
                modifier = Modifier.fillMaxWidth()
            )
        }

        if (concept != null) {
            LabCard {
                LabBadge("ЛОКАЛЬНИЙ ШАБЛОН", LabColors.Warning)
                Text(concept.title, color = LabColors.TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)
                Text(concept.summary, color = LabColors.TextSecondary, fontSize = 12.sp)

                ConceptBlock("Основний сюжет", concept.story)
                ConceptBlock("Композиційні рішення", concept.composition)
                ConceptBlock("Освітлення", concept.lighting)
                ConceptBlock("Кольорова гама", concept.palette)
                ConceptBlock("Реквізит", concept.props.joinToString(", "))

                Text("Варіанти кадрів (${concept.shotIdeas.size})", color = LabColors.Cyan, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                concept.shotIdeas.forEachIndexed { i, shot ->
                    Text("${i + 1}. $shot", color = LabColors.TextPrimary, fontSize = 12.sp)
                }

                Text("Альтернативні композиції", color = LabColors.Magenta, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                concept.alternativeCompositions.forEach { alt ->
                    Text("• $alt", color = LabColors.TextSecondary, fontSize = 12.sp)
                }

                LabPrimaryButton(
                    text = "Створити серію (10 кадрів) з цієї концепції",
                    onClick = { labState.createSeriesFromConcept(concept) },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
private fun ConceptBlock(label: String, text: String) {
    Column {
        Text(label, color = LabColors.Cyan, fontSize = 11.sp, fontWeight = FontWeight.Bold)
        Text(text, color = LabColors.TextPrimary, fontSize = 12.sp)
    }
}
