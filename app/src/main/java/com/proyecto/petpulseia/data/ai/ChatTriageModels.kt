package com.proyecto.petpulseia.data.ai

import kotlinx.serialization.Serializable

@Serializable
data class ChatTriageAiDto(
    val urgencyLevel: String,
    val analysis: String,
    val homeCare: List<String>,
    val whenToSeeVet: String,
    val disclaimer: String
)

data class ChatTriageResult(
    val urgencyLevel: String,
    val displayText: String
) {
    companion object {
        fun fromDto(dto: ChatTriageAiDto, petName: String, breed: String, age: String): ChatTriageResult {
            val level = dto.urgencyLevel.uppercase().let {
                when {
                    it.contains("ALTO") -> "ALTO"
                    it.contains("MEDIO") -> "MEDIO"
                    else -> "BAJO"
                }
            }
            val emoji = when (level) {
                "ALTO" -> "🚨"
                "MEDIO" -> "⚠️"
                else -> "✅"
            }
            val home = dto.homeCare.mapIndexed { i, s -> "${i + 1}. $s" }.joinToString("\n")
            val text = buildString {
                appendLine("🩺 Triaje — $petName ($breed, $age)")
                appendLine("$emoji Nivel: $level")
                appendLine()
                appendLine(dto.analysis.trim())
                appendLine()
                appendLine("🏠 En casa:")
                appendLine(home)
                appendLine()
                appendLine("🏥 Veterinario:")
                appendLine(dto.whenToSeeVet.trim())
                appendLine()
                appendLine("⚕️ ${dto.disclaimer.trim()}")
            }
            return ChatTriageResult(level, text.trim())
        }
    }
}
