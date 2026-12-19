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
import com.stockyui.studio.engine.PhotoMetadataAnalyzer
import com.stockyui.studio.engine.OnlineMetadataExpert
import com.stockyui.studio.engine.StudioState
import com.stockyui.studio.engine.StockCredentialVault
import com.stockyui.studio.engine.UltraExportEngine
import com.stockyui.studio.ui.theme.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun ExportScreen(state: StudioState, onPickMetadataPhoto: () -> Unit) {
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    var asPngLossless by remember { mutableStateOf(false) }
    var statusText by remember { mutableStateOf<String?>(null) }
    var isAnalyzingMetadata by remember { mutableStateOf(false) }
    var detectedLabels by remember { mutableStateOf<List<String>>(emptyList()) }
    var metadataApiKey by remember { mutableStateOf("") }
    var isOnlineAnalyzing by remember { mutableStateOf(false) }

    LaunchedEffect(state.metadataPhotoName) { detectedLabels = emptyList() }
    LaunchedEffect(Unit) { metadataApiKey = StockCredentialVault.read(context, "metadata_openai_api_key") }

    LaunchedEffect(Unit) {
        SftpUploader.defaultAgencies.forEach { agency ->
            state.stockHosts[agency.name] = StockCredentialVault.read(context, "host:${agency.name}").ifBlank { agency.host }
            state.stockUsernames[agency.name] = StockCredentialVault.read(context, "user:${agency.name}")
            state.stockPasswords[agency.name] = StockCredentialVault.read(context, "pass:${agency.name}")
            state.stockHostKeys[agency.name] = StockCredentialVault.read(context, "known_hosts:${agency.name}")
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ForestBg)
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Стоки / SFTP Експорт", color = CreamText, fontSize = 20.sp, fontWeight = FontWeight.Bold)
        Text(
            "Облікові дані та SSH host key зберігаються локально на цьому пристрої в зашифрованому сховищі Android Keystore. Вони не є спільними між користувачами застосунку.",
            color = CreamText.copy(alpha = 0.78f), fontSize = 11.sp
        )

        // Metadata Card
        Card(colors = CardDefaults.cardColors(containerColor = ForestCard), shape = RoundedCornerShape(18.dp)) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Метадані (EN для фотостоків)", color = SandAccent, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                Text(
                    "Окреме фото для метаданих. Воно не замінює фото в редакторі.",
                    color = CreamText.copy(alpha = 0.78f), fontSize = 11.sp
                )
                OutlinedButton(onClick = onPickMetadataPhoto, modifier = Modifier.fillMaxWidth()) {
                    Text("Завантажити фото для метаданих", color = SandAccent)
                }
                Button(
                    enabled = state.metadataBitmap != null && !isAnalyzingMetadata,
                    onClick = {
                        val bitmap = state.metadataBitmap ?: return@Button
                        scope.launch {
                            isAnalyzingMetadata = true
                            statusText = "Аналізую саме це фото на пристрої…"
                            val result = PhotoMetadataAnalyzer.analyze(context, bitmap)
                            result.onSuccess { metadata ->
                                state.metaTitle = metadata.title
                                state.metaDescription = metadata.description
                                state.metaKeywords = metadata.keywords
                                detectedLabels = metadata.detectedLabels
                                statusText = "Знайдено ${metadata.detectedLabels.size} ознак. Перевір і відредагуй перед експортом."
                            }.onFailure { error ->
                                statusText = "Не вдалося створити метадані: ${error.message}"
                            }
                            isAnalyzingMetadata = false
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = TileSage, contentColor = CreamText)
                ) {
                    Text(if (isAnalyzingMetadata) "Аналіз…" else "Проаналізувати фото й заповнити метадані")
                }
                if (detectedLabels.isNotEmpty()) {
                    Text("Офлайн-ознаки: ${detectedLabels.joinToString(", ")}", color = CreamText.copy(alpha = 0.72f), fontSize = 10.sp)
                }
                Divider(color = CreamText.copy(alpha = 0.16f))
                Text("AI Metadata Expert · Online", color = SandAccent, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                Text("Необов’язковий режим: фото надсилається напряму до OpenAI API з твого пристрою. Ключ зберігається локально зашифрованим; розробник і сервер StockYuIStudio його не отримують. API-запити можуть бути платними.", color = CreamText.copy(alpha = 0.72f), fontSize = 10.sp)
                OutlinedTextField(value = metadataApiKey, onValueChange = { metadataApiKey = it; StockCredentialVault.save(context, "metadata_openai_api_key", it.trim()) }, label = { Text("Особистий OpenAI API key", fontSize = 11.sp) }, singleLine = true, visualTransformation = PasswordVisualTransformation(), modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(onClick = { metadataApiKey = ""; StockCredentialVault.clearValue(context, "metadata_openai_api_key"); statusText = "Особистий API-ключ видалено з цього пристрою." }, modifier = Modifier.weight(1f)) { Text("Видалити ключ", fontSize = 11.sp, color = SandAccent) }
                    Button(enabled = state.metadataBitmap != null && metadataApiKey.isNotBlank() && !isOnlineAnalyzing, onClick = { val bitmap = state.metadataBitmap ?: return@Button; val key = metadataApiKey.trim(); scope.launch { isOnlineAnalyzing = true; statusText = "AI Expert аналізує зображення…"; val result = withContext(Dispatchers.IO) { OnlineMetadataExpert.analyze(bitmap, key) }; result.onSuccess { metadata -> state.metaTitle = metadata.title; state.metaDescription = metadata.description; state.metaKeywords = metadata.keywords; detectedLabels = metadata.detectedLabels; statusText = "AI Expert створив метадані. Перевір точність і відредагуй перед відправкою." }.onFailure { error -> statusText = "Online AI: ${error.message ?: "невідома помилка"}" }; isOnlineAnalyzing = false } }, modifier = Modifier.weight(1f), colors = ButtonDefaults.buttonColors(containerColor = TileSage, contentColor = CreamText)) { Text(if (isOnlineAnalyzing) "AI аналіз…" else "AI Expert", fontSize = 11.sp) }
                }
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
                    "FTP для цих профілів заблоковано: він не шифрує логін, пароль і фото. Для SFTP обов’язково встав перевірений рядок known_hosts від офіційної підтримки стоку; невідомі ключі автоматично не приймаються. FTPS перевіряє TLS-сертифікат і ім’я сервера.",
                    color = CreamText.copy(alpha = 0.72f),
                    fontSize = 11.sp
                )
                SftpUploader.defaultAgencies.filter { state.selectedAgencies.contains(it.name) }.forEach { agency ->
                    Text(agency.name, color = SandAccent, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                    OutlinedTextField(
                        value = state.stockHosts[agency.name] ?: agency.host,
                        onValueChange = {
                            state.stockHosts[agency.name] = it
                            StockCredentialVault.save(context, "host:${agency.name}", it)
                        },
                        label = { Text("Сервер / Host", fontSize = 11.sp) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = state.stockUsernames[agency.name].orEmpty(),
                        onValueChange = {
                            state.stockUsernames[agency.name] = it
                            StockCredentialVault.save(context, "user:${agency.name}", it)
                        },
                        label = { Text("Логін / ID", fontSize = 11.sp) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (agency.protocol == "SFTP") {
                        OutlinedTextField(
                            value = state.stockHostKeys[agency.name].orEmpty(),
                            onValueChange = {
                                state.stockHostKeys[agency.name] = it
                                StockCredentialVault.save(context, "known_hosts:${agency.name}", it)
                            },
                            label = { Text("Перевірений SSH known_hosts рядок", fontSize = 11.sp) },
                            supportingText = { Text("Встав повний рядок з офіційного джерела; не використовуй ключі з неперевірених сайтів.") },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    OutlinedTextField(
                        value = state.stockPasswords[agency.name].orEmpty(),
                        onValueChange = {
                            state.stockPasswords[agency.name] = it
                            StockCredentialVault.save(context, "pass:${agency.name}", it)
                        },
                        label = { Text("Пароль", fontSize = 11.sp) },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedButton(
                        onClick = {
                            StockCredentialVault.clearAgency(context, agency.name)
                            state.stockHosts[agency.name] = agency.host
                            state.stockUsernames[agency.name] = ""
                            state.stockPasswords[agency.name] = ""
                            state.stockHostKeys[agency.name] = ""
                            statusText = "Локальні дані підключення ${agency.name} видалено з цього пристрою."
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Видалити збережені дані цього стоку", color = SandAccent, fontSize = 11.sp)
                    }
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
                                    host = state.stockHosts[agency.name] ?: agency.host,
                                    username = state.stockUsernames[agency.name].orEmpty().trim(),
                                    password = state.stockPasswords[agency.name].orEmpty(),
                                    knownHostsEntry = state.stockHostKeys[agency.name].orEmpty()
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
