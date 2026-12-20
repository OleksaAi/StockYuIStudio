package com.stockyui.studio.lab.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.stockyui.studio.lab.LabState
import com.stockyui.studio.lab.data.LabContentLibrary
import com.stockyui.studio.lab.domain.LabModule

@Composable
fun LabHubScreen(
    labState: LabState,
    onOpenModule: (LabModule) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .background(LabColors.SubtleAccentGradient)
                .border(1.dp, LabColors.Border, RoundedCornerShape(22.dp))
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                LabBadge("STOCK CREATOR LAB", LabColors.Cyan)
                LabBadge("OFFLINE", LabColors.Success)
            }
            Text(
                text = "Творча лабораторія автора",
                color = LabColors.TextPrimary,
                fontSize = 22.sp,
                fontWeight = FontWeight.ExtraBold
            )
            Text(
                text = "Ідея → Концепція → Серія → Обробка → Аналіз → Метадані → Портфоліо. Усе працює локально без API-ключів і платних кредитів.",
                color = LabColors.TextSecondary,
                fontSize = 12.sp,
                lineHeight = 17.sp
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                LabPrimaryButton(
                    text = "Нова концепція",
                    onClick = { onOpenModule(LabModule.GENERATOR) },
                    modifier = Modifier.weight(1f)
                )
                OutlinedButton(
                    onClick = { onOpenModule(LabModule.SERIES) },
                    modifier = Modifier.weight(1f).heightIn(min = 46.dp),
                    shape = RoundedCornerShape(14.dp),
                    border = ButtonDefaults.outlinedButtonBorder(enabled = true)
                ) {
                    Text("Створити серію", color = LabColors.Cyan, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        LabCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Творчий прогрес", color = LabColors.TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                Text(
                    "${(labState.overallProgressFraction * 100).toInt()}%",
                    color = LabColors.Cyan,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }
            LinearProgressIndicator(
                progress = { labState.overallProgressFraction },
                modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)),
                color = LabColors.Magenta,
                trackColor = LabColors.CardSoft
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                StatChip("Серій", "${labState.persisted.projects.size}", LabColors.Purple)
                StatChip("Кадрів", "${labState.totalCompletedShots}/${labState.persisted.personalGoalShots}", LabColors.Cyan)
                StatChip("Уроків", "${labState.persisted.completedLessonIds.size}/${LabContentLibrary.lessons.size}", LabColors.Magenta)
            }
        }

        Text(
            "7 модулів лабораторії",
            color = LabColors.TextPrimary,
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold
        )

        val moduleItems = listOf(
            Triple(LabModule.GALLERY, Icons.Default.PhotoLibrary, LabColors.Cyan),
            Triple(LabModule.GENERATOR, Icons.Default.AutoAwesome, LabColors.Magenta),
            Triple(LabModule.SERIES, Icons.Default.ViewCarousel, LabColors.Purple),
            Triple(LabModule.ACADEMY, Icons.Default.School, LabColors.Success),
            Triple(LabModule.TOOLS, Icons.Default.Build, LabColors.Warning),
            Triple(LabModule.ANALYZER, Icons.Default.Visibility, LabColors.Cyan),
            Triple(LabModule.PORTFOLIO, Icons.Default.FolderSpecial, LabColors.Magenta)
        )

        moduleItems.chunked(2).forEach { pair ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                pair.forEach { (module, icon, accent) ->
                    ModuleTile(
                        module = module,
                        icon = icon,
                        accent = accent,
                        modifier = Modifier.weight(1f),
                        onClick = { onOpenModule(module) }
                    )
                }
                if (pair.size == 1) Spacer(modifier = Modifier.weight(1f))
            }
        }

        if (labState.persisted.projects.isNotEmpty()) {
            Text(
                "Останні проєкти",
                color = LabColors.TextPrimary,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold
            )
            labState.persisted.projects.take(3).forEach { proj ->
                LabCard(
                    modifier = Modifier.clickable {
                        labState.selectProject(proj.id, openSeries = true)
                    }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(proj.title, color = LabColors.TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                            Text(
                                "${proj.category.titleUa} • ${proj.completedShotsCount}/${proj.shots.size} кадрів",
                                color = LabColors.TextSecondary,
                                fontSize = 12.sp
                            )
                        }
                        LabBadge(proj.status.titleUa, LabColors.Magenta)
                    }
                }
            }
        }
    }
}

@Composable
private fun StatChip(label: String, value: String, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, color = color, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold)
        Text(label, color = LabColors.TextMuted, fontSize = 11.sp)
    }
}

@Composable
private fun ModuleTile(
    module: LabModule,
    icon: ImageVector,
    accent: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(LabColors.Card)
            .border(1.dp, LabColors.Border, RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, contentDescription = module.title, tint = accent, modifier = Modifier.size(22.dp))
            Text(module.badge, color = accent.copy(alpha = 0.8f), fontSize = 11.sp, fontWeight = FontWeight.Bold)
        }
        Text(module.title, color = LabColors.TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
        Text(module.subtitle, color = LabColors.TextSecondary, fontSize = 11.sp, lineHeight = 14.sp)
    }
}
