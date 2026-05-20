package com.proyecto.petpulseia.data.ai

import com.proyecto.petpulseia.ui.main.SuggestionContent
import kotlinx.serialization.Serializable

@Serializable
data class QuickSuggestionAiDto(
    val title: String,
    val description: String,
    val recommendations: List<String>,
    val warnings: List<String>,
    val funFact: String? = null
)

data class QuickSuggestionResult(
    val content: SuggestionContent,
    val poweredByGroq: Boolean
)

fun QuickSuggestionAiDto.toContent(): SuggestionContent = SuggestionContent(
    title = title.trim(),
    description = description.trim(),
    recommendations = recommendations.map { it.trim() }.filter { it.isNotEmpty() }.take(5),
    warnings = warnings.map { it.trim() }.filter { it.isNotEmpty() }.take(4),
    funFact = funFact?.trim()?.takeIf { it.isNotEmpty() }
)
