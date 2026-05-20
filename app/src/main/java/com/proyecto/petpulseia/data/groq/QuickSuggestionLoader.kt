package com.proyecto.petpulseia.data.groq

import com.proyecto.petpulseia.data.DailyLog
import com.proyecto.petpulseia.data.PetProfile
import com.proyecto.petpulseia.data.ai.AiBreedGuard
import com.proyecto.petpulseia.data.ai.QuickSuggestionResult
import com.proyecto.petpulseia.ui.main.BreedSuggestions

object QuickSuggestionLoader {

    suspend fun load(
        pet: PetProfile,
        category: String,
        recentLogs: List<DailyLog>
    ): QuickSuggestionResult {
        val local = QuickSuggestionResult(
            content = BreedSuggestions.getSuggestion(pet.species, pet.breed, pet.name, category),
            poweredByGroq = false
        )
        if (!GroqConfig.isConfigured()) return local

        val groq = GroqWellnessService.getInstance()
            .generateQuickSuggestion(pet, category, recentLogs)
        return groq.fold(
            onSuccess = { result ->
                if (AiBreedGuard.quickSuggestionLooksWrongBreed(result.content, pet.breed)) {
                    local.copy(poweredByGroq = false)
                } else {
                    result
                }
            },
            onFailure = { local },
        )
    }
}
