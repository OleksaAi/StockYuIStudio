package com.stockyui.studio.engine

import android.graphics.Bitmap
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Shared in-memory state across all 5 tabs in Stock YuI Studio.
 */
class StudioState {
    var originalFullBitmap by mutableStateOf<Bitmap?>(null)
    var basePreviewBitmap by mutableStateOf<Bitmap?>(null)
    var editedPreviewBitmap by mutableStateOf<Bitmap?>(null)
    var photoName by mutableStateOf("photo")
    var metadataBitmap by mutableStateOf<Bitmap?>(null)
    var metadataPhotoName by mutableStateOf("")

    fun setMetadataPhoto(bitmap: Bitmap, name: String) {
        metadataBitmap = bitmap
        metadataPhotoName = name.substringBeforeLast(".").ifBlank { "metadata_photo" }
        metaTitle = ""
        metaDescription = ""
        metaKeywords = ""
        statusMessage = "Фото для метаданих завантажено: ${bitmap.width}×${bitmap.height} px"
    }

    var params by mutableStateOf(EditParams())
    var report by mutableStateOf<InspectionReport?>(null)
    var statusMessage by mutableStateOf<String?>(null)
    var isBusy by mutableStateOf(false)

    // Undo / Redo history of EditParams
    private val undoStack = mutableListOf<EditParams>()
    private val redoStack = mutableListOf<EditParams>()
    var canUndo by mutableStateOf(false)
    var canRedo by mutableStateOf(false)

    // PC Wi-Fi Python BiRefNet bridge URL (local network)
    var pcBridgeUrl by mutableStateOf("http://192.168.1.100:8765")
    var pcBridgeToken by mutableStateOf("")
    var cutoutWhiteBg by mutableStateOf(true)

    // Stock metadata & SFTP state
    var metaTitle by mutableStateOf("")
    var metaDescription by mutableStateOf("")
    var metaKeywords by mutableStateOf("")
    var selectedAgencies = mutableStateListOf("Adobe Stock", "Shutterstock", "Depositphotos", "Dreamstime", "123RF")
    val stockHosts = mutableStateMapOf<String, String>()
    val stockUsernames = mutableStateMapOf<String, String>()
    val stockPasswords = mutableStateMapOf<String, String>()
    val stockHostKeys = mutableStateMapOf<String, String>()

    val chatLog = mutableStateListOf(
        "Вітаю в Stock YuI Studio! Завантаж фото — я оціню 8 параметрів модератора або виконаю команду: auto, light, sharp, wb, levels, white, denoise, undo."
    )

    fun setNewPhoto(bitmap: Bitmap, name: String) {
        originalFullBitmap = bitmap
        val prev = ImageProcessor.previewBitmap(bitmap, 1080)
        basePreviewBitmap = prev
        editedPreviewBitmap = prev
        photoName = name.substringBeforeLast('.').ifBlank { "stock_photo" }
        params = EditParams()
        undoStack.clear()
        redoStack.clear()
        syncHistoryFlags()
        report = QualityInspector.analyze(bitmap)
        // Never insert generic stock metadata. Metadata is generated only after analyzing this exact photo.
        metaTitle = ""
        metaDescription = ""
        metaKeywords = ""
        statusMessage = "Фото завантажено: ${bitmap.width}×${bitmap.height} px"
    }

    suspend fun updateParams(newParams: EditParams, recordHistory: Boolean = true) {
        val base = basePreviewBitmap ?: return
        if (recordHistory) {
            undoStack.add(params)
            if (undoStack.size > 25) undoStack.removeAt(0)
            redoStack.clear()
            syncHistoryFlags()
        }
        params = newParams
        val rendered = withContext(Dispatchers.Default) {
            ImageProcessor.applyAll(base, newParams)
        }
        editedPreviewBitmap = rendered
        report = withContext(Dispatchers.Default) {
            QualityInspector.analyze(rendered)
        }
    }

    suspend fun undo() {
        if (undoStack.isEmpty()) return
        redoStack.add(params)
        val prev = undoStack.removeAt(undoStack.lastIndex)
        syncHistoryFlags()
        updateParams(prev, recordHistory = false)
        statusMessage = "Скасовано останню дію"
    }

    suspend fun redo() {
        if (redoStack.isEmpty()) return
        undoStack.add(params)
        val next = redoStack.removeAt(redoStack.lastIndex)
        syncHistoryFlags()
        updateParams(next, recordHistory = false)
        statusMessage = "Повернено дію"
    }

    suspend fun resetEdits() {
        updateParams(EditParams(), recordHistory = true)
        statusMessage = "Скинуто до оригіналу"
    }

