package com.proyecto.petpulseia.data.ai

import kotlinx.serialization.Serializable

@Serializable
data class WalkActivityAiDto(
    val headline: String,
    val analysis: String,
    val keyPoints: List<String>,
    val exerciseTips: List<String>,
    val concernLevel: String
)

data class WalkActivityAnalysis(
    val headline: String,
    val analysis: String,
    val keyPoints: List<String>,
    val exerciseTips: List<String>,
    val concernLevel: String,
    val poweredByGroq: Boolean
)
