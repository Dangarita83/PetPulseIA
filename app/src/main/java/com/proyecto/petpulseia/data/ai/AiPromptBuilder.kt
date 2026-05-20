package com.proyecto.petpulseia.data.ai

import com.proyecto.petpulseia.data.AgendaEvent
import com.proyecto.petpulseia.data.ChatMessage
import com.proyecto.petpulseia.data.DailyLog
import com.proyecto.petpulseia.data.DailyWalkInsights
import com.proyecto.petpulseia.data.PetContextHelper
import com.proyecto.petpulseia.data.PetProfile
import com.proyecto.petpulseia.data.WalkMedicalInsight
import com.proyecto.petpulseia.data.WeatherInfo
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

object AiPromptBuilder {

    private val json = Json { prettyPrint = true }

    fun agendaAnalysisPrompt(
        pet: PetProfile,
        selectedDate: String,
        dayLog: DailyLog?,
        weekLogs: List<DailyLog>,
        dayEvents: List<AgendaEvent>,
        weekEvents: List<AgendaEvent>
    ): String {
        val petJson = buildPetContext(pet, weekLogs)
        val dayLogJson = dayLog?.let { json.encodeToString(it) } ?: "null"
        val weekLogsJson = json.encodeToString(weekLogs)
        val dayEventsJson = json.encodeToString(dayEvents)
        val weekEventsJson = json.encodeToString(weekEvents)

        return """
            Eres un asistente de salud preventiva veterinaria para la app PetPulse (Colombia).
            Responde SIEMPRE en español. NO diagnostiques: orienta, educa y recomienda consulta profesional cuando aplique.

            DATOS DEL PACIENTE:
            $petJson

            FECHA SELECCIONADA: $selectedDate

            BITÁCORA DEL DÍA (JSON):
            $dayLogJson

            BITÁCORAS ÚLTIMOS 7 DÍAS (JSON):
            $weekLogsJson

            CITAS DEL DÍA (JSON):
            $dayEventsJson

            CITAS DE LA SEMANA (JSON):
            $weekEventsJson

            Genera un JSON ÚNICO con esta estructura exacta (sin markdown, sin texto extra):
            {
              "dailyInsight": {
                "riskLevel": "BAJO|MEDIO|ALTO",
                "title": "string",
                "message": "string",
                "recommendations": ["string", "string", "string"]
              },
              "weeklyReport": {
                "periodLabel": "string",
                "registrationRate": "string",
                "summary": "string",
                "metrics": [{"label": "string", "value": "string"}],
                "clinicalNotes": ["string"],
                "priorityAction": "string o null"
              },
              "preventiveInsights": [
                {"title": "string", "description": "string"}
              ]
            }

            Reglas:
            - Personaliza por especie, raza, edad y bitácora real.
            - Entre 3 y 4 elementos en preventiveInsights.
            - Si faltan registros, dilo y pide completar la bitácora.
            - Métricas semanales: 4 a 5 pares label/value.
        """.trimIndent()
    }

    fun chatTriagePrompt(
        pet: PetProfile,
        recentMessages: List<ChatMessage>,
        userMessage: String,
        recentLogs: List<DailyLog>
    ): String {
        val petContext = PetContextHelper.buildRichPetSummary(pet, recentLogs)
        val history = recentMessages.takeLast(8).joinToString("\n") { msg ->
            val role = if (msg.isFromUser) "Usuario" else "Asistente"
            "$role: ${msg.text}"
        }
        val logsJson = json.encodeToString(recentLogs.takeLast(14))

        return """
            Eres el asistente de triaje veterinario preventivo de PetPulse (Colombia).
            Usa SIEMPRE la edad real y los datos del paciente. NO reemplazas al veterinario.

            PACIENTE (datos reales):
            $petContext

            BITÁCORAS RECIENTES (JSON):
            $logsJson

            HISTORIAL DE CHAT:
            $history

            CONSULTA ACTUAL:
            $userMessage

            Devuelve SOLO JSON válido (sin markdown):
            {
              "urgencyLevel": "BAJO|MEDIO|ALTO",
              "analysis": "3-5 oraciones personalizadas con nombre, raza y edad real",
              "homeCare": ["acción 1", "acción 2", "acción 3"],
              "whenToSeeVet": "cuándo acudir o llamar al vet",
              "disclaimer": "una línea: orientación preventiva, no diagnóstico definitivo"
            }

            Si hay sangre, convulsión, ahogo, envenenamiento o abdomen muy hinchado: urgencyLevel ALTO.
            Referencia medicación activa y bitácora si son relevantes.
        """.trimIndent()
    }

