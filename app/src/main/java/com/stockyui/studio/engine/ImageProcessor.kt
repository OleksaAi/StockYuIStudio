package com.stockyui.studio.engine

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Shader
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow

data class EditParams(
    val exposure: Float = 0f,       // -100..100
    val contrast: Float = 0f,       // -100..100
    val saturation: Float = 0f,     // -100..100
    val warmth: Float = 0f,         // -100..100
    val highlights: Float = 0f,     // -100..100
    val shadows: Float = 0f,        // -100..100
    val sharpness: Float = 0f,      // 0..100
    val denoise: Float = 0f,        // 0..100
    val whiteVignette: Float = 0f,  // 0..100
    val blackPoint: Int = 0,        // 0..120
    val whitePoint: Int = 255,      // 135..255
    val straightenDeg: Float = 0f,  // -15..15
    val monochrome: Boolean = false,
    val cropRatio: String = "orig", // "orig" | "1:1" | "4:3" | "16:9" | "4:5"
    val wbRedGain: Float = 1f,
    val wbGreenGain: Float = 1f,
    val wbBlueGain: Float = 1f
)

/**
 * Pure Kotlin pixel-level processor for offline stock editing in GIMP Studio
 * and one-click Auto-Fix from QualityInspector.
 */
object ImageProcessor {

    fun previewBitmap(source: Bitmap, maxDim: Int = 1280): Bitmap {
        val longest = max(source.width, source.height)
        if (longest <= maxDim) return source
        val scale = maxDim.toFloat() / longest.toFloat()
        val w = max(1, (source.width * scale).toInt())
        val h = max(1, (source.height * scale).toInt())
        return Bitmap.createScaledBitmap(source, w, h, true)
    }

