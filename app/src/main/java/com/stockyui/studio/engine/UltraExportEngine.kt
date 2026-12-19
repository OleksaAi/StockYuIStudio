package com.stockyui.studio.engine

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import android.provider.MediaStore

/**
 * Exports full-resolution photos for stock agencies with zero destructive compression
 * (JPEG quality=100 or lossless PNG).
 */
object UltraExportEngine {
    fun saveToGallery(
        context: Context,
        bitmap: Bitmap,
        filenameBase: String,
        asPngLossless: Boolean = false
    ): Uri? {
        val mime = if (asPngLossless) "image/png" else "image/jpeg"
        val ext = if (asPngLossless) "png" else "jpg"
        val values = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, "${filenameBase}_stock_ultra.$ext")
            put(MediaStore.Images.Media.MIME_TYPE, mime)
            put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/StockYuIStudio")
        }
        val uri = context.contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values) ?: return null
        context.contentResolver.openOutputStream(uri)?.use { out ->
            val format = if (asPngLossless) Bitmap.CompressFormat.PNG else Bitmap.CompressFormat.JPEG
            bitmap.compress(format, 100, out)
        }
        return uri
    }
}
