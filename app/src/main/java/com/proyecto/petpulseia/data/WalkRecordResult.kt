package com.proyecto.petpulseia.data

data class WalkRecordResult(
    val xpGained: Int,
    val steps: Int,
    val durationSeconds: Long,
    val savedToBitacora: Boolean,
    val message: String
)
