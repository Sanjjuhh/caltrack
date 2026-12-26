package com.caltrack.app.data.remote

import android.util.Base64
import com.caltrack.app.BuildConfig
import com.caltrack.app.domain.FoodEstimate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.BufferedReader
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL

class GeminiFoodAnalyzer {
    suspend fun analyze(imageJpegBytes: ByteArray): FoodEstimate = withContext(Dispatchers.IO) {
        val apiKey = BuildConfig.GEMINI_API_KEY.trim()
        if (apiKey.isEmpty()) {
            error("Gemini API key is missing. Set GEMINI_API_KEY in local.properties or the environment.")
        }

        val prompt = """
            Identify the food in this photo and estimate nutrition for the portion shown.
            Return JSON only with this exact shape:
            {
              "title": "short dish name",
              "description": "slightly longer meal description",
              "calories": 0,
              "proteinG": 0,
              "carbsG": 0,
              "fatsG": 0,
              "confidence": 0.0
            }
            Integers for calories and grams. confidence is 0 to 1.
        """.trimIndent()

        val imageB64 = Base64.encodeToString(imageJpegBytes, Base64.NO_WRAP)
        val requestJson = JSONObject()
            .put(
                "contents",
                org.json.JSONArray().put(
                    JSONObject().put(
                        "parts",
                        org.json.JSONArray()
                            .put(JSONObject().put("text", prompt))
                            .put(
                                JSONObject().put(
                                    "inlineData",
                                    JSONObject()
                                        .put("mimeType", "image/jpeg")
                                        .put("data", imageB64)
                                )
                            )
                    )
                )
            )
            .put(
                "generationConfig",
                JSONObject()
                    .put("temperature", 0.2)
                    .put("responseMimeType", "application/json")
            )

        val url = URL(
            "https://generativelanguage.googleapis.com/v1beta/models/gemini-2.0-flash:generateContent?key=$apiKey"
        )
        val connection = (url.openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 30_000
            readTimeout = 60_000
            doOutput = true
            setRequestProperty("Content-Type", "application/json; charset=utf-8")
        }

        try {
            OutputStreamWriter(connection.outputStream, Charsets.UTF_8).use { writer ->
                writer.write(requestJson.toString())
            }
            val code = connection.responseCode
            val stream = if (code in 200..299) connection.inputStream else connection.errorStream
            val body = stream.bufferedReader().use(BufferedReader::readText)
            if (code !in 200..299) {
                error("Gemini request failed ($code): ${body.take(300)}")
            }
            parseEstimate(body)
        } finally {
            connection.disconnect()
        }
    }

    private fun parseEstimate(rawResponse: String): FoodEstimate {
        val root = JSONObject(rawResponse)
        val text = root
            .getJSONArray("candidates")
            .getJSONObject(0)
            .getJSONObject("content")
            .getJSONArray("parts")
            .getJSONObject(0)
            .getString("text")
            .trim()
            .removeSurrounding("```json")
            .removeSurrounding("```")
            .trim()

        val json = JSONObject(text)
        return FoodEstimate(
            title = json.optString("title").ifBlank { json.optString("description") },
            description = json.optString("description").ifBlank { json.optString("title") },
            calories = json.optInt("calories"),
            proteinG = json.optInt("proteinG"),
            carbsG = json.optInt("carbsG"),
            fatsG = json.optInt("fatsG"),
            confidence = if (json.has("confidence")) json.optDouble("confidence") else null
        )
    }
}
