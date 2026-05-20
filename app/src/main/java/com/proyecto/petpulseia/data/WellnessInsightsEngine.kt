package com.proyecto.petpulseia.data

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

object WellnessLabels {
    const val APPETITE_ADEQUATE = "Ingesta adecuada"
    const val APPETITE_REDUCED = "Ingesta reducida"
    const val APPETITE_ABSENT = "Inapetencia"

    fun normalizeAppetite(value: String): String = when (value.trim().lowercase(Locale.getDefault())) {
        "comió normal", "completo", "ingesta adecuada", "ingesta completa" -> APPETITE_ADEQUATE
        "comió raro", "parcial", "ingesta reducida", "ingesta parcial" -> APPETITE_REDUCED
        "no comió", "no comio", "inapetencia" -> APPETITE_ABSENT
        else -> value
    }

    fun appetiteEmoji(normalized: String): String = when (normalizeAppetite(normalized)) {
        APPETITE_ADEQUATE -> "🍽️"
        APPETITE_REDUCED -> "⚠️"
        APPETITE_ABSENT -> "📋"
        else -> "🍖"
    }
}

data class DailyHealthInsight(
    val riskLevel: String,
    val title: String,
    val message: String,
    val recommendations: List<String>
)

data class WeeklyWellnessReport(
    val periodLabel: String,
    val registrationRate: String,
    val summary: String,
    val metrics: List<Pair<String, String>>,
    val clinicalNotes: List<String>,
    val priorityAction: String?
)

/** Tarjeta de consejo preventivo priorizada por el motor de análisis local. */
data class PreventiveInsight(
    val title: String,
    val description: String,
    val relevanceScore: Int
)

object WellnessInsightsEngine {

    private val dbFormat = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
    private val birthDateFormat = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
    private val displayFormat = SimpleDateFormat("d MMM", Locale("es", "ES"))

    private enum class LifeStage { JUVENILE, ADULT, SENIOR }

    private fun parseAgeMonths(birthDate: String): Int? {
        return try {
            val date = birthDateFormat.parse(birthDate) ?: return null
            val birth = Calendar.getInstance().apply { time = date }
            val now = Calendar.getInstance()
            var months = (now.get(Calendar.YEAR) - birth.get(Calendar.YEAR)) * 12
            months += now.get(Calendar.MONTH) - birth.get(Calendar.MONTH)
            if (now.get(Calendar.DAY_OF_MONTH) < birth.get(Calendar.DAY_OF_MONTH)) months--
            months.coerceAtLeast(0)
        } catch (_: Exception) {
            null
        }
    }

    private fun formatAgeLabel(months: Int?): String {
        if (months == null) return "edad no registrada"
        return when {
            months < 12 -> "$months ${if (months == 1) "mes" else "meses"}"
            months < 84 -> {
                val years = months / 12
                "$years ${if (years == 1) "año" else "años"}"
            }
            else -> {
                val years = months / 12
                "$years años (senior)"
            }
        }
    }

    private fun lifeStage(months: Int?): LifeStage = when {
        months == null -> LifeStage.ADULT
        months < 12 -> LifeStage.JUVENILE
        months < 84 -> LifeStage.ADULT
        else -> LifeStage.SENIOR
    }

    private fun isCanine(species: String): Boolean {
        val s = species.lowercase(Locale.getDefault())
        return s.contains("perro") || s.contains("can")
    }

    private fun isFeline(species: String): Boolean {
        val s = species.lowercase(Locale.getDefault())
        return s.contains("gato") || s.contains("fel")
    }

    private fun speciesLabel(species: String, isCanine: Boolean, isFeline: Boolean): String = when {
        isCanine -> "perro"
        isFeline -> "gato"
        else -> species.ifBlank { "mascota" }.lowercase(Locale.getDefault())
    }

