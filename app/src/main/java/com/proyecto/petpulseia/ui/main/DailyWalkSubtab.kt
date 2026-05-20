package com.proyecto.petpulseia.ui.main

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.DirectionsWalk
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.proyecto.petpulseia.data.DailyLog
import com.proyecto.petpulseia.data.DailyWalkInsights
import com.proyecto.petpulseia.data.PetProfile
import com.proyecto.petpulseia.data.ai.WalkActivityAnalysis
import com.proyecto.petpulseia.data.groq.GroqConfig
import com.proyecto.petpulseia.data.groq.WalkActivityAnalysisLoader
import com.proyecto.petpulseia.data.groq.WalkActivityLocalEngine
import com.proyecto.petpulseia.theme.*
import kotlinx.coroutines.launch
import com.proyecto.petpulseia.walks.formatWalkDuration

@Composable
fun DailyWalkSubtab(
    pet: PetProfile,
    dailyLogs: List<DailyLog>
) {
    val summary = remember(pet.id, dailyLogs) { DailyWalkInsights.buildSummary(pet, dailyLogs) }
    val insight = remember(pet.id, dailyLogs) { DailyWalkInsights.medicalInsight(pet, dailyLogs) }

    val scope = rememberCoroutineScope()
    var aiLoading by remember { mutableStateOf(true) }
    var aiAnalysis by remember { mutableStateOf<WalkActivityAnalysis?>(null) }

    fun loadAi() {
        scope.launch {
            aiLoading = true
            aiAnalysis = WalkActivityAnalysisLoader.load(pet, dailyLogs)
            aiLoading = false
        }
    }

    LaunchedEffect(pet.id, dailyLogs.size) {
        loadAi()
    }

    val displayAi = aiAnalysis ?: WalkActivityLocalEngine.build(pet, dailyLogs)

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = GreenPrimary)
        ) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.DirectionsWalk, null, tint = Color.White, modifier = Modifier.size(26.dp))
                    Spacer(Modifier.width(10.dp))
                    Text("Pasos de hoy", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                }
                Text(
                    if (summary.todaySteps > 0) "~${summary.todaySteps}" else "—",
                    fontSize = 40.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
                Text(
                    if (summary.todayDurationSeconds > 0) {
                        "Duración: ${formatWalkDuration(summary.todayDurationSeconds)}"
                    } else {
                        "Sin paseo registrado hoy (usa el podómetro en Paseos Seguros)"
                    },
                    fontSize = 12.sp,
                    color = Color.White.copy(alpha = 0.9f)
                )
                Text(
                    "Objetivo orientativo: ~${summary.suggestedDailyTarget} pasos/día",
                    fontSize = 11.sp,
                    color = Color.White.copy(alpha = 0.75f)
                )
            }
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White)
        ) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Últimos 7 días", fontWeight = FontWeight.Bold, color = GreenDark, fontSize = 15.sp)
                Text(insight.trendLabel, fontSize = 12.sp, color = GreenPrimary, fontWeight = FontWeight.SemiBold)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(120.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom
                ) {
                    val maxSteps = (summary.last7Days.maxOfOrNull { it.steps } ?: summary.suggestedDailyTarget)
                        .coerceAtLeast(1)
                    if (summary.last7Days.isEmpty()) {
                        Text(
                            "Aún no hay datos. Completa un paseo con el podómetro.",
                            fontSize = 12.sp,
                            color = NeutralTextGrey,
                            modifier = Modifier.align(Alignment.CenterVertically)
                        )
                    } else {
                        summary.last7Days.forEach { day ->
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.weight(1f)
                            ) {
                                val barFraction = day.steps.toFloat() / maxSteps.toFloat()
                                Canvas(
                                    modifier = Modifier
                                        .width(24.dp)
                                        .height(72.dp)
                                ) {
                                    val barH = size.height * barFraction.coerceIn(0.05f, 1f)
                                    drawRoundRect(
                                        color = androidx.compose.ui.graphics.Color(0xFF4CAF50),
                                        topLeft = Offset(0f, size.height - barH),
                                        size = Size(size.width, barH),
                                        cornerRadius = CornerRadius(6f, 6f)
                                    )
                                }
                                Text(
                                    day.steps.toString(),
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = NeutralTextDark
                                )
                                Text(
                                    day.dateLabel.take(6),
                                    fontSize = 8.sp,
                                    color = NeutralTextGrey,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
                HorizontalDivider(color = GreenLight)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Column {
                        Text("Total semana", fontSize = 11.sp, color = NeutralTextGrey)
                        Text("${summary.weekTotalSteps}", fontWeight = FontWeight.Bold, color = GreenDark)
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text("Promedio/día con paseo", fontSize = 11.sp, color = NeutralTextGrey)
                        Text("~${summary.weekAverageSteps}", fontWeight = FontWeight.Bold, color = GreenDark)
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text("Días activos", fontSize = 11.sp, color = NeutralTextGrey)
                        Text("${summary.daysWithWalk}/7", fontWeight = FontWeight.Bold, color = GreenDark)
                    }
                }
            }
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            border = androidx.compose.foundation.BorderStroke(1.dp, GreenSecondary)
        ) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.AutoAwesome, null, tint = GreenPrimary, modifier = Modifier.size(22.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            "Análisis IA de actividad",
                            fontWeight = FontWeight.Bold,
                            color = GreenDark,
                            fontSize = 15.sp
                        )
                    }
                    if (!aiLoading) {
                        TextButton(onClick = { loadAi() }) {
                            Text("Actualizar", fontSize = 11.sp, color = GreenPrimary)
                        }
                    }
                }
                when {
                    aiLoading -> {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                color = GreenPrimary,
                                strokeWidth = 2.dp
                            )
                            Text(
                                if (GroqConfig.isConfigured()) "Consultando Groq…" else "Generando análisis local…",
                                fontSize = 12.sp,
                                color = NeutralTextGrey
                            )
                        }
                    }
                    else -> {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                displayAi.headline,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                color = GreenDark,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                displayAi.concernLevel,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = when (displayAi.concernLevel) {
                                    "ALTO" -> Color.Red
                                    "MEDIO" -> AccentOrange
                                    else -> GreenPrimary
                                }
                            )
                        }
                        if (displayAi.poweredByGroq) {
                            Text("Generado con Groq ✓", fontSize = 10.sp, color = GreenPrimary, fontWeight = FontWeight.SemiBold)
                        } else if (!GroqConfig.isConfigured()) {
                            Text(
                                "Motor local (añade groq.api.key en local.properties)",
                                fontSize = 10.sp,
                                color = AccentOrange
                            )
                        }
                        Text(displayAi.analysis, fontSize = 13.sp, color = NeutralTextDark, lineHeight = 18.sp)
                        Text("Puntos clave", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = GreenDark)
                        displayAi.keyPoints.forEach { point ->
                            Text("• $point", fontSize = 12.sp, color = NeutralTextDark, lineHeight = 16.sp)
                        }
                        Text("Consejos de ejercicio", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = GreenDark)
                        displayAi.exerciseTips.forEach { tip ->
                            Text("• $tip", fontSize = 12.sp, color = NeutralTextDark, lineHeight = 16.sp)
                        }
                    }
                }
            }
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(
                containerColor = when (insight.vetPriorityHint) {
                    "MEDIO" -> Color(0xFFFFF3E0)
                    else -> GreenLight.copy(alpha = 0.5f)
                }
            )
        ) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Info, null, tint = GreenPrimary, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        "Lectura automática (reglas)",
                        fontWeight = FontWeight.Bold,
                        color = GreenDark,
                        fontSize = 14.sp
                    )
                }
                Text(
                    insight.activityLevel,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    color = if (insight.activityLevel.contains("Bajo")) AccentOrange else GreenPrimary
                )
                insight.diagnosticNotes.forEach { note ->
                    Text("• $note", fontSize = 12.sp, color = NeutralTextDark, lineHeight = 16.sp)
                }
                Text(
                    insight.recommendedAction,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = GreenDark,
                    lineHeight = 16.sp
                )
                Text(
                    "Esta lectura alimenta el PDF y el resumen veterinario. El análisis IA arriba la personaliza con Groq.",
                    fontSize = 10.sp,
                    color = NeutralTextGrey
                )
            }
        }
    }
}
