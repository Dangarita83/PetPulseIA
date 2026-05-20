package com.proyecto.petpulseia.data

data class WeeklyPlanTaskResult(
    val xpGained: Int,
    val allCompleted: Boolean,
    val weeklyPlanStreak: Int,
    val message: String
)