    fun logsForWeekEnding(logs: List<DailyLog>, reference: Calendar): List<DailyLog> {
        val end = reference.clone() as Calendar
        val start = reference.clone() as Calendar
        start.add(Calendar.DAY_OF_YEAR, -6)
        val startStr = dbFormat.format(start.time)
        val endStr = dbFormat.format(end.time)
        return logs
            .filter { it.date in startStr..endStr }
            .sortedBy { it.date }
    }

    fun generateDailyInsight(
        pet: PetProfile,
        log: DailyLog?,
        dayEvents: List<AgendaEvent>,
        weekLogs: List<DailyLog>
    ): DailyHealthInsight {
        if (log == null) {
            val hasAppointment = dayEvents.isNotEmpty()
            return DailyHealthInsight(
                riskLevel = if (hasAppointment) "MEDIO" else "BAJO",
                title = "Sin registro clínico del día",
                message = if (hasAppointment) {
                    "${pet.name} tiene cita programada hoy. Completa la bitácora de bienestar antes o después de la consulta para que el seguimiento sea más preciso."
                } else {
                    "Aún no hay bitácora para este día. Un registro breve de ánimo, ingesta y actividad ayuda a detectar cambios tempranos en ${pet.name}."
                },
                recommendations = listOf(
                    "Registra ánimo, alimentación y actividad en menos de un minuto.",
                    if (hasAppointment) "Lleva a la cita el historial de la última semana." else "Mantén la constancia: 5 días seguidos mejoran el reporte semanal."
                )
            )
        }

        val appetite = WellnessLabels.normalizeAppetite(log.appetite)
        val temp = log.temperature ?: 38.5f
        val concerns = mutableListOf<String>()
        var riskScore = 0

        when (appetite) {
            WellnessLabels.APPETITE_ABSENT -> {
                concerns += "inapetencia registrada"
                riskScore += 3
            }
            WellnessLabels.APPETITE_REDUCED -> {
                concerns += "ingesta reducida"
                riskScore += 2
            }
        }

        when (log.mood) {
            "Enfermo", "Decaído", "Triste" -> {
                concerns += "ánimo bajo (${log.mood.lowercase()})"
                riskScore += 2
            }
        }

        when (log.activity) {
            "Poco activo", "Sedentario", "Actividad disminuida" -> {
                concerns += "actividad disminuida"
                riskScore += 1
            }
        }

        when (log.sleep) {
            "Anormal", "Poco" -> {
                concerns += "alteración del sueño"
                riskScore += 1
            }
        }

        if (temp >= 39.5f || temp < 37.8f) {
            concerns += "temperatura fuera del rango habitual (${String.format(Locale.US, "%.1f", temp)} °C)"
            riskScore += 3
        }

        if (log.inHeat == true) {
            concerns += "ciclo reproductivo activo"
            riskScore += 1
        }

        val reducedAppetiteDays = weekLogs.count {
            WellnessLabels.normalizeAppetite(it.appetite) != WellnessLabels.APPETITE_ADEQUATE
        }
        if (reducedAppetiteDays >= 3) {
            concerns += "patrón de ingesta irregular en la semana ($reducedAppetiteDays días)"
            riskScore += 2
        }

        val riskLevel = when {
            riskScore >= 5 -> "ALTO"
            riskScore >= 2 -> "MEDIO"
            else -> "BAJO"
        }

        val appointmentNote = if (dayEvents.isNotEmpty()) {
            " Hoy tiene ${dayEvents.size} compromiso(s) veterinario(s) en agenda."
        } else ""

        val message = when {
            concerns.isEmpty() ->
                "El perfil clínico de ${pet.name} para este día es estable: ${appetite.lowercase()}, actividad ${log.activity.lowercase()} y temperatura dentro de parámetros esperados para un ${pet.species.lowercase()} ${pet.breed}.$appointmentNote"
            else ->
                "Se observan señales a vigilar en ${pet.name}: ${concerns.joinToString(", ")}.$appointmentNote El análisis integra la bitácora del día con los últimos ${weekLogs.size} registros de la semana."
        }

        val recommendations = buildList {
            when (appetite) {
                WellnessLabels.APPETITE_ABSENT -> add("Ofrece dieta blanda y monitoriza hidratación; si persiste más de 24 h, consulta al veterinario.")
                WellnessLabels.APPETITE_REDUCED -> add("Fracciona las porciones y anota cambios en heces o vómito.")
                else -> add("Mantén horarios regulares de alimentación y agua fresca.")
            }
            if (temp >= 39.5f || temp < 37.8f) {
                add("Confirma temperatura en reposo; fiebre sostenida requiere valoración presencial.")
            }
            if (dayEvents.isNotEmpty()) {
                add("Prepara preguntas para la cita: apetito, sueño y cambios de comportamiento recientes.")
            }
            if (riskLevel == "BAJO") {
                add("Continúa el registro diario para fortalecer el reporte semanal preventivo.")
            }
        }

        return DailyHealthInsight(
            riskLevel = riskLevel,
            title = when (riskLevel) {
                "ALTO" -> "Atención clínica recomendada"
                "MEDIO" -> "Seguimiento preventivo activo"
                else -> "Estado general favorable"
            },
            message = message,
            recommendations = recommendations.take(3)
        )
    }