    fun vetSummaryPrompt(
        pet: PetProfile,
        recentLogs: List<DailyLog>,
        upcomingEvents: List<AgendaEvent>
    ): String {
        val petContext = PetContextHelper.buildRichPetSummary(pet, recentLogs)
        val logsJson = json.encodeToString(recentLogs.takeLast(14))
        val eventsJson = json.encodeToString(upcomingEvents.take(10))
        val medicalJson = json.encodeToString(pet.medicalHistory.takeLast(10))

        return """
            Genera un resumen clínico breve para que el dueño lo lleve al veterinario (PetPulse, Colombia).
            Español claro. NO diagnostiques; resume hechos y patrones.
            Usa los datos de podómetro (pasos estimados del teléfono al caminar junto a la mascota) para valorar actividad y sedentarismo.

            PACIENTE:
            $petContext

            BITÁCORAS (JSON):
            $logsJson

            PRÓXIMAS CITAS (JSON):
            $eventsJson

            ANTECEDENTES (JSON):
            $medicalJson

            JSON ÚNICO:
            {
              "headline": "título corto del resumen",
              "summary": "2-4 oraciones con lo más relevante de la semana",
              "keyFindings": ["hallazgo 1", "hallazgo 2", "hallazgo 3"],
              "questionsForVet": ["pregunta 1 para el vet", "pregunta 2"],
              "priorityLevel": "BAJO|MEDIO|ALTO"
            }
        """.trimIndent()
    }

    private fun buildPetContext(pet: PetProfile, recentLogs: List<DailyLog> = emptyList()): String {
        val age = PetContextHelper.formatAge(pet.birthDate)
        val vaccines = if (pet.completedVaccines.isEmpty()) "ninguna registrada" else pet.completedVaccines.joinToString()
        val meds = pet.medications.filter { it.active }.joinToString { it.name }.ifBlank { "ninguna" }
        val weightHist = json.encodeToString(pet.weightHistory.takeLast(6))
        val logsSnippet = json.encodeToString(recentLogs.takeLast(7))
        return """
            {
              "name": "${pet.name}",
              "species": "${pet.species}",
              "breed": "${pet.breed}",
              "age": "$age",
              "birthDate": "${pet.birthDate}",
              "gender": "${pet.gender}",
              "weightKg": ${pet.weight ?: "null"},
              "weightHistory": $weightHist,
              "vaccines": "$vaccines",
              "medications": "$meds",
              "vet": "${pet.vetName ?: "no registrado"}",
              "recentLogs": $logsSnippet
            }
        """.trimIndent()
    }

    fun safeWalkPrompt(
        pet: PetProfile,
        weather: WeatherInfo,
        heatRisk: String
    ): String {
        val petJson = buildPetContext(pet)
        val age = PetContextHelper.formatAge(pet.birthDate)
        return """
            Eres un veterinario preventivo especializado en paseos seguros para mascotas (PetPulse, Colombia).
            Responde en español, tono claro y empático. NO diagnostiques enfermedades.

            MASCOTA:
            $petJson

            CLIMA ACTUAL (datos reales):
            {
              "ciudad": "${weather.city}",
              "temperaturaC": ${weather.temperature},
              "humedadPorciento": ${weather.humidity},
              "asfaltoEstimadoC": ${weather.asphaltTemp},
              "vientoKmh": ${weather.windSpeed},
              "descripcion": "${weather.description}",
              "riesgoApp": "${weather.riskLevel}",
              "riesgoTermicoCalculado": "$heatRisk"
            }

            Genera JSON ÚNICO (sin markdown):
            {
              "recommendation": "2-4 oraciones personalizadas para ${pet.name} (${pet.breed}, ${pet.species}, $age). Menciona temperatura, humedad, asfalto y riesgo de almohadillas o golpe de calor si aplica.",
              "suggestedWalkTiming": "frase corta para botón, ej: ¡Paseo sugerido ahora mismo! o Paseo sugerido: después de las 6:30 PM"
            }

            Reglas:
            - Adapta consejos a la raza (braquicéfalos, doble manto, etc.).
            - Si asfalto >= 45°C o temp > 28°C, prioriza posponer paseo.
            - Si condiciones son buenas, sé positivo pero prudente.
        """.trimIndent()
    }

