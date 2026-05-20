package com.proyecto.petpulseia.data.groq

import android.util.Log
import com.proyecto.petpulseia.data.AgendaEvent
import com.proyecto.petpulseia.data.ChatMessage
import com.proyecto.petpulseia.data.DailyLog
import com.proyecto.petpulseia.data.PetProfile
import com.proyecto.petpulseia.data.WeatherInfo
import com.proyecto.petpulseia.data.ai.AgendaAiPayload
import com.proyecto.petpulseia.data.ai.AgendaAiBundle
import com.proyecto.petpulseia.data.ai.AiPromptBuilder
import com.proyecto.petpulseia.data.PetContextHelper
import com.proyecto.petpulseia.data.ai.ChatTriageAiDto
import com.proyecto.petpulseia.data.ai.ChatTriageResult
import com.proyecto.petpulseia.data.ai.HomeInsightsAiDto
import com.proyecto.petpulseia.data.ai.HomeInsightsContent
import com.proyecto.petpulseia.data.ai.SafeWalkAiDto
import com.proyecto.petpulseia.data.ai.SafeWalkRecommendation
import com.proyecto.petpulseia.data.ai.QuickSuggestionAiDto
import com.proyecto.petpulseia.data.ai.QuickSuggestionResult
import com.proyecto.petpulseia.data.ai.toContent
import com.proyecto.petpulseia.data.ai.UrgentCheckAiDto
import com.proyecto.petpulseia.data.ai.UrgentCheckResult
import com.proyecto.petpulseia.data.ai.WeeklyPlanAiDto
import com.proyecto.petpulseia.data.ai.WeeklyPlanContent
import com.proyecto.petpulseia.data.DailyWalkInsights
import com.proyecto.petpulseia.data.ai.VetSummaryAiDto
import com.proyecto.petpulseia.data.ai.VetSummaryContent
import com.proyecto.petpulseia.data.ai.WalkActivityAiDto
import com.proyecto.petpulseia.data.ai.WalkActivityAnalysis
import com.proyecto.petpulseia.data.ai.toBundle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import java.util.Calendar

class GroqWellnessService {

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    private val tag = "PetPulseGroq"

    suspend fun fetchAgendaInsights(
        pet: PetProfile,
        selectedDate: String,
        dayLog: DailyLog?,
        weekLogs: List<DailyLog>,
        dayEvents: List<AgendaEvent>,
        weekEvents: List<AgendaEvent>,
        reference: Calendar
    ): Result<AgendaAiBundle> = withContext(Dispatchers.IO) {
        val prompt = AiPromptBuilder.agendaAnalysisPrompt(
            pet = pet,
            selectedDate = selectedDate,
            dayLog = dayLog,
            weekLogs = weekLogs,
            dayEvents = dayEvents,
            weekEvents = weekEvents
        )
        val system = "Eres un veterinario preventivo. Devuelve solo JSON válido según el esquema pedido."

        GroqClient.chat(userPrompt = prompt, systemPrompt = system, jsonMode = true).fold(
            onSuccess = { raw ->
                try {
                    val cleaned = raw.removeJsonFence()
                    val payload = json.decodeFromString<AgendaAiPayload>(cleaned)
                    var bundle = payload.toBundle()
                    if (bundle.weeklyReport.periodLabel.isBlank()) {
                        bundle = bundle.copy(
                            weeklyReport = bundle.weeklyReport.copy(
                                periodLabel = AiPromptBuilder.weekPeriodLabel(reference)
                            )
                        )
                    }
                    Result.success(bundle)
                } catch (e: Exception) {
                    Log.e(tag, "Error parseando JSON de agenda", e)
                    Result.failure(e)
                }
            },
            onFailure = { Result.failure(it) }
        )
    }

    suspend fun generateHomeInsights(
        pet: PetProfile,
        ownerName: String,
        weekLogs: List<DailyLog>
    ): Result<HomeInsightsContent> = withContext(Dispatchers.IO) {
        val prompt = AiPromptBuilder.homeDiscoveryPrompt(pet, ownerName, weekLogs)
        val system = "Compañero curioso de PetPulse. Devuelve solo JSON válido. Tono divertido, no clínico. " +
            "OBLIGATORIO: usa la raza exacta del perfil del JSON del usuario; nunca sustituyas por criollo/mestizo/sin raza si el perfil indica otra raza."

        GroqClient.chat(userPrompt = prompt, systemPrompt = system, jsonMode = true).fold(
            onSuccess = { raw ->
                try {
                    val dto = json.decodeFromString<HomeInsightsAiDto>(raw.removeJsonFence())
                    Result.success(
                        HomeInsightsContent(
                            insightTitle = dto.insightTitle.trim(),
                            insightBody = dto.insightBody.trim(),
                            greeting = dto.greeting.trim(),
                            assistantMessage = dto.assistantMessage.trim(),
                            suggestions = dto.suggestions.map { it.trim() }.filter { it.isNotEmpty() }.take(2),
                            poweredByGroq = true
                        )
                    )
                } catch (e: Exception) {
                    Log.e(tag, "Error parseando JSON de home insights", e)
                    Result.failure(e)
                }
            },
            onFailure = { Result.failure(it) }
        )
    }

