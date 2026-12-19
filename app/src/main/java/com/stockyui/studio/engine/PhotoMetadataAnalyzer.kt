package com.stockyui.studio.engine

import android.content.Context
import android.graphics.Bitmap
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.label.ImageLabeling
import com.google.mlkit.vision.label.defaults.ImageLabelerOptions
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume

data class PhotoMetadata(
    val title: String,
    val description: String,
    val keywords: String,
    val detectedLabels: List<String>
)

/** On-device labels for the selected image; no generic stock claims are added. */
object PhotoMetadataAnalyzer {
    suspend fun analyze(context: Context, bitmap: Bitmap): Result<PhotoMetadata> =
        suspendCancellableCoroutine { continuation ->
            val labeler = ImageLabeling.getClient(ImageLabelerOptions.DEFAULT_OPTIONS)
            labeler.process(InputImage.fromBitmap(bitmap, 0))
                .addOnSuccessListener { labels ->
                    val detected = labels
                        .filter { it.confidence >= 0.45f }
                        .sortedByDescending { it.confidence }
                        .distinctBy { it.text.lowercase() }
                        .take(15)
                        .map { it.text.trim() }
                        .filter { it.isNotBlank() }

                    val result = if (detected.isEmpty()) {
                        Result.failure<PhotoMetadata>(
                            IllegalStateException("Не вдалося впевнено визначити об'єкти на фото. Спробуй чіткіше зображення.")
                        )
                    } else {
                        val titleLabels = detected.take(3)
                        val title = titleLabels.joinToString(", ") { it.replaceFirstChar { c -> c.uppercase() } }
                        val description = "Photograph featuring ${titleLabels.joinToString(", ").lowercase()}."
                        Result.success(
                            PhotoMetadata(
                                title = title,
                                description = description,
                                keywords = detected.joinToString(", ") { it.lowercase() },
                                detectedLabels = detected
                            )
                        )
                    }
                    labeler.close()
                    if (continuation.isActive) continuation.resume(result)
                }
                .addOnFailureListener { error ->
                    labeler.close()
                    if (continuation.isActive) continuation.resume(Result.failure(error))
                }
            continuation.invokeOnCancellation { labeler.close() }
        }
}
