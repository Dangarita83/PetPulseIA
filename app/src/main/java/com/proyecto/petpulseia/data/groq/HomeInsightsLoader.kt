package com.proyecto.petpulseia.data.groq

import com.proyecto.petpulseia.data.DailyLog
import com.proyecto.petpulseia.data.PetProfile
import com.proyecto.petpulseia.data.ai.AiBreedGuard
import com.proyecto.petpulseia.data.ai.HomeInsightsContent

object HomeInsightsLoader {

    fun ownerNameFromEmail(email: String?): String {
        if (email.isNullOrBlank()) return "amigo"
        val local = email.substringBefore("@").trim()
        val first = local.split(".", "_", "-").firstOrNull() ?: local
        return first.replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() }
    }

    suspend fun load(
        pet: PetProfile,
        ownerName: String,
        weekLogs: List<DailyLog>
    ): HomeInsightsContent {
        val local = HomeInsightsLocalEngine.build(pet, ownerName, weekLogs)
        if (GroqConfig.isConfigured()) {
            val groq = GroqWellnessService.getInstance()
                .generateHomeInsights(pet, ownerName, weekLogs)
            if (groq.isSuccess) {
                val content = groq.getOrThrow()
                val mergedText = buildString {
                    append(content.insightTitle)
                    append('\n')
                    append(content.insightBody)
                    append('\n')
                    append(content.greeting)
                    append('\n')
                    append(content.assistantMessage)
                    append('\n')
                    append(content.suggestions.joinToString("\n"))
                }
                if (AiBreedGuard.responseImpliesWrongGenericBreed(mergedText, pet.breed)) {
                    return local
                }
                val merged = (content.suggestions + local.suggestions).distinct().take(2)
                return content.copy(suggestions = merged)
            }
        }
        return local
    }
}
