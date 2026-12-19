package com.stockyui.studio.engine

import android.graphics.Bitmap
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.sqrt

/**
 * On-device photo assistant. No network, account, API key, or metered service required.
 * Uses lightweight image statistics and conservative, reversible editing suggestions.
 */
object OfflinePhotoExpert {
    data class Advice(
        val params: EditParams,
        val message: String,
        val confidence: Int
    )

    private data class Stats(
        val meanLuma: Double,
        val lumaStdDev: Double,
        val red: Double,
        val green: Double,
        val blue: Double,
        val clippedDark: Double,
        val clippedBright: Double
    )

    fun suggest(bitmap: Bitmap, current: EditParams, request: String): Advice {
        val stats = measure(bitmap)
        val text = request.lowercase()
        val wantsLight = listOf("світ", "темн", "експоз", "light", "exposure").any(text::contains)
        val wantsColor = listOf("колір", "кольор", "насич", "color", "colour", "saturation").any(text::contains)
        val wantsNeutral = listOf("баланс", "білий", "white balance", "wb", "відтін").any(text::contains)
        val wantsDetail = listOf("різк", "детал", "sharp", "detail").any(text::contains)
        val wantsNoise = listOf("шум", "noise", "denoise").any(text::contains)
        val wantsAuto = listOf("auto", "авто", "покращ", "кращ", "stock", "сток").any(text::contains) ||
            !(wantsLight || wantsColor || wantsNeutral || wantsDetail || wantsNoise)

        var next = current
        val notes = mutableListOf<String>()

        if (wantsLight || wantsAuto) {
            val delta = when {
                stats.meanLuma < 82 -> 16f
                stats.meanLuma < 112 -> 9f
                stats.meanLuma > 190 -> -12f
                stats.meanLuma > 165 -> -6f
                else -> 0f
            }
            if (delta != 0f) {
                next = next.copy(exposure = (next.exposure + delta).coerceIn(-50f, 50f))
                notes += if (delta > 0) "підняти експозицію" else "зменшити пересвіт"
            } else notes += "експозиція близька до збалансованої"
            if (stats.clippedBright > 0.035) {
                next = next.copy(highlights = (next.highlights - 10f).coerceIn(-50f, 50f))
                notes += "захистити світлі ділянки"
            }
            if (stats.clippedDark > 0.08) {
                next = next.copy(shadows = (next.shadows + 10f).coerceIn(-50f, 50f))
                notes += "відкрити тіні"
            }
        }

        if (wantsNeutral || wantsAuto) {
            val avg = (stats.red + stats.green + stats.blue) / 3.0
            val rg = (avg / max(1.0, stats.red)).toFloat().coerceIn(0.88f, 1.12f)
            val gg = (avg / max(1.0, stats.green)).toFloat().coerceIn(0.88f, 1.12f)
            val bg = (avg / max(1.0, stats.blue)).toFloat().coerceIn(0.88f, 1.12f)
            next = next.copy(
                wbRedGain = rg, wbGreenGain = gg, wbBlueGain = bg
            )
            notes += "скоригувати баланс білого за середніми каналами RGB"
        }

        if (wantsColor || wantsAuto) {
            val saturation = if (stats.meanLuma < 35 || stats.meanLuma > 225) 0f
                else if (stats.lumaStdDev < 28) 6f else 0f
            if (saturation != 0f) {
                next = next.copy(saturation = (next.saturation + saturation).coerceIn(-100f, 100f))
                notes += "делікатно підсилити насиченість"
            }
        }

        if (wantsDetail || wantsAuto) {
            val amount = if (stats.lumaStdDev < 18) 14f else 8f
            next = next.copy(sharpness = max(next.sharpness, amount).coerceIn(0f, 100f))
            notes += "додати помірну різкість"
        }

        if (wantsNoise || wantsAuto) {
            if (stats.lumaStdDev < 22 || stats.clippedDark > 0.10) {
                next = next.copy(denoise = max(next.denoise, 12f).coerceIn(0f, 60f))
                notes += "застосувати легке шумозаглушення"
            }
        }

        val confidence = when {
            bitmap.width < 800 || bitmap.height < 800 -> 58
            stats.meanLuma < 8 || stats.meanLuma > 247 -> 62
            else -> 76
        }
        val message = "Локальний аналіз завершено (впевненість евристики: $confidence%). " +
            "Пропозиція: ${notes.distinct().joinToString("; ")}. " +
            "Це рекомендація за статистикою пікселів, а не гарантія проходження модерації фотостоку."
        return Advice(next, message, confidence)
    }

    private fun measure(source: Bitmap): Stats {
        val width = 96
        val height = max(1, (source.height.toFloat() / source.width * width).toInt())
        val sample = Bitmap.createScaledBitmap(source, width, height, true)
        val pixels = IntArray(width * height)
        sample.getPixels(pixels, 0, width, 0, 0, width, height)
        sample.recycle()

        var r = 0.0; var g = 0.0; var b = 0.0; var l = 0.0; var l2 = 0.0
        var dark = 0; var bright = 0
        for (color in pixels) {
            val red = ((color shr 16) and 255).toDouble()
            val green = ((color shr 8) and 255).toDouble()
            val blue = (color and 255).toDouble()
            val y = 0.299 * red + 0.587 * green + 0.114 * blue
            r += red; g += green; b += blue; l += y; l2 += y * y
            if (y < 8) dark++
            if (y > 247) bright++
        }
        val n = pixels.size.toDouble()
        val mean = l / n
        return Stats(
            meanLuma = mean,
            lumaStdDev = sqrt(max(0.0, l2 / n - mean * mean)),
            red = r / n,
            green = g / n,
            blue = b / n,
            clippedDark = dark / n,
            clippedBright = bright / n
        )
    }
}
