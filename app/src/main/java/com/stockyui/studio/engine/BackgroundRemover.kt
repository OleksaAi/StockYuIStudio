package com.stockyui.studio.engine

import android.content.Context
import android.graphics.Bitmap
import ai.onnxruntime.OrtEnvironment
import ai.onnxruntime.OrtSession

/**
 * Offline AI segmentation scaffold for Android (100% free via ONNX Runtime Mobile).
 * Place `isnet-general-use.onnx` (fast daily) or `birefnet-lite.onnx` (ultra quality)
 * inside `app/src/main/assets/`.
 */
class BackgroundRemover(private val context: Context) {
    private val env: OrtEnvironment = OrtEnvironment.getEnvironment()
    private var session: OrtSession? = null

    fun loadModel(assetName: String = "isnet-general-use.onnx") {
        val modelBytes = context.assets.open(assetName).use { it.readBytes() }
        val opts = OrtSession.SessionOptions()
        session = env.createSession(modelBytes, opts)
    }

    /**
     * Pipeline:
     * 1. Resize copy to model input (1024x1024) & normalize to FloatTensor (NCHW).
     * 2. Run ONNX inference to produce alpha matte.
     * 3. Resize matte back to FULL native original resolution.
     * 4. Apply edge color decontamination & composite onto transparent PNG or pure #FFFFFF.
     */
    fun removeBackgroundStub(original: Bitmap): Bitmap {
        // Ready to connect tensor preprocessing once .onnx model is placed in assets/
        check(session != null) { "Спочатку завантажте .onnx модель через loadModel()" }
        return original.copy(Bitmap.Config.ARGB_8888, true)
    }

    fun close() {
        session?.close()
    }
}