    fun homeDiscoveryPrompt(
        pet: PetProfile,
        ownerName: String,
        weekLogs: List<DailyLog>
    ): String {
        val petJson = buildPetContext(pet, weekLogs)
        val logsJson = json.encodeToString(weekLogs.takeLast(7))
        return """
            Eres el compañero divertido y curioso de PetPulse (app de mascotas en Colombia).
            Tono: cercano, positivo, como un amigo que trae datos curiosos. NO hagas triaje clínico ni alarmes médicas.

            DUEÑO: $ownerName
            MASCOTA:
            $petJson

            BITÁCORAS RECIENTES (JSON, puede estar vacío):
            $logsJson

            Genera JSON ÚNICO (sin markdown):
            {
              "insightTitle": "título corto tipo ¿Sabías que…? o Dato curioso",
              "insightBody": "1-2 oraciones: dato divertido o poco conocido sobre la raza/especie o comportamiento animal",
              "greeting": "saludo breve con el nombre del dueño, puede incluir emoji",
              "assistantMessage": "2 oraciones: propón algo divertido o nuevo que el dueño pueda probar HOY con su mascota",
              "suggestions": [
                "idea concreta y corta para probar (máx 12 palabras)",
                "segunda idea distinta para probar (máx 12 palabras)"
              ]
            }

            Reglas:
            - Personaliza con nombre de mascota, raza y especie.
            - CRÍTICO — RAZA: La raza registrada es EXACTAMENTE: 「${pet.breed}」 (copia literal en textos; no la cambies, no la sustituyas por "criollo", "mestizo" ni sinónimos salvo que el perfil ya diga eso).
            - Enfócate en: juegos, enriquecimiento, curiosidades, paseos creativos, vínculo humano-mascota.
            - Evita repetir "frecuencia cardíaca", "triaje" o lenguaje hospitalario.
            - Las suggestions deben ser accionables y amables.
        """.trimIndent()
    }

    fun quickSuggestionPrompt(
        pet: PetProfile,
        category: String,
        recentLogs: List<DailyLog>
    ): String {
        val petContext = PetContextHelper.buildRichPetSummary(pet, recentLogs)
        val logsJson = json.encodeToString(recentLogs.takeLast(7))
        val categoryGuide = when (category) {
            "Plan de dieta" -> "Nutrición, porciones, snacks saludables, hidratación y curiosidades sobre alimentación."
            "Ejercicio" -> "Juegos, paseos creativos, enriquecimiento mental y actividad acorde a edad/raza."
            "Síntomas" -> "Señales a observar en casa, cuándo preocuparse (sin alarmismo), prevención."
            else -> "Descanso, rutinas, vínculo humano-mascota, datos curiosos y cosas nuevas que probar hoy."
        }

        return """
            Eres el compañero divertido de PetPulse (Colombia). Categoría: $category.
            Tono: cercano, útil, con datos curiosos y cosas concretas que probar. NO hagas diagnóstico clínico.

            $categoryGuide

            MASCOTA:
            $petContext

            BITÁCORAS (JSON):
            $logsJson

            JSON ÚNICO:
            {
              "title": "título corto y atractivo",
              "description": "2-3 oraciones personalizadas para ${pet.name}",
              "recommendations": ["idea accionable 1", "idea 2", "idea 3", "idea 4"],
              "warnings": ["precaución breve 1", "precaución 2"],
              "funFact": "dato curioso sobre la raza o comportamiento (1 oración)"
            }

            Reglas:
            - Usa edad y raza reales. Menciona a ${pet.name} por nombre.
            - CRÍTICO — RAZA: La raza en el perfil es EXACTAMENTE: 「${pet.breed}」. Debes basar dieta, ejercicio, síntomas y consejos en ESA raza (y especie). PROHIBIDO inventar otra raza, "criollo", "mestizo" o "sin raza" si no aparece así en el perfil.
            - recommendations: cosas que el dueño PUEDE probar esta semana.
            - warnings: precauciones preventivas, no lenguaje de urgencia extrema salvo categoría Síntomas con señales graves.
            - En "Consejos" prioriza diversión y vínculo; en "Síntomas" sé prudente y recomienda vet si persisten signos.
        """.trimIndent()
    }

