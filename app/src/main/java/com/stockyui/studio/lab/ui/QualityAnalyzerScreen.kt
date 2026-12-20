package com.stockyui.studio.lab.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.stockyui.studio.engine.QualityInspector
import com.stockyui.studio.engine.StudioState
import kotlinx.coroutines.launch

@Composable
fun QualityAnalyzerScreen(
    studioState: StudioState,
    onPickPhoto: () -> Unit,
    onOpenInEditor: () -> Unit,
    onBack: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val preview = studioState.editedPreviewBitmap
    val report = studioState.report ?: studioState.originalFullBitmap?.let { QualityInspector.analyze(it) }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        LabTopHeader(
            title = "Аналізатор якості",
            subtitle = "Інтеграція з офлайн QualityInspector (без фейкових обіцянок модерації)",
            onBack = onBack
        )

        LabCard {
            if (preview != null) {
                Image(
                    bitmap = preview.asImageBitmap(),
                    contentDescription = "Фото для аналізу",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(190.dp)
                        .clip(RoundedCornerShape(14.dp))
                )
                val full = studioState.originalFullBitmap
                if (full != null) {
                    val ratio = full.width.toFloat() / full.height.coerceAtLeast(1)
                    Text(
                        "${studioState.photoName} • ${full.width}×${full.height} px (співвідношення ${"%.2f".format(ratio)}:1)",
                        color = LabColors.Cyan,
                        fontSize = 11.sp
                    )
                }
            } else {
                Text(
                    "Оберіть фото, щоб запустити реальний локальний аналіз різкості, шуму, експозиції, контрасту й балансу білого.",
                    color = LabColors.TextSecondary,
                    fontSize = 12.sp
                )
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                LabPrimaryButton(
                    text = if (preview == null) "Обрати фото" else "Інше фото",
                    onClick = onPickPhoto,
                    modifier = Modifier.weight(1f)
                )
                OutlinedButton(
                    onClick = onOpenInEditor,
                    enabled = preview != null,
                    modifier = Modifier.weight(1f).heightIn(min = 46.dp)
                ) {
                    Text("У редактор GIMP", color = LabColors.Cyan, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        if (report != null) {
            LabCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("Технічний індекс кадру", color = LabColors.TextSecondary, fontSize = 12.sp)
                        Text("${report.score} / 100", color = LabColors.TextPrimary, fontSize = 26.sp, fontWeight = FontWeight.ExtraBold)
                    }
                    LabBadge(
                        text = if (report.score >= 82) "Впевненість: висока" else "Потребує уваги",
                        color = if (report.score >= 82) LabColors.Success else LabColors.Warning
                    )
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    MetricItem("Мп", "%.2f".format(report.megapixels))
                    MetricItem("Різкість", "${report.sharpness}/100")
                    MetricItem("Шум", "${report.noise}/100")
                    MetricItem("Діапазон", "${report.dynamicRange}/255")
                }

                LabPrimaryButton(
                    text = "Автокорекція знайдених пунктів",
                    onClick = { scope.launch { studioState.fixAllIssues() } },
                    modifier = Modifier.fillMaxWidth()
                )
            }

            LabCard {
                Text("Результати перевірки", color = LabColors.Cyan, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                report.issues.forEach { issue ->
                    val badgeColor = when (issue.severity) {
                        "critical" -> LabColors.Danger
                        "warn" -> LabColors.Warning
                        else -> LabColors.Success
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(issue.title, color = LabColors.TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                            Text(issue.detail, color = LabColors.TextSecondary, fontSize = 11.sp)
                        }
                        if (issue.autoFixKey != null && issue.severity != "ok") {
                            TextButton(onClick = { scope.launch { studioState.applyAutoFix(issue.autoFixKey) } }) {
                                Text("Поправити", color = LabColors.Magenta, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        } else {
                            LabBadge(issue.severity.uppercase(), badgeColor)
                        }
                    }
                }
            }
        }

        LabCard {
            LabBadge("ВАЖЛИВО", LabColors.Warning)
            Text(
                "Це локальна технічна перевірка параметрів пікселів. Вона НЕ гарантує автоматичне проходження модерації Adobe Stock, Shutterstock чи інших платформ (рішення приймають редактори з урахуванням авторських прав, релізів і комерційної цінності).",
                color = LabColors.TextSecondary,
                fontSize = 11.sp,
                lineHeight = 16.sp
            )
        }
    }
}

@Composable
private fun MetricItem(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, color = LabColors.Cyan, fontSize = 14.sp, fontWeight = FontWeight.Bold)
        Text(label, color = LabColors.TextMuted, fontSize = 11.sp)
    }
}
