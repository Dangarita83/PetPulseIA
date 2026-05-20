package com.proyecto.petpulseia.data

import com.proyecto.petpulseia.data.WellnessLabels

object WeekComparisonEngine {

    data class WeekComparison(
        val summary: String,
        val highlights: List<String>
    )

    fun compare(petName: String, logs: List<DailyLog>): WeekComparison {
        val sorted = logs.sortedByDescending { it.date }
        val thisWeek = sorted.take(7)
        val lastWeek = sorted.drop(7).take(7)

        if (thisWeek.isEmpty() && lastWeek.isEmpty()) {
            return WeekComparison(
                summary = "Registra la bitácora unos días para comparar semanas.",
                highlights = emptyList()
            )
        }
        if (lastWeek.isEmpty()) {
            return WeekComparison(
                summary = "Primera semana con registros de $petName. ¡Sigue anotando para ver tendencias!",
                highlights = listOf("${thisWeek.size} días registrados esta semana")
            )
        }

        val moodGood = setOf("Genial", "Bien")
        val thisMood = thisWeek.count { moodGood.any { g -> it.mood.contains(g, true) } }
        val lastMood = lastWeek.count { moodGood.any { g -> it.mood.contains(g, true) } }

        val thisAppetiteOk = thisWeek.count {
            !it.appetite.contains(WellnessLabels.APPETITE_ABSENT, true) &&
                !it.appetite.contains("reducid", true)
        }
        val lastAppetiteOk = lastWeek.count {
            !it.appetite.contains(WellnessLabels.APPETITE_ABSENT, true) &&
                !it.appetite.contains("reducid", true)
        }

        val thisSleepOk = thisWeek.count { it.sleep?.contains("Normal", true) == true }
        val lastSleepOk = lastWeek.count { it.sleep?.contains("Normal", true) == true }

        val thisActive = thisWeek.count {
            it.activity.contains("Activo", true) || it.activity.contains("Moderado", true)
        }
        val lastActive = lastWeek.count {
            it.activity.contains("Activo", true) || it.activity.contains("Moderado", true)
        }

        val parts = mutableListOf<String>()
        when {
            thisMood > lastMood -> parts.add("ánimo mejor")
            thisMood < lastMood -> parts.add("ánimo más bajo")
        }
        when {
            thisAppetiteOk > lastAppetiteOk -> parts.add("come mejor")
            thisAppetiteOk < lastAppetiteOk -> parts.add("come menos")
        }
        when {
            thisSleepOk > lastSleepOk -> parts.add("duerme mejor")
            thisSleepOk < lastSleepOk -> parts.add("duerme peor")
        }
        when {
            thisActive > lastActive -> parts.add("más activo")
            thisActive < lastActive -> parts.add("menos activo")
        }

        val summary = if (parts.isEmpty()) {
            "Esta semana $petName se mantiene similar a la anterior."
        } else {
            "Vs la semana pasada, $petName: ${parts.joinToString(", ")}."
        }

        val highlights = buildList {
            add("Bitácora: ${thisWeek.size} días (antes ${lastWeek.size})")
            if (thisAppetiteOk < lastAppetiteOk) add("Vigila apetito e hidratación")
            if (thisSleepOk > lastSleepOk) add("Buen patrón de sueño esta semana")
        }

        return WeekComparison(summary, highlights)
    }
}