    fun generateWeeklyReport(
        pet: PetProfile,
        weekLogs: List<DailyLog>,
        weekEvents: List<AgendaEvent>,
        reference: Calendar
    ): WeeklyWellnessReport {
        val end = reference.clone() as Calendar
        val start = reference.clone() as Calendar
        start.add(Calendar.DAY_OF_YEAR, -6)
        val periodLabel = "${displayFormat.format(start.time)} – ${displayFormat.format(end.time)}"

        val registeredDays = weekLogs.size
        val registrationRate = "$registeredDays / 7 días registrados"

        val appetiteIssues = weekLogs.count {
            WellnessLabels.normalizeAppetite(it.appetite) != WellnessLabels.APPETITE_ADEQUATE
        }
        val lowMoodDays = weekLogs.count { it.mood in listOf("Enfermo", "Decaído", "Triste") }
        val lowActivityDays = weekLogs.count {
            it.activity in listOf("Poco activo", "Sedentario", "Actividad disminuida")
        }
        val avgTemp = weekLogs.mapNotNull { it.temperature }.takeIf { it.isNotEmpty() }?.average()

        val dominantMood = weekLogs
            .groupingBy { it.mood }
            .eachCount()
            .maxByOrNull { it.value }
            ?.key ?: "Sin datos"

        val summary = when {
            weekLogs.isEmpty() ->
                "No hay registros suficientes esta semana. La constancia en la bitácora permite detectar patrones antes de que se conviertan en urgencias."
            appetiteIssues >= 3 || lowMoodDays >= 3 ->
                "La semana muestra variabilidad en bienestar (${pet.name}): conviene reforzar observación clínica y valorar control veterinario si los signos continúan."
            appetiteIssues == 0 && lowMoodDays == 0 ->
                "Semana estable para ${pet.name}: apetito y ánimo dentro de parámetros registrados. Excelente base para prevención."
            else ->
                "Semana con señales mixtas. ${pet.name} presenta días favorables y otros que requieren seguimiento, especialmente en alimentación y actividad."
        }

        val metrics = listOf(
            "Ánimo predominante" to dominantMood,
            "Días con alteración de ingesta" to "$appetiteIssues",
            "Días de baja actividad" to "$lowActivityDays",
            "Citas de la semana" to "${weekEvents.size}",
            "Temperatura media" to (
                avgTemp?.let { String.format(Locale.US, "%.1f °C", it) } ?: "—"
            )
        )

        val clinicalNotes = buildList {
            if (appetiteIssues > 0) {
                add("Se documentó ingesta reducida o inapetencia en $appetiteIssues día(s).")
            }
            if (lowActivityDays >= 2) {
                add("Actividad disminuida en $lowActivityDays día(s); correlacionar con sueño y dolor.")
            }
            if (weekEvents.isNotEmpty()) {
                add("Agenda activa: ${weekEvents.joinToString { it.type }} programado(s).")
            }
            if (weekLogs.size >= 5) {
                add("Buena adherencia al registro (${registeredDays}/7), ideal para análisis longitudinal.")
            }
        }

        val priority = when {
            appetiteIssues >= 3 && lowMoodDays >= 2 ->
                "Agendar control veterinario en las próximas 48 h por patrón repetido de inapetencia y ánimo bajo."
            avgTemp != null && (avgTemp >= 39.3 || avgTemp < 38.0) ->
                "Revisar temperatura corporal y descartar proceso febril."
            weekEvents.any { it.type == "Vacuna" } ->
                "Confirmar vacunación pendiente y actualizar carnet en la ficha médica."
            weekLogs.size < 3 ->
                "Completar al menos 5 registros semanales para mejorar la precisión del análisis."
            else -> null
        }

        return WeeklyWellnessReport(
            periodLabel = periodLabel,
            registrationRate = registrationRate,
            summary = summary,
            metrics = metrics,
            clinicalNotes = clinicalNotes.ifEmpty { listOf("Sin hallazgos relevantes en los datos capturados.") },
            priorityAction = priority
        )
    }

