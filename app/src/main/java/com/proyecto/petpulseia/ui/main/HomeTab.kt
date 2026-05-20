package com.proyecto.petpulseia.ui.main

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation3.runtime.NavKey
import androidx.compose.ui.window.Dialog
import com.proyecto.petpulseia.data.AuthManager
import com.proyecto.petpulseia.data.DefaultPetPulseRepository
import com.proyecto.petpulseia.data.WeatherManager
import com.proyecto.petpulseia.data.ai.HomeInsightsContent
import com.proyecto.petpulseia.data.groq.GroqConfig
import com.proyecto.petpulseia.data.groq.HomeInsightsLoader
import com.proyecto.petpulseia.data.groq.HomeInsightsLocalEngine
import com.proyecto.petpulseia.data.WeekComparisonEngine
import com.proyecto.petpulseia.data.WeeklyPlanHelper
import com.proyecto.petpulseia.data.ai.WeeklyPlanContent
import com.proyecto.petpulseia.data.groq.QuickSuggestionLoader
import com.proyecto.petpulseia.data.groq.WeeklyPlanLoader
import com.proyecto.petpulseia.ui.components.PetPhotoAvatar
import com.proyecto.petpulseia.ui.components.UrgentCheckSheet
import com.proyecto.petpulseia.ui.main.SuggestionContent
import com.proyecto.petpulseia.theme.*
import kotlinx.coroutines.launch

