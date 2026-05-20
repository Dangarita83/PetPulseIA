package com.proyecto.petpulseia.data.groq

import com.proyecto.petpulseia.data.DailyLog
import com.proyecto.petpulseia.data.PetProfile
import com.proyecto.petpulseia.data.ai.WeeklyPlanContent

object WeeklyPlanLoader {

    fun local(pet: PetProfile): WeeklyPlanContent {
        val isDog = pet.species.lowercase().contains("perro")
        val items = if (isDog) {
            listOf(
                "2 paseos de olfateo de 15 min",
                "Revisar peso en expediente Médico",
                "1 juego mental con premios",
                "Registrar bitácora 4 días"
            )
        } else {
            listOf(
                "Sesión de juego con pluma 10 min",
                "Revisar peso y agua fresca",
                "Rascador o rueda de ejercicio",
                "Bitácora de ánimo 4 días"
            )
        }
        return WeeklyPlanContent(
            title = "Plan de la semana para ${pet.name}",
            items = items,
            tip = "Ajusta según clima y energía de ${pet.name}.",
            poweredByGroq = false
        )
    }

    suspend fun load(pet: PetProfile, weekLogs: List<DailyLog>): WeeklyPlanContent {
        val local = local(pet)
        if (!GroqConfig.isConfigured()) return local
        val groq = GroqWellnessService.getInstance().generateWeeklyPlan(pet, weekLogs)
        return groq.getOrElse { local }
    }
}
