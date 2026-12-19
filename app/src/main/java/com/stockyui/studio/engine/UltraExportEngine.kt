package com.stockyui.studio.engine

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import android.provider.MediaStore
import java.io.File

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

    /** Saves a CSV metadata sidecar into the user's Downloads collection. */
    fun saveCsvMetadata(
        context: Context,
        filename: String,
        title: String,
        description: String,
        keywords: String
    ): Uri? {
        fun csv(value: String): String = "\"" + value.replace("\"", "\"\"") + "\""
        val csvText = "filename,title,description,keywords\n" +
            listOf(filename, title, description, keywords).joinToString(",") { csv(it) } + "\n"
        val values = ContentValues().apply {
            put(MediaStore.Downloads.DISPLAY_NAME, filename.substringBeforeLast('.') + "_metadata.csv")
            put(MediaStore.Downloads.MIME_TYPE, "text/csv")
            put(MediaStore.Downloads.RELATIVE_PATH, "Download/StockYuIStudio")
        }
        val uri = context.contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values) ?: return null
        context.contentResolver.openOutputStream(uri)?.bufferedWriter(Charsets.UTF_8)?.use { it.write(csvText) }
        return uri
    }

    /** Creates a temporary full-resolution image for the SFTP uploader. */
    fun saveTempForUpload(
        context: Context,
        bitmap: Bitmap,
        filenameBase: String,
        asPngLossless: Boolean = false
    ): File {
        val ext = if (asPngLossless) "png" else "jpg"
        val file = File.createTempFile("stock_upload_", ".$ext", context.cacheDir)
        file.outputStream().use { out ->
            val format = if (asPngLossless) Bitmap.CompressFormat.PNG else Bitmap.CompressFormat.JPEG
            check(bitmap.compress(format, 100, out)) { "Не вдалося закодувати зображення" }
        }
        return file
    }
}
