package com.proyecto.petpulseia.data.groq

import com.proyecto.petpulseia.data.DailyLog
import com.proyecto.petpulseia.data.PetProfile
import com.proyecto.petpulseia.data.ai.WalkActivityAnalysis

object WalkActivityAnalysisLoader {

    suspend fun load(pet: PetProfile, logs: List<DailyLog>): WalkActivityAnalysis {
        val recent = logs.sortedByDescending { it.date }.take(21)
        val local = WalkActivityLocalEngine.build(pet, recent)
        if (!GroqConfig.isConfigured()) return local

        return GroqWellnessService.getInstance()
            .generateWalkActivityAnalysis(pet, recent)
            .getOrElse { local }
    }
}