    suspend fun generateSafeWalkRecommendation(
        pet: PetProfile,
        weather: WeatherInfo,
        heatRisk: String
    ): Result<SafeWalkRecommendation> = withContext(Dispatchers.IO) {
        val prompt = AiPromptBuilder.safeWalkPrompt(pet, weather, heatRisk)
        val system = "Veterinario preventivo de paseos. Devuelve solo JSON válido."

        GroqClient.chat(userPrompt = prompt, systemPrompt = system, jsonMode = true).fold(
            onSuccess = { raw ->
                try {
                    val dto = json.decodeFromString<SafeWalkAiDto>(raw.removeJsonFence())
                    Result.success(
                        SafeWalkRecommendation(
                            recommendation = dto.recommendation.trim(),
                            suggestedWalkTiming = dto.suggestedWalkTiming.trim(),
                            poweredByGroq = true
                        )
                    )
                } catch (e: Exception) {
                    Log.e(tag, "Error parseando JSON de paseo seguro", e)
                    Result.failure(e)
                }
            },
            onFailure = { Result.failure(it) }
        )
    }

    suspend fun generateChatTriage(
        pet: PetProfile,
        recentMessages: List<ChatMessage>,
        userMessage: String,
        recentLogs: List<DailyLog>
    ): Result<ChatTriageResult> = withContext(Dispatchers.IO) {
        val prompt = AiPromptBuilder.chatTriagePrompt(pet, recentMessages, userMessage, recentLogs)
        val system = "Triaje veterinario preventivo PetPulse. Devuelve solo JSON válido."
        val age = PetContextHelper.formatAge(pet.birthDate)

        GroqClient.chat(userPrompt = prompt, systemPrompt = system, jsonMode = true).fold(
            onSuccess = { raw ->
                try {
                    val dto = json.decodeFromString<ChatTriageAiDto>(raw.removeJsonFence())
                    Result.success(ChatTriageResult.fromDto(dto, pet.name, pet.breed, age))
                } catch (e: Exception) {
                    Log.e(tag, "Error parseando triaje JSON", e)
                    Result.failure(e)
                }
            },
            onFailure = { Result.failure(it) }
        )
    }

    suspend fun generateQuickSuggestion(
        pet: PetProfile,
        category: String,
        recentLogs: List<DailyLog>
    ): Result<QuickSuggestionResult> = withContext(Dispatchers.IO) {
        val prompt = AiPromptBuilder.quickSuggestionPrompt(pet, category, recentLogs)
        val system = "Compañero PetPulse. Devuelve solo JSON válido. Tono útil y divertido. " +
            "OBLIGATORIO: respeta la raza exacta del perfil; nunca inventes criollo/mestizo si el perfil dice otra raza (p. ej. Bulldog)."

        GroqClient.chat(userPrompt = prompt, systemPrompt = system, jsonMode = true).fold(
            onSuccess = { raw ->
                try {
                    val dto = json.decodeFromString<QuickSuggestionAiDto>(raw.removeJsonFence())
                    Result.success(QuickSuggestionResult(dto.toContent(), poweredByGroq = true))
                } catch (e: Exception) {
                    Log.e(tag, "Error parseando sugerencia rápida JSON", e)
                    Result.failure(e)
                }
            },
            onFailure = { Result.failure(it) }
        )
    }

    suspend fun generateWeeklyPlan(
        pet: PetProfile,
        weekLogs: List<DailyLog>
    ): Result<WeeklyPlanContent> = withContext(Dispatchers.IO) {
        val prompt = AiPromptBuilder.weeklyPlanPrompt(pet, weekLogs)
        val system = "Planificador PetPulse. Solo JSON válido."
        GroqClient.chat(userPrompt = prompt, systemPrompt = system, jsonMode = true).fold(
            onSuccess = { raw ->
                try {
                    val dto = json.decodeFromString<WeeklyPlanAiDto>(raw.removeJsonFence())
                    Result.success(
                        WeeklyPlanContent(
                            title = dto.title.trim(),
                            items = dto.items.map { it.trim() }.filter { it.isNotEmpty() }.take(5),
                            tip = dto.tip.trim(),
                            poweredByGroq = true
                        )
                    )
                } catch (e: Exception) {
                    Result.failure(e)
                }
            },
            onFailure = { Result.failure(it) }
        )
    }

