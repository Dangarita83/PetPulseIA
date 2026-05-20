package com.proyecto.petpulseia.data.groq

import com.proyecto.petpulseia.data.DailyLog
import com.proyecto.petpulseia.data.DailyWalkInsights
import com.proyecto.petpulseia.data.PetProfile
import com.proyecto.petpulseia.data.ai.WalkActivityAnalysis

object WalkActivityLocalEngine {

    fun build(pet: PetProfile, logs: List<DailyLog>): WalkActivityAnalysis {
        val summary = DailyWalkInsights.buildSummary(pet, logs)
        val insight = DailyWalkInsights.medicalInsight(pet, logs)

        val tips = buildList {
            add(insight.recommendedAction)
            if (summary.todaySteps < summary.suggestedDailyTarget / 2) {
                add("Hoy lleva pocos pasos: un paseo corto al atardecer puede ayudar sin forzar.")
            }
            if (summary.weekAverageSteps >= summary.suggestedDailyTarget) {
                add("Buen ritmo semanal; alterna paseos de olfateo con caminata tranquila.")
            }
            add("Registra cada paseo con el podómetro para que el veterinario vea la tendencia real.")
        }.distinct().take(4)

        val concern = insight.vetPriorityHint ?: when {
            insight.activityLevel.contains("Bajo") -> "MEDIO"
            else -> "BAJO"
        }

        return WalkActivityAnalysis(
            headline = "Actividad de ${pet.name}",
            analysis = "${insight.activityLevel}. ${insight.trendLabel}. " +
                "Los pasos provienen del podómetro del teléfono mientras caminas junto a tu mascota; son orientativos, no un diagnóstico.",
            keyPoints = insight.diagnosticNotes.take(4),
            exerciseTips = tips,
            concernLevel = concern,
            poweredByGroq = false
        )
    }
}
