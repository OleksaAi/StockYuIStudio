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
        val safeBase = filenameBase
            .substringBeforeLast('.', filenameBase)
            .replace(Regex("[^A-Za-z0-9._-]"), "_")
            .take(80)
            .ifBlank { "stock_photo" }
        val values = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, "${safeBase}_stock_ultra.$ext")
            put(MediaStore.Images.Media.MIME_TYPE, mime)
            put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/StockYuIStudio")
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) {
                put(MediaStore.Images.Media.IS_PENDING, 1)
            }
        }
        val uri = context.contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
            ?: return null
        return try {
            val format = if (asPngLossless) Bitmap.CompressFormat.PNG else Bitmap.CompressFormat.JPEG
            val written = context.contentResolver.openOutputStream(uri, "w")?.use { out ->
                check(bitmap.compress(format, 100, out)) { "Не вдалося закодувати зображення." }
                out.flush()
                true
            } ?: false
            check(written) { "Не вдалося відкрити файл для запису." }
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) {
                val completed = ContentValues().apply {
                    put(MediaStore.Images.Media.IS_PENDING, 0)
                }
                check(context.contentResolver.update(uri, completed, null, null) == 1) {
                    "Не вдалося завершити збереження фото."
                }
            }
            uri
        } catch (error: Exception) {
            runCatching { context.contentResolver.delete(uri, null, null) }
            throw error
        }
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
        val csvText = "filename,title,description,keywords\\n" +
            listOf(filename, title, description, keywords).joinToString(",") { csv(it) } + "\\n"
        val safeName = filename.substringBeforeLast('.', filename)
            .replace(Regex("[^A-Za-z0-9._-]"), "_")
            .take(80)
            .ifBlank { "stock_photo" } + "_metadata.csv"
        val values = ContentValues().apply {
            put(MediaStore.Downloads.DISPLAY_NAME, safeName)
            put(MediaStore.Downloads.MIME_TYPE, "text/csv")
            put(MediaStore.Downloads.RELATIVE_PATH, "Download/StockYuIStudio")
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) {
                put(MediaStore.Downloads.IS_PENDING, 1)
            }
        }
        val uri = context.contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
            ?: return null
        return try {
            val written = context.contentResolver.openOutputStream(uri, "w")?.bufferedWriter(Charsets.UTF_8)?.use {
                it.write(csvText)
                it.flush()
                true
            } ?: false
            check(written) { "Не вдалося записати CSV." }
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) {
                val completed = ContentValues().apply {
                    put(MediaStore.Downloads.IS_PENDING, 0)
                }
                check(context.contentResolver.update(uri, completed, null, null) == 1) {
                    "Не вдалося завершити збереження CSV."
                }
            }
            uri
        } catch (error: Exception) {
            runCatching { context.contentResolver.delete(uri, null, null) }
            throw error
        }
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