    /**
     * Genera hasta 4 recomendaciones preventivas personalizadas según especie, edad,
     * bitácora del día y tendencias de la semana. Motor local (sin API externa).
     */
    fun generatePreventiveInsights(
        pet: PetProfile,
        log: DailyLog?,
        weekLogs: List<DailyLog>,
        reference: Calendar
    ): List<PreventiveInsight> {
        val ageMonths = parseAgeMonths(pet.birthDate)
        val stage = lifeStage(ageMonths)
        val ageLabel = formatAgeLabel(ageMonths)
        val canine = isCanine(pet.species)
        val feline = isFeline(pet.species)
        val species = speciesLabel(pet.species, canine, feline)

        val candidates = mutableListOf<PreventiveInsight>()

        val todayAppetite = log?.let { WellnessLabels.normalizeAppetite(it.appetite) }
        val weekAppetiteIssues = weekLogs.count {
            WellnessLabels.normalizeAppetite(it.appetite) != WellnessLabels.APPETITE_ADEQUATE
        }
        val weekLowMood = weekLogs.count { it.mood in listOf("Enfermo", "Decaído", "Triste") }
        val weekLowActivity = weekLogs.count {
            it.activity in listOf("Poco activo", "Sedentario", "Actividad disminuida")
        }
        val todayTemp = log?.temperature
        val dehydrationRisk = log?.hydration == "Bajo" ||
            weekLogs.any { it.hydration == "Bajo" } ||
            todayAppetite == WellnessLabels.APPETITE_ABSENT

        fun add(score: Int, title: String, description: String) {
            candidates += PreventiveInsight(title, description, score)
        }

        // —— Bitácora del día ——
        if (log == null) {
            add(
                70,
                "Activar seguimiento diario 📋",
                "No hay bitácora para la fecha seleccionada. Para ${pet.name} ($species, $ageLabel), registra ánimo, " +
                    "alimentación y actividad: el motor de IA ajusta estas recomendaciones en tiempo real."
            )
        } else {
            when (todayAppetite) {
                WellnessLabels.APPETITE_ABSENT -> add(
                    95,
                    "Inapetencia — valoración prioritaria 🍽️",
                    "Hoy registraste inapetencia en ${pet.name} ($species, $ageLabel). En ${if (feline) "gatos" else "perros"} " +
                        "adultos, más de 24 h sin ingesta justifica consulta. Ofrece agua fresca, evita forzar alimento y " +
                        "anota vómito o cambios en heces."
                )
                WellnessLabels.APPETITE_REDUCED -> add(
                    88,
                    "Ingesta reducida — monitorización digestiva 💩",
                    "La bitácora indica ingesta reducida. En un $species ${pet.breed}, vigila consistencia fecal " +
                        "(escala Waltham: ideal grado 2–2,5). Si las heces son muy duras o líquidas más de 48 h, consulta."
                )
            }

            when (log.mood) {
                "Enfermo", "Decaído" -> add(
                    90,
                    "Ánimo bajo correlacionado con salud 🤒",
                    "${pet.name} aparece ${log.mood.lowercase()} hoy. Cruza este dato con temperatura " +
                        "(${String.format(Locale.US, "%.1f", todayTemp ?: 38.5f)} °C) y actividad; si persiste 48 h, agenda control."
                )
            }

            if (todayTemp != null && (todayTemp >= 39.5f || todayTemp < 37.8f)) {
                val range = if (feline) "38,0–39,2 °C" else "38,0–39,2 °C"
                add(
                    92,
                    "Temperatura fuera de rango 🌡️",
                    "Temperatura registrada: ${String.format(Locale.US, "%.1f", todayTemp)} °C. Rango de referencia para " +
                        "$species: $range. Repite medición en reposo; fiebre sostenida requiere urgencia veterinaria."
                )
            }

            if (log.inHeat == true && pet.gender == "Femenino") {
                add(
                    85,
                    "Ciclo reproductivo activo 🔄",
                    "${pet.name} está en celo ($ageLabel). Refuerza supervisión en paseos, evita cruces no planificados " +
                        "y consulta esterilización si no hay reproducción programada."
                )
            }

            when (log.activity) {
                "Actividad disminuida", "Poco activo", "Sedentario" -> add(
                    80,
                    "Actividad por debajo de lo habitual 🐾",
                    "Hoy la actividad fue baja. En un $species de $ageLabel, descarta dolor articular o fatiga; " +
                        "si coincide con inapetencia, prioriza revisión veterinaria."
                )
                "Muy activo", "Activo", "Actividad elevada" -> if (stage == LifeStage.SENIOR) {
                    add(
                        75,
                        "Sobre-esfuerzo en etapa senior ⚠️",
                        "Alta actividad registrada en un paciente senior. Modera saltos y superficies resbaladizas; " +
                            "en ${pet.breed} mayores es frecuente artrosis subyacente."
                    )
                }
            }
        }

        // —— Tendencias semanales ——
        if (weekAppetiteIssues >= 2) {
            add(
                82,
                "Patrón digestivo semanal 📊",
                "En los últimos 7 días hubo $weekAppetiteIssues día(s) con ingesta alterada. Para ${pet.name} " +
                    "($species, $ageLabel), lleva un diario de heces y horarios de comida a la próxima consulta."
            )
        }
        if (weekLowMood >= 2) {
            add(
                78,
                "Tendencia de ánimo a la baja 📉",
                "Se registraron $weekLowMood días con ánimo bajo esta semana. Correlaciona con cambios de dieta, " +
                    "parásitos o dolor crónico; especialmente relevante en pacientes $species mayores."
            )
        }

        // —— Especie + edad ——
        when (stage) {
            LifeStage.JUVENILE -> {
                add(
                    72,
                    "Plan preventivo juvenil 💉",
                    "${pet.name} tiene $ageLabel. En $species jóvenes, completa esquema de vacunas y desparasitación; " +
                        "fracciona raciones según peso (${pet.weight?.let { "${it} kg" } ?: "registra peso en ficha médica"})."
                )
                if (canine) {
                    add(
                        68,
                        "Socialización y ejercicio controlado 🐕",
                        "Cachorros requieren estímulo mental sin sobrecarga articular. Evita saltos repetidos hasta cierre " +
                        "de platas de crecimiento en razas medianas/grandes."
                    )
                }
            }
            LifeStage.SENIOR -> {
                add(
                    76,
                    "Protocolo geriátrico 🩺",
                    "Como $species senior ($ageLabel), ${pet.name} se beneficia de controles cada 6 meses: perfil renal, " +
                        "articulaciones y presión ocular ${if (feline) "(riesgo de hipertensión en gatos mayores)" else ""}."
                        .trim()
                )
                if (feline) {
                    add(
                    74,
                        "Hidratación y riñón en gatos mayores 💧",
                        "Los gatos senior enmascaran enfermedad. Aumenta humedad en dieta (paté + agua) si la bitácora " +
                            "muestra ingesta reducida o hidratación baja."
                    )
                }
                if (canine) {
                    add(
                        70,
                        "Movilidad y articulaciones 🦴",
                        "En perros senior de raza ${pet.breed}, considera suplementos condroprotectores tras valoración " +
                            "veterinaria y caminatas cortas frecuentes."
                    )
                }
            }
            LifeStage.ADULT -> {
                if (pet.completedVaccines.isEmpty()) {
                    add(
                        65,
                        "Vacunación pendiente 💉",
                        "No hay vacunas registradas para ${pet.name}. Actualiza el carnet en la pestaña Médico; " +
                            "el análisis IA priorizará recordatorios según especie."
                    )
                }
            }
        }

        // —— Hidratación ——
        if (dehydrationRisk) {
            add(
                86,
                "Riesgo de deshidratación 💧",
                "Prueba de turgencia: eleva piel del cuello; debe regresar en <1 s. Si tarda, o hay inapetencia en " +
                    "${pet.name} ($species), incrementa agua fresca y consulta."
            )
        } else if (log != null && stage != LifeStage.JUVENILE) {
            add(
                55,
                "Hidratación preventiva 💧",
                "Con la bitácora actual estable, mantén múltiples puntos de agua. ${if (feline) "Los gatos prefieren fuentes amplias y limpias." else "Los perros activos necesitan más líquidos tras ejercicio."}"
            )
        }

        // —— Dental (especie) ——
        if (stage != LifeStage.JUVENILE && log != null) {
            val dentalScore = when {
                weekLowMood >= 2 -> 77
                stage == LifeStage.SENIOR -> 73
                else -> 60
            }
            add(
                dentalScore,
                "Salud oral ${if (feline) "felina" else "canina"} 🦷",
                if (feline) {
                    "En gatos $ageLabel, el sarro predisponde a enfermedad renal. Revisa encías rosadas y aliento; " +
                        "la limpieza profesional se planifica según examen."
                } else {
                    "En perros, especialmente razas pequeñas como ${pet.breed}, revisa encías semanalmente. " +
                        "Mal aliento persistente amerita profilaxis veterinaria."
                }
            )
        }

        // —— Pelaje / nutrición ——
        if (log != null && todayAppetite == WellnessLabels.APPETITE_ADEQUATE && weekAppetiteIssues == 0) {
            add(
                58,
                "Nutrición y pelaje ✨",
                "Ingesta adecuada sostenida en la semana. Para ${pet.name} ($species, $ageLabel), un pelaje opaco " +
                        "puede indicar déficit de ácidos grasos; valora Omega-3 con tu veterinario."
            )
        }

        // —— Paseos / especie ——
        if (canine && log != null && weekLowActivity == 0 && stage == LifeStage.ADULT) {
            add(
                52,
                "Ejercicio según perfil 🐕",
                "Actividad registrada dentro de lo esperado. Ajusta paseos a clima y edad ($ageLabel); evita horas de calor extremo en el asfalto."
            )
        }

        val sorted = candidates
            .distinctBy { it.title }
            .sortedByDescending { it.relevanceScore }

        if (sorted.isEmpty()) {
            return listOf(
                PreventiveInsight(
                    title = "Bienestar general estable ✅",
                    description = "${pet.name} ($species, $ageLabel) no presenta alertas en la bitácora actual. " +
                        "Continúa el registro diario para afinar el análisis preventivo.",
                    relevanceScore = 50
                )
            )
        }

        return sorted.take(4)
    }
}