    suspend fun applyAutoFix(key: String) {
        val base = basePreviewBitmap ?: return
        val next = when (key) {
            "sharp" -> params.copy(sharpness = (params.sharpness + 38f).coerceAtMost(90f))
            "denoise" -> params.copy(denoise = (params.denoise + 42f).coerceAtMost(90f))
            "levels" -> params.copy(blackPoint = 14, whitePoint = 244, contrast = (params.contrast + 12f).coerceAtMost(45f))
            "wb" -> {
                val (rg, gg, bg) = ImageProcessor.computeAutoWbGains(base)
                params.copy(wbRedGain = rg, wbGreenGain = gg, wbBlueGain = bg)
            }
            "white_bg" -> params.copy(whiteVignette = (params.whiteVignette + 48f).coerceAtMost(95f), highlights = (params.highlights + 22f).coerceAtMost(70f))
            "light" -> params.copy(exposure = (params.exposure + 18f).coerceAtMost(55f), shadows = (params.shadows + 28f).coerceAtMost(75f))
            "auto" -> {
                val (rg, gg, bg) = ImageProcessor.computeAutoWbGains(base)
                params.copy(
                    exposure = 10f,
                    contrast = 12f,
                    highlights = 14f,
                    shadows = 22f,
                    sharpness = 34f,
                    denoise = 18f,
                    blackPoint = 10,
                    whitePoint = 246,
                    wbRedGain = rg,
                    wbGreenGain = gg,
                    wbBlueGain = bg
                )
            }
            else -> params
        }
        updateParams(next, recordHistory = true)
        statusMessage = "Застосовано: $key"
    }

    suspend fun fixAllIssues() {
        val issues = report?.issues.orEmpty()
        var applied = 0
        for (issue in issues) {
            if (issue.severity != "ok" && issue.autoFixKey != null) {
                applyAutoFix(issue.autoFixKey)
                applied++
            }
        }
        if (applied == 0) applyAutoFix("auto")
        statusMessage = "Автовиправлено пунктів: ${if (applied == 0) 1 else applied}"
    }

    suspend fun runChatCommand(raw: String) {
        val cmd = raw.trim().lowercase()
        if (cmd.isBlank()) return
        chatLog.add("Ти: $raw")
        when {
            cmd.contains("auto") || cmd.contains("авто") -> {
                applyAutoFix("auto")
                chatLog.add("Бот: Готово! Застосовано автообробку (світло, ББ, рівні, різкість). Новий бал: ${report?.score ?: "—"}/100.")
            }
            cmd.contains("white") || cmd.contains("біл") -> {
                applyAutoFix("white_bg")
                chatLog.add("Бот: Освітлив краї до чистого #FFFFFF (студійна віньєтка + світла). Бал: ${report?.score ?: "—"}/100.")
            }
            cmd.contains("light") || cmd.contains("світл") -> {
                applyAutoFix("light")
                chatLog.add("Бот: Підняв експозицію та тіні. Бал: ${report?.score ?: "—"}/100.")
            }
            cmd.contains("sharp") || cmd.contains("різк") -> {
                applyAutoFix("sharp")
                chatLog.add("Бот: Підсилив мікроконтраст і різкість. Бал: ${report?.score ?: "—"}/100.")
            }
            cmd.contains("wb") || cmd.contains("бб") || cmd.contains("баланс") -> {
                applyAutoFix("wb")
                chatLog.add("Бот: Вирівняв баланс білого за методом Gray World.")
            }
            cmd.contains("levels") || cmd.contains("рівн") -> {
                applyAutoFix("levels")
                chatLog.add("Бот: Застосовано авторівні та легкий контраст.")
            }
            cmd.contains("denoise") || cmd.contains("шум") -> {
                applyAutoFix("denoise")
                chatLog.add("Бот: Виконано делікатне шумозаглушення зі збереженням контурів.")
            }
            cmd.contains("undo") || cmd.contains("назад") -> {
                undo()
                chatLog.add("Бот: Останню дію скасовано.")
            }
            cmd.contains("bg") || cmd.contains("фон") -> {
                chatLog.add("Бот: Для чистого видалення фону (без «з’їдання» білого) перейди у вкладку GIMP → ONNX AI або ПК Wi-Fi BiRefNet.")
            }
            else -> {
                chatLog.add("Бот: Спробуй команду: auto, light, sharp, wb, levels, white, denoise, bg або undo.")
            }
        }
    }

    /** Replaces preview with an AI cutout result (from ONNX or PC Wi-Fi bridge). */
    fun replaceWithCutout(cutout: Bitmap, label: String) {
        basePreviewBitmap = ImageProcessor.previewBitmap(cutout, 1080)
        originalFullBitmap = cutout
        editedPreviewBitmap = basePreviewBitmap
        params = EditParams()
        undoStack.clear()
        redoStack.clear()
        syncHistoryFlags()
        report = QualityInspector.analyze(cutout)
        statusMessage = label
    }

    /** Renders full-resolution output bitmap for export/upload. */
    fun renderFullResolution(): Bitmap? {
        val full = originalFullBitmap ?: return null
        return ImageProcessor.applyAll(full, params)
    }

    private fun syncHistoryFlags() {
        canUndo = undoStack.isNotEmpty()
        canRedo = redoStack.isNotEmpty()
    }
}