    fun weeklyPlanPrompt(pet: PetProfile, weekLogs: List<DailyLog>): String {
        val ctx = PetContextHelper.buildRichPetSummary(pet, weekLogs)
        val logsJson = json.encodeToString(weekLogs.takeLast(14))
        return """
            Plan semanal práctico para ${pet.name} (PetPulse, Colombia). Español.
            PACIENTE: $ctx
            BITÁCORAS: $logsJson
            JSON:
            {
              "title": "Plan de la semana para ${pet.name}",
              "items": ["acción 1 concreta", "acción 2", "acción 3", "acción 4"],
              "tip": "consejo breve personalizado"
            }
            Incluye: paseos, peso, juego mental, bitácora. Adapta a raza y edad.
        """.trimIndent()
    }

    fun urgentCheckPrompt(
        pet: PetProfile,
        symptom: String,
        extraNotes: String,
        hasPhoto: Boolean
    ): String {
        val ctx = PetContextHelper.buildRichPetSummary(pet, emptyList())
        return """
            Evaluación rápida "¿Es urgente?" para ${pet.name}. NO diagnostiques.
            $ctx
            SÍNTOMA: $symptom
            NOTAS: $extraNotes
            FOTO ADJUNTA: ${if (hasPhoto) "sí (el dueño describe en texto)" else "no"}
            JSON:
            {
              "urgencyLevel": "BAJO|MEDIO|ALTO",
              "headline": "frase corta",
              "summary": "2-3 oraciones para decidir si ir al vet hoy",
              "actionNow": "qué hacer en los próximos 30-60 min"
            }
            ALTO solo si riesgo vital probable (sangre abundante, convulsión, ahogo, etc.).
        """.trimIndent()
    }

    fun walkActivityPrompt(
        pet: PetProfile,
        logs: List<DailyLog>,
        localInsight: WalkMedicalInsight
    ): String {
        val ctx = PetContextHelper.buildRichPetSummary(pet, logs)
        val walkCtx = DailyWalkInsights.formatForMedicalContext(pet, logs)
        val summary = DailyWalkInsights.buildSummary(pet, logs)
        val daysJson = json.encodeToString(summary.last7Days)
        return """
            Analiza la actividad física de ${pet.name} según datos del PODÓMETRO del teléfono (pasos estimados mientras el dueño camina junto a la mascota).
            Español claro, tono veterinario preventivo. NO diagnostiques enfermedades; interpreta patrones de movimiento.

            PACIENTE:
            $ctx

            DATOS PODÓMETRO:
            $walkCtx

            DÍAS (JSON):
            $daysJson

            LECTURA LOCAL (referencia):
            actividad=${localInsight.activityLevel}; tendencia=${localInsight.trendLabel}
            notas=${localInsight.diagnosticNotes.joinToString(" | ")}

            JSON ÚNICO:
            {
              "headline": "título corto sobre actividad de ${pet.name}",
              "analysis": "3-5 oraciones personalizadas cruzando pasos, ánimo/apetito de bitácora si hay datos, raza y edad",
              "keyPoints": ["punto clave 1", "punto clave 2", "punto clave 3"],
              "exerciseTips": ["consejo práctico 1", "consejo 2"],
              "concernLevel": "BAJO|MEDIO|ALTO"
            }

            Reglas:
            - Si no hay paseos registrados, anima a usar el podómetro y explica que sin datos no hay análisis fiable.
            - Menciona que son pasos estimados del móvil, no de un collar GPS.
            - ALTO solo si combina muy poca actividad con apetito/ánimo muy malo en bitácora.
            - exerciseTips: paseos seguros, olfateo, horarios frescos en Colombia, sin forzar cachorros o seniors.
        """.trimIndent()
    }

    fun weekPeriodLabel(reference: Calendar): String {
        val display = SimpleDateFormat("d MMM", Locale("es", "ES"))
        val end = reference.clone() as Calendar
        val start = reference.clone() as Calendar
        start.add(Calendar.DAY_OF_YEAR, -6)
        return "${display.format(start.time)} – ${display.format(end.time)}"
    }
}
