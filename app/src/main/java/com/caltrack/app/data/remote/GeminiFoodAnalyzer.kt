package com.caltrack.app.data.remote

import android.util.Base64
import com.caltrack.app.BuildConfig
import com.caltrack.app.domain.FoodEstimate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject
import java.io.BufferedReader
import java.io.IOException
import java.io.OutputStreamWriter
import java.net.ConnectException
import java.net.HttpURLConnection
import java.net.NoRouteToHostException
import java.net.SocketTimeoutException
import java.net.URL
import java.net.UnknownHostException
import java.util.Locale
import javax.net.ssl.SSLException

class GeminiApiException(
    message: String,
    cause: Throwable? = null
) : IOException(message, cause)

class GeminiFoodAnalyzer {
    suspend fun analyze(imageJpegBytes: ByteArray): FoodEstimate = withContext(Dispatchers.IO) {
        val apiKey = BuildConfig.GEMINI_API_KEY.trim()
        if (apiKey.isEmpty()) {
            throw GeminiApiException(
                "Gemini API key is missing. Add GEMINI_API_KEY to local.properties and rebuild the app."
            )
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
                JSONArray().put(
                    JSONObject().put(
                        "parts",
                        JSONArray()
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
                    .put("responseMimeType", "application/json")
            )

        val url = URL("$BASE_URL/$MODEL_NAME:generateContent")
        val connection = try {
            (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 30_000
                readTimeout = 60_000
                doOutput = true
                setRequestProperty("Content-Type", "application/json; charset=utf-8")
                setRequestProperty("x-goog-api-key", apiKey)
            }
        } catch (e: IOException) {
            throw GeminiApiException(mapNetworkError(e), e)
        }

        try {
            OutputStreamWriter(connection.outputStream, Charsets.UTF_8).use { writer ->
                writer.write(requestJson.toString())
            }
            val code = connection.responseCode
            val stream = if (code in 200..299) connection.inputStream else connection.errorStream
            val body = stream?.bufferedReader()?.use(BufferedReader::readText).orEmpty()
            if (code !in 200..299) {
                throw GeminiApiException(mapHttpError(code, body))
            }
            parseEstimate(body)
        } catch (e: GeminiApiException) {
            throw e
        } catch (e: IOException) {
            throw GeminiApiException(mapNetworkError(e), e)
        } finally {
            connection.disconnect()
        }
    }

    private fun parseEstimate(rawResponse: String): FoodEstimate {
        return try {
            val root = JSONObject(rawResponse)
            val candidates = root.optJSONArray("candidates")
            if (candidates == null || candidates.length() == 0) {
                val blockReason = root.optJSONObject("promptFeedback")?.optString("blockReason").orEmpty()
                val message = if (blockReason.isNotBlank()) {
                    "This image could not be analyzed ($blockReason). Try a different photo."
                } else {
                    "Gemini returned an empty response. Please try again."
                }
                throw GeminiApiException(message)
            }

            val parts = candidates
                .getJSONObject(0)
                .getJSONObject("content")
                .getJSONArray("parts")

            var rawText = ""
            for (i in 0 until parts.length()) {
                val part = parts.optJSONObject(i) ?: continue
                if (part.optBoolean("thought", false)) continue
                val text = part.optString("text").trim()
                if (text.isNotEmpty()) {
                    rawText = text
                    break
                }
            }

            if (rawText.isEmpty()) {
                throw GeminiApiException(
                    "Could not read nutrition data from the AI response. Please try again."
                )
            }

            val cleaned = rawText
                .removePrefix("```json")
                .removePrefix("```")
                .removeSuffix("```")
                .trim()

            val json = JSONObject(cleaned)
            FoodEstimate(
                title = json.optString("title").ifBlank { json.optString("description") },
                description = json.optString("description").ifBlank { json.optString("title") },
                calories = json.optInt("calories"),
                proteinG = json.optInt("proteinG"),
                carbsG = json.optInt("carbsG"),
                fatsG = json.optInt("fatsG"),
                confidence = if (json.has("confidence") && !json.isNull("confidence")) {
                    json.optDouble("confidence")
                } else {
                    null
                }
            )
        } catch (e: GeminiApiException) {
            throw e
        } catch (e: JSONException) {
            throw GeminiApiException(
                "Could not read nutrition data from the AI response. Please try again or enter details manually.",
                e
            )
        }
    }

    private fun mapNetworkError(error: IOException): String = when (error) {
        is UnknownHostException,
        is ConnectException,
        is NoRouteToHostException ->
            "No internet connection. Please check your network and try again."
        is SocketTimeoutException ->
            "The request timed out. Please check your connection and try again."
        is SSLException ->
            "Secure connection failed. Please check your device date/time and network."
        else ->
            "Network error while contacting Gemini. Please check your connection and try again."
    }

    private fun mapHttpError(code: Int, body: String): String {
        val (apiStatus, apiMessage) = extractApiError(body)
        val isInvalidKey = apiStatus.equals("API_KEY_INVALID", ignoreCase = true) ||
            apiMessage.contains("api key", ignoreCase = true) ||
            body.contains("API_KEY_INVALID", ignoreCase = true)

        return when {
            isInvalidKey && code in listOf(400, 401, 403) ->
                "Invalid Gemini API key. Check GEMINI_API_KEY in local.properties and rebuild the app."
            code == 401 || code == 403 ->
                "Access denied by Gemini API ($code). Check that your API key is valid and enabled."
            code == 404 ->
                "Gemini model '$MODEL_NAME' was not found or is unavailable for your API key."
            code == 429 ->
                "Gemini API rate limit or quota exceeded. Please wait a moment and try again."
            code in 500..599 ->
                "Gemini service is temporarily unavailable ($code). Please try again shortly."
            apiMessage.isNotBlank() ->
                "Analysis failed ($code): ${apiMessage.take(180)}"
            else ->
                "Analysis failed (HTTP $code). Please try again."
        }
    }

    private fun extractApiError(body: String): Pair<String, String> {
        if (body.isBlank()) return "" to ""
        return try {
            val errorObj = JSONObject(body).optJSONObject("error") ?: return "" to ""
            val message = errorObj.optString("message").trim()
            var status = errorObj.optString("status").trim()
            val details = errorObj.optJSONArray("details")
            if (details != null) {
                for (i in 0 until details.length()) {
                    val reason = details.optJSONObject(i)?.optString("reason").orEmpty().trim()
                    if (reason == "API_KEY_INVALID") {
                        status = reason
                        break
                    }
                }
            }
            status to message
        } catch (_: JSONException) {
            "" to ""
        }
    }

    companion object {
        const val MODEL_NAME = "gemini-3.8-flash"
        private const val BASE_URL = "https://generativelanguage.googleapis.com/v1beta/models"

        val modelDisplayName: String
            get() = MODEL_NAME.replace('-', ' ').uppercase(Locale.US)

        val modelShortDisplayName: String
            get() = MODEL_NAME.removeSuffix("-flash").replace('-', ' ').uppercase(Locale.US)
    }
}
