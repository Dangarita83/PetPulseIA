package com.proyecto.petpulseia.data

import com.proyecto.petpulseia.walks.formatWalkDuration
import kotlinx.serialization.Serializable
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

@Serializable
data class DayWalkRecord(
    val date: String,
    val dateLabel: String,
    val steps: Int,
    val durationSeconds: Long
)

data class DailyWalkSummary(
    val todaySteps: Int,
    val todayDurationSeconds: Long,
    val last7Days: List<DayWalkRecord>,
    val weekTotalSteps: Int,
    val weekAverageSteps: Int,
    val daysWithWalk: Int,
    val trendVsPriorWeek: String,
    val suggestedDailyTarget: Int
)

data class WalkMedicalInsight(
    val activityLevel: String,
    val trendLabel: String,
    val diagnosticNotes: List<String>,
    val vetPriorityHint: String?,
    val recommendedAction: String
)

object DailyWalkInsights {

    private val isoDate = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
    private val displayDate = SimpleDateFormat("EEE d MMM", Locale.forLanguageTag("es-CO"))

    fun extractWalkLogs(logs: List<DailyLog>): List<DayWalkRecord> {
        return logs
            .filter { (it.walkSteps ?: 0) > 0 }
            .sortedByDescending { it.date }
            .map { log ->
                DayWalkRecord(
                    date = log.date,
                    dateLabel = formatDateLabel(log.date),
                    steps = log.walkSteps ?: 0,
                    durationSeconds = log.walkDurationSeconds ?: 0L
                )
            }
    }

    fun buildSummary(pet: PetProfile, logs: List<DailyLog>): DailyWalkSummary {
        val today = isoDate.format(Calendar.getInstance().time)
        val todayLog = logs.find { it.date == today }
        val walkLogs = extractWalkLogs(logs)
        val last7 = walksInLastDays(walkLogs, 7)
        val prior7 = walksInLastDays(walkLogs, 14).filter { prior ->
            last7.none { it.date == prior.date }
        }

        val weekTotal = last7.sumOf { it.steps }
        val weekAvg = if (last7.isNotEmpty()) weekTotal / last7.size else 0
        val priorAvg = if (prior7.isNotEmpty()) prior7.sumOf { it.steps } / prior7.size else weekAvg

        val trend = when {
            last7.isEmpty() -> "Sin paseos registrados esta semana"
            prior7.isEmpty() -> "Primera semana con datos de podómetro"
            weekAvg > priorAvg * 1.15 -> "Sube respecto a la semana anterior (↑)"
            weekAvg < priorAvg * 0.85 -> "Baja respecto a la semana anterior (↓)"
            else -> "Estable respecto a la semana anterior"
        }

        return DailyWalkSummary(
            todaySteps = todayLog?.walkSteps ?: 0,
            todayDurationSeconds = todayLog?.walkDurationSeconds ?: 0L,
            last7Days = last7.sortedBy { it.date },
            weekTotalSteps = weekTotal,
            weekAverageSteps = weekAvg,
            daysWithWalk = last7.size,
            trendVsPriorWeek = trend,
            suggestedDailyTarget = suggestedTargetSteps(pet)
        )
    }

