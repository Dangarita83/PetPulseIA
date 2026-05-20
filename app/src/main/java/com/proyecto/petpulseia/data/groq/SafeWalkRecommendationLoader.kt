package com.proyecto.petpulseia.data.groq

import com.proyecto.petpulseia.data.PetProfile
import com.proyecto.petpulseia.data.WeatherInfo
import com.proyecto.petpulseia.data.ai.SafeWalkRecommendation

object SafeWalkRecommendationLoader {

    suspend fun load(
        pet: PetProfile?,
        weather: WeatherInfo,
        heatRisk: String
    ): SafeWalkRecommendation {
        val local = SafeWalkLocalEngine.build(pet, weather, heatRisk)
        if (pet != null && GroqConfig.isConfigured()) {
            val groq = GroqWellnessService.getInstance()
                .generateSafeWalkRecommendation(pet, weather, heatRisk)
            if (groq.isSuccess) {
                return groq.getOrThrow()
            }
        }
        return local
    }
}
