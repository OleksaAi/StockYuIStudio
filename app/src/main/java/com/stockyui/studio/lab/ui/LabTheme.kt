package com.stockyui.studio.lab.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Dark midnight-violet visual tokens dedicated to Stock Creator Lab.
 * Purple + Magenta + delicate Cyan accents matching the Studio design direction.
 */
object LabColors {
    val Bg = Color(0xFF0B0718)
    val BgElevated = Color(0xFF130D26)
    val Card = Color(0xFF191133)
    val CardSoft = Color(0xFF221844)
    val Border = Color(0xFF33265E)

    val Purple = Color(0xFF7C3AED)
    val Magenta = Color(0xFFD946EF)
    val Cyan = Color(0xFF22D3EE)
    val Success = Color(0xFF34D399)
    val Warning = Color(0xFFFBBF24)
    val Danger = Color(0xFFF87171)

    val TextPrimary = Color(0xFFF6F2FF)
    val TextSecondary = Color(0xFFB5A9D6)
    val TextMuted = Color(0xFF7F73A3)

    val PrimaryGradient = Brush.horizontalGradient(listOf(Purple, Magenta))
    val SubtleAccentGradient = Brush.horizontalGradient(listOf(Color(0xFF2A184D), Color(0xFF191133)))
}

@Composable
fun LabTopHeader(
    title: String,
    subtitle: String,
    onBack: (() -> Unit)? = null,
    trailing: @Composable (() -> Unit)? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (onBack != null) {
            IconButton(
                onClick = onBack,
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(LabColors.CardSoft)
                    .border(1.dp, LabColors.Border, RoundedCornerShape(12.dp))
            ) {
                Icon(
                    Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Назад",
                    tint = LabColors.TextPrimary
                )
            }
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = LabColors.TextPrimary,
                fontSize = 19.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 0.2.sp
            )
            Text(
                text = subtitle,
                color = LabColors.TextSecondary,
                fontSize = 12.sp
            )
        }
        trailing?.invoke()
    }
}

@Composable
fun LabCard(
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(14.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(LabColors.Card)
            .border(1.dp, LabColors.Border, RoundedCornerShape(18.dp))
            .padding(contentPadding),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        content = content
    )
}

@Composable
fun LabBadge(
    text: String,
    color: Color = LabColors.Cyan
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(color.copy(alpha = 0.16f))
            .border(1.dp, color.copy(alpha = 0.45f), RoundedCornerShape(8.dp))
            .padding(horizontal = 8.dp, vertical = 3.dp)
    ) {
        Text(
            text = text,
            color = color,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
fun LabPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.heightIn(min = 46.dp),
        shape = RoundedCornerShape(14.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = LabColors.Purple,
            contentColor = LabColors.TextPrimary,
            disabledContainerColor = LabColors.CardSoft,
            disabledContentColor = LabColors.TextMuted
        )
    ) {
        Text(text, fontSize = 13.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
fun LabFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedTextColor = LabColors.TextPrimary,
    unfocusedTextColor = LabColors.TextPrimary,
    focusedBorderColor = LabColors.Magenta,
    unfocusedBorderColor = LabColors.Border,
    focusedLabelColor = LabColors.Cyan,
    unfocusedLabelColor = LabColors.TextSecondary,
    cursorColor = LabColors.Cyan
)