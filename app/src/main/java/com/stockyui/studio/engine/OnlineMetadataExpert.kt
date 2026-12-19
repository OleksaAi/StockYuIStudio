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

/** Optional vision analysis. The user's key is sent directly from this device to OpenAI. */
object OnlineMetadataExpert {
    suspend fun analyze(bitmap: Bitmap, apiKey: String): Result<PhotoMetadata> = withContext(Dispatchers.IO) {
        runCatching {
            require(apiKey.startsWith("sk-") && apiKey.length > 20) { "Перевір формат особистого OpenAI API key." }
            val scaled = scaleForUpload(bitmap, 1024)
            val bytes = ByteArrayOutputStream().use { out -> scaled.compress(Bitmap.CompressFormat.JPEG, 86, out); out.toByteArray() }
            val dataUrl = "data:image/jpeg;base64," + Base64.encodeToString(bytes, Base64.NO_WRAP)
            val instructions = """
You are an expert commercial stock photography metadata editor.
Inspect ONLY what is visibly supported. Never invent people, actions, locations, brands, emotions, species, or use cases. If uncertain, use a broader accurate term. Do not identify real people. Avoid subjective hype, keyword stuffing, repetition, camera specs, and claims about releases or licensing.
Return valid JSON only with keys: title, description, keywords.
title: concise natural English, ideally 5-12 words, describe the main subject and meaningful context; not a comma-separated label dump.
description: one or two specific, fluent English sentences describing visible subject, action, setting, composition and useful context, without unsupported claims. Target 25-45 words when supported.
keywords: array of 25-40 distinct, relevant English search terms, most important first. Include subject, category, attributes, setting, concepts only when visually justified. No duplicates or irrelevant alternatives.
""".trimIndent()
            val content = org.json.JSONArray().put(JSONObject().put("type", "text").put("text", "Create accurate stock metadata for this exact image."))
                .put(JSONObject().put("type", "image_url").put("image_url", JSONObject().put("url", dataUrl).put("detail", "high")))
            val messages = org.json.JSONArray().put(JSONObject().put("role", "system").put("content", instructions)).put(JSONObject().put("role", "user").put("content", content))
            val payload = JSONObject().put("model", "gpt-4.1-mini").put("temperature", 0.2).put("max_tokens", 900)
                .put("response_format", JSONObject().put("type", "json_object")).put("messages", messages)
            val connection = URL("https://api.openai.com/v1/chat/completions").openConnection() as HttpURLConnection
            val response = try {
                connection.requestMethod = "POST"
                connection.connectTimeout = 20000
                connection.readTimeout = 90000
                connection.doOutput = true
                connection.setRequestProperty("Authorization", "Bearer $apiKey")
                connection.setRequestProperty("Content-Type", "application/json")
                connection.outputStream.use { it.write(payload.toString().toByteArray(StandardCharsets.UTF_8)) }
                val code = connection.responseCode
                val stream = if (code in 200..299) connection.inputStream else connection.errorStream
                val body = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
                if (code !in 200..299) {
                    val message = runCatching { JSONObject(body).optJSONObject("error")?.optString("message") }.getOrNull()
                    throw IllegalStateException(message?.takeIf { it.isNotBlank() } ?: "OpenAI API повернув HTTP $code.")
                }
                body
            } finally { connection.disconnect() }
            val answer = JSONObject(response).getJSONArray("choices").getJSONObject(0).getJSONObject("message").getString("content")
            val json = JSONObject(answer)
            val title = json.optString("title").trim()
            val description = json.optString("description").trim()
            val array = json.optJSONArray("keywords") ?: throw IllegalStateException("AI не повернув keywords.")
            val keywords = (0 until array.length()).map { array.optString(it).trim().lowercase() }
                .filter { it.length in 2..40 && it.all { ch -> ch.isLetterOrDigit() || ch == ' ' || ch == '-' } }
                .distinct().take(40)
            require(title.isNotBlank() && description.isNotBlank() && keywords.size >= 5) { "AI повернув неповні метадані. Повтори аналіз." }
            PhotoMetadata(title.take(180), description.take(1000), keywords.joinToString(", "), keywords)
        }
    }

    private fun scaleForUpload(source: Bitmap, maxSide: Int): Bitmap {
        val longest = maxOf(source.width, source.height)
        if (longest <= maxSide) return source
        val ratio = maxSide.toFloat() / longest
        return Bitmap.createScaledBitmap(source, (source.width * ratio).toInt().coerceAtLeast(1), (source.height * ratio).toInt().coerceAtLeast(1), true)
    }
}
