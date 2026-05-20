package com.proyecto.petpulseia.data.groq

import com.proyecto.petpulseia.data.DailyLog
import com.proyecto.petpulseia.data.DailyWalkInsights
import com.proyecto.petpulseia.data.MedicalTimelineHelper
import com.proyecto.petpulseia.data.PetContextHelper
import com.proyecto.petpulseia.data.PetProfile
import com.proyecto.petpulseia.data.ai.VetSummaryContent
import com.proyecto.petpulseia.data.WellnessLabels

object VetSummaryLocalEngine {

    fun build(pet: PetProfile, recentLogs: List<DailyLog>): VetSummaryContent {
        val concernDays = MedicalTimelineHelper.consecutiveConcernDays(recentLogs)
        val poorAppetite = recentLogs.count {
            it.appetite.contains(WellnessLabels.APPETITE_ABSENT, ignoreCase = true) ||
                it.appetite.contains("reducid", ignoreCase = true)
        }
        val walkInsight = DailyWalkInsights.medicalInsight(pet, recentLogs)
        val priority = when {
            concernDays >= 3 || poorAppetite >= 3 -> "ALTO"
            concernDays >= 1 || poorAppetite >= 1 -> "MEDIO"
            walkInsight.vetPriorityHint == "MEDIO" -> "MEDIO"
            else -> "BAJO"
        }
        val age = PetContextHelper.formatAge(pet.birthDate)
        return VetSummaryContent(
            headline = "Resumen para tu veterinario",
            summary = "${pet.name} ($age, ${pet.breed}) tiene ${recentLogs.size} registros recientes en bitácora. " +
                if (concernDays > 0) {
                    "Se detectaron $concernDays día(s) con signos de alerta (ánimo bajo o apetito reducido)."
                } else {
                    "El patrón general de ánimo y apetito se ve estable en los últimos días registrados."
                },
            keyFindings = buildList {
                add("Peso actual: ${pet.weight ?: "no registrado"} kg")
                add("Vacunas registradas: ${pet.completedVaccines.size}")
                if (pet.medications.any { it.active }) {
                    add("Medicación activa: ${pet.medications.filter { it.active }.joinToString { it.name }}")
                }
                if (recentLogs.isNotEmpty()) {
                    val last = recentLogs.maxByOrNull { it.date }
                    if (last != null) {
                        add("Última bitácora (${last.date}): ${last.mood}, apetito ${last.appetite}")
                    }
                }
                add("Actividad (podómetro): ${walkInsight.activityLevel}")
                val walkSummary = DailyWalkInsights.buildSummary(pet, recentLogs)
                if (walkSummary.daysWithWalk > 0) {
                    add("Promedio ~${walkSummary.weekAverageSteps} pasos/día (${walkSummary.daysWithWalk} días con paseo)")
                } else {
                    add("Sin paseos registrados con podómetro en la última semana")
                }
                walkInsight.diagnosticNotes.take(2).forEach { add(it) }
            },
            questionsForVet = listOf(
                "¿Debo ajustar la dieta según su peso y edad?",
                "¿Hay vacunas o desparasitación pendientes según su historial?"
            ),
            priorityLevel = priority,
            poweredByGroq = false
        )
    }
}
