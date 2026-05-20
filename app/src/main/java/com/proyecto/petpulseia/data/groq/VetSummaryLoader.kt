package com.proyecto.petpulseia.data.groq

import com.proyecto.petpulseia.data.AgendaEvent
import com.proyecto.petpulseia.data.DailyLog
import com.proyecto.petpulseia.data.PetProfile
import com.proyecto.petpulseia.data.ai.VetSummaryContent

object VetSummaryLoader {

    suspend fun load(
        pet: PetProfile,
        recentLogs: List<DailyLog>,
        upcomingEvents: List<AgendaEvent>
    ): VetSummaryContent {
        val local = VetSummaryLocalEngine.build(pet, recentLogs)
        if (!GroqConfig.isConfigured()) return local

        val groq = GroqWellnessService.getInstance()
            .generateVetSummary(pet, recentLogs, upcomingEvents)
        return groq.getOrElse { local }
    }
}
