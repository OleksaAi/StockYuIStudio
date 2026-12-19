package com.stockyui.studio.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.input.PasswordVisualTransformation
import com.stockyui.studio.engine.StockCredentialVault
import com.stockyui.studio.engine.PhotoRetouchExpert
import com.stockyui.studio.engine.BackgroundRemover
import com.stockyui.studio.engine.StudioState
import com.stockyui.studio.engine.UltraExportEngine
import com.stockyui.studio.ui.theme.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun AnalyzeScreen(
    state: StudioState,
    onPickPhoto: () -> Unit,
    onGoGimp: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val bgRemover = remember(context) { BackgroundRemover(context) }
    DisposableEffect(bgRemover) { onDispose { bgRemover.close() } }
    var showOriginal by remember { mutableStateOf(false) }
    var chatInput by remember { mutableStateOf("") }
    var expertApiKey by remember { mutableStateOf("") }
    var expertBusy by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { expertApiKey = StockCredentialVault.read(context, "photo_retouch_openai_api_key") }

    val displayBmp = if (showOriginal) state.basePreviewBitmap else state.editedPreviewBitmap
    val report = state.report

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ForestBg)
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Аналіз якості", color = CreamText, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            Button(
                onClick = onPickPhoto,
                colors = ButtonDefaults.buttonColors(containerColor = SandAccent, contentColor = Color(0xFF2B1E14)),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
            ) {
                Icon(Icons.Default.PhotoLibrary, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Обрати фото", fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
        }

        // Photo preview card
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(220.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(ForestCard),
            contentAlignment = Alignment.Center
        ) {
            if (displayBmp != null) {
                Image(
                    bitmap = displayBmp.asImageBitmap(),
                    contentDescription = "Preview",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Default.AddPhotoAlternate, contentDescription = null, tint = SandAccent, modifier = Modifier.size(42.dp))
                    Text("Натисни «Обрати фото», щоб запустити перевірку", color = CreamText.copy(alpha = 0.8f), fontSize = 12.sp)
                }
            }
        }

        if (state.basePreviewBitmap != null) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { showOriginal = !showOriginal }, modifier = Modifier.weight(1f)) {
                    Text(if (showOriginal) "Показати результат" else "До / Після", color = CreamText, fontSize = 12.sp)
                }
                Button(
                    onClick = {
                        scope.launch {
                            state.fixAllIssues()
                        }
                    },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(containerColor = TileSage, contentColor = CreamText)
                ) {
                    Text("Виправити все", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = onGoGimp, modifier = Modifier.weight(1f)) {
                    Text("У GIMP Studio", color = SandAccent, fontSize = 12.sp)
                }
                Button(
                    onClick = {
                        scope.launch {
                            val full = withContext(Dispatchers.Default) { state.renderFullResolution() }
                            if (full != null) {
                                val uri = withContext(Dispatchers.IO) {
                                    UltraExportEngine.saveToGallery(context, full, state.photoName, false)
                                }
                                state.statusMessage = if (uri != null) "Збережено JPEG 100% у Pictures/StockYuIStudio" else "Не вдалося зберегти"
                            }
                        }
                    },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(containerColor = BronzeAccent, contentColor = Color(0xFF2B1E14))
                ) {
                    Text("Зберегти 100%", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        state.statusMessage?.let {
            Text(it, color = SandAccent, fontSize = 12.sp)
        }

        // Moderator Report Card
        if (report != null) {
            Card(
                colors = CardDefaults.cardColors(containerColor = ForestCard),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Оцінка модератора", color = CreamText, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                        Text("${report.score}/100", color = if (report.score >= 85) Color(0xFF8BE28B) else SandAccent, fontWeight = FontWeight.ExtraBold, fontSize = 18.sp)
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        MetricChip("Мп", "%.1f".format(report.megapixels))
                        MetricChip("Різкість", "${report.sharpness}")
                        MetricChip("Шум", "${report.noise}")
                        MetricChip("Діап.", "${report.dynamicRange}")
                    }
                    report.issues.forEach { issue ->
                        val badgeColor = when (issue.severity) {
                            "critical" -> Color(0xFFD9534F)
                            "warn" -> Color(0xFFE0A854)
                            else -> TileSage
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(ForestCardSoft)
                                .padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(issue.title, color = badgeColor, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                Text(issue.detail, color = CreamText.copy(alpha = 0.85f), fontSize = 11.sp)
                            }
                            if (issue.autoFixKey != null) {
                                TextButton(onClick = { scope.launch { state.applyAutoFix(issue.autoFixKey) } }) {
                                    Text("Fix", color = SandAccent, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                }
                            }
                        }
                    }
                }
            }
        }

        Card(colors = CardDefaults.cardColors(containerColor = ForestCard), shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                Text("AI-експерт з обробки фотостоків", color = SandAccent, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                Text("Опиши завдання українською. Експерт аналізує саме це фото, підбирає параметри редактора та застосовує їх. Результат можна скасувати.", color = CreamText.copy(alpha = 0.82f), fontSize = 11.sp)
                OutlinedTextField(value = expertApiKey, onValueChange = {
                    expertApiKey = it
                    StockCredentialVault.save(context, "photo_retouch_openai_api_key", it.trim())
                }, label = { Text("Особистий OpenAI API key") }, singleLine = true, visualTransformation = PasswordVisualTransformation(), modifier = Modifier.fillMaxWidth())
                Row(verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = {
                        expertApiKey = ""
                        StockCredentialVault.save(context, "photo_retouch_openai_api_key", "")
                        state.chatLog.add("Система: API-ключ видалено з цього пристрою.")
                    }) { Text("Видалити ключ", color = SandAccent) }
                    Text("Фото надсилається напряму до OpenAI. Запити можуть бути платними.", color = CreamText.copy(alpha = 0.65f), fontSize = 10.sp)
                }
                Text("Швидкі команди", color = CreamText, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                val quick = listOf(
                    "✨ Покращити фото" to "Професійно покращи фото для фотостоків. Зроби природну корекцію світла, кольору, тону, різкості та шуму без артефактів.",
                    "☀️ Виправити світло" to "Проаналізуй експозицію, світла й тіні. Виправ освітлення природно, збережи деталі.",
                    "🎨 Баланс кольорів" to "Виправ баланс білого, температуру й насиченість. Збережи природні кольори.",
                    "🔍 Різкість і шум" to "Оціни різкість і шум. Підбери помірні налаштування без ореолів та втрати деталей.",
                    "🛍️ Підготовка до стоку" to "Підготуй фото до комерційного фотостоку: чиста професійна корекція без надмірної обробки. Не змінюй зміст сцени.",
                    "✂️ Видалити фон" to "ВИДАЛИТИ_ФОН_ЛОКАЛЬНО"
                )
                quick.chunked(2).forEach { pair ->
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                        pair.forEach { item ->
                            OutlinedButton(enabled = !expertBusy && state.originalFullBitmap != null, onClick = {
                                scope.launch {
                                    if (item.second == "ВИДАЛИТИ_ФОН_ЛОКАЛЬНО") {
                                        val source = state.renderFullResolution() ?: return@launch
                                        expertBusy = true
                                        state.isBusy = true
                                        state.chatLog.add("Ти: Видалити фон")
                                        state.chatLog.add("AI-експерт: видаляю фон локально на телефоні…")
                                        val cutout = withContext(Dispatchers.IO) { bgRemover.removeBackgroundOnnx(source, state.cutoutWhiteBg) }
                                        cutout.onSuccess {
                                            state.replaceWithCutout(it, "Фон видалено локально за допомогою U2NetP.")
                                            state.chatLog.add("AI-експерт: фон видалено. Фото не надсилалося в хмару.")
                                        }.onFailure {
                                            state.chatLog.add("AI-експерт: не вдалося видалити фон: " + (it.message ?: "помилка обробки"))
                                        }
                                        state.isBusy = false
                                        expertBusy = false
                                    } else {
                                        val bitmap = state.originalFullBitmap ?: return@launch
                                        expertBusy = true
                                        state.chatLog.add("Ти: " + item.second)
                                        val result = withContext(Dispatchers.IO) { PhotoRetouchExpert.suggest(bitmap, item.second, state.params, expertApiKey) }
                                        result.onSuccess { advice ->
                                            state.updateParams(advice.params, true)
                                            state.chatLog.add("AI-експерт: " + advice.explanation)
                                        }.onFailure { state.chatLog.add("AI-експерт: " + (it.message ?: "Помилка аналізу")) }
                                        expertBusy = false
                                    }
                                }
                            }, modifier = Modifier.weight(1f), contentPadding = PaddingValues(horizontal = 5.dp, vertical = 7.dp)) {
                                Text(item.first, color = SandAccent, fontSize = 10.sp)
                            }
                        }
                        if (pair.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
                Divider(color = ForestCardSoft)
                Text("Діалог", color = CreamText, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                state.chatLog.takeLast(8).forEach { Text(it, color = CreamText.copy(alpha = 0.9f), fontSize = 11.sp) }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(value = chatInput, onValueChange = { chatInput = it }, placeholder = { Text("Що змінити на фото?", fontSize = 11.sp) }, enabled = !expertBusy, modifier = Modifier.weight(1f))
                    Button(enabled = chatInput.isNotBlank() && !expertBusy && state.originalFullBitmap != null, onClick = {
                        val prompt = chatInput.trim()
                        chatInput = ""
                        scope.launch {
                            val bitmap = state.originalFullBitmap ?: return@launch
                            expertBusy = true
                            state.chatLog.add("Ти: " + prompt)
                            val result = withContext(Dispatchers.IO) { PhotoRetouchExpert.suggest(bitmap, prompt, state.params, expertApiKey) }
                            result.onSuccess { advice ->
                                state.updateParams(advice.params, true)
                                state.chatLog.add("AI-експерт: " + advice.explanation)
                            }.onFailure { state.chatLog.add("AI-експерт: " + (it.message ?: "Помилка аналізу")) }
                            expertBusy = false
                        }
                    }, colors = ButtonDefaults.buttonColors(containerColor = SandAccent, contentColor = Color(0xFF2B1E14))) { Text(if (expertBusy) "…" else "Надіслати", fontSize = 11.sp) }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { scope.launch { state.undo() } }, enabled = state.canUndo && !expertBusy, modifier = Modifier.weight(1f)) { Text("Скасувати", color = SandAccent) }
                    OutlinedButton(onClick = { scope.launch { state.redo() } }, enabled = state.canRedo && !expertBusy, modifier = Modifier.weight(1f)) { Text("Повторити", color = SandAccent) }
                }
            }
        }
    }
}

@Composable
private fun MetricChip(label: String, value: String) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(ForestCardSoft)
            .padding(horizontal = 10.dp, vertical = 6.dp)
    ) {
        Text(value, color = SandAccent, fontWeight = FontWeight.Bold, fontSize = 13.sp)
        Text(label, color = CreamText.copy(alpha = 0.7f), fontSize = 10.sp)
    }
}
