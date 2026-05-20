package com.proyecto.petpulseia.data.ai

import kotlinx.serialization.Serializable

@Serializable
data class HomeInsightsAiDto(
    val insightTitle: String,
    val insightBody: String,
    val greeting: String,
    val assistantMessage: String,
    val suggestions: List<String>
)

data class HomeInsightsContent(
    val insightTitle: String,
    val insightBody: String,
    val greeting: String,
    val assistantMessage: String,
    val suggestions: List<String>,
    val poweredByGroq: Boolean
)
