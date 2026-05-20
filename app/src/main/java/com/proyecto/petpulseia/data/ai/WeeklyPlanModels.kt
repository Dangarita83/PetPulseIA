package com.proyecto.petpulseia.data.ai

import kotlinx.serialization.Serializable

@Serializable
data class WeeklyPlanAiDto(
    val title: String,
    val items: List<String>,
    val tip: String
)

data class WeeklyPlanContent(
    val title: String,
    val items: List<String>,
    val tip: String,
    val poweredByGroq: Boolean
)
