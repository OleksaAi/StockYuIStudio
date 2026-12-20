package com.stockyui.studio.lab.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.stockyui.studio.lab.LabState
import com.stockyui.studio.lab.domain.*

@Composable
fun SeriesBuilderScreen(
    labState: LabState,
    onOpenInEditor: () -> Unit,
    onBack: () -> Unit
) {
    var newSeriesTitle by remember { mutableStateOf("") }
    var newSeriesCat by remember { mutableStateOf(LabCategory.LIFESTYLE) }
    var newShotTitle by remember { mutableStateOf("") }
    var newShotOrient by remember { mutableStateOf(ShotOrientation.HORIZONTAL) }
    var newShotScale by remember { mutableStateOf(ShotScale.MEDIUM) }

    val project = labState.activeProject

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        LabTopHeader(
            title = "Конструктор серій",
            subtitle = "План із 8–12 унікальних кадрів + контроль повторів",
            onBack = onBack
        )

        LabCard {
            Text("СТВОРИТИ СЕРІЮ", color = LabColors.Cyan, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            OutlinedTextField(
                value = newSeriesTitle,
                onValueChange = { newSeriesTitle = it },
                label = { Text("Назва нової серії") },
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
                        selected = newSeriesCat == cat,
                        onClick = { newSeriesCat = cat },
                        label = { Text(cat.titleUa, fontSize = 11.sp) }
                    )
                }
            }
            LabPrimaryButton(
                text = "Створити план на 10 кадрів",
                onClick = {
                    labState.createQuickSeries(newSeriesTitle, newSeriesCat)
                    newSeriesTitle = ""
                },
                modifier = Modifier.fillMaxWidth()
            )
        }

        if (labState.persisted.projects.size > 1) {
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                labState.persisted.projects.forEach { p ->
                    FilterChip(
                        selected = p.id == project?.id,
                        onClick = { labState.selectProject(p.id) },
                        label = { Text("${p.title.take(18)} (${p.completedShotsCount}/${p.shots.size})", fontSize = 11.sp) }
                    )
                }
            }
        }

        if (project == null) {
            LabCard {
                Text("Ще немає активної серії. Створи її вище або з «Галереї ідей».", color = LabColors.TextSecondary, fontSize = 13.sp)
            }
            return@Column
        }

        val warnings = remember(project.shots) { CreatorToolsEngine.checkRepetitionWarnings(project.shots) }
        LabCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(project.title, color = LabColors.TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)
                    Text("${project.category.titleUa} • Готово ${project.completedShotsCount} із ${project.shots.size}", color = LabColors.TextSecondary, fontSize = 12.sp)
                }
                LabBadge(project.status.titleUa, LabColors.Magenta)
            }
            if (warnings.isEmpty()) {
                LabBadge("Різноманіття OK: композиції та плани збалансовані", LabColors.Success)
            } else {
                warnings.forEach { w ->
                    Text("⚠ ${w.message}", color = LabColors.Warning, fontSize = 12.sp)
                }
            }
            OutlinedButton(
                onClick = onOpenInEditor,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Перейти до обробки кадру (GIMP)", color = LabColors.Cyan, fontWeight = FontWeight.Bold)
            }
        }

        project.shots.forEach { shot ->
            LabCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        if (shot.isDone) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
                        contentDescription = "Позначити готовим",
                        tint = if (shot.isDone) LabColors.Success else LabColors.TextMuted,
                        modifier = Modifier
                            .size(26.dp)
                            .clickable { labState.toggleShotDone(project.id, shot.id) }
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "#${shot.order} • ${shot.title}",
                            color = if (shot.isDone) LabColors.TextSecondary else LabColors.TextPrimary,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            "${shot.orientation.label} • ${shot.scale.label}",
                            color = LabColors.Cyan,
                            fontSize = 11.sp
                        )
                    }
                    IconButton(onClick = { labState.removeShot(project.id, shot.id) }) {
                        Icon(Icons.Default.Delete, contentDescription = "Видалити", tint = LabColors.TextMuted, modifier = Modifier.size(18.dp))
                    }
                }
                Text("Сюжет: ${shot.story}", color = LabColors.TextSecondary, fontSize = 12.sp)
                Text("Композиція: ${shot.composition} • Ракурс: ${shot.angle}", color = LabColors.TextSecondary, fontSize = 11.sp)
                Text("Світло: ${shot.lighting} • Фон: ${shot.background}", color = LabColors.TextSecondary, fontSize = 11.sp)
                Text("Реквізит: ${shot.props} • Призначення: ${shot.usage}", color = LabColors.TextMuted, fontSize = 11.sp)
            }
        }

        LabCard {
            Text("Додати власний кадр у план", color = LabColors.Cyan, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            OutlinedTextField(
                value = newShotTitle,
                onValueChange = { newShotTitle = it },
                label = { Text("Назва / ідея кадру") },
                singleLine = true,
                colors = LabFieldColors(),
                modifier = Modifier.fillMaxWidth()
            )
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                ShotOrientation.entries.forEach { o ->
                    FilterChip(
                        selected = newShotOrient == o,
                        onClick = { newShotOrient = o },
                        label = { Text(o.label.take(6), fontSize = 10.sp) }
                    )
                }
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                ShotScale.entries.forEach { sc ->
                    FilterChip(
                        selected = newShotScale == sc,
                        onClick = { newShotScale = sc },
                        label = { Text(sc.label.substringBefore(" "), fontSize = 10.sp) }
                    )
                }
            }
            LabPrimaryButton(
                text = "Додати кадр",
                onClick = {
                    labState.addCustomShot(project.id, newShotTitle, newShotOrient, newShotScale)
                    newShotTitle = ""
                },
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}
