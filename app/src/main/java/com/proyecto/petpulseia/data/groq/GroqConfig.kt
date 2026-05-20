package com.proyecto.petpulseia.data.groq

import com.proyecto.petpulseia.BuildConfig

object GroqConfig {
    const val API_URL = "https://api.groq.com/openai/v1/chat/completions"

    val MODEL_FALLBACKS = listOf(
        "llama-3.3-70b-versatile",
        "llama-3.1-8b-instant",
        "mixtral-8x7b-32768"
    )

    fun apiKey(): String = BuildConfig.GROQ_API_KEY.trim()

    fun isConfigured(): Boolean = apiKey().isNotEmpty()
}
