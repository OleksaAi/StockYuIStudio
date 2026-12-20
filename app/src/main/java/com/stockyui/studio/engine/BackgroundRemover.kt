package com.stockyui.studio.engine

import ai.onnxruntime.OnnxTensor
import ai.onnxruntime.OrtEnvironment
import ai.onnxruntime.OrtSession
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.nio.FloatBuffer
import kotlin.math.max
import kotlin.math.min

/**
 * Повністю офлайновий AI-модуль видалення фону для Android (100% безкоштовно, ліцензія MIT).
 * Працює через ONNX Runtime Mobile (`isnet-general-use.onnx` або `birefnet-lite.onnx`).
 *
 * Розмістіть модель у `app/src/main/assets/` або завантажуйте у `context.filesDir`
 * (зручно, щоб сам APK залишався легким).
 */
class BackgroundRemover(private val context: Context) {

    enum class ModelPreset(
        val assetName: String,
        val inputSize: Int,
        val mean: FloatArray,
        val std: FloatArray
    ) {
        /** Швидка та точна базова модель (~170 МБ FP32 або ~45 МБ INT8) */
        ISNET_GENERAL(
            assetName = "isnet-general-use.onnx",
            inputSize = 1024,
            mean = floatArrayOf(0.5f, 0.5f, 0.5f),
            std = floatArrayOf(1.0f, 1.0f, 1.0f)
        ),

        /** Ультра-точна модель для «біле на білому», скла та дрібних деталей */
        BIREFNET_LITE(
            assetName = "birefnet-lite.onnx",
            inputSize = 1024,
            mean = floatArrayOf(0.485f, 0.456f, 0.406f),
            std = floatArrayOf(0.229f, 0.224f, 0.225f)
        )
    }

    private val env: OrtEnvironment = OrtEnvironment.getEnvironment()
    private var session: OrtSession? = null
    private var activePreset: ModelPreset = ModelPreset.ISNET_GENERAL

    /**
     * Завантажує модель із `assets/` або з локального файлу користувача.
     */
    suspend fun loadModel(
        preset: ModelPreset = ModelPreset.ISNET_GENERAL,
        localFile: File? = null
    ) = withContext(Dispatchers.IO) {
        session?.close()
        activePreset = preset
        val opts = OrtSession.SessionOptions().apply {
            setOptimizationLevel(OrtSession.SessionOptions.OptLevel.ALL_OPT)
            setIntraOpNumThreads(max(2, Runtime.getRuntime().availableProcessors() / 2))
        }
        val modelBytes = if (localFile != null && localFile.exists()) {
            localFile.readBytes()
        } else {
            context.assets.open(preset.assetName).use { it.readBytes() }
        }
        session = env.createSession(modelBytes, opts)
    }

    fun isReady(): Boolean = session != null