    fun medicalInsight(pet: PetProfile, logs: List<DailyLog>): WalkMedicalInsight {
        val summary = buildSummary(pet, logs)
        val recent = logs.sortedByDescending { it.date }.take(7)
        val lowAppetiteDays = recent.count {
            it.appetite.contains(WellnessLabels.APPETITE_ABSENT, true) ||
                it.appetite.contains("reducid", true)
        }
        val lowMoodDays = recent.count {
            it.mood.contains("Enfermo", true) || it.mood.contains("Triste", true) ||
                it.mood.contains("Decaído", true)
        }

        val target = summary.suggestedDailyTarget
        val today = summary.todaySteps
        val avg = summary.weekAverageSteps

        val activityLevel = when {
            summary.daysWithWalk == 0 -> "Sin datos de movimiento"
            avg >= target -> "Adecuado para su perfil"
            avg >= target * 0.6 -> "Moderado (por debajo del objetivo)"
            else -> "Bajo (posible sedentarismo)"
        }

        val notes = buildList {
            add("Objetivo orientativo: ~$target pasos/día (${pet.species}, ${PetContextHelper.formatAge(pet.birthDate)}).")
            if (summary.daysWithWalk > 0) {
                add("Promedio 7 días: ~$avg pasos en ${summary.daysWithWalk} día(s) con paseo registrado.")
                add("Total semanal: ${summary.weekTotalSteps} pasos (podómetro del teléfono).")
            } else {
                add("No hay paseos con podómetro en los últimos 7 días. Usa Paseos Seguros → Iniciar paseo.")
            }
            if (today > 0) {
                add("Hoy: ~$today pasos en ${formatWalkDuration(summary.todayDurationSeconds)}.")
            }
            if (lowAppetiteDays >= 2 && avg < target * 0.6) {
                add("⚠ Coincide apetito reducido y poca actividad: valorar revisión veterinaria.")
            }
            if (lowMoodDays >= 2 && avg < target * 0.5) {
                add("⚠ Ánimo bajo junto con pocos pasos: vigilar energía y hidratación.")
            }
            if (pet.weight != null && pet.weight > 30f && avg < target * 0.5 && pet.species.lowercase() != "gato") {
                add("⚠ Peso elevado con baja actividad: el veterinario puede recomendar plan de ejercicio gradual.")
            }
        }

        val vetHint = when {
            lowAppetiteDays >= 2 && avg < target * 0.5 -> "MEDIO"
            lowMoodDays >= 2 && avg < target * 0.4 -> "MEDIO"
            summary.daysWithWalk == 0 && recent.isNotEmpty() -> "BAJO"
            else -> null
        }

        val action = when {
            summary.daysWithWalk == 0 ->
                "Registra al menos un paseo diario con el podómetro para alimentar el expediente médico."
            avg < target * 0.6 ->
                "Intenta 2 paseos cortos al día (mañana y tarde) caminando junto a ${pet.name}."
            else ->
                "Mantén la rutina actual y revisa el resumen semanal en cada control veterinario."
        }

        return WalkMedicalInsight(
            activityLevel = activityLevel,
            trendLabel = summary.trendVsPriorWeek,
            diagnosticNotes = notes,
            vetPriorityHint = vetHint,
            recommendedAction = action
        )
    }

    fun formatForMedicalContext(pet: PetProfile, logs: List<DailyLog>): String {
        val summary = buildSummary(pet, logs)
        val insight = medicalInsight(pet, logs)
        val days = summary.last7Days.joinToString("; ") { d ->
            "${d.date}: ~${d.steps} pasos (${formatWalkDuration(d.durationSeconds)})"
        }.ifBlank { "sin registros" }
        return """
            podómetro_7días: $days
            pasos_hoy=${summary.todaySteps}, promedio_7d=${summary.weekAverageSteps}, objetivo=${summary.suggestedDailyTarget}
            actividad_clínica=${insight.activityLevel}; tendencia=${insight.trendLabel}
            notas_clínicas=${insight.diagnosticNotes.joinToString(" | ")}
        """.trimIndent().replace("\n", " ")
    }

    private fun suggestedTargetSteps(pet: PetProfile): Int {
        val isCat = pet.species.lowercase().contains("gato")
        val ageYears = PetContextHelper.ageYearsApprox(pet.birthDate)
        return when {
            isCat -> when {
                ageYears != null && ageYears < 1f -> 2500
                ageYears != null && ageYears > 10f -> 2000
                else -> 3000
            }
            ageYears != null && ageYears < 1f -> 4000
            ageYears != null && ageYears > 8f -> 3500
            else -> 5500
        }
    }

    private fun walksInLastDays(walkLogs: List<DayWalkRecord>, days: Int): List<DayWalkRecord> {
        val cal = Calendar.getInstance()
        cal.add(Calendar.DAY_OF_YEAR, -(days - 1).coerceAtLeast(0))
        val startStr = isoDate.format(cal.time)
        return walkLogs.filter { it.date >= startStr }
    }

    private fun formatDateLabel(iso: String): String {
        return try {
            val d = isoDate.parse(iso)
            if (d != null) displayDate.format(d) else iso
        } catch (_: Exception) {
            iso
        }
    }
}
