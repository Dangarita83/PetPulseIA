package com.proyecto.petpulseia.data.groq

import com.proyecto.petpulseia.data.PetProfile
import com.proyecto.petpulseia.data.ai.UrgentCheckResult

object UrgentCheckLoader {

    fun local(symptom: String): UrgentCheckResult = UrgentCheckResult(
        urgencyLevel = "MEDIO",
        headline = "Revisa con calma",
        summary = "Con el síntoma «$symptom», conviene observar 2-4 horas y anotar cambios.",
        actionNow = "Ofrece agua, lugar tranquilo y consulta al veterinario si empeora.",
        poweredByGroq = false
    )

    suspend fun load(
        pet: PetProfile,
        symptom: String,
        extraNotes: String,
        hasPhoto: Boolean
    ): UrgentCheckResult {
        if (!GroqConfig.isConfigured()) return local(symptom)
        val groq = GroqWellnessService.getInstance()
            .generateUrgentCheck(pet, symptom, extraNotes, hasPhoto)
        return groq.getOrElse { local(symptom) }
    }
}
