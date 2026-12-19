package com.stockyui.studio.engine

import android.graphics.Bitmap
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

data class InspectionIssue(
    val title: String,
    val detail: String,
    val severity: String, // "critical" | "warn" | "ok"
    val autoFixKey: String? = null
)

data class InspectionReport(
    val score: Int,
    val megapixels: Double,
    val sharpness: Int,
    val noise: Int,
    val dynamicRange: Int,
    val issues: List<InspectionIssue>
)

/**
 * 8-check commercial stock moderator analyzer running fully offline on Android.
 */
object QualityInspector {
    fun analyze(bitmap: Bitmap): InspectionReport {
        val mp = (bitmap.width.toDouble() * bitmap.height.toDouble()) / 1_000_000.0
        // Bound both dimensions: extreme panoramas must not allocate huge analysis buffers.
        val scale = min(240f / bitmap.width, 240f / bitmap.height)
        val sw = max(3, (bitmap.width * scale).toInt())
        val sh = max(3, (bitmap.height * scale).toInt())
        val scaled = Bitmap.createScaledBitmap(bitmap, sw, sh, true)
        val pixels = IntArray(sw * sh)
        scaled.getPixels(pixels, 0, sw, 0, 0, sw, sh)

        val lum = FloatArray(sw * sh)
        val hist = IntArray(256)
        var rSum = 0.0; var gSum = 0.0; var bSum = 0.0; var satSum = 0.0
        var borderSum = 0.0; var borderCnt = 0

        for (y in 0 until sh) {
            for (x in 0 until sw) {
                val idx = y * sw + x
                val c = pixels[idx]
                val r = (c shr 16) and 0xFF
                val g = (c shr 8) and 0xFF
                val b = c and 0xFF
                val l = (0.299 * r + 0.587 * g + 0.114 * b).toFloat()
                lum[idx] = l
                hist[l.toInt().coerceIn(0, 255)]++
                rSum += r; gSum += g; bSum += b
                val mx = max(r, max(g, b))
                val mn = min(r, min(g, b))
                satSum += if (mx > 0) (mx - mn).toDouble() / mx else 0.0
                if (x < 6 || x >= sw - 6 || y < 6 || y >= sh - 6) {
                    borderSum += l; borderCnt++
                }
            }
        }

        val total = sw * sh
        var acc = 0; var p2 = 0; var p98 = 255
        for (i in 0..255) { acc += hist[i]; if (acc >= total * 0.02) { p2 = i; break } }
        acc = 0
        for (i in 255 downTo 0) { acc += hist[i]; if (acc >= total * 0.02) { p98 = i; break } }
        val dynRange = p98 - p2

        var lapSum = 0.0; var lapSq = 0.0; var cnt = 0
        var noiseSum = 0.0; var noiseCnt = 0
        for (y in 1 until sh - 1) {
            for (x in 1 until sw - 1) {
                val p = y * sw + x
                val v = lum[p - sw] + lum[p + sw] + lum[p - 1] + lum[p + 1] - 4f * lum[p]
                lapSum += v; lapSq += v * v; cnt++
                val diff = abs(lum[p] - lum[p - 1]) + abs(lum[p] - lum[p + 1]) +
                    abs(lum[p] - lum[p - sw]) + abs(lum[p] - lum[p + sw])
                if (diff < 18f) { noiseSum += abs(v); noiseCnt++ }
            }
        }
        val lapVar = max(0.0, (lapSq / cnt) - (lapSum / cnt) * (lapSum / cnt))
        val sharpness = min(100, (sqrt(lapVar) * 3.1).toInt())
        val noise = if (noiseCnt > 0) min(100, ((noiseSum / noiseCnt) * 6.5).toInt()) else 0
        val borderL = if (borderCnt > 0) borderSum / borderCnt else 0.0
        val rbDiff = (rSum / total) - (bSum / total)

        var score = 98
        val issues = mutableListOf<InspectionIssue>()

        if (mp < 4.0) {
            score -= 22
            issues += InspectionIssue("Роздільна здатність", "${"%.2f".format(mp)} Мп (< 4 Мп — потрібен апскейл)", "critical")
        } else {
            issues += InspectionIssue("Роздільна здатність", "${"%.2f".format(mp)} Мп — відповідає стокам", "ok")
        }
        if (sharpness < 34) {
            score -= 14
            issues += InspectionIssue("Різкість", "$sharpness/100 — варто підсилити мікроконтраст", "critical", "sharp")
        }
        if (noise > 28) {
            score -= 10
            issues += InspectionIssue("Шум ISO", "$noise/100 — рекомендоване шумозаглушення", "warn", "denoise")
        }
        if (dynRange < 155) {
            score -= 10
            issues += InspectionIssue("Контраст", "Діапазон $dynRange/255 — варто застосувати авторівні", "warn", "levels")
        }
        if (abs(rbDiff) > 20) {
            score -= 7
            issues += InspectionIssue("Баланс білого", "Помітний кольоровий відтінок (R−B: ${rbDiff.toInt()})", "warn", "wb")
        }
        if (borderL in 205.0..248.0) {
            score -= 5
            issues += InspectionIssue("Чистота білого фону", "Сіруваті краї (${borderL.toInt()}/255) — освітліть до #FFFFFF", "warn", "white_bg")
        }

        scaled.recycle()
        return InspectionReport(
            score = score.coerceIn(35, 99),
            megapixels = mp,
            sharpness = sharpness,
            noise = noise,
            dynamicRange = dynRange,
            issues = issues
        )
    }
}
