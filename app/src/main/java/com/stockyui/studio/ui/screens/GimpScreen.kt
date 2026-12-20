package com.stockyui.studio.ui.screens

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.stockyui.studio.engine.BackgroundRemover
import com.stockyui.studio.engine.BackgroundRemover.ModelPreset
import com.stockyui.studio.engine.ImageProcessor
import com.stockyui.studio.engine.StudioState
import com.stockyui.studio.ui.theme.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.DataOutputStream
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

@Composable
fun GimpScreen(
    state: StudioState,
    onPickPhoto: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val bgRemover = remember(context) { BackgroundRemover(context) }
    DisposableEffect(bgRemover) { onDispose { bgRemover.close() } }

    var eyedropperActive by remember { mutableStateOf(false) }
    var workingMsg by remember { mutableStateOf<String?>(null) }
    var hasLocalModel by remember(context) {
        mutableStateOf(File(context.filesDir, ModelPreset.ISNET_GENERAL.assetName).exists())
    }

    val onnxPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            state.isBusy = true
            workingMsg = "Копіюю модель isnet-general-use.onnx..."
            runCatching {
                val target = File(context.filesDir, ModelPreset.ISNET_GENERAL.assetName)
                withContext(Dispatchers.IO) {
                    context.contentResolver.openInputStream(uri)?.use { input ->
                        target.outputStream().use { output -> input.copyTo(output) }
                    } ?: error("Не вдалося відкрити файл")
                }
                target
            }.onSuccess {
                hasLocalModel = true
                workingMsg = "Модель збережено! Тепер натисни ONNX AI."
            }.onFailure { err ->
                workingMsg = "Помилка імпорту моделі: ${err.message}"
            }
            state.isBusy = false
        }
    }

    val p = state.params
    val preview = state.editedPreviewBitmap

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
            Text("GIMP Studio", color = CreamText, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                IconButton(enabled = state.canUndo, onClick = { scope.launch { state.undo() } }) {
                    Icon(Icons.Default.Undo, contentDescription = "Undo", tint = if (state.canUndo) SandAccent else Color.Gray)
                }
                IconButton(enabled = state.canRedo, onClick = { scope.launch { state.redo() } }) {
                    Icon(Icons.Default.Redo, contentDescription = "Redo", tint = if (state.canRedo) SandAccent else Color.Gray)
                }
                IconButton(enabled = state.basePreviewBitmap != null, onClick = { scope.launch { state.resetEdits() } }) {
                    Icon(Icons.Default.RestartAlt, contentDescription = "Reset", tint = SandAccent)
                }
            }
        }

        // Preview with WB eyedropper tap
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(220.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(ForestCard)
                .pointerInput(eyedropperActive, preview) {
                    if (eyedropperActive && preview != null) {
                        detectTapGestures { offset ->
                            val x = ((offset.x / size.width.coerceAtLeast(1)) * preview.width).toInt().coerceIn(0, preview.width - 1)
                            val y = ((offset.y / size.height.coerceAtLeast(1)) * preview.height).toInt().coerceIn(0, preview.height - 1)
                            val pixel = preview.getPixel(x, y)
                            val (rg, gg, bg) = ImageProcessor.gainsFromPickedColor(pixel)
                            eyedropperActive = false
                            scope.launch {
                                state.updateParams(p.copy(wbRedGain = rg, wbGreenGain = gg, wbBlueGain = bg))
                                workingMsg = "Баланс білого знято піпеткою"
                            }
                        }
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            if (preview != null) {
                Image(
                    bitmap = preview.asImageBitmap(),
                    contentDescription = "Editor preview",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                TextButton(onClick = onPickPhoto) {
                    Text("Натисни, щоб обрати фото", color = SandAccent, fontWeight = FontWeight.Bold)
                }
            }
        }

        if (eyedropperActive) {
            Text("Торкнися нейтрально-білої або сірої ділянки на фото...", color = SandAccent, fontSize = 12.sp)
        }
        (workingMsg ?: state.statusMessage)?.let {
            Text(it, color = SandAccent, fontSize = 12.sp)
        }

        // AI Background Removal + PC Wi-Fi Bridge Card
        Card(colors = CardDefaults.cardColors(containerColor = ForestCard), shape = RoundedCornerShape(18.dp)) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Видалення фону (AI без «з’їдання» білого)", color = SandAccent, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = state.cutoutWhiteBg,
                        onClick = { state.cutoutWhiteBg = true },
                        label = { Text("#FFFFFF", fontSize = 11.sp) }
                    )
                    FilterChip(
                        selected = !state.cutoutWhiteBg,
                        onClick = { state.cutoutWhiteBg = false },
                        label = { Text("Прозорий PNG", fontSize = 11.sp) }
                    )
                }
                OutlinedTextField(
                    value = state.pcBridgeUrl,
                    onValueChange = { state.pcBridgeUrl = it },
                    label = { Text("ПК Wi-Fi місток (BiRefNet)", fontSize = 11.sp) },
                    placeholder = { Text("http://192.168.x.x:8765", fontSize = 11.sp) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        enabled = state.originalFullBitmap != null && !state.isBusy,
                        onClick = {
                            val src = state.renderFullResolution() ?: return@Button
                            scope.launch {
                                state.isBusy = true
                                workingMsg = "Запуск локального ONNX ISNet..."
                                runCatching {
                                    if (!bgRemover.isReady()) {
                                        val localModel = File(context.filesDir, ModelPreset.ISNET_GENERAL.assetName)
                                        bgRemover.loadModel(
                                            preset = ModelPreset.ISNET_GENERAL,
                                            localFile = if (localModel.exists()) localModel else null
                                        )
                                    }
                                    bgRemover.removeBackground(
                                        original = src,
                                        pureWhiteBackground = state.cutoutWhiteBg,
                                        decontaminateEdges = true
                                    )
                                }.onSuccess { res ->
                                    state.replaceWithCutout(res, "Фон чисто видалено через ONNX!")
                                    workingMsg = "Фон видалено через локальний ONNX AI"
                                }.onFailure { err ->
                                    workingMsg = "Модель isnet-general-use.onnx не знайдено в assets/ чи пам’яті — імпортуй її кнопкою нижче або використай ПК Wi-Fi місток. (${err.message})"
                                }
                                state.isBusy = false
                            }
                        },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(containerColor = TileSage, contentColor = CreamText)
                    ) {
                        Text("ONNX AI", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                    Button(
                        enabled = state.originalFullBitmap != null && !state.isBusy,
                        onClick = {
                            val src = state.renderFullResolution() ?: return@Button
                            scope.launch {
                                state.isBusy = true
                                workingMsg = "Надсилаю фото на ПК BiRefNet..."
                                sendBitmapToPcBridge(src, state.pcBridgeUrl, state.cutoutWhiteBg)
                                    .onSuccess { res ->
                                        state.replaceWithCutout(res, "Фон видалено на ПК через BiRefNet!")
                                        workingMsg = "Готово! Отримано вирізку з ПК BiRefNet"
                                    }
                                    .onFailure { workingMsg = "Немає зв’язку з ПК: ${it.message}" }
                                state.isBusy = false
                            }
                        },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(containerColor = TileEspresso, contentColor = CreamText)
                    ) {
                        Text("ПК Wi-Fi", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
                OutlinedButton(
                    enabled = !state.isBusy,
                    onClick = { onnxPicker.launch(arrayOf("*/*")) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = if (hasLocalModel) "✓ Модель ONNX завантажено (оновити)" else "Імпортувати isnet-general-use.onnx",
                        color = SandAccent,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        // Quick tools row
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = { eyedropperActive = !eyedropperActive }, modifier = Modifier.weight(1f)) {
                Text(if (eyedropperActive) "Піпетка активна" else "Піпетка ББ", color = SandAccent, fontSize = 11.sp)
            }
            OutlinedButton(
                onClick = { scope.launch { state.updateParams(p.copy(monochrome = !p.monochrome)) } },
                modifier = Modifier.weight(1f)
            ) {
                Text(if (p.monochrome) "Ч/Б: Увімк" else "Ч/Б: Вимк", color = CreamText, fontSize = 11.sp)
            }
        }

        // Crop ratio selector
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf("orig", "1:1", "4:3", "16:9", "4:5").forEach { ratio ->
                val selected = p.cropRatio == ratio
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (selected) SandAccent else ForestCardSoft)
                        .clickable { scope.launch { state.updateParams(p.copy(cropRatio = ratio)) } }
                        .padding(vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(ratio, color = if (selected) Color(0xFF2B1E14) else CreamText, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        // Adjustment Sliders
        Card(colors = CardDefaults.cardColors(containerColor = ForestCard), shape = RoundedCornerShape(18.dp)) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                EditorSlider("Експозиція", p.exposure, -100f..100f) { v -> scope.launch { state.updateParams(p.copy(exposure = v), false) } }
                EditorSlider("Контраст", p.contrast, -100f..100f) { v -> scope.launch { state.updateParams(p.copy(contrast = v), false) } }
                EditorSlider("Насиченість", p.saturation, -100f..100f) { v -> scope.launch { state.updateParams(p.copy(saturation = v), false) } }
                EditorSlider("Теплота", p.warmth, -100f..100f) { v -> scope.launch { state.updateParams(p.copy(warmth = v), false) } }
                EditorSlider("Світла", p.highlights, -100f..100f) { v -> scope.launch { state.updateParams(p.copy(highlights = v), false) } }
                EditorSlider("Тіні", p.shadows, -100f..100f) { v -> scope.launch { state.updateParams(p.copy(shadows = v), false) } }
                EditorSlider("Різкість", p.sharpness, 0f..100f) { v -> scope.launch { state.updateParams(p.copy(sharpness = v), false) } }
                EditorSlider("Шумозаглушення", p.denoise, 0f..100f) { v -> scope.launch { state.updateParams(p.copy(denoise = v), false) } }
                EditorSlider("Біла студійна віньєтка", p.whiteVignette, 0f..100f) { v -> scope.launch { state.updateParams(p.copy(whiteVignette = v), false) } }
                EditorSlider("Чорна точка (Рівні)", p.blackPoint.toFloat(), 0f..120f) { v -> scope.launch { state.updateParams(p.copy(blackPoint = v.toInt()), false) } }
                EditorSlider("Біла точка (Рівні)", p.whitePoint.toFloat(), 135f..255f) { v -> scope.launch { state.updateParams(p.copy(whitePoint = v.toInt()), false) } }
                EditorSlider("Вирівнювання (°)", p.straightenDeg, -15f..15f) { v -> scope.launch { state.updateParams(p.copy(straightenDeg = v), false) } }
            }
        }
    }
}

private suspend fun sendBitmapToPcBridge(
    bitmap: Bitmap,
    baseUrl: String,
    whiteBackground: Boolean
): Result<Bitmap> = withContext(Dispatchers.IO) {
    runCatching {
        val cleanUrl = baseUrl.trim().trimEnd('/')
        require(cleanUrl.startsWith("http://") || cleanUrl.startsWith("https://")) {
            "Вкажи повну адресу ПК, наприклад http://192.168.1.50:8765"
        }

        val boundary = "----StockYuI${System.currentTimeMillis()}"
        val lineEnd = "\r\n"
        val pngStream = ByteArrayOutputStream()
        bitmap.compress(Bitmap.CompressFormat.PNG, 100, pngStream)
        val imageBytes = pngStream.toByteArray()

        val conn = (URL("$cleanUrl/remove-bg").openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 8000
            readTimeout = 120000
            doOutput = true
            setRequestProperty("Content-Type", "multipart/form-data; boundary=$boundary")
        }

        DataOutputStream(conn.outputStream).use { out ->
            val bgMode = if (whiteBackground) "white" else "transparent"
            out.writeBytes("--$boundary$lineEnd")
            out.writeBytes("Content-Disposition: form-data; name=\"bg\"$lineEnd$lineEnd")
            out.writeBytes("$bgMode$lineEnd")

            out.writeBytes("--$boundary$lineEnd")
            out.writeBytes("Content-Disposition: form-data; name=\"file\"; filename=\"photo.png\"$lineEnd")
            out.writeBytes("Content-Type: image/png$lineEnd$lineEnd")
            out.write(imageBytes)
            out.writeBytes("$lineEnd--$boundary--$lineEnd")
            out.flush()
        }

        val code = conn.responseCode
        if (code !in 200..299) {
            val errText = conn.errorStream?.bufferedReader()?.use { it.readText() } ?: "HTTP $code"
            conn.disconnect()
            error("Сервер ПК повернув помилку ($code): $errText")
        }

        val resultBytes = conn.inputStream.use { it.readBytes() }
        conn.disconnect()
        BitmapFactory.decodeByteArray(resultBytes, 0, resultBytes.size)
            ?: error("Не вдалося декодувати відповідь зображення від ПК")
    }
}

@Composable
private fun EditorSlider(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onChanged: (Float) -> Unit
) {
    Column {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, color = CreamText, fontSize = 11.sp)
            Text("${value.toInt()}", color = SandAccent, fontSize = 11.sp, fontWeight = FontWeight.Bold)
        }
        Slider(
            value = value,
            onValueChange = onChanged,
            valueRange = range,
            colors = SliderDefaults.colors(thumbColor = SandAccent, activeTrackColor = BronzeAccent)
        )
    }
}