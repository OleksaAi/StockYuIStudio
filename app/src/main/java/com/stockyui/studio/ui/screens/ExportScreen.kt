package com.stockyui.studio.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.stockyui.studio.engine.SftpUploader
import com.stockyui.studio.engine.StudioState
import com.stockyui.studio.engine.UltraExportEngine
import com.stockyui.studio.ui.theme.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun ExportScreen(state: StudioState) {
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    var asPngLossless by remember { mutableStateOf(false) }
    val usernames = remember { mutableStateMapOf<String, String>() }
    val passwords = remember { mutableStateMapOf<String, String>() }
    val hosts = remember { mutableStateMapOf<String, String>() }
    var statusText by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ForestBg)
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Стоки / SFTP Експорт", color = CreamText, fontSize = 20.sp, fontWeight = FontWeight.Bold)

        // Metadata Card
        Card(colors = CardDefaults.cardColors(containerColor = ForestCard), shape = RoundedCornerShape(18.dp)) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Метадані (EN для фотостоків)", color = SandAccent, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                OutlinedTextField(
                    value = state.metaTitle,
                    onValueChange = { state.metaTitle = it },
                    label = { Text("Title (EN)", fontSize = 11.sp) },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = state.metaDescription,
                    onValueChange = { state.metaDescription = it },
                    label = { Text("Description (EN)", fontSize = 11.sp) },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = state.metaKeywords,
                    onValueChange = { state.metaKeywords = it },
                    label = { Text("Keywords (через кому)", fontSize = 11.sp) },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        // Format & Save Card
        Card(colors = CardDefaults.cardColors(containerColor = ForestCard), shape = RoundedCornerShape(18.dp)) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Максимальна якість експорту", color = SandAccent, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = !asPngLossless,
                        onClick = { asPngLossless = false },
                        label = { Text("JPEG 100%", fontSize = 12.sp) }
                    )
                    FilterChip(
                        selected = asPngLossless,
                        onClick = { asPngLossless = true },
                        label = { Text("PNG без втрат", fontSize = 12.sp) }
                    )
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        enabled = state.originalFullBitmap != null,
                        onClick = {
                            scope.launch {
                                val full = withContext(Dispatchers.Default) { state.renderFullResolution() }
                                if (full != null) {
                                    val uri = withContext(Dispatchers.IO) {
                                        UltraExportEngine.saveToGallery(context, full, state.photoName, asPngLossless)
                                    }
                                    statusText = if (uri != null) "Збережено в Pictures/StockYuIStudio" else "Помилка збереження"
                                }
                            }
                        },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(containerColor = SandAccent, contentColor = Color(0xFF2B1E14))
                    ) {
                        Text("Зберегти фото", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(
                        onClick = {
                            scope.launch {
                                val ext = if (asPngLossless) "png" else "jpg"
                                val uri = withContext(Dispatchers.IO) {
                                    UltraExportEngine.saveCsvMetadata(
                                        context,
                                        "${state.photoName}_stock_ultra.$ext",
                                        state.metaTitle,
                                        state.metaDescription,
                                        state.metaKeywords
                                    )
                                }
                                statusText = if (uri != null) "CSV збережено в Downloads/StockYuIStudio" else "Не вдалося створити CSV"
                            }
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Експорт CSV", color = SandAccent, fontSize = 12.sp)
                    }
                }
            }
        }

        // SFTP / FTPS Queue Card
        Card(colors = CardDefaults.cardColors(containerColor = ForestCard), shape = RoundedCornerShape(18.dp)) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Пакетна відправка SFTP / FTPS", color = SandAccent, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                Text("Вибери стоки (відправляє у чернетки для безпечної модерації):", color = CreamText.copy(alpha = 0.75f), fontSize = 11.sp)

                SftpUploader.defaultAgencies.chunked(2).forEach { pair ->
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        pair.forEach { agency ->
                            val selected = state.selectedAgencies.contains(agency.name)
                            FilterChip(
                                selected = selected,
                                onClick = {
                                    if (selected) state.selectedAgencies.remove(agency.name)
                                    else state.selectedAgencies.add(agency.name)
                                },
                                label = { Text("${agency.name} (${agency.protocol})", fontSize = 10.sp) }
                            )
                        }
                    }
                }

                Text(
                    "Облікові дані вводяться окремо для кожного стоку. FTP передає логін і пароль без шифрування — використовуй лише довірену мережу.",
                    color = CreamText.copy(alpha = 0.72f),
                    fontSize = 11.sp
                )
                SftpUploader.defaultAgencies.filter { state.selectedAgencies.contains(it.name) }.forEach { agency ->
                    Text(agency.name, color = SandAccent, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                    OutlinedTextField(
                        value = hosts[agency.name] ?: agency.host,
                        onValueChange = { hosts[agency.name] = it },
                        label = { Text("Сервер / Host", fontSize = 11.sp) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = usernames[agency.name].orEmpty(),
                        onValueChange = { usernames[agency.name] = it },
                        label = { Text("Логін / ID", fontSize = 11.sp) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = passwords[agency.name].orEmpty(),
                        onValueChange = { passwords[agency.name] = it },
                        label = { Text("Пароль", fontSize = 11.sp) },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                Button(
                    enabled = state.originalFullBitmap != null && state.selectedAgencies.isNotEmpty() && !state.isBusy,
                    onClick = {
                        scope.launch {
                            state.isBusy = true
                            statusText = "Підготовка файлу максимальної якості..."
                            val full = withContext(Dispatchers.Default) { state.renderFullResolution() }
                            if (full == null) {
                                statusText = "Спочатку обери фото у вкладці Аналіз"
                                state.isBusy = false
                                return@launch
                            }
                            val file = withContext(Dispatchers.IO) {
                                UltraExportEngine.saveTempForUpload(context, full, state.photoName, asPngLossless)
                            }
                            val results = mutableListOf<String>()
                            for (agency in SftpUploader.defaultAgencies.filter { state.selectedAgencies.contains(it.name) }) {
                                val dest = agency.copy(
                                    host = hosts[agency.name] ?: agency.host,
                                    username = usernames[agency.name].orEmpty().trim(),
                                    password = passwords[agency.name].orEmpty()
                                )
                                val res = SftpUploader.uploadFile(file, dest)
                                results += if (res.isSuccess) "${agency.name}: ✅" else "${agency.name}: ❌ ${res.exceptionOrNull()?.message}"
                            }
                            statusText = results.joinToString("\n")
                            state.isBusy = false
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = TileSage, contentColor = CreamText)
                ) {
                    Text("Надіслати у чернетки вибраних стоків", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }
            }
        }

        statusText?.let {
            Card(colors = CardDefaults.cardColors(containerColor = ForestCardSoft), shape = RoundedCornerShape(14.dp)) {
                Text(it, color = SandAccent, fontSize = 12.sp, modifier = Modifier.padding(12.dp))
            }
        }
    }
}
