package com.proyecto.petpulseia.ui.walks

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.proyecto.petpulseia.theme.*
import kotlin.math.cos
import kotlin.math.sin
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import com.proyecto.petpulseia.data.DefaultPetPulseRepository
import com.proyecto.petpulseia.data.WeatherManager
import com.proyecto.petpulseia.data.ai.SafeWalkRecommendation
import com.proyecto.petpulseia.data.groq.GroqConfig
import com.proyecto.petpulseia.data.groq.SafeWalkLocalEngine
import com.proyecto.petpulseia.data.groq.SafeWalkRecommendationLoader
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SafeWalksScreen(
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val repository = remember { DefaultPetPulseRepository.getInstance(context) }
    val petProfile by repository.petProfile.collectAsState()
    
    val weatherManager = remember { WeatherManager.getInstance(context) }
    val weatherInfo by weatherManager.weatherState.collectAsState()
    val isWeatherLoading by weatherManager.isLoading.collectAsState()
    
    val coroutineScope = rememberCoroutineScope()

    LaunchedEffect(Unit) {
        weatherManager.refreshWeather()
    }

    // Animation for the pointer gauge needle
    val needleValue = remember { Animatable(0f) }
    
    val info = weatherInfo ?: com.proyecto.petpulseia.data.WeatherInfo()

    val heatRisk = remember(info.temperature, info.humidity) {
        val tempVal = info.temperature
        val humidityVal = info.humidity
        when {
            tempVal >= 28f || (tempVal >= 24f && humidityVal > 70) -> "ALTO"
            tempVal >= 20f || (tempVal >= 18f && humidityVal > 60) -> "MEDIO"
            else -> "BAJO"
        }
    }

    var walkRecommendation by remember { mutableStateOf<SafeWalkRecommendation?>(null) }
    var walkRecLoading by remember { mutableStateOf(true) }

    LaunchedEffect(
        petProfile?.id,
        info.temperature,
        info.humidity,
        info.asphaltTemp,
        info.riskLevel,
        heatRisk
    ) {
        walkRecLoading = true
        walkRecommendation = SafeWalkRecommendationLoader.load(petProfile, info, heatRisk)
        walkRecLoading = false
    }

    val displayWalkRec = walkRecommendation
        ?: SafeWalkLocalEngine.build(petProfile, info, heatRisk)

    val targetNeedle = when {
        info.asphaltTemp < 35f -> {
            0.05f + (info.asphaltTemp - 10f) / (35f - 10f) * (0.33f - 0.05f)
        }
        info.asphaltTemp < 45f -> {
            0.33f + (info.asphaltTemp - 35f) / (45f - 35f) * (0.67f - 0.33f)
        }
        else -> {
            0.67f + (info.asphaltTemp - 45f) / (60f - 45f) * (0.95f - 0.67f)
        }
    }.coerceIn(0.05f, 0.95f)

    LaunchedEffect(info.asphaltTemp) {
        needleValue.animateTo(
            targetValue = targetNeedle,
            animationSpec = tween(durationMillis = 1500)
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Paseos Seguros", fontWeight = FontWeight.Bold, color = GreenDark) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(imageVector = Icons.Default.ArrowBack, contentDescription = "Regresar", tint = GreenPrimary)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent)
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(horizontal = 16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Weather Card (Dynamic)
            val weatherEmoji = if (info.isSunny) "☀️" else "☁️"
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = GreenPrimary),
                elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("📍 ${info.city}", fontSize = 14.sp, color = Color.White.copy(alpha = 0.8f), fontWeight = FontWeight.Medium)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text("${info.temperature.toInt()}°C", fontSize = 48.sp, fontWeight = FontWeight.Bold, color = Color.White)
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "${info.description} • Sensación ${(info.temperature * 1.05f).toInt()}°C",
                                fontSize = 13.sp,
                                color = AccentAmber,
                                fontWeight = FontWeight.Bold,
                                maxLines = 2
                            )
                        }
                        Text(weatherEmoji, fontSize = 48.sp, modifier = Modifier.padding(start = 8.dp))
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Text(
                            text = "💧 Humedad: ${info.humidity}%",
                            fontSize = 12.sp,
                            color = Color.White.copy(alpha = 0.85f),
                            maxLines = 1,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = "💨 Viento: ${info.windSpeed.toInt()} km/h",
                            fontSize = 12.sp,
                            color = Color.White.copy(alpha = 0.85f),
                            maxLines = 1,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    
                    Spacer(modifier = Modifier.height(12.dp))
                    Divider(color = Color.White.copy(alpha = 0.2f))
                    Spacer(modifier = Modifier.height(12.dp))
                    
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (isWeatherLoading) "Actualizando clima..." else "Última actualización: En tiempo real",
                            color = Color.White.copy(alpha = 0.7f),
                            fontSize = 11.sp
                        )
                        
                        Button(
                            onClick = {
                                coroutineScope.launch {
                                    weatherManager.refreshWeather()
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = Color.White.copy(alpha = 0.2f)),
                            shape = RoundedCornerShape(8.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                            modifier = Modifier.height(28.dp),
                            enabled = !isWeatherLoading
                        ) {
                            if (isWeatherLoading) {
                                CircularProgressIndicator(
                                    color = Color.White,
                                    modifier = Modifier.size(12.dp),
                                    strokeWidth = 1.5.dp
                                )
                            } else {
                                Text("🔄 Actualizar", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            // Gauge Custom Canvas Card
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "Temperatura del Asfalto",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = NeutralTextDark
                    )

                    Spacer(modifier = Modifier.height(20.dp))

                    // Speedometer Dial Gauge Custom Draw in Compose Canvas
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.size(200.dp)
                    ) {
                        Canvas(modifier = Modifier.size(180.dp)) {
                            val w = size.width
                            val h = size.height

                            val strokeW = 12.dp.toPx()
                            val center = Offset(w / 2f, h * 0.75f)
                            val radius = w / 2f - strokeW

                            // Draw arc segments (Green -> Orange -> Red)
                            // Standard arc goes from 180 degrees (left) to 360 (right).
                            // Start angle: 180f, sweep angle: 180f
                            // Safe (green): 60f, Warning (orange): 60f, Danger (red): 60f
                            drawArc(
                                color = Color(0xFF4CAF50).copy(alpha = 0.8f),
                                startAngle = 180f,
                                sweepAngle = 60f,
                                useCenter = false,
                                style = Stroke(width = strokeW, cap = StrokeCap.Round),
                                size = Size(radius * 2, radius * 2),
                                topLeft = Offset(strokeW, h * 0.75f - radius)
                            )
                            drawArc(
                                color = Color(0xFFFF9800).copy(alpha = 0.8f),
                                startAngle = 240f,
                                sweepAngle = 60f,
                                useCenter = false,
                                style = Stroke(width = strokeW, cap = StrokeCap.Round),
                                size = Size(radius * 2, radius * 2),
                                topLeft = Offset(strokeW, h * 0.75f - radius)
                            )
                            drawArc(
                                color = Color(0xFFE53935).copy(alpha = 0.8f),
                                startAngle = 300f,
                                sweepAngle = 60f,
                                useCenter = false,
                                style = Stroke(width = strokeW, cap = StrokeCap.Round),
                                size = Size(radius * 2, radius * 2),
                                topLeft = Offset(strokeW, h * 0.75f - radius)
                            )

                            // Draw pointer needle
                            val needleAngleDeg = 180f + (needleValue.value * 180f)
                            val needleAngleRad = Math.toRadians(needleAngleDeg.toDouble())

                            val needleLength = radius * 0.8f
                            val endX = center.x + needleLength * cos(needleAngleRad).toFloat()
                            val endY = center.y + needleLength * sin(needleAngleRad).toFloat()

                            drawLine(
                                color = GreenDark,
                                start = center,
                                end = Offset(endX, endY),
                                strokeWidth = 4.dp.toPx(),
                                cap = StrokeCap.Round
                            )

                            // Needle center pivot circle
                            drawCircle(
                                color = GreenDark,
                                radius = 8.dp.toPx(),
                                center = center
                            )
                            drawCircle(
                                color = AccentAmber,
                                radius = 4.dp.toPx(),
                                center = center
                            )
                        }

                        // Risk status display label below pivot
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.offset(y = 45.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(
                                        when (info.riskLevel) {
                                            "ALTO" -> Color(0xFFFFEBEE)
                                            "MEDIO" -> Color(0xFFFFF3E0)
                                            else -> Color(0xFFE8F5E9)
                                        }
                                    )
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = when (info.riskLevel) {
                                        "ALTO" -> "🚨 RIESGO ALTO"
                                        "MEDIO" -> "⚠️ RIESGO MEDIO"
                                        else -> "✅ RIESGO BAJO"
                                    },
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = when (info.riskLevel) {
                                        "ALTO" -> Color.Red
                                        "MEDIO" -> AccentOrange
                                        else -> GreenPrimary
                                    }
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "${info.asphaltTemp.toInt()}°C",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = NeutralTextDark
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    // Dynamic cards calculations (Veterinary AI clinical factors)
                    val asphaltVal = info.asphaltTemp
                    val tempVal = info.temperature
                    val humidityVal = info.humidity

                    val asphaltCardTitle = when {
                        asphaltVal >= 45f -> "Asfalto: 🔥 ${asphaltVal.toInt()}°C"
                        asphaltVal >= 35f -> "Asfalto: ⚠️ ${asphaltVal.toInt()}°C"
                        else -> "Asfalto: ✅ ${asphaltVal.toInt()}°C"
                    }
                    val asphaltCardDesc = when {
                        asphaltVal >= 45f -> "Peligro: Quemaduras"
                        asphaltVal >= 35f -> "Precaución: Caliente"
                        else -> "Superficie Segura"
                    }
                    val asphaltCardIconColor = when {
                        asphaltVal >= 45f -> Color(0xFFE53935)
                        asphaltVal >= 35f -> AccentOrange
                        else -> GreenPrimary
                    }
                    val asphaltCardIcon = if (asphaltVal >= 35f) Icons.Default.Warning else Icons.Default.Info

                    val healthCardTitle = when (heatRisk) {
                        "ALTO" -> "Térmico: 🚨 Crítico"
                        "MEDIO" -> "Térmico: ⚠️ Moderado"
                        else -> "Térmico: ✅ Excelente"
                    }
                    val healthCardDesc = when (heatRisk) {
                        "ALTO" -> "Riesgo de Golpe Calor"
                        "MEDIO" -> "Vigilar deshidratación"
                        else -> "Paseo Seguro e Ideal"
                    }
                    val healthCardIconColor = when (heatRisk) {
                        "ALTO" -> Color(0xFFE53935)
                        "MEDIO" -> AccentOrange
                        else -> GreenPrimary
                    }
                    val healthCardIcon = if (heatRisk != "BAJO") Icons.Default.Warning else Icons.Default.Info

                    // Extreme temperature alerts icons row (Dynamic!)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Card(
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(containerColor = GreenLight)
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Icon(asphaltCardIcon, contentDescription = "Asfalto", tint = asphaltCardIconColor, modifier = Modifier.size(20.dp))
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(asphaltCardTitle, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = NeutralTextDark)
                                Text(asphaltCardDesc, fontSize = 9.sp, color = NeutralTextGrey)
                            }
                        }

                        Card(
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(containerColor = GreenLight)
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Icon(healthCardIcon, contentDescription = "Salud", tint = healthCardIconColor, modifier = Modifier.size(20.dp))
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(healthCardTitle, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = NeutralTextDark)
                                Text(healthCardDesc, fontSize = 9.sp, color = NeutralTextGrey)
                            }
                        }
                    }
                }
            }

            WalkPedometerCard(
                petName = petProfile?.name ?: "tu mascota",
                repository = repository
            )

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                border = BorderStroke(1.dp, Color(0xFFEEEEEE))
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "💡 Recomendación Preventiva de la IA",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = GreenPrimary
                    )
                    when {
                        walkRecLoading -> {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    color = GreenPrimary,
                                    strokeWidth = 2.dp
                                )
                                Text(
                                    text = "Consultando Groq…",
                                    fontSize = 12.sp,
                                    color = NeutralTextGrey
                                )
                            }
                        }
                        else -> {
                            if (displayWalkRec.poweredByGroq) {
                                Text(
                                    text = "Generado con Groq",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = GreenPrimary
                                )
                            } else if (!GroqConfig.isConfigured()) {
                                Text(
                                    text = "Motor local (añade groq.api.key)",
                                    fontSize = 10.sp,
                                    color = AccentOrange
                                )
                            }
                            Text(
                                text = displayWalkRec.recommendation,
                                fontSize = 13.sp,
                                color = NeutralTextDark,
                                lineHeight = 18.sp
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(GreenSecondary)
                            .padding(12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (walkRecLoading) "Calculando horario ideal…" else displayWalkRec.suggestedWalkTiming,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = GreenDark,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

