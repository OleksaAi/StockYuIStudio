package com.stockyui.studio.engine

import android.graphics.Bitmap
import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.nio.charset.StandardCharsets

data class PhotoRetouchAdvice(val params: EditParams, val explanation: String)

object PhotoRetouchExpert {
    suspend fun suggest(bitmap: Bitmap, request: String, current: EditParams, apiKey: String): Result<PhotoRetouchAdvice> = withContext(Dispatchers.IO) {
        runCatching {
            require(apiKey.startsWith("sk-") && apiKey.length > 20) { "Вкажи дійсний особистий OpenAI API key." }
            val longest = maxOf(bitmap.width, bitmap.height)
            val scale = if (longest > 1024) 1024f / longest else 1f
            val image = if (scale < 1f) Bitmap.createScaledBitmap(bitmap, (bitmap.width * scale).toInt().coerceAtLeast(1), (bitmap.height * scale).toInt().coerceAtLeast(1), true) else bitmap
            val bytes = ByteArrayOutputStream().use { out -> image.compress(Bitmap.CompressFormat.JPEG, 85, out); out.toByteArray() }
            val imageUrl = "data:image/jpeg;base64," + Base64.encodeToString(bytes, Base64.NO_WRAP)
            val p = JSONObject().put("exposure",current.exposure).put("contrast",current.contrast).put("saturation",current.saturation).put("warmth",current.warmth).put("highlights",current.highlights).put("shadows",current.shadows).put("sharpness",current.sharpness).put("denoise",current.denoise).put("whiteVignette",current.whiteVignette).put("blackPoint",current.blackPoint).put("whitePoint",current.whitePoint).put("straightenDeg",current.straightenDeg)
            val system = """
You are a professional commercial stock-photo retouching expert. Analyze the attached image and the user's Ukrainian request. Return JSON only: {"explanation":"Ukrainian concise explanation","params":{...}}.
Choose only editor parameters, never claim to alter pixels yourself. Preserve scene truth, natural colors, skin tones and fine detail. Do not invent or remove objects. Prefer conservative changes suitable for Adobe Stock, Shutterstock and similar agencies. Do not force a white background unless requested. Keep cropRatio unchanged unless explicitly requested; keep monochrome false unless requested.
params keys: exposure (-100..100), contrast (-100..100), saturation (-100..100), warmth (-100..100), highlights (-100..100), shadows (-100..100), sharpness (0..100), denoise (0..100), whiteVignette (0..100), blackPoint (0..120), whitePoint (135..255), straightenDeg (-15..15). Return all keys.
Current settings JSON: $p
""".trimIndent()
            val content = org.json.JSONArray().put(JSONObject().put("type","text").put("text", "User request: $request\nAnalyze the image and propose safe settings."))
                .put(JSONObject().put("type","image_url").put("image_url", JSONObject().put("url",imageUrl).put("detail","high")))
            val messages = org.json.JSONArray().put(JSONObject().put("role","system").put("content",system)).put(JSONObject().put("role","user").put("content",content))
            val body = JSONObject().put("model","gpt-4.1-mini").put("temperature",0.2).put("max_tokens",700).put("response_format",JSONObject().put("type","json_object")).put("messages",messages)
            val conn = URL("https://api.openai.com/v1/chat/completions").openConnection() as HttpURLConnection
            val response = try {
                conn.requestMethod="POST"; conn.connectTimeout=20000; conn.readTimeout=90000; conn.doOutput=true
                conn.setRequestProperty("Authorization","Bearer $apiKey"); conn.setRequestProperty("Content-Type","application/json")
                conn.outputStream.use { it.write(body.toString().toByteArray(StandardCharsets.UTF_8)) }
                val code=conn.responseCode; val stream=if(code in 200..299) conn.inputStream else conn.errorStream
                val text=stream?.bufferedReader()?.use { it.readText() }.orEmpty()
                if(code !in 200..299) throw IllegalStateException(runCatching { JSONObject(text).optJSONObject("error")?.optString("message") }.getOrNull()?.takeIf { it.isNotBlank() } ?: "OpenAI API HTTP $code")
                text
            } finally { conn.disconnect() }
            val answer=JSONObject(response).getJSONArray("choices").getJSONObject(0).getJSONObject("message").getString("content")
            val root=JSONObject(answer); val values=root.getJSONObject("params")
            val safe=EditParams(
                exposure=values.optDouble("exposure",current.exposure.toDouble()).toFloat().coerceIn(-100f,100f),
                contrast=values.optDouble("contrast",current.contrast.toDouble()).toFloat().coerceIn(-100f,100f),
                saturation=values.optDouble("saturation",current.saturation.toDouble()).toFloat().coerceIn(-100f,100f),
                warmth=values.optDouble("warmth",current.warmth.toDouble()).toFloat().coerceIn(-100f,100f),
                highlights=values.optDouble("highlights",current.highlights.toDouble()).toFloat().coerceIn(-100f,100f),
                shadows=values.optDouble("shadows",current.shadows.toDouble()).toFloat().coerceIn(-100f,100f),
                sharpness=values.optDouble("sharpness",current.sharpness.toDouble()).toFloat().coerceIn(0f,100f),
                denoise=values.optDouble("denoise",current.denoise.toDouble()).toFloat().coerceIn(0f,100f),
                whiteVignette=values.optDouble("whiteVignette",current.whiteVignette.toDouble()).toFloat().coerceIn(0f,100f),
                blackPoint=values.optInt("blackPoint",current.blackPoint).coerceIn(0,120),
                whitePoint=values.optInt("whitePoint",current.whitePoint).coerceIn(135,255),
                straightenDeg=values.optDouble("straightenDeg",current.straightenDeg.toDouble()).toFloat().coerceIn(-15f,15f),
                monochrome=current.monochrome,cropRatio=current.cropRatio,wbRedGain=current.wbRedGain,wbGreenGain=current.wbGreenGain,wbBlueGain=current.wbBlueGain
            )
            PhotoRetouchAdvice(safe,root.optString("explanation").ifBlank { "Налаштування підібрано для цього фото." })
        }
    }
}