@Composable
fun HomeTab(
    onNavigate: (NavKey) -> Unit,
    onOpenWalks: () -> Unit,
    onOpenDailyLog: () -> Unit,
    onOpenChat: () -> Unit = {}
) {
    val context = LocalContext.current
    val repository = DefaultPetPulseRepository.getInstance(context)
    val petProfile by repository.petProfile.collectAsState()
    val dailyLogs by repository.dailyLogs.collectAsState()
    val pets by repository.pets.collectAsState()
    val coroutineScope = rememberCoroutineScope()
    val authManager = remember { AuthManager.getInstance(context) }
    val userEmail by authManager.currentUserEmail.collectAsState()
    val userProfile by authManager.currentUserProfile.collectAsState()
    val ownerName = remember(userEmail, userProfile) { authManager.displayName() }

    var homeInsights by remember { mutableStateOf<HomeInsightsContent?>(null) }
    var homeInsightsLoading by remember { mutableStateOf(true) }

    var activeSuggestionCategory by remember { mutableStateOf<String?>(null) }
    var selectedBadgeForDialog by remember { mutableStateOf<Triple<String, String, String>?>(null) }
    var weeklyPlan by remember { mutableStateOf<WeeklyPlanContent?>(null) }
    var weeklyPlanLoading by remember { mutableStateOf(true) }
    var showUrgentSheet by remember { mutableStateOf(false) }
    var planTaskFeedback by remember { mutableStateOf<String?>(null) }

    val weatherManager = remember { WeatherManager.getInstance(context) }
    val weatherInfo by weatherManager.weatherState.collectAsState()
    val isWeatherLoading by weatherManager.isLoading.collectAsState()

    LaunchedEffect(Unit) {
        if (weatherInfo == null) {
            weatherManager.refreshWeather()
        }
    }

    val pet = petProfile ?: return

    val weekComparison = remember(pet.id, dailyLogs.size) {
        WeekComparisonEngine.compare(pet.name, dailyLogs)
    }

    LaunchedEffect(pet.id, dailyLogs.size, ownerName) {
        homeInsightsLoading = true
        homeInsights = HomeInsightsLoader.load(pet, ownerName, dailyLogs.takeLast(7))
        homeInsightsLoading = false
    }

    LaunchedEffect(pet.id, dailyLogs.size) {
        weeklyPlanLoading = true
        weeklyPlan = WeeklyPlanLoader.load(pet, dailyLogs.takeLast(14))
        weeklyPlanLoading = false
    }

    val displayInsights = homeInsights
        ?: HomeInsightsLocalEngine.build(pet, ownerName, dailyLogs.takeLast(7))

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Upper Header Section
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "Asistente PetPulse",
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    color = GreenDark
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(start = 2.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF4CAF50))
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Monitoreo en Línea",
                        fontSize = 12.sp,
                        color = NeutralTextGrey,
                        fontWeight = FontWeight.Medium
                    )
                }
            }

            // Quick daily log button (+50 XP)
            Button(
                onClick = onOpenDailyLog,
                colors = ButtonDefaults.buttonColors(containerColor = AccentOrange),
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                modifier = Modifier.height(38.dp)
            ) {
                Icon(Icons.Default.Add, contentDescription = "Log", modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Registrar Día", fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
        }

        // 🐾 Carrusel de Mascotas (Selector Multimascota Premium)
        Text(
            text = "Mis Mascotas en Monitoreo",
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            color = GreenDark,
            modifier = Modifier.padding(top = 4.dp, bottom = 2.dp)
        )

        LazyRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            contentPadding = PaddingValues(vertical = 4.dp)
        ) {
            items(pets) { petItem ->
                val isActive = petItem.id == pet.id
                val avatarGradient = when (petItem.species.lowercase()) {
                    "perro" -> Brush.linearGradient(listOf(Color(0xFFE8F5E9), Color(0xFFC8E6C9)))
                    "gato" -> Brush.linearGradient(listOf(Color(0xFFFFF3E0), Color(0xFFFFE0B2)))
                    else -> Brush.linearGradient(listOf(Color(0xFFE1F5FE), Color(0xFFB3E5FC)))
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .width(72.dp)
                        .clickable {
                            coroutineScope.launch {
                                repository.selectActivePet(petItem.id)
                            }
                        }
                ) {
                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .border(
                                width = if (isActive) 3.dp else 1.dp,
                                color = if (isActive) GreenPrimary else Color(0xFFE0E0E0),
                                shape = CircleShape
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        PetPhotoAvatar(
                            photoUri = petItem.photoUri,
                            size = 64.dp,
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(avatarGradient),
                        )

                        // Glowing monitoring indicator
                        if (isActive) {
                            Box(
                                modifier = Modifier
                                    .size(14.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFF4CAF50))
                                    .border(2.dp, Color.White, CircleShape)
                                    .align(Alignment.BottomEnd)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = petItem.name,
                        fontSize = 12.sp,
                        fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium,
                        color = if (isActive) GreenDark else NeutralTextGrey,
                        maxLines = 1,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                    )
                }
            }

            // "+" Add pet button at the end
            item {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .width(72.dp)
                        .clickable { onNavigate(com.proyecto.petpulseia.Register) }
                ) {
                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .clip(CircleShape)
                            .background(Color(0xFFF5F5F5))
                            .border(1.dp, Color(0xFFE0E0E0), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = "Agregar Mascota",
                            tint = GreenPrimary,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Añadir",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = NeutralTextGrey,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                    )
                }
            }
        }

        // Weather Alert walking card (Android Compact 8 teaser)
        val info = weatherInfo ?: com.proyecto.petpulseia.data.WeatherInfo()
        val weatherEmoji = if (info.isSunny) "☀️" else "☁️"
        
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { onOpenWalks() },
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(
                containerColor = when (info.riskLevel) {
                    "ALTO" -> Color(0xFFFFEBEE).copy(alpha = 0.6f)
                    "MEDIO" -> AccentOrange.copy(alpha = 0.08f)
                    else -> Color(0xFFE8F5E9).copy(alpha = 0.6f)
                }
            ),
            border = BorderStroke(
                width = 1.dp,
                brush = Brush.linearGradient(
                    listOf(
                        when (info.riskLevel) {
                            "ALTO" -> Color.Red.copy(alpha = 0.4f)
                            "MEDIO" -> AccentOrange.copy(alpha = 0.4f)
                            else -> GreenPrimary.copy(alpha = 0.4f)
                        },
                        when (info.riskLevel) {
                            "ALTO" -> Color.Red.copy(alpha = 0.1f)
                            "MEDIO" -> AccentOrange.copy(alpha = 0.1f)
                            else -> GreenPrimary.copy(alpha = 0.1f)
                        }
                    )
                )
            )
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Text(weatherEmoji, fontSize = 32.sp)
                    Spacer(modifier = Modifier.width(16.dp))
                    Column {
                        Text(
                            text = "Alerta: Paseo Seguro (${info.city})",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = NeutralTextDark
                        )
                        Text(
                            text = "${info.description} a ${info.temperature.toInt()}°C. Asfalto: ${info.asphaltTemp.toInt()}°C. Riesgo ${info.riskLevel}.",
                            fontSize = 12.sp,
                            color = NeutralTextGrey
                        )
                    }
                }
                Icon(
                    imageVector = Icons.Default.ChevronRight,
                    contentDescription = "Ver Clima",
                    tint = when (info.riskLevel) {
                        "ALTO" -> Color.Red
                        "MEDIO" -> AccentOrange
                        else -> GreenPrimary
                    }
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = { showUrgentSheet = true },
                modifier = Modifier.weight(1f),
                colors = ButtonDefaults.buttonColors(containerColor = AccentOrange),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text("¿Es urgente?", fontWeight = FontWeight.Bold, fontSize = 12.sp)
            }
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Comparación semanal", fontWeight = FontWeight.Bold, color = GreenDark, fontSize = 14.sp)
                Text(weekComparison.summary, fontSize = 13.sp, lineHeight = 18.sp)
                weekComparison.highlights.forEach { Text("• $it", fontSize = 12.sp, color = NeutralTextGrey) }
            }
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        if (weeklyPlanLoading) "Plan semanal…" else (weeklyPlan?.title ?: "Plan de la semana"),
                        fontWeight = FontWeight.Bold,
                        color = GreenDark,
                        fontSize = 14.sp,
                        modifier = Modifier.weight(1f)
                    )
                    if (!weeklyPlanLoading && weeklyPlan != null) {
                        val planItems = weeklyPlan!!.items
                        val done = WeeklyPlanHelper.completedItemsForCurrentWeek(pet)
                        Text(
                            "${done.count { it in planItems }}/${planItems.size}",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = GreenPrimary
                        )
                    }
                }
                if (!weeklyPlanLoading && weeklyPlan != null) {
                    Text(
                        "🔥 Racha del plan: ${pet.weeklyPlanStreak} semana(s) completas",
                        fontSize = 11.sp,
                        color = AccentOrange,
                        fontWeight = FontWeight.SemiBold
                    )
                    val planItems = weeklyPlan!!.items
                    val completed = WeeklyPlanHelper.completedItemsForCurrentWeek(pet)
                    planItems.forEach { item ->
                        val checked = item in completed
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .clickable {
                                    coroutineScope.launch {
                                        val result = repository.toggleWeeklyPlanTask(item, planItems)
                                        planTaskFeedback = result?.message
                                    }
                                }
                                .padding(vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = checked,
                                onCheckedChange = {
                                    coroutineScope.launch {
                                        val result = repository.toggleWeeklyPlanTask(item, planItems)
                                        planTaskFeedback = result?.message
                                    }
                                },
                                colors = CheckboxDefaults.colors(checkedColor = GreenPrimary)
                            )
                            Text(
                                item,
                                fontSize = 12.sp,
                                color = if (checked) NeutralTextGrey else NeutralTextDark,
                                modifier = Modifier.weight(1f),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    planTaskFeedback?.let { msg ->
                        Text(msg, fontSize = 11.sp, color = GreenPrimary, fontWeight = FontWeight.SemiBold)
                    }
                    Text(weeklyPlan!!.tip, fontSize = 11.sp, color = NeutralTextGrey)
                    Text("Marca cada tarea: +30 XP · Semana completa: +70 XP y +1 racha", fontSize = 10.sp, color = NeutralTextGrey)
                    if (weeklyPlan!!.poweredByGroq) {
                        Text("Groq ✓", fontSize = 10.sp, color = GreenPrimary)
                    }
                }
            }
        }

        // Curiosidades y datos divertidos (Groq)
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(GreenSecondary),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Lightbulb,
                            contentDescription = "Curiosidad",
                            tint = GreenPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (homeInsightsLoading) "Buscando curiosidades…" else displayInsights.insightTitle,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = GreenDark
                        )
                        Text(
                            text = when {
                                homeInsightsLoading -> "Consultando Groq…"
                                displayInsights.poweredByGroq -> "Generado con Groq ✓"
                                !GroqConfig.isConfigured() -> "Ideas locales — añade groq.api.key"
                                else -> "Ideas locales"
                            },
                            fontSize = 10.sp,
                            color = if (displayInsights.poweredByGroq) GreenPrimary else AccentOrange
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = if (homeInsightsLoading) {
                        "Preparando un dato curioso sobre ${pet.name}…"
                    } else {
                        displayInsights.insightBody
                    },
                    fontSize = 13.sp,
                    color = NeutralTextDark,
                    lineHeight = 18.sp
                )
            }
        }

        // Asistente: cosas que probar
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = GreenPrimary),
            elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = if (homeInsightsLoading) "¡Hola $ownerName! 👋" else displayInsights.greeting,
                    color = Color.White,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = if (homeInsightsLoading) {
                        "Pensando en algo divertido para probar con ${pet.name} hoy…"
                    } else {
                        displayInsights.assistantMessage
                    },
                    color = Color.White.copy(alpha = 0.9f),
                    fontSize = 14.sp,
                    lineHeight = 20.sp
                )

                Spacer(modifier = Modifier.height(16.dp))

                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    displayInsights.suggestions.take(2).forEach { suggestion ->
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(enabled = !homeInsightsLoading) {
                                    coroutineScope.launch {
                                        repository.sendChatMessage(suggestion)
                                        onOpenChat()
                                    }
                                },
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(containerColor = Color.White.copy(alpha = 0.15f))
                        ) {
                            Text(
                                text = suggestion,
                                color = Color.White,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(12.dp),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        // Quick Suggestions grid
        Text(
            text = "Sugerencias Rápidas",
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
            color = GreenDark
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            val suggestions = listOf(
                Triple("🍎", "Plan de dieta", Color(0xFFE8F5E9)),
                Triple("⚡", "Ejercicio", Color(0xFFE3F2FD)),
                Triple("🩺", "Síntomas", Color(0xFFFFEBEE)),
                Triple("🌙", "Consejos", Color(0xFFFFF3E0))
            )
            val shortLabels = mapOf(
                "Plan de dieta" to "Dieta",
                "Ejercicio" to "Ejercicio",
                "Síntomas" to "Síntomas",
                "Consejos" to "Consejos"
            )
            suggestions.forEach { (emoji, category, color) ->
                Card(
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minWidth = 72.dp)
                        .clickable { activeSuggestionCategory = category },
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = color)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 6.dp, vertical = 10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(emoji, fontSize = 20.sp)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = shortLabels[category] ?: category,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = NeutralTextDark,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center,
                            lineHeight = 12.sp
                        )
                    }
                }
            }
        }

        // Premium AI Recommendation Dialog
        if (activeSuggestionCategory != null) {
            val category = activeSuggestionCategory!!
            var quickContent by remember(category) { mutableStateOf<SuggestionContent?>(null) }
            var quickPoweredByGroq by remember(category) { mutableStateOf(false) }
            var isAiAnalyzing by remember(category) { mutableStateOf(true) }

            LaunchedEffect(category, pet.id, dailyLogs.size) {
                isAiAnalyzing = true
                val result = QuickSuggestionLoader.load(pet, category, dailyLogs.takeLast(7))
                quickContent = result.content
                quickPoweredByGroq = result.poweredByGroq
                isAiAnalyzing = false
            }

            val content = quickContent ?: BreedSuggestions.getSuggestion(
                pet.species, pet.breed, pet.name, category
            )

            Dialog(onDismissRequest = { activeSuggestionCategory = null }) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .wrapContentHeight()
                        .padding(horizontal = 4.dp, vertical = 24.dp),
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    elevation = CardDefaults.cardElevation(defaultElevation = 10.dp),
                    border = BorderStroke(1.dp, BorderLight)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        // Dialog Top Header Bar
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .background(GreenSecondary, RoundedCornerShape(8.dp))
                                    .padding(horizontal = 10.dp, vertical = 5.dp)
                            ) {
                                Text(
                                    text = if (quickPoweredByGroq && !isAiAnalyzing) "✨ GROQ ✓" else "✨ PETPULSE AI",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = GreenPrimary
                                )
                            }

                            IconButton(
                                onClick = { activeSuggestionCategory = null },
                                modifier = Modifier
                                    .size(28.dp)
                                    .background(Color(0xFFF5F5F5), CircleShape)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Cerrar",
                                    tint = Color.Gray,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        if (isAiAnalyzing) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 36.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                CircularProgressIndicator(
                                    color = GreenPrimary,
                                    strokeWidth = 3.dp,
                                    modifier = Modifier.size(48.dp)
                                )
                                Spacer(modifier = Modifier.height(16.dp))
                                Text(
                                    text = "Consultando Groq…",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = GreenDark
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = "Generando ideas para «$category» de ${pet.name}…",
                                    fontSize = 11.sp,
                                    color = NeutralTextGrey,
                                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                                )
                            }
                        } else {
                            val categoryEmoji = when (category) {
                                "Plan de dieta" -> "🍎"
                                "Ejercicio" -> "⚡"
                                "Síntomas" -> "🩺"
                                else -> "🌙"
                            }

                            val categoryThemeColor = when (category) {
                                "Plan de dieta" -> Color(0xFFE8F5E9)
                                "Ejercicio" -> Color(0xFFE3F2FD)
                                "Síntomas" -> Color(0xFFFFEBEE)
                                else -> Color(0xFFFFF3E0)
                            }

                            val categoryBorderColor = when (category) {
                                "Plan de dieta" -> Color(0xFFC8E6C9)
                                "Ejercicio" -> Color(0xFFBBDEFB)
                                "Síntomas" -> Color(0xFFFFCDD2)
                                else -> Color(0xFFFFE0B2)
                            }

                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(max = 400.dp) // Scrollable body
                                    .verticalScroll(rememberScrollState())
                            ) {
                                // Category Header Banner
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(categoryThemeColor, RoundedCornerShape(16.dp))
                                        .border(1.dp, categoryBorderColor, RoundedCornerShape(16.dp))
                                        .padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(40.dp)
                                            .background(Color.White, CircleShape),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(categoryEmoji, fontSize = 20.sp)
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column {
                                        Text(
                                            text = content.title,
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = NeutralTextDark
                                        )
                                        Text(
                                            text = "$category • ${pet.name} (${pet.breed})",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = NeutralTextGrey
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(14.dp))

                                // Description
                                Text(
                                    text = content.description,
                                    fontSize = 13.sp,
                                    color = NeutralTextDark,
                                    lineHeight = 19.sp,
                                    modifier = Modifier.padding(horizontal = 4.dp)
                                )

                                Spacer(modifier = Modifier.height(16.dp))

                                // Recommendations
                                Text(
                                    text = "Puntos clave de recomendación:",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = GreenPrimary,
                                    modifier = Modifier.padding(start = 4.dp, bottom = 6.dp)
                                )

                                Card(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(16.dp),
                                    colors = CardDefaults.cardColors(containerColor = GreenLight),
                                    border = BorderStroke(1.dp, BorderLight)
                                ) {
                                    Column(
                                        modifier = Modifier.padding(14.dp),
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        content.recommendations.forEach { rec ->
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Text("🐾", fontSize = 13.sp)
                                                Text(
                                                    text = rec,
                                                    fontSize = 12.sp,
                                                    color = NeutralTextDark,
                                                    lineHeight = 17.sp
                                                )
                                            }
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.height(16.dp))

                                // Warnings
                                Text(
                                    text = "Precauciones de la raza:",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFFC62828),
                                    modifier = Modifier.padding(start = 4.dp, bottom = 6.dp)
                                )

                                Card(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(16.dp),
                                    colors = CardDefaults.cardColors(containerColor = Color(0xFFFFF5F5)),
                                    border = BorderStroke(1.dp, Color(0xFFFFEBEE))
                                ) {
                                    Column(
                                        modifier = Modifier.padding(14.dp),
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        content.warnings.forEach { warn ->
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Text("⚠️", fontSize = 13.sp)
                                                Text(
                                                    text = warn,
                                                    fontSize = 12.sp,
                                                    color = Color(0xFF5C0000),
                                                    lineHeight = 17.sp
                                                )
                                            }
                                        }
                                    }
                                }

                                if (content.funFact != null) {
                                    Spacer(modifier = Modifier.height(16.dp))

                                    // Fun Fact Card
                                    Card(
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = RoundedCornerShape(16.dp),
                                        colors = CardDefaults.cardColors(containerColor = Color(0xFFFFFDE7)),
                                        border = BorderStroke(1.dp, Color(0xFFFFF9C4))
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(12.dp),
                                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text("💡", fontSize = 22.sp)
                                            Column {
                                                Text(
                                                    text = "¿Sabías qué?",
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = Color(0xFFF57F17)
                                                )
                                                Text(
                                                    text = content.funFact,
                                                    fontSize = 12.sp,
                                                    color = NeutralTextDark,
                                                    lineHeight = 17.sp
                                                )
                                            }
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.height(16.dp))

                                // Footer Disclaimer
                                Text(
                                    text = if (quickPoweredByGroq) {
                                        "Generado con Groq según el perfil y bitácora de ${pet.name}. Orientación preventiva; consulta a tu veterinario ante dudas clínicas."
                                    } else {
                                        "Sugerencia local (sin Groq o sin conexión). Añade groq.api.key para contenido dinámico."
                                    },
                                    fontSize = 10.sp,
                                    color = NeutralTextGrey,
                                    lineHeight = 14.sp,
                                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 8.dp)
                                )
                            }

                            Spacer(modifier = Modifier.height(18.dp))

                            // Close Button
                            Button(
                                onClick = { activeSuggestionCategory = null },
                                colors = ButtonDefaults.buttonColors(containerColor = GreenPrimary),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(46.dp)
                            ) {
                                Text(
                                    text = "Entendido, ¡Gracias!",
                                    color = Color.White,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        }

        // Achievements Section
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Logros de ${pet.name}",
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = GreenDark
            )
            Text(
                text = "Ver todo >",
                fontSize = 12.sp,
                color = GreenPrimary,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.clickable { /* Navigate to profile */ }
            )
        }

        LazyRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            val badgesList = listOf(
                Triple("🥇", "Primer Paseo", "Completar tu primer registro de bienestar diario para iniciar con el pie derecho."),
                Triple("🦮", "Caminante", "Finaliza un paseo con el podómetro en Paseos Seguros."),
                Triple("🔥", "Racha 7", "Mantener una racha activa de 7 días consecutivos de cuidado."),
                Triple("🧠", "Pro con IA", "Haz una consulta de triaje en la pestaña Charla."),
                Triple("💤", "Buen sueño", "Registrar una calidad de sueño 'Normal' en la bitácora diaria de bienestar."),
                Triple("🩺", "Dr. Owner", "Programar un evento de tipo 'Consulta' veterinaria en la agenda.")
            )
            items(badgesList) { item ->
                val (emoji, title, description) = item
                val isUnlocked = pet.unlockedBadges.contains(title) || title == "Primer Paseo" || title == "Buen sueño"
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    modifier = Modifier
                        .widthIn(min = 104.dp, max = 128.dp)
                        .clickable { selectedBadgeForDialog = item },
                    border = if (isUnlocked) null else BorderStroke(1.dp, Color(0xFFEEEEEE))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(if (isUnlocked) GreenSecondary else Color(0xFFEEEEEE)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(emoji, fontSize = 24.sp, modifier = Modifier.graphicsLayer(alpha = if (isUnlocked) 1f else 0.4f))
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = title,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isUnlocked) NeutralTextDark else NeutralTextGrey,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center,
                            lineHeight = 12.sp,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }

        // Bottom Chat Input Bar Shortcut
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 8.dp)
                .clickable { onOpenChat() },
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            border = BorderStroke(1.dp, Color(0xFFEEEEEE))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.Chat,
                    contentDescription = "Charla",
                    tint = GreenPrimary,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = "Pregúntale cualquier cosa a PetPulse...",
                    fontSize = 14.sp,
                    color = NeutralTextGrey,
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }

    if (showUrgentSheet) {
        UrgentCheckSheet(pet = pet, onDismiss = { showUrgentSheet = false })
    }

    // Interactive Badge Details Dialog for Home Tab
    if (selectedBadgeForDialog != null) {
        val (emoji, name, description) = selectedBadgeForDialog!!
        val isUnlocked = pet.unlockedBadges.contains(name) || name == "Primer Paseo" || name == "Buen sueño"
        
        val easyTip = when (name) {
            "Primer Paseo" -> "Registra tu primer día utilizando el botón 'Registrar Día' en la pestaña de inicio."
            "Caminante" -> "Inicia y finaliza un paseo con el podómetro en Paseos Seguros."
            "Semana 1" -> "Guarda el registro de bienestar de tu mascota de forma continua por 7 días."
            "Racha 7" -> "Mantén viva tu racha registrando diariamente durante 7 días."
            "Racha 14" -> "Conserva tu constancia diaria durante dos semanas seguidas."
            "Dr. Owner" -> "Crea cualquier evento en tu Agenda con el tipo 'Consulta' veterinaria."
            "Analista" -> "El perfil de prueba ya cuenta con esta insignia. Para una nueva mascota, registra su peso inicial."
            "Vigilante" -> "Accede a la Alerta de Clima desde la pantalla de inicio para evaluar la temperatura del asfalto."
            "Responsable" -> "Registra la bitácora diaria para mantener tu porcentaje de consistencia por encima del 80%."
            "Pro con IA" -> "Escribe cualquier pregunta sobre la salud de tu mascota en la pestaña Charla."
            "AI Pro" -> "Escribe cualquier pregunta sobre la salud de tu mascota en la pestaña Charla."
            "Buen sueño" -> "Genera un registro diario seleccionando la opción de sueño 'Normal'."
            else -> "Realiza acciones de monitoreo diario en la aplicación."
        }

        Dialog(onDismissRequest = { selectedBadgeForDialog = null }) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 24.dp),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // Top close button
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        IconButton(
                            onClick = { selectedBadgeForDialog = null },
                            modifier = Modifier
                                .size(28.dp)
                                .background(Color(0xFFF5F5F5), CircleShape)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Cerrar",
                                tint = Color.Gray,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }

                    // Badge Emoji Circle
                    Box(
                        modifier = Modifier
                            .size(72.dp)
                            .clip(CircleShape)
                            .background(if (isUnlocked) GreenSecondary else Color(0xFFEEEEEE)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = emoji,
                            fontSize = 36.sp,
                            modifier = Modifier.graphicsLayer(alpha = if (isUnlocked) 1f else 0.35f)
                        )
                    }

                    // Badge Name
                    Text(
                        text = name,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = NeutralTextDark
                    )

                    // Unlock Status Banner
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(
                                if (isUnlocked) Color(0xFFE8F5E9) else Color(0xFFFFF3E0)
                            )
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = if (isUnlocked) "🔓 Desbloqueada — ¡Buen Cuidado!" else "🔒 Bloqueada — ¡Sigue Cuidándolo!",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isUnlocked) GreenPrimary else AccentOrange
                        )
                    }

                    // Description
                    Text(
                        text = description,
                        fontSize = 14.sp,
                        color = NeutralTextDark,
                        textAlign = TextAlign.Center,
                        lineHeight = 20.sp
                    )

                    // Easy unlock tip (pastel purple/pink container for amazing aesthetics)
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = GreenLight),
                        border = BorderStroke(1.dp, BorderLight)
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("💡", fontSize = 20.sp)
                            Column {
                                Text(
                                    text = "Tip fácil para obtenerla:",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = GreenPrimary
                                )
                                Text(
                                    text = easyTip,
                                    fontSize = 12.sp,
                                    color = NeutralTextDark,
                                    lineHeight = 16.sp
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    // Action Button
                    Button(
                        onClick = { selectedBadgeForDialog = null },
                        colors = ButtonDefaults.buttonColors(containerColor = GreenPrimary),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(46.dp)
                    ) {
                        Text(
                            text = "Excelente",
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp
                        )
                    }
                }
            }
        }
    }
}

