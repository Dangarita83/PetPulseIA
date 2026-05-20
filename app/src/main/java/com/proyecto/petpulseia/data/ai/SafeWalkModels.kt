package com.proyecto.petpulseia.data.ai

import kotlinx.serialization.Serializable

@Serializable
data class SafeWalkAiDto(
    val recommendation: String,
    val suggestedWalkTiming: String
)

data class SafeWalkRecommendation(
    val recommendation: String,
    val suggestedWalkTiming: String,
    val poweredByGroq: Boolean
)
