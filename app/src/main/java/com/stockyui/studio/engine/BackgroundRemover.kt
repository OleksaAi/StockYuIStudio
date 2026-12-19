package com.stockyui.studio.engine

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import ai.onnxruntime.OnnxTensor
import ai.onnxruntime.OrtEnvironment
import ai.onnxruntime.OrtSession
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.nio.FloatBuffer

/**
 * Offline U2NetP inference plus the optional token-protected PC BiRefNet bridge.
 * U2NetP is a lightweight salient-object model; it is not a universal fine-hair matting model.
 */
class BackgroundRemover(private val context: Context) {
    private val env: OrtEnvironment = OrtEnvironment.getEnvironment()
    private var session: OrtSession? = null

    @Synchronized
    fun loadModel(assetName: String = "u2netp.onnx"): Boolean {
        if (session != null) return true
        return try {
            val modelBytes = context.assets.open(assetName).use { it.readBytes() }
            val opts = OrtSession.SessionOptions().apply { setIntraOpNumThreads(2) }
            session = env.createSession(modelBytes, opts)
            true
        } catch (_: Exception) {
            session = null
            false
        }
    }

    suspend fun removeBackgroundOnnx(original: Bitmap, cutoutWhiteBg: Boolean): Result<Bitmap> =
        withContext(Dispatchers.Default) {
            runCatching {
                if (session == null) check(loadModel()) {
                    "Не вдалося завантажити локальну U2NetP-модель."
                }
                val model = checkNotNull(session)
                val inputBitmap = Bitmap.createScaledBitmap(original, MODEL_SIZE, MODEL_SIZE, true)
                val pixels = IntArray(MODEL_SIZE * MODEL_SIZE)
                inputBitmap.getPixels(pixels, 0, MODEL_SIZE, 0, 0, MODEL_SIZE, MODEL_SIZE)
                val input = FloatArray(3 * MODEL_SIZE * MODEL_SIZE)
                val mean = floatArrayOf(0.485f, 0.456f, 0.406f)
                val std = floatArrayOf(0.229f, 0.224f, 0.225f)
                for (i in pixels.indices) {
                    val color = pixels[i]
                    input[i] = (((color shr 16) and 0xFF) / 255f - mean[0]) / std[0]
                    input[MODEL_SIZE * MODEL_SIZE + i] = (((color shr 8) and 0xFF) / 255f - mean[1]) / std[1]
                    input[2 * MODEL_SIZE * MODEL_SIZE + i] = ((color and 0xFF) / 255f - mean[2]) / std[2]
                }
                inputBitmap.recycle()

                val tensor = OnnxTensor.createTensor(
                    env, FloatBuffer.wrap(input), longArrayOf(1, 3, MODEL_SIZE.toLong(), MODEL_SIZE.toLong())
                )
                val outputValues = try {
                    model.run(mapOf(model.inputNames.first() to tensor)).use { result ->
                        @Suppress("UNCHECKED_CAST")
                        val output = result[0].value as Array<Array<Array<FloatArray>>>
                        val rows = output[0][0]
                        check(rows.size == MODEL_SIZE && rows.all { it.size == MODEL_SIZE }) {
                            "U2NetP повернула маску неочікуваного розміру: ${rows.size} рядків."
                        }
                        FloatArray(MODEL_SIZE * MODEL_SIZE).also { flattened ->
                            rows.forEachIndexed { rowIndex, row ->
                                row.copyInto(flattened, destinationOffset = rowIndex * MODEL_SIZE)
                            }
                        }
                    }
                } finally {
                    tensor.close()
                }

                var minValue = Float.POSITIVE_INFINITY
                var maxValue = Float.NEGATIVE_INFINITY
                for (value in outputValues) {
                    if (value < minValue) minValue = value
                    if (value > maxValue) maxValue = value
                }
                val range = (maxValue - minValue).coerceAtLeast(1e-8f)
                val maskPixels = IntArray(MODEL_SIZE * MODEL_SIZE) { i ->
                    val alpha = (((outputValues[i] - minValue) / range) * 255f).toInt().coerceIn(0, 255)
                    android.graphics.Color.argb(255, alpha, alpha, alpha)
                }
                val smallMask = Bitmap.createBitmap(maskPixels, MODEL_SIZE, MODEL_SIZE, Bitmap.Config.ARGB_8888)
                val fullMask = Bitmap.createScaledBitmap(smallMask, original.width, original.height, true)
                smallMask.recycle()
                val mask = IntArray(original.width * original.height)
                fullMask.getPixels(mask, 0, original.width, 0, 0, original.width, original.height)
                fullMask.recycle()

                val source = IntArray(original.width * original.height)
                original.getPixels(source, 0, original.width, 0, 0, original.width, original.height)
                val output = IntArray(source.size)
                for (i in source.indices) {
                    val a = (mask[i] shr 16) and 0xFF
                    val c = source[i]
                    val r = (c shr 16) and 0xFF
                    val g = (c shr 8) and 0xFF
                    val b = c and 0xFF
                    output[i] = if (cutoutWhiteBg) {
                        val inv = 255 - a
                        android.graphics.Color.rgb(
                            (r * a + 255 * inv) / 255,
                            (g * a + 255 * inv) / 255,
                            (b * a + 255 * inv) / 255
                        )
                    } else {
                        android.graphics.Color.argb(a, r, g, b)
                    }
                }
                Bitmap.createBitmap(output, original.width, original.height, Bitmap.Config.ARGB_8888)
            }
        }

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
                connection.inputStream.use { BitmapFactory.decodeStream(it) }
                    ?: error("ПК повернув некоректне зображення.")
            } finally {
                connection.disconnect()
            }
        }
    }

    @Synchronized
    fun close() {
        session?.close()
        session = null
    }

    companion object {
        private const val MODEL_SIZE = 320
    }
}