    fun applyAll(source: Bitmap, params: EditParams): Bitmap {
        var working = source.copy(Bitmap.Config.ARGB_8888, true)

        if (abs(params.straightenDeg) > 0.1f) {
            val rotated = rotateCrop(working, params.straightenDeg)
            working.recycle()
            working = rotated
        }

        if (params.cropRatio != "orig") {
            val cropped = applyAspectCrop(working, params.cropRatio)
            if (cropped !== working) working.recycle()
            working = cropped
        }

        val w = working.width
        val h = working.height
        val pixels = IntArray(w * h)
        working.getPixels(pixels, 0, w, 0, 0, w, h)

        val expFactor = 2.0.pow((params.exposure / 65.0)).toFloat()
        val contrastFactor = ((100f + params.contrast) / 100f).let { it * it }
        val satFactor = (100f + params.saturation) / 100f
        val warmShift = params.warmth * 0.55f
        val hiShift = params.highlights * 0.45f
        val shShift = params.shadows * 0.45f
        val bp = params.blackPoint.toFloat().coerceIn(0f, 120f)
        val wp = max(bp + 10f, params.whitePoint.toFloat().coerceIn(135f, 255f))
        val levelScale = 255f / (wp - bp)

        for (i in pixels.indices) {
            val c = pixels[i]
            val a = (c ushr 24) and 0xFF
            var r = ((c shr 16) and 0xFF).toFloat()
            var g = ((c shr 8) and 0xFF).toFloat()
            var b = (c and 0xFF).toFloat()

            // White balance gains
            r *= params.wbRedGain
            g *= params.wbGreenGain
            b *= params.wbBlueGain

            // Exposure
            r *= expFactor
            g *= expFactor
            b *= expFactor

            // Warmth
            r += warmShift
            b -= warmShift

            // Highlights / Shadows
            val lum = 0.299f * r + 0.587f * g + 0.114f * b
            if (lum > 140f && abs(hiShift) > 0.1f) {
                val t = ((lum - 140f) / 115f).coerceIn(0f, 1f)
                val delta = hiShift * t
                r += delta; g += delta; b += delta
            } else if (lum < 120f && abs(shShift) > 0.1f) {
                val t = ((120f - lum) / 120f).coerceIn(0f, 1f)
                val delta = shShift * t
                r += delta; g += delta; b += delta
            }

            // Levels (black/white points)
            r = (r - bp) * levelScale
            g = (g - bp) * levelScale
            b = (b - bp) * levelScale

            // Contrast around mid-gray
            r = (r - 128f) * contrastFactor + 128f
            g = (g - 128f) * contrastFactor + 128f
            b = (b - 128f) * contrastFactor + 128f

            // Saturation or Monochrome
            val gray = 0.299f * r + 0.587f * g + 0.114f * b
            if (params.monochrome) {
                r = gray; g = gray; b = gray
            } else if (abs(params.saturation) > 0.5f) {
                r = gray + (r - gray) * satFactor
                g = gray + (g - gray) * satFactor
                b = gray + (b - gray) * satFactor
            }

            pixels[i] = (a shl 24) or
                (r.toInt().coerceIn(0, 255) shl 16) or
                (g.toInt().coerceIn(0, 255) shl 8) or
                b.toInt().coerceIn(0, 255)
        }

        if (params.denoise > 2f) {
            val strength = (params.denoise / 100f).coerceIn(0f, 1f) * 0.55f
            val copy = pixels.copyOf()
            for (y in 1 until h - 1) {
                val row = y * w
                for (x in 1 until w - 1) {
                    val idx = row + x
                    val c = copy[idx]
                    val a = (c ushr 24) and 0xFF
                    val r0 = (c shr 16) and 0xFF
                    val g0 = (c shr 8) and 0xFF
                    val b0 = c and 0xFF
                    var rS = r0; var gS = g0; var bS = b0; var cnt = 1
                    val neighbors = intArrayOf(idx - 1, idx + 1, idx - w, idx + w)
                    for (n in neighbors) {
                        val nc = copy[n]
                        val nr = (nc shr 16) and 0xFF
                        val ng = (nc shr 8) and 0xFF
                        val nb = nc and 0xFF
                        // Edge-preserving threshold so contours stay crisp
                        if (abs(nr - r0) + abs(ng - g0) + abs(nb - b0) < 42) {
                            rS += nr; gS += ng; bS += nb; cnt++
                        }
                    }
                    val r = (r0 * (1f - strength) + (rS.toFloat() / cnt) * strength).toInt().coerceIn(0, 255)
                    val g = (g0 * (1f - strength) + (gS.toFloat() / cnt) * strength).toInt().coerceIn(0, 255)
                    val b = (b0 * (1f - strength) + (bS.toFloat() / cnt) * strength).toInt().coerceIn(0, 255)
                    pixels[idx] = (a shl 24) or (r shl 16) or (g shl 8) or b
                }
            }
        }

        if (params.sharpness > 2f) {
            val amount = (params.sharpness / 100f).coerceIn(0f, 1f) * 1.15f
            val copy = pixels.copyOf()
            for (y in 1 until h - 1) {
                val row = y * w
                for (x in 1 until w - 1) {
                    val idx = row + x
                    val c = copy[idx]
                    val a = (c ushr 24) and 0xFF
                    val r0 = (c shr 16) and 0xFF
                    val g0 = (c shr 8) and 0xFF
                    val b0 = c and 0xFF
                    val up = copy[idx - w]; val dn = copy[idx + w]
                    val lf = copy[idx - 1]; val rt = copy[idx + 1]
                    val rAvg = (((up shr 16) and 0xFF) + ((dn shr 16) and 0xFF) + ((lf shr 16) and 0xFF) + ((rt shr 16) and 0xFF)) / 4f
                    val gAvg = (((up shr 8) and 0xFF) + ((dn shr 8) and 0xFF) + ((lf shr 8) and 0xFF) + ((rt shr 8) and 0xFF)) / 4f
                    val bAvg = ((up and 0xFF) + (dn and 0xFF) + (lf and 0xFF) + (rt and 0xFF)) / 4f
                    val r = (r0 + (r0 - rAvg) * amount).toInt().coerceIn(0, 255)
                    val g = (g0 + (g0 - gAvg) * amount).toInt().coerceIn(0, 255)
                    val b = (b0 + (b0 - bAvg) * amount).toInt().coerceIn(0, 255)
                    pixels[idx] = (a shl 24) or (r shl 16) or (g shl 8) or b
                }
            }
        }

        working.setPixels(pixels, 0, w, 0, 0, w, h)

        if (params.whiteVignette > 2f) {
            val canvas = Canvas(working)
            val radius = max(w, h) * 0.68f
            val alpha = ((params.whiteVignette / 100f) * 235).toInt().coerceIn(0, 235)
            val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = RadialGradient(
                    w / 2f, h / 2f, radius,
                    intArrayOf(Color.TRANSPARENT, Color.TRANSPARENT, Color.argb(alpha, 255, 255, 255)),
                    floatArrayOf(0f, 0.52f, 1f),
                    Shader.TileMode.CLAMP
                )
            }
            canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), paint)
        }

        return working
    }

    /** Compute gray-world auto white balance gains from a bitmap. */
    fun computeAutoWbGains(bitmap: Bitmap): Triple<Float, Float, Float> {
        val sample = Bitmap.createScaledBitmap(bitmap, 64, 64, true)
        val px = IntArray(64 * 64)
        sample.getPixels(px, 0, 64, 0, 0, 64, 64)
        sample.recycle()
        var rS = 0.0; var gS = 0.0; var bS = 0.0
        for (c in px) {
            rS += (c shr 16) and 0xFF
            gS += (c shr 8) and 0xFF
            bS += c and 0xFF
        }
        val avg = (rS + gS + bS) / 3.0
        val rg = (avg / max(1.0, rS)).toFloat().coerceIn(0.75f, 1.35f)
        val gg = (avg / max(1.0, gS)).toFloat().coerceIn(0.75f, 1.35f)
        val bg = (avg / max(1.0, bS)).toFloat().coerceIn(0.75f, 1.35f)
        return Triple(rg, gg, bg)
    }

    /** Set neutral white balance from a tapped pixel color. */
    fun gainsFromPickedColor(color: Int): Triple<Float, Float, Float> {
        val r = max(12, Color.red(color)).toFloat()
        val g = max(12, Color.green(color)).toFloat()
        val b = max(12, Color.blue(color)).toFloat()
        val target = (r + g + b) / 3f
        return Triple(
            (target / r).coerceIn(0.7f, 1.45f),
            (target / g).coerceIn(0.7f, 1.45f),
            (target / b).coerceIn(0.7f, 1.45f)
        )
    }

    private fun rotateCrop(src: Bitmap, degrees: Float): Bitmap {
        val matrix = Matrix().apply { postRotate(degrees) }
        val rotated = Bitmap.createBitmap(src, 0, 0, src.width, src.height, matrix, true)
        val zoom = 1f + (abs(degrees) / 15f) * 0.16f
        val cw = max(1, (src.width / zoom).toInt()).coerceAtMost(rotated.width)
        val ch = max(1, (src.height / zoom).toInt()).coerceAtMost(rotated.height)
        val x = ((rotated.width - cw) / 2).coerceAtLeast(0)
        val y = ((rotated.height - ch) / 2).coerceAtLeast(0)
        val out = Bitmap.createBitmap(rotated, x, y, cw, ch)
        if (out !== rotated) rotated.recycle()
        return out
    }

    private fun applyAspectCrop(src: Bitmap, ratio: String): Bitmap {
        val target = when (ratio) {
            "1:1" -> 1f
            "4:3" -> 4f / 3f
            "16:9" -> 16f / 9f
            "4:5" -> 4f / 5f
            else -> return src
        }
        val cur = src.width.toFloat() / src.height.toFloat()
        return if (cur > target) {
            val nw = max(1, (src.height * target).toInt())
            Bitmap.createBitmap(src, (src.width - nw) / 2, 0, nw, src.height)
        } else {
            val nh = max(1, (src.width / target).toInt())
            Bitmap.createBitmap(src, 0, (src.height - nh) / 2, src.width, nh)
        }
    }
}
