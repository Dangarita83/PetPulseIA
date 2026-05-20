package com.proyecto.petpulseia.data

import com.proyecto.petpulseia.data.WellnessLabels
import java.text.SimpleDateFormat
import java.util.Locale

data class MedicalTimelineItem(
    val sortKey: String,
    val dateLabel: String,
    val title: String,
    val subtitle: String,
    val category: String,
    val severity: String? = null
)

object MedicalTimelineHelper {

    private val isoDate = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
    private val displayDate = SimpleDateFormat("d MMM yyyy", Locale("es", "ES"))

    fun build(pet: PetProfile, dailyLogs: List<DailyLog>): List<MedicalTimelineItem> {
        val items = mutableListOf<MedicalTimelineItem>()

        dailyLogs.forEach { log ->
            val severity = when {
                log.mood.contains("Enfermo", ignoreCase = true) ||
                    log.appetite.contains(WellnessLabels.APPETITE_ABSENT, ignoreCase = true) ||
                    (log.temperature != null && log.temperature > 39.5f) -> "ALTO"
                log.appetite.contains("reducid", ignoreCase = true) ||
                    log.sleep?.contains("Anormal", ignoreCase = true) == true -> "MEDIO"
                else -> "BAJO"
            }
            items.add(
                MedicalTimelineItem(
                    sortKey = log.date,
                    dateLabel = formatDateLabel(log.date),
                    title = "Bitácora: ${log.mood}",
                    subtitle = buildString {
                        append("Apetito ${log.appetite}")
                        append(" · Actividad ${log.activity}")
                        log.temperature?.let { append(" · ${it}°C") }
                        log.walkSteps?.let { steps ->
                            append(" · Podómetro ~$steps pasos")
                            log.walkDurationSeconds?.let { sec ->
                                append(" (${com.proyecto.petpulseia.walks.formatWalkDuration(sec)})")
                            }
                        }
                        if (log.notes.isNotBlank()) append("\n${log.notes}")
                    },
                    category = "Bitácora",
                    severity = severity
                )
            )

            log.walkSteps?.takeIf { it > 0 }?.let { steps ->
                val walkSeverity = when {
                    steps < 1500 -> "MEDIO"
                    else -> "BAJO"
                }
                items.add(
                    MedicalTimelineItem(
                        sortKey = "${log.date}_walk",
                        dateLabel = formatDateLabel(log.date),
                        title = "Paseo (podómetro)",
                        subtitle = "~$steps pasos estimados" +
                            (log.walkDurationSeconds?.let {
                                " · ${com.proyecto.petpulseia.walks.formatWalkDuration(it)}"
                            } ?: ""),
                        category = "Actividad",
                        severity = walkSeverity
                    )
                )
            }
        }

        pet.medicalHistory.forEach { record ->
            items.add(
                MedicalTimelineItem(
                    sortKey = record.date,
                    dateLabel = record.date,
                    title = record.recordType,
                    subtitle = record.description,
                    category = "Clínico",
                    severity = null
                )
            )
        }

        pet.weightHistory.forEach { entry ->
            items.add(
                MedicalTimelineItem(
                    sortKey = entry.date,
                    dateLabel = entry.date,
                    title = "Control de peso",
                    subtitle = "${entry.weight} kg",
                    category = "Peso",
                    severity = null
                )
            )
        }

        return items.sortedByDescending { it.sortKey }
    }

    fun consecutiveConcernDays(logs: List<DailyLog>): Int {
        val sorted = logs.sortedByDescending { it.date }
        var count = 0
        for (log in sorted) {
            val concern = log.mood.contains("Enfermo", ignoreCase = true) ||
                log.mood.contains("Triste", ignoreCase = true) ||
                log.appetite.contains(WellnessLabels.APPETITE_ABSENT, ignoreCase = true) ||
                log.appetite.contains("reducid", ignoreCase = true)
            if (concern) count++ else break
        }
        return count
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
