package com.stockyui.studio.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.stockyui.studio.engine.StudioState
import com.stockyui.studio.lab.StockCreatorLabScreen
import com.stockyui.studio.ui.theme.*
import kotlin.random.Random

/**
 * Entry point for the upgraded "Lab" tab (formerly "Авторське натхнення").
 * Delegates to the modular Stock Creator Lab while keeping LegacyInspireScreen preserved below.
 */
@Composable
fun InspireScreen(
    studioState: StudioState = remember { StudioState() },
    onPickPhoto: () -> Unit = {},
    onOpenEditor: () -> Unit = {},
    onOpenExport: () -> Unit = {}
) {
    StockCreatorLabScreen(
        studioState = studioState,
        onPickPhoto = onPickPhoto,
        onOpenEditor = onOpenEditor,
        onOpenExport = onOpenExport
    )
}

/**
 * Preserved previous implementation (kept until full on-device verification is complete).
 */
@Deprecated("Replaced by StockCreatorLabScreen")
@Composable
fun LegacyInspireScreen() {
    val ideas = remember {
        listOf(
            "Ізольована біла керамічна пляшечка на #FFFFFF з м’якою контактною тінню",
            "Flat-lay домашньої випічки, борошна й лляної серветки біля вікна",
            "Крупний план листка монстери з краплями роси (макро)",
            "Руки з чашкою теплого чаю на фоні дерев’яного столу (копі-спейс справа)",
            "Мінімалістичний робочий стіл: блокнот, ручка, окуляри й кава"
        )
    }
    var currentIdea by remember { mutableStateOf(ideas.first()) }
    val checklistItems = remember {
        listOf(
            "Протерти об’єктив і прибрати пил з предмета",
            "Вимкнути верхнє жовте світло (лише вікно/одне джерело)",
            "ISO 100–200 для чистого кадру без шуму"
        )
    }
    val checked = remember { mutableStateListOf<Boolean>().apply { repeat(checklistItems.size) { add(false) } } }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ForestBg)
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Авторське натхнення (Legacy)", color = CreamText, fontSize = 20.sp, fontWeight = FontWeight.Bold)
        Card(colors = CardDefaults.cardColors(containerColor = ForestCard), shape = RoundedCornerShape(18.dp)) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(currentIdea, color = CreamText, fontSize = 13.sp)
                Button(
                    onClick = { currentIdea = ideas[Random.nextInt(ideas.size)] },
                    colors = ButtonDefaults.buttonColors(containerColor = TileBronze, contentColor = CreamText)
                ) {
                    Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Наступна ідея", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
        Card(colors = CardDefaults.cardColors(containerColor = ForestCard), shape = RoundedCornerShape(18.dp)) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                checklistItems.forEachIndexed { i, text ->
                    Row(
                        modifier = Modifier.fillMaxWidth().clickable { checked[i] = !checked[i] }.padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            if (checked[i]) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
                            contentDescription = null,
                            tint = if (checked[i]) Color(0xFF8BE28B) else SandAccent,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(text, color = CreamText, fontSize = 12.sp)
                    }
                }
            }
        }
    }
}
