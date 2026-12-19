package com.stockyui.studio.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

// Locked official theme: «Ботаніка / Бронза»
val ForestBg = Color(0xFF132822)
val ForestCard = Color(0xFF1B3830)
val ForestCardSoft = Color(0xFF24473D)
val SandAccent = Color(0xFFD9BE9F)
val BronzeAccent = Color(0xFFC49B72)
val CreamText = Color(0xFFF7EEE2)

val TileSage = Color(0xFF638855)
val TileCocoa = Color(0xFF5A3C2E)
val TileBronze = Color(0xFF8D6544)
val TileEspresso = Color(0xFF3E2A1F)
val TileSand = Color(0xFFD7BF9E)

private val BotanicalColorScheme = darkColorScheme(
    primary = SandAccent,
    onPrimary = Color(0xFF241911),
    secondary = BronzeAccent,
    background = ForestBg,
    surface = ForestCard,
    onBackground = CreamText,
    onSurface = CreamText,
)

@Composable
fun StockYuITheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = BotanicalColorScheme,
        content = content
    )
}
