package com.proyecto.petpulseia.data.groq

import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL

object GroqClient {

    private const val TAG = "PetPulseGroq"

    suspend fun chat(
        userPrompt: String,
        systemPrompt: String? = null,
        jsonMode: Boolean = false
    ): Result<String> = withContext(Dispatchers.IO) {
        if (!GroqConfig.isConfigured()) {
            return@withContext Result.failure(IllegalStateException("Groq API key no configurada"))
        }

        var lastError: Exception? = null
        for (model in GroqConfig.MODEL_FALLBACKS) {
            val result = callModel(model, userPrompt, systemPrompt, jsonMode)
            if (result.isSuccess) return@withContext result
            lastError = result.exceptionOrNull() as? Exception
            Log.w(TAG, "Modelo $model falló: ${lastError?.message}")
        }
        Result.failure(lastError ?: IllegalStateException("Todos los modelos Groq fallaron"))
    }

    private fun callModel(
        model: String,
        userPrompt: String,
        systemPrompt: String?,
        jsonMode: Boolean
    ): Result<String> {
        return try {
            val connection = (URL(GroqConfig.API_URL).openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 25_000
                readTimeout = 60_000
                doOutput = true
                setRequestProperty("Content-Type", "application/json; charset=UTF-8")
                setRequestProperty("Authorization", "Bearer ${GroqConfig.apiKey()}")
            }

            val messages = JSONArray()
            if (!systemPrompt.isNullOrBlank()) {
                messages.put(JSONObject().put("role", "system").put("content", systemPrompt))
            }
            messages.put(JSONObject().put("role", "user").put("content", userPrompt))

            val body = JSONObject().apply {
                put("model", model)
                put("messages", messages)
                put("temperature", if (jsonMode) 0.35 else 0.45)
                put("max_tokens", if (jsonMode) 2048 else 1024)
                if (jsonMode) {
                    put("response_format", JSONObject().put("type", "json_object"))
                }
            }

            connection.outputStream.use {
                it.write(body.toString().toByteArray(Charsets.UTF_8))
            }

            val code = connection.responseCode
            val stream = if (code in 200..299) connection.inputStream else connection.errorStream
            val responseText = BufferedReader(InputStreamReader(stream)).use { it.readText() }

            if (code !in 200..299) {
                return Result.failure(IllegalStateException(parseErrorMessage(responseText, code)))
            }

            val content = JSONObject(responseText)
                .optJSONArray("choices")
                ?.optJSONObject(0)
                ?.optJSONObject("message")
                ?.optString("content")
                ?.trim()
                .orEmpty()

            if (content.isEmpty()) {
                Result.failure(IllegalStateException("Respuesta vacía de Groq ($model)"))
            } else {
                Result.success(content)
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun parseErrorMessage(responseText: String, code: Int): String {
        return try {
            val err = JSONObject(responseText).optJSONObject("error")?.optString("message")
            err ?: "HTTP $code"
        } catch (_: Exception) {
            "HTTP $code: ${responseText.take(200)}"
        }
    }
}
