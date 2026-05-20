package com.proyecto.petpulseia.data

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

object PetContextHelper {

    private val birthFormats = listOf(
        SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()),
        SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
    )

    fun formatAge(birthDateStr: String): String {
        val date = parseBirthDate(birthDateStr) ?: return "edad no registrada"
        val diffMs = Calendar.getInstance().timeInMillis - date.time
        if (diffMs < 0) return "edad no registrada"
        val diffYears = (diffMs / (365.25 * 24 * 60 * 60 * 1000)).toLong()
        val remainingMs = diffMs % (365.25 * 24 * 60 * 60 * 1000).toLong()
        val diffMonths = (remainingMs / (30.4 * 24 * 60 * 60 * 1000)).toLong()
        return when {
            diffYears > 0 -> "$diffYears ${if (diffYears == 1L) "año" else "años"}"
            diffMonths > 0 -> "$diffMonths ${if (diffMonths == 1L) "mes" else "meses"}"
            else -> "menos de 1 mes"
        }
    }

    fun ageYearsApprox(birthDateStr: String): Float? {
        val date = parseBirthDate(birthDateStr) ?: return null
        val diffMs = Calendar.getInstance().timeInMillis - date.time
        if (diffMs < 0) return null
        return (diffMs / (365.25 * 24 * 60 * 60 * 1000)).toFloat()
    }

    private fun parseBirthDate(birthDateStr: String): java.util.Date? {
        for (fmt in birthFormats) {
            try {
                val d = fmt.parse(birthDateStr.trim())
                if (d != null) return d
            } catch (_: Exception) {
            }
        }
        return null
    }

    fun buildRichPetSummary(
        pet: PetProfile,
        recentLogs: List<DailyLog> = emptyList()
    ): String {
        val age = formatAge(pet.birthDate)
        val vaccines = if (pet.completedVaccines.isEmpty()) {
            "ninguna registrada"
        } else {
            pet.completedVaccines.joinToString()
        }
        val meds = if (pet.medications.isEmpty()) {
            "ninguna activa"
        } else {
            pet.medications.filter { it.active }.joinToString { "${it.name} (${it.dose})" }
        }
        val weightTrend = if (pet.weightHistory.size >= 2) {
            val last = pet.weightHistory.last().weight
            val prev = pet.weightHistory[pet.weightHistory.size - 2].weight
            val diff = last - prev
            val sign = if (diff >= 0) "+" else ""
            "último peso ${last}kg ($sign${"%.1f".format(Locale.US, diff)} kg vs anterior)"
        } else {
            pet.weight?.let { "peso actual ${it}kg" } ?: "peso no registrado"
        }
        val logSummary = if (recentLogs.isEmpty()) {
            "sin bitácoras recientes"
        } else {
            recentLogs.takeLast(7).joinToString("; ") { log ->
                val walkPart = log.walkSteps?.let { steps ->
                    ", podómetro ~$steps pasos" +
                        (log.walkDurationSeconds?.let { s -> " (${com.proyecto.petpulseia.walks.formatWalkDuration(s)})" } ?: "")
                } ?: ""
                "${log.date}: ánimo ${log.mood}, apetito ${log.appetite}, actividad ${log.activity}$walkPart" +
                    (log.notes.takeIf { it.isNotBlank() }?.let { ", nota: $it" } ?: "")
            }
        }
        val walkClinical = DailyWalkInsights.formatForMedicalContext(pet, recentLogs)
        return """
            nombre=${pet.name}, especie=${pet.species}, raza=${pet.breed}, edad=$age, sexo=${pet.gender}
            peso=$weightTrend, sangre=${pet.bloodType ?: "S/R"}, veterinario=${pet.vetName ?: "no registrado"}
            vacunas=$vaccines, medicación activa=$meds
            bitácora reciente: $logSummary
            actividad_podómetro: $walkClinical
        """.trimIndent().replace("\n", " ")
    }
}
