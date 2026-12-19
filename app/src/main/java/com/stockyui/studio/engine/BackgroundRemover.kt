package com.stockyui.studio.engine

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import ai.onnxruntime.OrtEnvironment
import ai.onnxruntime.OrtSession
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.net.HttpURLConnection
import java.net.URL

/**
 * Background removal adapters. PC processing is implemented through a token-protected
 * local-network bridge. ONNX remains unavailable until a compatible model asset and
 * its preprocessing pipeline are bundled with the app.
 */
class BackgroundRemover(private val context: Context) {
    private val env: OrtEnvironment = OrtEnvironment.getEnvironment()
    private var session: OrtSession? = null

    fun loadModel(assetName: String = "isnet-general-use.onnx"): Boolean =
        try {
            val modelBytes = context.assets.open(assetName).use { it.readBytes() }
            val opts = OrtSession.SessionOptions()
            session?.close()
            session = env.createSession(modelBytes, opts)
            true
        } catch (_: Exception) {
            session = null
            false
        }

    fun removeBackgroundOnnx(original: Bitmap, cutoutWhiteBg: Boolean): Result<Bitmap> =
        Result.failure(
            UnsupportedOperationException(
                "Локальна ONNX-обробка поки недоступна: у збірці немає сумісної моделі та повного inference pipeline. Використай ПК Wi-Fi міст."
            )
        )

    suspend fun sendToPcBridge(
        original: Bitmap,
        bridgeUrl: String,
        cutoutWhiteBg: Boolean,
        token: String
    ): Result<Bitmap> = withContext(Dispatchers.IO) {
        runCatching {
            require(bridgeUrl.startsWith("http://") || bridgeUrl.startsWith("https://")) {
                "Вкажи адресу ПК у форматі http://IP:8765"
            }
            require(token.isNotBlank()) { "Вкажи ключ доступу, показаний сервером на ПК." }
            val bytes = ByteArrayOutputStream().use { out ->
                check(original.compress(Bitmap.CompressFormat.PNG, 100, out)) { "Не вдалося підготувати PNG." }
                out.toByteArray()
            }
            val endpoint = bridgeUrl.trimEnd('/') + "/remove-background?white_background=" + cutoutWhiteBg
            val connection = (URL(endpoint).openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 15_000
                readTimeout = 180_000
                doOutput = true
                setRequestProperty("Content-Type", "image/png")
                setRequestProperty("Accept", "image/png")
                setRequestProperty("X-Bridge-Token", token)
                setFixedLengthStreamingMode(bytes.size)
            }
            try {
                connection.outputStream.use { it.write(bytes) }
                val code = connection.responseCode
                if (code !in 200..299) {
                    val detail = connection.errorStream?.bufferedReader()?.use { it.readText() }.orEmpty()
                    error("ПК міст відповів HTTP $code: ${detail.take(300)}")
                }
                val result = connection.inputStream.use { BitmapFactory.decodeStream(it) }
                    ?: error("ПК повернув некоректне зображення.")
                result
            } finally {
                connection.disconnect()
            }
        }
    }

    fun close() {
        session?.close()
        session = null
    }
}
