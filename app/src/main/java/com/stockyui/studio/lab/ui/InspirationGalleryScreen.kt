package com.stockyui.studio.lab.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.stockyui.studio.lab.LabState
import com.stockyui.studio.lab.data.LabContentLibrary
import com.stockyui.studio.lab.domain.LabCategory

@Composable
fun InspirationGalleryScreen(
    labState: LabState,
    onBack: () -> Unit
) {
    var query by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf<LabCategory?>(null) }
    var onlyFavorites by remember { mutableStateOf(false) }
    var expandedId by remember { mutableStateOf<String?>(null) }

    val favIds = labState.persisted.favoriteIdeaIds
    val filtered = remember(query, selectedCategory, onlyFavorites, favIds) {
        LabContentLibrary.ideas.filter { idea ->
            val catOk = selectedCategory == null || idea.category == selectedCategory
            val favOk = !onlyFavorites || idea.id in favIds
            val q = query.trim().lowercase()
            val qOk = q.isBlank() || listOf(
                idea.title, idea.description, idea.commercialUse,
                idea.category.titleUa, idea.category.titleEn, idea.palette
            ).any { it.lowercase().contains(q) }
            catOk && favOk && qOk
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        LabTopHeader(
            title = "Галерея ідей",
            subtitle = "Знайдено ${filtered.size} з ${LabContentLibrary.ideas.size} комерційних концепцій",
            onBack = onBack
        )

        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = LabColors.Cyan) },
            label = { Text("Пошук за темою, світлом, категорією...") },
            singleLine = true,
            colors = LabFieldColors(),
            modifier = Modifier.fillMaxWidth()
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                selected = onlyFavorites,
                onClick = { onlyFavorites = !onlyFavorites },
                label = { Text("Обране (${favIds.size})", fontSize = 11.sp) }
            )
            FilterChip(
                selected = selectedCategory == null,
                onClick = { selectedCategory = null },
                label = { Text("Усі 12 категорій", fontSize = 11.sp) }
            )
            LabCategory.entries.forEach { cat ->
                FilterChip(
                    selected = selectedCategory == cat,
                    onClick = { selectedCategory = if (selectedCategory == cat) null else cat },
                    label = { Text(cat.titleUa, fontSize = 11.sp) }
                )
            }
        }

        if (filtered.isEmpty()) {
            LabCard {
                Text("За цим фільтром ідей не знайдено.", color = LabColors.TextSecondary, fontSize = 13.sp)
            }
        } else {
            filtered.forEach { idea ->
                val isFav = idea.id in favIds
                val expanded = expandedId == idea.id
                LabCard(modifier = Modifier.clickable { expandedId = if (expanded) null else idea.id }) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            LabBadge(idea.category.titleUa, LabColors.Cyan)
                            Text(idea.title, color = LabColors.TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                            Text(idea.description, color = LabColors.TextSecondary, fontSize = 12.sp)
                        }
                        IconButton(onClick = { labState.toggleFavoriteIdea(idea.id) }) {
                            Icon(
                                if (isFav) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                                contentDescription = "Обране",
                                tint = if (isFav) LabColors.Magenta else LabColors.TextMuted
                            )
                        }
                    }

                    if (expanded) {
                        DetailLine("Комерційне використання", idea.commercialUse)
                        DetailLine("Композиція", idea.composition)
                        DetailLine("Освітлення", idea.lighting)
                        DetailLine("Палітра", idea.palette)
                        DetailLine("Реквізит", idea.props.joinToString(", "))
                        DetailLine("Ракурси", idea.angles.joinToString(" • "))
                        DetailLine("Потенціал для серії", idea.seriesPotential)
                    } else {
                        Text(
                            "Торкнися картки для деталей (світло, палітра, реквізит, ракурси)...",
                            color = LabColors.TextMuted,
                            fontSize = 11.sp
                        )
                    }

                    LabPrimaryButton(
                        text = "Створити серію на основі ідеї",
                        onClick = { labState.createProjectFromIdea(idea) },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}

@Composable
private fun DetailLine(label: String, value: String) {
    Column {
        Text(label, color = LabColors.Cyan, fontSize = 11.sp, fontWeight = FontWeight.Bold)
        Text(value, color = LabColors.TextPrimary, fontSize = 12.sp)
    }
}
