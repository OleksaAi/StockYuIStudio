package com.stockyui.studio.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Send
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.stockyui.studio.R
import com.stockyui.studio.engine.PhotoRetouchExpert
import com.stockyui.studio.engine.StockCredentialVault
import com.stockyui.studio.engine.StudioState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private val LionBg = Color(0xFF100D1B)
private val LionCard = Color(0xFF21182F)
private val LionAccent = Color(0xFFBD75F5)
private val LionText = Color(0xFFF5ECFF)

@Composable
fun LionChatScreen(state: StudioState, onBack: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var input by remember { mutableStateOf("") }
    var apiKey by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        apiKey = StockCredentialVault.read(context, "photo_retouch_openai_api_key")
        if (state.chatLog.isEmpty()) state.chatLog.add("Лев: Привіт! Я Лев 🦁 Допоможу підготувати фото до фотостоків. Обери команду або напиши, що хочеш змінити.")
    }
    fun sendPrompt(prompt: String) {
        if (busy) return
        scope.launch {
            val bitmap = state.originalFullBitmap
            if (bitmap == null) {
                state.chatLog.add("Лев: Спочатку відкрий фото у вкладці «Аналіз», і тоді я зможу його оглянути.")
                return@launch
            }
            busy = true
            state.chatLog.add("Ти: $prompt")
            val result = withContext(Dispatchers.IO) { PhotoRetouchExpert.suggest(bitmap, prompt, state.params, apiKey) }
            result.onSuccess { advice ->
                state.updateParams(advice.params, true)
                state.chatLog.add("Лев: ${advice.explanation}")
            }.onFailure {
                state.chatLog.add("Лев: Не вдалося проаналізувати фото — ${it.message ?: "невідома помилка"}. Перевір API-ключ і з’єднання.")
            }
            busy = false
        }
    }
    Column(Modifier.fillMaxSize().background(LionBg).padding(14.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(9.dp)) {
            IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, "Назад", tint = LionText) }
            Image(painterResource(R.drawable.ic_lion_logo), "Лев", Modifier.size(46.dp).clip(CircleShape), contentScale = ContentScale.Crop)
            Column(Modifier.weight(1f)) {
                Text("AI Помічник Лев 🦁", color = LionText, fontWeight = FontWeight.ExtraBold, fontSize = 17.sp)
                Text(if (state.originalFullBitmap != null) "Фото готове до аналізу" else "Чекаю на твоє фото", color = Color(0xFFC9A9E8), fontSize = 11.sp)
            }
        }
        Card(colors = CardDefaults.cardColors(containerColor = LionCard), shape = RoundedCornerShape(18.dp)) {
            Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Image(painterResource(R.drawable.ic_lion_logo), "Маскот Лев", Modifier.size(82.dp).clip(CircleShape), contentScale = ContentScale.Crop)
                Column(Modifier.weight(1f)) {
                    Text("Привіт! Я Лев — твій AI-експерт.", color = LionText, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    Text("Поясню, що варто покращити, і застосую налаштування в редакторі. Фінальне рішення за тобою.", color = LionText.copy(alpha = .8f), fontSize = 10.sp)
                }
            }
        }
        OutlinedTextField(value = apiKey, onValueChange = { apiKey = it; StockCredentialVault.save(context, "photo_retouch_openai_api_key", it.trim()) }, label = { Text("Особистий OpenAI API key") }, singleLine = true, visualTransformation = PasswordVisualTransformation(), modifier = Modifier.fillMaxWidth())
        Text("Швидкі команди", color = LionText, fontWeight = FontWeight.Bold, fontSize = 12.sp)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            listOf("✨ Покращити фото", "☀️ Світло", "🎨 Кольори").forEach { label -> AssistChip(onClick = { sendPrompt(label) }, label = { Text(label, fontSize = 9.sp) }, enabled = !busy) }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            listOf("🔍 Різкість і шум", "🛍️ Для фотостоку").forEach { label -> AssistChip(onClick = { sendPrompt(label) }, label = { Text(label, fontSize = 9.sp) }, enabled = !busy) }
        }
        Text("Діалог", color = LionText, fontWeight = FontWeight.Bold, fontSize = 12.sp)
        LazyColumn(Modifier.weight(1f).fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(LionCard).padding(9.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
            items(state.chatLog.toList()) { message ->
                val mine = message.startsWith("Ти:")
                Surface(color = if (mine) Color(0xFF49305F) else Color(0xFF30233F), shape = RoundedCornerShape(13.dp), modifier = Modifier.fillMaxWidth(if (mine) .9f else 1f)) {
                    Text(message.removePrefix("Ти: ").removePrefix("Лев: "), color = LionText, fontSize = 11.sp, modifier = Modifier.padding(9.dp))
                }
            }
            if (busy) item { Text("Лев аналізує фото…", color = LionAccent, fontSize = 11.sp) }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(7.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(value = input, onValueChange = { input = it }, enabled = !busy, placeholder = { Text("Напиши Леву…", fontSize = 12.sp) }, modifier = Modifier.weight(1f))
            FilledIconButton(onClick = { val p = input.trim(); input = ""; if (p.isNotEmpty()) sendPrompt(p) }, enabled = input.isNotBlank() && !busy, colors = IconButtonDefaults.filledIconButtonColors(containerColor = LionAccent)) { Icon(Icons.Default.Send, "Надіслати", tint = Color.White) }
        }
    }
}
