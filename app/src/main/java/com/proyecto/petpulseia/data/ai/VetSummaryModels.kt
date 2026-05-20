package com.proyecto.petpulseia.data.ai

import kotlinx.serialization.Serializable

@Serializable
data class VetSummaryAiDto(
    val headline: String,
    val summary: String,
    val keyFindings: List<String>,
    val questionsForVet: List<String>,
    val priorityLevel: String
)

data class VetSummaryContent(
    val headline: String,
    val summary: String,
    val keyFindings: List<String>,
    val questionsForVet: List<String>,
    val priorityLevel: String,
    val poweredByGroq: Boolean
)