    /**
     * Повний пайплайн без втрати якості для фотостоків:
     * 1. Масштабування копії до розміру входу моделі (1024×1024).
     * 2. Нормалізація RGB у FloatTensor (NCHW).
     * 3. Інференс ONNX Runtime → отримання alpha-маски.
     * 4. Мін-макс нормалізація + повернення маски до ПОВНОЇ оригінальної роздільної здатності.
     * 5. Композиція на прозорий PNG або чистий студійний фон #FFFFFF.
     */
    suspend fun removeBackground(
        original: Bitmap,
        pureWhiteBackground: Boolean = false,
        decontaminateEdges: Boolean = true
    ): Bitmap = withContext(Dispatchers.Default) {
        val activeSession = checkNotNull(session) {
            "Спочатку завантажте .onnx модель через loadModel()"
        }

        val origW = original.width
        val origH = original.height
        val size = activePreset.inputSize
        val mean = activePreset.mean
        val std = activePreset.std

        // 1. Підготовка вхідного тензора NCHW [1, 3, size, size]
        val scaled = Bitmap.createScaledBitmap(original, size, size, true)
        val inPixels = IntArray(size * size)
        scaled.getPixels(inPixels, 0, size, 0, 0, size, size)
        if (scaled !== original) scaled.recycle()

        val plane = size * size
        val inputArray = FloatArray(3 * plane)
        for (i in 0 until plane) {
            val c = inPixels[i]
            val r = ((c shr 16) and 0xFF) / 255f
            val g = ((c shr 8) and 0xFF) / 255f
            val b = (c and 0xFF) / 255f
            inputArray[i] = (r - mean[0]) / std[0]
            inputArray[plane + i] = (g - mean[1]) / std[1]
            inputArray[2 * plane + i] = (b - mean[2]) / std[2]
        }

        val inputName = activeSession.inputNames.first()
        val shape = longArrayOf(1, 3, size.toLong(), size.toLong())
        val inputTensor = OnnxTensor.createTensor(env, FloatBuffer.wrap(inputArray), shape)

        // 2. Запуск нейромережі
        val maskRaw = FloatArray(plane)
        inputTensor.use { tensor ->
            activeSession.run(mapOf(inputName to tensor)).use { results ->
                val outVal = results[0].value
                extractMaskFloats(outVal, maskRaw)
            }
        }

        // 3. Нормалізація маски до [0..255]
        var minV = Float.POSITIVE_INFINITY
        var maxV = Float.NEGATIVE_INFINITY
        for (v in maskRaw) {
            if (v < minV) minV = v
            if (v > maxV) maxV = v
        }
        val span = max(1e-6f, maxV - minV)

        val maskPixels = IntArray(plane)
        for (i in 0 until plane) {
            val a = (((maskRaw[i] - minV) / span) * 255f).toInt().coerceIn(0, 255)
            maskPixels[i] = Color.argb(a, a, a, a)
        }
        val smallMask = Bitmap.createBitmap(maskPixels, size, size, Bitmap.Config.ARGB_8888)
        val fullMask = Bitmap.createScaledBitmap(smallMask, origW, origH, true)
        smallMask.recycle()

        // 4. Композиція у ПОВНІЙ роздільній здатності оригіналу
        val srcPixels = IntArray(origW * origH)
        val alphaPixels = IntArray(origW * origH)
        original.getPixels(srcPixels, 0, origW, 0, 0, origW, origH)
        fullMask.getPixels(alphaPixels, 0, origW, 0, 0, origW, origH)
        fullMask.recycle()

        val outPixels = IntArray(origW * origH)
        for (i in srcPixels.indices) {
            val c = srcPixels[i]
            val a = (alphaPixels[i] ushr 24) and 0xFF
            var r = (c shr 16) and 0xFF
            var g = (c shr 8) and 0xFF
            var b = c and 0xFF

            // Легке придушення ореолу на напівпрозорих краях
            if (decontaminateEdges && a in 12..240) {
                val boost = 1f - (1f - a / 255f) * 0.12f
                r = (r * boost).toInt().coerceIn(0, 255)
                g = (g * boost).toInt().coerceIn(0, 255)
                b = (b * boost).toInt().coerceIn(0, 255)
            }

            if (pureWhiteBackground) {
                val af = a / 255f
                val nr = (r * af + 255f * (1f - af)).toInt().coerceIn(0, 255)
                val ng = (g * af + 255f * (1f - af)).toInt().coerceIn(0, 255)
                val nb = (b * af + 255f * (1f - af)).toInt().coerceIn(0, 255)
                outPixels[i] = Color.argb(255, nr, ng, nb)
            } else {
                outPixels[i] = Color.argb(a, r, g, b)
            }
        }

        Bitmap.createBitmap(outPixels, origW, origH, Bitmap.Config.ARGB_8888)
    }

    /**
     * Підтримує різні форми виходу ONNX-моделей: float[1][1][H][W], float[1][H][W] або float[H][W].
     */
    private fun extractMaskFloats(value: Any?, dst: FloatArray) {
        var idx = 0
        fun walk(node: Any?) {
            if (idx >= dst.size || node == null) return
            when (node) {
                is FloatArray -> {
                    val copyLen = min(node.size, dst.size - idx)
                    System.arraycopy(node, 0, dst, idx, copyLen)
                    idx += copyLen
                }
                is Array<*> -> node.forEach { walk(it) }
            }
        }
        walk(value)
    }

    fun close() {
        session?.close()
        session = null
    }
}