    suspend fun generateUrgentCheck(
        pet: PetProfile,
        symptom: String,
        extraNotes: String,
        hasPhoto: Boolean
    ): Result<UrgentCheckResult> = withContext(Dispatchers.IO) {
        val prompt = AiPromptBuilder.urgentCheckPrompt(pet, symptom, extraNotes, hasPhoto)
        val system = "Triaje urgente PetPulse. Solo JSON. Español."
        GroqClient.chat(userPrompt = prompt, systemPrompt = system, jsonMode = true).fold(
            onSuccess = { raw ->
                try {
                    val dto = json.decodeFromString<UrgentCheckAiDto>(raw.removeJsonFence())
                    val level = dto.urgencyLevel.uppercase().let {
                        when {
                            it.contains("ALTO") -> "ALTO"
                            it.contains("MEDIO") -> "MEDIO"
                            else -> "BAJO"
                        }
                    }
                    Result.success(
                        UrgentCheckResult(
                            urgencyLevel = level,
                            headline = dto.headline.trim(),
                            summary = dto.summary.trim(),
                            actionNow = dto.actionNow.trim(),
                            poweredByGroq = true
                        )
                    )
                } catch (e: Exception) {
                    Result.failure(e)
                }
            },
            onFailure = { Result.failure(it) }
        )
    }

    suspend fun generateVetSummary(
        pet: PetProfile,
        recentLogs: List<DailyLog>,
        upcomingEvents: List<AgendaEvent>
    ): Result<VetSummaryContent> = withContext(Dispatchers.IO) {
        val prompt = AiPromptBuilder.vetSummaryPrompt(pet, recentLogs, upcomingEvents)
        val system = "Asistente clínico PetPulse. Devuelve solo JSON válido. No diagnostiques."

        GroqClient.chat(userPrompt = prompt, systemPrompt = system, jsonMode = true).fold(
            onSuccess = { raw ->
                try {
                    val dto = json.decodeFromString<VetSummaryAiDto>(raw.removeJsonFence())
                    Result.success(
                        VetSummaryContent(
                            headline = dto.headline.trim(),
                            summary = dto.summary.trim(),
                            keyFindings = dto.keyFindings.map { it.trim() }.filter { it.isNotEmpty() },
                            questionsForVet = dto.questionsForVet.map { it.trim() }.filter { it.isNotEmpty() },
                            priorityLevel = dto.priorityLevel.uppercase().let {
                                when {
                                    it.contains("ALTO") -> "ALTO"
                                    it.contains("MEDIO") -> "MEDIO"
                                    else -> "BAJO"
                                }
                            },
                            poweredByGroq = true
                        )
                    )
                } catch (e: Exception) {
                    Log.e(tag, "Error parseando resumen vet JSON", e)
                    Result.failure(e)
                }
            },
            onFailure = { Result.failure(it) }
        )
    }

    suspend fun generateWalkActivityAnalysis(
        pet: PetProfile,
        logs: List<DailyLog>
    ): Result<WalkActivityAnalysis> = withContext(Dispatchers.IO) {
        val localInsight = DailyWalkInsights.medicalInsight(pet, logs)
        val prompt = AiPromptBuilder.walkActivityPrompt(pet, logs, localInsight)
        val system = "Veterinario preventivo PetPulse. Análisis de actividad por podómetro. Solo JSON válido."

        GroqClient.chat(userPrompt = prompt, systemPrompt = system, jsonMode = true).fold(
            onSuccess = { raw ->
                try {
                    val dto = json.decodeFromString<WalkActivityAiDto>(raw.removeJsonFence())
                    Result.success(
                        WalkActivityAnalysis(
                            headline = dto.headline.trim(),
                            analysis = dto.analysis.trim(),
                            keyPoints = dto.keyPoints.map { it.trim() }.filter { it.isNotEmpty() },
                            exerciseTips = dto.exerciseTips.map { it.trim() }.filter { it.isNotEmpty() },
                            concernLevel = dto.concernLevel.uppercase().let {
                                when {
                                    it.contains("ALTO") -> "ALTO"
                                    it.contains("MEDIO") -> "MEDIO"
                                    else -> "BAJO"
                                }
                            },
                            poweredByGroq = true
                        )
                    )
                } catch (e: Exception) {
                    Log.e(tag, "Error parseando análisis de pasos JSON", e)
                    Result.failure(e)
                }
            },
            onFailure = { Result.failure(it) }
        )
    }

    private fun String.removeJsonFence(): String {
        var s = trim()
        if (s.startsWith("```")) {
            s = s.removePrefix("```json").removePrefix("```").trim()
        }
        if (s.endsWith("```")) {
            s = s.removeSuffix("```").trim()
        }
        return s
    }

    companion object {
        @Volatile
        private var instance: GroqWellnessService? = null

        fun getInstance(): GroqWellnessService {
            return instance ?: synchronized(this) {
                instance ?: GroqWellnessService().also { instance = it }
            }
        }
    }
}
