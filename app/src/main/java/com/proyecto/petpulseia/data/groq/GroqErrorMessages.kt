package com.proyecto.petpulseia.data.groq

object GroqErrorMessages {

    fun toShortUserMessage(raw: String?): String {
        val message = raw.orEmpty()
        return when {
            message.contains("rate_limit", ignoreCase = true) ||
                message.contains("429", ignoreCase = true) ->
                "Límite de peticiones de Groq alcanzado. Espera un minuto e inténtalo de nuevo."

            message.contains("invalid_api_key", ignoreCase = true) ||
                message.contains("401", ignoreCase = true) ->
                "API key de Groq inválida. Crea una en console.groq.com/keys"

            message.contains("insufficient", ignoreCase = true) ||
                message.contains("quota", ignoreCase = true) ->
                "Cuota de Groq agotada. Revisa tu cuenta en console.groq.com"

            else -> message.lineSequence().firstOrNull()?.take(100) ?: "Error de conexión con Groq"
        }
    }
}
