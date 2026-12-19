package com.stockyui.studio.engine

import android.content.Context
import android.graphics.Bitmap
import ai.onnxruntime.OrtEnvironment
import ai.onnxruntime.OrtSession

/**
 * Offline AI segmentation scaffold for Android (ONNX Runtime Mobile).
 *
 * The current repository contains no model asset or tensor preprocessing/inference
 * pipeline yet. These methods report that limitation instead of silently returning
 * the unchanged source image as if background removal had succeeded.
 */
class BackgroundRemover(private val context: Context) {
    private val env: OrtEnvironment = OrtEnvironment.getEnvironment()
    private var session: OrtSession? = null

    fun loadModel(assetName: String = "isnet-general-use.onnx"): Boolean {
        return try {
            val modelBytes = context.assets.open(assetName).use { it.readBytes() }
            val opts = OrtSession.SessionOptions()
            session?.close()
            session = env.createSession(modelBytes, opts)
            true
        } catch (_: Exception) {
            session = null
            false
        }
    }

    fun removeBackgroundOnnx(original: Bitmap, cutoutWhiteBg: Boolean): Result<Bitmap> =
        Result.failure(
            UnsupportedOperationException(
                "ONNX-модель може завантажитися, але pipeline сегментації та створення alpha-mask ще не реалізований."
            )
        )

    fun sendToPcBridge(original: Bitmap, bridgeUrl: String, cutoutWhiteBg: Boolean): Result<Bitmap> =
        Result.failure(
            UnsupportedOperationException(
                "ПК Wi-Fi місток ще не реалізований у цьому проєкті."
            )
        )

    /** Legacy placeholder retained for compatibility; it does not remove the background. */
    fun removeBackgroundStub(original: Bitmap): Bitmap {
        check(session != null) { "Спочатку завантажте .onnx модель через loadModel()" }
        return original.copy(Bitmap.Config.ARGB_8888, true)
    }

    fun close() {
        session?.close()
        session = null
    }
}
