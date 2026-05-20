package com.proyecto.petpulseia.data.ai

import com.proyecto.petpulseia.data.DailyHealthInsight
import com.proyecto.petpulseia.data.PreventiveInsight
import com.proyecto.petpulseia.data.WeeklyWellnessReport
import kotlinx.serialization.Serializable

@Serializable
data class AgendaAiPayload(
    val dailyInsight: AgendaDailyInsightDto,
    val weeklyReport: AgendaWeeklyReportDto,
    val preventiveInsights: List<AgendaPreventiveDto>
)

@Serializable
data class AgendaDailyInsightDto(
    val riskLevel: String,
    val title: String,
    val message: String,
    val recommendations: List<String>
)

@Serializable
data class AgendaWeeklyReportDto(
    val periodLabel: String,
    val registrationRate: String,
    val summary: String,
    val metrics: List<AgendaMetricDto>,
    val clinicalNotes: List<String>,
    val priorityAction: String? = null
)

@Serializable
data class AgendaMetricDto(
    val label: String,
    val value: String
)

@Serializable
data class AgendaPreventiveDto(
    val title: String,
    val description: String
)

data class AgendaAiBundle(
    val dailyInsight: DailyHealthInsight,
    val weeklyReport: WeeklyWellnessReport,
    val preventiveInsights: List<PreventiveInsight>,
    val poweredByGroq: Boolean
)

fun AgendaAiPayload.toBundle(): AgendaAiBundle = AgendaAiBundle(
    dailyInsight = DailyHealthInsight(
        riskLevel = dailyInsight.riskLevel,
        title = dailyInsight.title,
        message = dailyInsight.message,
        recommendations = dailyInsight.recommendations.take(3)
    ),
    weeklyReport = WeeklyWellnessReport(
        periodLabel = weeklyReport.periodLabel,
        registrationRate = weeklyReport.registrationRate,
        summary = weeklyReport.summary,
        metrics = weeklyReport.metrics.map { it.label to it.value },
        clinicalNotes = weeklyReport.clinicalNotes,
        priorityAction = weeklyReport.priorityAction
    ),
    preventiveInsights = preventiveInsights.map {
        PreventiveInsight(
            title = it.title,
            description = it.description,
            relevanceScore = 80
        )
    }.take(4),
    poweredByGroq = true
)
