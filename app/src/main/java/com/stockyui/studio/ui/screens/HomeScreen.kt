package com.stockyui.studio.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.stockyui.studio.R
import com.stockyui.studio.ui.theme.*

@Composable
fun HomeScreen(onNavigate: (String) -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ForestBg)
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Botanical Hero Banner
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(210.dp)
                .clip(RoundedCornerShape(24.dp))
        ) {
            Image(
                painter = painterResource(id = R.drawable.hero_botanical),
                contentDescription = "Stock YuI Studio",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.horizontalGradient(
                            listOf(Color(0xCC13332A), Color(0x66183D33), Color.Transparent)
                        )
                    )
            )
            Column(
                modifier = Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(0.7f)
                    .padding(18.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Image(
                        painter = painterResource(id = R.drawable.ic_lion_logo),
                        contentDescription = "Logo",
                        modifier = Modifier.size(32.dp).clip(CircleShape)
                    )
                    Text("Stock YuI Studio", color = CreamText, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Stock YuI\nStudio", color = CreamText, fontSize = 24.sp, lineHeight = 26.sp, fontWeight = FontWeight.ExtraBold)
                    Text("Аналіз, GIMP-обробка, ідеї та SFTP-експорт для фотостоків.", color = Color(0xFFE8DFD2), fontSize = 11.sp)
                    Button(
                        onClick = { onNavigate("analyze") },
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.buttonColors(containerColor = SandAccent, contentColor = Color(0xFF2B1E14)),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp)
                    ) {
                        Text("Почати обробку", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(22.dp), colors = CardDefaults.cardColors(containerColor = Color(0xFF24183B))) {
            Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Image(painterResource(R.drawable.ic_lion_logo), "Лев — AI-помічник", Modifier.size(76.dp).clip(CircleShape), contentScale = ContentScale.Crop)
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Text("AI-ПОМІЧНИК ЛЕВ 🦁", color = Color(0xFFE7C9FF), fontSize = 14.sp, fontWeight = FontWeight.ExtraBold)
                    Text("Твій експерт з обробки фото. Аналізує та підбирає налаштування редактора.", color = CreamText, fontSize = 11.sp)
                    Button(onClick = { onNavigate("lion") }, shape = RoundedCornerShape(50), colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFB56BFA)), contentPadding = PaddingValues(horizontal = 15.dp, vertical = 6.dp)) { Text("Відкрити чат з Левом", fontSize = 11.sp, fontWeight = FontWeight.Bold) }
                }
            }
        }

        // 4-Column Emerald Feature Ribbon
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(Color(0xFF15362D))
                .padding(vertical = 12.dp, horizontal = 8.dp),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            RibbonItem(Icons.Default.TrackChanges, "Аналіз") { onNavigate("analyze") }
            RibbonItem(Icons.Default.Tune, "GIMP") { onNavigate("gimp") }
            RibbonItem(Icons.Default.AutoAwesome, "Ідеї") { onNavigate("inspire") }
            RibbonItem(Icons.Default.CloudUpload, "Стоки") { onNavigate("export") }
        }

        // Tactile 2x3 Tile Grid
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            StudioTile("Аналіз якості", "8 перевірок модератора", Icons.Default.Visibility, TileSage, Modifier.weight(1f)) { onNavigate("analyze") }
            StudioTile("GIMP Studio", "Крива, маска, рівні", Icons.Default.Edit, TileCocoa, Modifier.weight(1f)) { onNavigate("gimp") }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            StudioTile("Натхнення", "Шпаргалки й 10 ніш", Icons.Default.AutoAwesome, TileBronze, Modifier.weight(1f)) { onNavigate("inspire") }
            StudioTile("ПК GIMP Wi-Fi", "Python BiRefNet місток", Icons.Default.Wifi, TileEspresso, Modifier.weight(1f)) { onNavigate("gimp") }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            StudioTile("Стоки / SFTP", "Title, теги, JPEG 100%", Icons.Default.Layers, TileSand, Modifier.weight(1f), darkText = true) { onNavigate("export") }
            StudioTile("Експорт", "Максимальна якість", Icons.Default.Download, ForestCardSoft, Modifier.weight(1f)) { onNavigate("export") }
        }
    }
}

@Composable
private fun RibbonItem(icon: ImageVector, label: String, onClick: () -> Unit) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.clickable(onClick = onClick).padding(horizontal = 8.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.size(40.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.08f))
        ) {
            Icon(icon, contentDescription = label, tint = CreamText, modifier = Modifier.size(20.dp))
        }
        Spacer(Modifier.height(4.dp))
        Text(label, color = CreamText, fontSize = 11.sp, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun StudioTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    bg: Color,
    modifier: Modifier = Modifier,
    darkText: Boolean = false,
    onClick: () -> Unit
) {
    val fg = if (darkText) Color(0xFF2B1E14) else CreamText
    Column(
        modifier = modifier
            .height(138.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(bg)
            .clickable(onClick = onClick)
            .padding(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(icon, contentDescription = title, tint = fg, modifier = Modifier.size(28.dp))
        Spacer(Modifier.height(8.dp))
        Text(title, color = fg, fontSize = 13.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
        Spacer(Modifier.height(2.dp))
        Text(subtitle, color = fg.copy(alpha = 0.85f), fontSize = 10.sp, textAlign = TextAlign.Center)
    }
}
