package com.stockyui.studio.ui.screens

import androidx.compose.foundation.Image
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import com.stockyui.studio.engine.StudioState
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.stockyui.studio.ui.theme.*
import kotlin.random.Random

@Composable
fun InspireScreen(state: StudioState) {
    val ideas = remember {
        listOf(
            "Ізольована біла керамічна пляшечка на #FFFFFF з м’якою контактною тінню",
            "Flat-lay домашньої випічки, борошна й лляної серветки біля вікна",
            "Крупний план листка монстери з краплями роси (макро)",
            "Руки з чашкою теплого чаю на фоні дерев’яного столу (копі-спейс справа)",
            "Мінімалістичний робочий стіл: блокнот, ручка, окуляри й кава",
            "Текстура натурального каменю травертину та лляної тканини",
            "Свіжі трави, лимон і скляний глечик води на світлій стільниці",
            "SPA-набір: рушники, морська сіль, дерев’яна щітка й свічка",
            "Подарункова коробка з крафтового паперу й сухоцвітами (сезонне)",
            "Кіт або собака біля сонячного вікна з чистим фоном для тексту"
        )
    }
    var currentIdea by remember { mutableStateOf(ideas.first()) }

    val homeCategories = listOf(
        "Їжа та напої", "Руки в кадрі", "Робочий стіл", "Домашній декор",
        "Б’юті та SPA", "Кімнатні рослини", "Рукоділля / DIY", "Подарунки",
        "Концепти й емоції", "Домашні улюбленці"
    )

    val checklistItems = remember {
        listOf(
            "Протерти об’єктив і прибрати пил з предмета",
            "Вимкнути верхнє жовте світло (лише вікно/одне джерело)",
            "ISO 100–200 для чистого кадру без шуму",
            "Перевірити фокус на головній деталі на 100% зумі",
            "Зробити дубль із вільним місцем під текст (copy space)",
            "Прибрати логотипи, бренди й впізнавані написи",
            "Зробити і вертикальний, і горизонтальний кадри"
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
        Text("Авторське натхнення", color = CreamText, fontSize = 20.sp, fontWeight = FontWeight.Bold)

        Card(colors = CardDefaults.cardColors(containerColor = ForestCard), shape = RoundedCornerShape(18.dp)) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Поточне робоче фото", color = SandAccent, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                val activePhoto = state.editedPreviewBitmap
                if (activePhoto != null) {
                    Image(bitmap = activePhoto.asImageBitmap(), contentDescription = "Активне фото проєкту", contentScale = ContentScale.Fit, modifier = Modifier.fillMaxWidth().height(190.dp).clip(RoundedCornerShape(12.dp)))
                    Text("${state.photoName} • ${state.originalFullBitmap?.width ?: 0}×${state.originalFullBitmap?.height ?: 0} px", color = CreamText, fontSize = 11.sp)
                } else {
                    Text("Завантаж фото у вкладці Аналіз — воно автоматично з’явиться тут.", color = CreamText, fontSize = 12.sp)
                }
            }
        }

        // Idea Generator
        Card(colors = CardDefaults.cardColors(containerColor = ForestCard), shape = RoundedCornerShape(18.dp)) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Генератор ідей для зйомки", color = SandAccent, fontWeight = FontWeight.Bold, fontSize = 14.sp)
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

        // Camera Cheat Sheet
        Card(colors = CardDefaults.cardColors(containerColor = ForestCard), shape = RoundedCornerShape(18.dp)) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Шпаргалка камери (стоковий стандарт)", color = SandAccent, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                Text("• Предмет / Ізолят: f/5.6–f/8, ISO 100, 1/125 с, ручний ББ", color = CreamText, fontSize = 12.sp)
                Text("• Flat-lay / Їжа: f/4–f/5.6, ISO 100–200, білий відбивач", color = CreamText, fontSize = 12.sp)
                Text("• Природа / Макро: f/4–f/7.1, 1/250 с+, штатив або стабілізатор", color = CreamText, fontSize = 12.sp)
                Text("• Текстури: строго паралельно поверхні, f/8, рівне світло", color = CreamText, fontSize = 12.sp)
            }
        }

        // 3 Lighting Setups
        Card(colors = CardDefaults.cardColors(containerColor = ForestCard), shape = RoundedCornerShape(18.dp)) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("3 прості схеми світла вдома", color = SandAccent, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                Text("1. Бокове вікно + білий ватман з протилежного боку (універсальна).", color = CreamText, fontSize = 12.sp)
                Text("2. Контрове світло через тюль (напої, скло, листя, пара).", color = CreamText, fontSize = 12.sp)
                Text("3. Верхнє розсіяне світло + темний картон для м’яких тіней (їжа).", color = CreamText, fontSize = 12.sp)
            }
        }

        // Seasonal Calendar
        Card(colors = CardDefaults.cardColors(containerColor = ForestCard), shape = RoundedCornerShape(18.dp)) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Сезонний календар завантажень (за 2–3 міс.)", color = SandAccent, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                Text("• Зима: весна, Великдень, еко, квіти, прибирання.", color = CreamText, fontSize = 12.sp)
                Text("• Весна: літо, подорожі, ягоди, пікніки, відпочинок.", color = CreamText, fontSize = 12.sp)
                Text("• Літо: осінь, школа, затишок, гарбузи, кава, пледи.", color = CreamText, fontSize = 12.sp)
                Text("• Осінь: Різдво, Новий рік, подарунки, свічки, вогники.", color = CreamText, fontSize = 12.sp)
            }
        }

        // 10 Home Stock Categories
        Card(colors = CardDefaults.cardColors(containerColor = ForestCard), shape = RoundedCornerShape(18.dp)) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("10 домашніх стокових категорій", color = SandAccent, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                homeCategories.chunked(2).forEach { pair ->
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        pair.forEach { cat ->
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(ForestCardSoft)
                                    .padding(horizontal = 10.dp, vertical = 8.dp)
                            ) {
                                Text(cat, color = CreamText, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                            }
                        }
                    }
                }
            }
        }

        // Interactive 7-item Checklist
        Card(colors = CardDefaults.cardColors(containerColor = ForestCard), shape = RoundedCornerShape(18.dp)) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Чек-лист перед зйомкою (${checked.count { it }}/${checklistItems.size})", color = SandAccent, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                checklistItems.forEachIndexed { i, text ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { checked[i] = !checked[i] }
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            if (checked[i]) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
                            contentDescription = null,
                            tint = if (checked[i]) Color(0xFF8BE28B) else SandAccent,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(text, color = CreamText.copy(alpha = if (checked[i]) 0.6f else 0.95f), fontSize = 12.sp)
                    }
                }
            }
        }
    }
}
