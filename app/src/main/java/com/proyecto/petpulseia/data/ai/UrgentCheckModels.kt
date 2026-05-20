package com.proyecto.petpulseia.data.ai

import kotlinx.serialization.Serializable

@Serializable
data class UrgentCheckAiDto(
    val urgencyLevel: String,
    val headline: String,
    val summary: String,
    val actionNow: String
)

data class UrgentCheckResult(
    val urgencyLevel: String,
    val headline: String,
    val summary: String,
    val actionNow: String,
    val poweredByGroq: Boolean
)
