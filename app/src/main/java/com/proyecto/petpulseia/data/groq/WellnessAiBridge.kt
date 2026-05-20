package com.proyecto.petpulseia.data.groq

import com.proyecto.petpulseia.data.AgendaEvent
import com.proyecto.petpulseia.data.DailyLog
import com.proyecto.petpulseia.data.PetProfile
import com.proyecto.petpulseia.data.WellnessInsightsEngine
import com.proyecto.petpulseia.data.ai.AgendaAiBundle
import java.util.Calendar

object WellnessAiBridge {

    suspend fun loadAgendaInsights(
        pet: PetProfile,
        selectedDate: String,
        dayLog: DailyLog?,
        dayEvents: List<AgendaEvent>,
        weekLogs: List<DailyLog>,
        weekEvents: List<AgendaEvent>,
        reference: Calendar
    ): AgendaAiBundle {
        if (GroqConfig.isConfigured()) {
            val groqResult = GroqWellnessService.getInstance().fetchAgendaInsights(
                pet = pet,
                selectedDate = selectedDate,
                dayLog = dayLog,
                weekLogs = weekLogs,
                dayEvents = dayEvents,
                weekEvents = weekEvents,
                reference = reference
            )
            if (groqResult.isSuccess) {
                return groqResult.getOrThrow()
            }
        }
        return localBundle(pet, dayLog, dayEvents, weekLogs, weekEvents, reference)
    }

    fun localBundle(
        pet: PetProfile,
        dayLog: DailyLog?,
        dayEvents: List<AgendaEvent>,
        weekLogs: List<DailyLog>,
        weekEvents: List<AgendaEvent>,
        reference: Calendar
    ): AgendaAiBundle = AgendaAiBundle(
        dailyInsight = WellnessInsightsEngine.generateDailyInsight(pet, dayLog, dayEvents, weekLogs),
        weeklyReport = WellnessInsightsEngine.generateWeeklyReport(pet, weekLogs, weekEvents, reference),
        preventiveInsights = WellnessInsightsEngine.generatePreventiveInsights(pet, dayLog, weekLogs, reference),
        poweredByGroq = false
    )
}
