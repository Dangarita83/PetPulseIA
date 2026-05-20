package com.proyecto.petpulseia.ui.main

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.proyecto.petpulseia.data.AgendaEvent
import com.proyecto.petpulseia.data.DailyLog
import com.proyecto.petpulseia.data.DefaultPetPulseRepository
import com.proyecto.petpulseia.data.WeekComparisonEngine
import com.proyecto.petpulseia.data.WellnessInsightsEngine
import com.proyecto.petpulseia.data.WellnessLabels
import com.proyecto.petpulseia.data.ai.AgendaAiBundle
import com.proyecto.petpulseia.data.groq.GroqConfig
import com.proyecto.petpulseia.data.groq.WellnessAiBridge
import com.proyecto.petpulseia.theme.*
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AgendaTab(
    onAddEventClick: () -> Unit
) {
    val context = LocalContext.current
    val repository = DefaultPetPulseRepository.getInstance(context)
    val agendaEvents by repository.agendaEvents.collectAsState()
    val petProfile by repository.petProfile.collectAsState()
    val dailyLogs by repository.dailyLogs.collectAsState()

    val pet = petProfile ?: return
    val coroutineScope = rememberCoroutineScope()

    var selectedCalendar by remember { mutableStateOf(Calendar.getInstance()) }
    var visibleMonth by remember {
        mutableStateOf(
            Calendar.getInstance().apply {
                set(Calendar.DAY_OF_MONTH, 1)
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
        )
    }
    val calendarRowState = rememberLazyListState()

    fun changeVisibleMonth(deltaMonths: Int) {
        val newMonth = (visibleMonth.clone() as Calendar).apply {
            add(Calendar.MONTH, deltaMonths)
            set(Calendar.DAY_OF_MONTH, 1)
        }
        visibleMonth = newMonth

        val newSelected = (selectedCalendar.clone() as Calendar).apply {
            add(Calendar.MONTH, deltaMonths)
        }
        val maxDay = newSelected.getActualMaximum(Calendar.DAY_OF_MONTH)
        if (newSelected.get(Calendar.DAY_OF_MONTH) > maxDay) {
            newSelected.set(Calendar.DAY_OF_MONTH, maxDay)
        }
        selectedCalendar = newSelected
    }
    var showAddDialog by remember { mutableStateOf(false) }
    var showWellnessLogDialog by remember { mutableStateOf(false) }

    var logMood by remember { mutableStateOf("Feliz") }
    var logAppetite by remember { mutableStateOf(WellnessLabels.APPETITE_ADEQUATE) }
    var logActivity by remember { mutableStateOf("Moderado") }
    var logSleep by remember { mutableStateOf("Normal") }
    var logTemp by remember { mutableStateOf(38.5f) }
    var logInHeat by remember { mutableStateOf(false) }

    val selectedDateStr = remember(selectedCalendar) {
        val sdfDate = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
        sdfDate.format(selectedCalendar.time)
    }

    val dailyLogForDay = dailyLogs.find { it.date == selectedDateStr }

    LaunchedEffect(selectedDateStr, showWellnessLogDialog) {
        val existing = dailyLogs.find { it.date == selectedDateStr }
        if (existing != null) {
            logMood = existing.mood
            logAppetite = WellnessLabels.normalizeAppetite(existing.appetite)
            logActivity = existing.activity
            logSleep = existing.sleep ?: "Normal"
            logTemp = existing.temperature ?: 38.5f
            logInHeat = existing.inHeat ?: false
        } else {
            logMood = "Feliz"
            logAppetite = WellnessLabels.APPETITE_ADEQUATE
            logActivity = "Actividad habitual"
            logSleep = "Normal"
            logTemp = 38.5f
            logInHeat = false
        }
    }

    val weekLogs = remember(dailyLogs, selectedCalendar) {
        WellnessInsightsEngine.logsForWeekEnding(dailyLogs, selectedCalendar)
    }
    val weekEvents = remember(agendaEvents, selectedCalendar) {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
        val end = selectedCalendar.clone() as Calendar
        val start = selectedCalendar.clone() as Calendar
        start.add(Calendar.DAY_OF_YEAR, -6)
        val startStr = sdf.format(start.time)
        val endStr = sdf.format(end.time)
        agendaEvents.filter { it.date in startStr..endStr }
    }
    // Dialog state
    var eventType by remember { mutableStateOf("Consulta") } // Consulta, Vacuna, Desparasitar, Baño
    var title by remember { mutableStateOf("") }
    var location by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var eventDate by remember { mutableStateOf("") }
    var eventTime by remember { mutableStateOf("") }
    var reminderEnabled by remember { mutableStateOf(true) }
    var eventExpense by remember { mutableStateOf("") }

    val sdfDate = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
    val sdfDisplay = SimpleDateFormat("EEEE d 'de' MMMM", Locale( "es", "ES"))

    // Filter events of the selected day
    val filteredEvents = agendaEvents.filter { it.date == selectedDateStr }
    val upcomingEvents = agendaEvents.filter { it.date > selectedDateStr }

    var agendaAiBundle by remember { mutableStateOf<AgendaAiBundle?>(null) }
    var agendaAiLoading by remember { mutableStateOf(false) }

    val localFallbackBundle = remember(
        pet.id,
        selectedDateStr,
        dailyLogForDay,
        filteredEvents,
        weekLogs,
        weekEvents
    ) {
        WellnessAiBridge.localBundle(
            pet = pet,
            dayLog = dailyLogForDay,
            dayEvents = filteredEvents,
            weekLogs = weekLogs,
            weekEvents = weekEvents,
            reference = selectedCalendar
        )
    }

    LaunchedEffect(pet.id, selectedDateStr, dailyLogs.size, agendaEvents.size, selectedCalendar.timeInMillis) {
        agendaAiLoading = true
        agendaAiBundle = WellnessAiBridge.loadAgendaInsights(
            pet = pet,
            selectedDate = selectedDateStr,
            dayLog = dailyLogForDay,
            dayEvents = filteredEvents,
            weekLogs = weekLogs,
            weekEvents = weekEvents,
            reference = selectedCalendar
        )
        agendaAiLoading = false
    }

    val activeBundle = agendaAiBundle ?: localFallbackBundle
    val dailyInsight = activeBundle.dailyInsight
    val weeklyReport = activeBundle.weeklyReport
    val preventiveInsights = activeBundle.preventiveInsights
    val poweredByGroq = activeBundle.poweredByGroq

    val calendarDays = remember(
        visibleMonth.get(Calendar.YEAR),
        visibleMonth.get(Calendar.MONTH)
    ) {
        val year = visibleMonth.get(Calendar.YEAR)
        val month = visibleMonth.get(Calendar.MONTH)
        val daysInMonth = visibleMonth.getActualMaximum(Calendar.DAY_OF_MONTH)
        (1..daysInMonth).map { day ->
            Calendar.getInstance().apply {
                set(year, month, day, 0, 0, 0)
                set(Calendar.MILLISECOND, 0)
            }
        }
    }

    LaunchedEffect(selectedDateStr, calendarDays.size) {
        val index = calendarDays.indexOfFirst { sdfDate.format(it.time) == selectedDateStr }
        if (index >= 0) {
            calendarRowState.animateScrollToItem(index)
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Agenda de ${pet.name}",
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                        color = GreenDark
                    )
                    Text(
                        text = "Planifica sus vacunas y controles preventivos",
                        fontSize = 13.sp,
                        color = NeutralTextGrey
                    )
                }

                IconButton(
                    onClick = { showAddDialog = true },
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(GreenPrimary)
                ) {
                    Icon(Icons.Default.Add, contentDescription = "Añadir Cita", tint = Color.White)
                }
            }

            VetSummaryCard(
                pet = pet,
                dailyLogs = dailyLogs.sortedByDescending { it.date }.take(14),
                agendaEvents = agendaEvents
            )

            val weekCompare = remember(pet.id, dailyLogs.size) {
                WeekComparisonEngine.compare(pet.name, dailyLogs)
            }
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Esta semana vs la anterior", fontWeight = FontWeight.Bold, color = GreenDark, fontSize = 14.sp)
                    Text(weekCompare.summary, fontSize = 13.sp, lineHeight = 18.sp)
                }
            }

            // Calendar selector horizontal scroll list
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White)
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    val sdfMonthYear = SimpleDateFormat("MMMM yyyy", Locale("es", "ES"))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = { changeVisibleMonth(-1) },
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.ChevronLeft,
                                contentDescription = "Mes anterior",
                                tint = GreenPrimary
                            )
                        }
                        Text(
                            text = sdfMonthYear.format(visibleMonth.time).replaceFirstChar { it.uppercase() },
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = GreenDark
                        )
                        IconButton(
                            onClick = { changeVisibleMonth(1) },
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.ChevronRight,
                                contentDescription = "Mes siguiente",
                                tint = GreenPrimary
                            )
                        }
                    }

                    LazyRow(
                        state = calendarRowState,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        items(calendarDays) { day ->
                            val isSelected = sdfDate.format(day.time) == selectedDateStr
                            val isToday = sdfDate.format(day.time) == sdfDate.format(Calendar.getInstance().time)

                            val dayName = SimpleDateFormat("EE", Locale("es", "ES")).format(day.time).uppercase().take(1)
                            val dayNumber = SimpleDateFormat("d", Locale.getDefault()).format(day.time)

                            Box(
                                modifier = Modifier
                                    .size(width = 46.dp, height = 64.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(
                                        if (isSelected) GreenPrimary 
                                        else if (isToday) GreenSecondary.copy(alpha = 0.3f) 
                                        else Color.Transparent
                                    )
                                    .clickable {
                                        selectedCalendar = day
                                        val dayMonth = (day.clone() as Calendar).apply {
                                            set(Calendar.DAY_OF_MONTH, 1)
                                        }
                                        if (dayMonth.get(Calendar.YEAR) != visibleMonth.get(Calendar.YEAR) ||
                                            dayMonth.get(Calendar.MONTH) != visibleMonth.get(Calendar.MONTH)
                                        ) {
                                            visibleMonth = dayMonth
                                        }
                                    }
                                    .padding(4.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Text(
                                        text = dayName,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isSelected) Color.White else NeutralTextGrey
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = dayNumber,
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isSelected) Color.White else NeutralTextDark
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Día integrado: agenda + bitácora de bienestar
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                border = androidx.compose.foundation.BorderStroke(1.dp, BorderLight)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = sdfDisplay.format(selectedCalendar.time).replaceFirstChar { it.uppercase() },
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold,
                            color = GreenDark,
                            modifier = Modifier.fillMaxWidth(),
                            maxLines = 2
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End)
                        ) {
                            OutlinedButton(
                                onClick = { showAddDialog = true },
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                                modifier = Modifier.heightIn(min = 36.dp),
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = GreenPrimary)
                            ) {
                                Text("+ Cita", fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                            }
                            Button(
                                onClick = { showWellnessLogDialog = true },
                                colors = ButtonDefaults.buttonColors(containerColor = GreenPrimary),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.heightIn(min = 36.dp)
                            ) {
                                Text(
                                    text = if (dailyLogForDay != null) "Editar día" else "Bitácora",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1
                                )
                            }
                        }
                    }

                    HorizontalDivider(color = BorderLight)

                    Text(
                        text = "Citas del día",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = GreenPrimary
                    )
                    if (filteredEvents.isEmpty()) {
                        Text(
                            text = "Sin citas veterinarias para esta fecha.",
                            fontSize = 12.sp,
                            color = NeutralTextGrey
                        )
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            filteredEvents.forEach { event ->
                                AgendaEventRow(event = event, onDelete = {
                                    coroutineScope.launch { repository.deleteAgendaEvent(event.id) }
                                })
                            }
                        }
                    }

                    HorizontalDivider(color = BorderLight)

                    Text(
                        text = "Bitácora de bienestar",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = GreenPrimary
                    )
                    if (dailyLogForDay != null) {
                        val normalizedAppetite = WellnessLabels.normalizeAppetite(dailyLogForDay.appetite)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            WellnessMetricChip(
                                label = "Ánimo",
                                value = dailyLogForDay.mood,
                                emoji = when (dailyLogForDay.mood) {
                                    "Feliz", "Genial", "Bien" -> "😊"
                                    "Juguetón" -> "🤪"
                                    "Decaído", "Triste" -> "😔"
                                    "Asustado" -> "😰"
                                    "Enfermo" -> "🤢"
                                    else -> "🐾"
                                },
                                color = GreenSecondary,
                                textColor = GreenDark
                            )
                            WellnessMetricChip(
                                label = "Alimentación",
                                value = normalizedAppetite,
                                emoji = WellnessLabels.appetiteEmoji(normalizedAppetite),
                                color = GreenLight,
                                textColor = GreenPrimary
                            )
                            WellnessMetricChip(
                                label = "Actividad",
                                value = dailyLogForDay.activity,
                                emoji = when (dailyLogForDay.activity) {
                                    "Muy activo", "Activo" -> "⚡"
                                    "Actividad habitual", "Actividad normal", "Moderado" -> "🐕"
                                    "Poco activo", "Sedentario" -> "💤"
                                    else -> "🏃"
                                },
                                color = GreenSecondary,
                                textColor = GreenDark
                            )
                            dailyLogForDay.walkSteps?.let { walkSteps ->
                                WellnessMetricChip(
                                    label = "Paseo",
                                    value = "~$walkSteps pasos",
                                    emoji = "🦮",
                                    color = GreenLight,
                                    textColor = GreenPrimary
                                )
                            }
                            WellnessMetricChip(
                                label = "Sueño",
                                value = dailyLogForDay.sleep ?: "Normal",
                                emoji = when (dailyLogForDay.sleep) {
                                    "Normal" -> "😴"
                                    "Poco" -> "⏰"
                                    "Anormal" -> "⚠️"
                                    else -> "💤"
                                },
                                color = GreenLight,
                                textColor = GreenPrimary
                            )
                            WellnessMetricChip(
                                label = "Temp.",
                                value = "${dailyLogForDay.temperature ?: 38.5f} °C",
                                emoji = "🌡️",
                                color = GreenSecondary,
                                textColor = GreenDark
                            )
                            if (pet.gender == "Femenino") {
                                WellnessMetricChip(
                                    label = "Ciclo",
                                    value = if (dailyLogForDay.inHeat == true) "Celo activo" else "Sin celo",
                                    emoji = "🔄",
                                    color = GreenLight,
                                    textColor = GreenPrimary
                                )
                            }
                        }
                    } else {
                        Text(
                            text = "Sin registro de bienestar para este día. Complétalo para activar el análisis de salud con IA.",
                            fontSize = 12.sp,
                            color = NeutralTextGrey,
                            lineHeight = 17.sp
                        )
                    }
                }
            }

            if (!GroqConfig.isConfigured()) {
                Text(
                    text = "Añade groq.api.key en local.properties (console.groq.com/keys). Ahora: motor local.",
                    fontSize = 11.sp,
                    color = AccentOrange,
                    modifier = Modifier.padding(top = 4.dp)
                )
            } else if (poweredByGroq) {
                Text(
                    text = "Análisis generado con Groq",
                    fontSize = 11.sp,
                    color = GreenPrimary,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }

            if (agendaAiLoading) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(22.dp),
                        color = GreenPrimary,
                        strokeWidth = 2.dp
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text("Consultando Groq…", fontSize = 12.sp, color = NeutralTextGrey)
                }
            }

            // Análisis de salud (IA)
            val insightBorder = when (dailyInsight.riskLevel) {
                "ALTO" -> Color(0xFFC62828)
                "MEDIO" -> AccentOrange
                else -> GreenPrimary
            }
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = GreenLight),
                border = androidx.compose.foundation.BorderStroke(1.dp, insightBorder.copy(alpha = 0.45f))
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("🩺", fontSize = 20.sp)
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text(
                                text = "Análisis de salud (IA)",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = GreenDark
                            )
                            Text(
                                text = "Riesgo ${dailyInsight.riskLevel} · ${dailyInsight.title}",
                                fontSize = 11.sp,
                                color = NeutralTextGrey
                            )
                        }
                    }
                    Text(
                        text = dailyInsight.message,
                        fontSize = 13.sp,
                        color = NeutralTextDark,
                        lineHeight = 18.sp
                    )
                    dailyInsight.recommendations.forEach { tip ->
                        Text(
                            text = "• $tip",
                            fontSize = 12.sp,
                            color = GreenPrimary,
                            lineHeight = 16.sp
                        )
                    }
                }
            }

            // Reporte semanal
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                border = androidx.compose.foundation.BorderStroke(1.dp, BorderLight)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Reporte semanal",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = GreenDark
                        )
                        Text(
                            text = weeklyReport.registrationRate,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = GreenPrimary
                        )
                    }
                    Text(
                        text = weeklyReport.periodLabel,
                        fontSize = 11.sp,
                        color = NeutralTextGrey
                    )
                    Text(
                        text = weeklyReport.summary,
                        fontSize = 13.sp,
                        color = NeutralTextDark,
                        lineHeight = 18.sp
                    )
                    weeklyReport.metrics.forEach { (label, value) ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(label, fontSize = 12.sp, color = NeutralTextGrey)
                            Text(value, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = GreenDark)
                        }
                    }
                    weeklyReport.clinicalNotes.forEach { note ->
                        Text(
                            text = "— $note",
                            fontSize = 11.sp,
                            color = NeutralTextGrey,
                            lineHeight = 15.sp
                        )
                    }
                    weeklyReport.priorityAction?.let { action ->
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(GreenSecondary)
                                .padding(10.dp)
                        ) {
                            Text(
                                text = "Prioridad: $action",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = GreenDark,
                                lineHeight = 16.sp
                            )
                        }
                    }
                }
            }

            // Upcoming events preview section (non-lazy standard Column iteration)
            if (upcomingEvents.isNotEmpty()) {
                Text(
                    text = "Próximos 30 días",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = GreenDark,
                    modifier = Modifier.padding(top = 8.dp)
                )

                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    upcomingEvents.take(3).forEach { event ->
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(containerColor = Color.White.copy(alpha = 0.6f))
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    val emoji = when (event.type) {
                                        "Consulta" -> "🩺"
                                        "Vacuna" -> "💉"
                                        "Desparasitar" -> "🪱"
                                        else -> "🧼"
                                    }
                                    Text(emoji, fontSize = 20.sp)
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column {
                                        Text(event.title, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = NeutralTextDark)
                                        Text("${event.date} • ${event.time}", fontSize = 11.sp, color = NeutralTextGrey)
                                    }
                                }
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(GreenSecondary)
                                        .padding(horizontal = 8.dp, vertical = 4.dp)
                                ) {
                                    Text("Próximo", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = GreenPrimary)
                                }
                            }
                        }
                    }
                }
            }

            Text(
                text = "Recomendaciones personalizadas (IA)",
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = GreenDark,
                modifier = Modifier.padding(top = 16.dp)
            )
            Text(
                text = "Según ${pet.species.lowercase()}, edad, raza y bitácora de ${pet.name}",
                fontSize = 11.sp,
                color = NeutralTextGrey,
                modifier = Modifier.padding(bottom = 4.dp)
            )

            preventiveInsights.forEachIndexed { index, insight ->
                val cardBg = if (index % 2 == 0) GreenLight else Color.White
                ClinicalAdviceCard(
                    title = insight.title,
                    description = insight.description,
                    color = cardBg,
                    borderColor = BorderLight
                )
            }
        }

        // Custom Add Event Overlay Modal
        if (showAddDialog) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.5f))
                    .clickable { showAddDialog = false },
                contentAlignment = Alignment.Center
            ) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth(0.9f)
                        .padding(16.dp)
                        .clickable(enabled = false) {}, // Prevent closing when tapping card
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White)
                ) {
                    Column(
                        modifier = Modifier
                            .padding(20.dp)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Text(
                            text = "Nueva Cita",
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            color = GreenDark
                        )

                        // Event Type Toggles
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf("Consulta" to "🩺", "Vacuna" to "💉", "Desparasitar" to "🪱").forEach { (type, emoji) ->
                                val isSelected = eventType == type
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(40.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(if (isSelected) GreenPrimary else GreenLight)
                                        .clickable { eventType = type }
                                        .padding(4.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "$emoji $type",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isSelected) Color.White else GreenDark
                                    )
                                }
                            }
                        }

                        // Title
                        OutlinedTextField(
                            value = title,
                            onValueChange = { title = it },
                            label = { Text("Título de la cita") },
                            placeholder = { Text("ej. Consulta de control") },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp)
                        )

                        // Date and Time trigger pickers
                        val datePicker = DatePickerDialog(
                            context,
                            { _, year, month, day ->
                                val m = if (month + 1 < 10) "0${month + 1}" else "${month + 1}"
                                val d = if (day < 10) "0$day" else "$day"
                                eventDate = "$year-$m-$d"
                            },
                            selectedCalendar.get(Calendar.YEAR),
                            selectedCalendar.get(Calendar.MONTH),
                            selectedCalendar.get(Calendar.DAY_OF_MONTH)
                        )

                        val timePicker = TimePickerDialog(
                            context,
                            { _, hour, minute ->
                                val h = if (hour < 10) "0$hour" else "$hour"
                                val m = if (minute < 10) "0$minute" else "$minute"
                                eventTime = "$h:$m"
                            },
                            10,
                            0,
                            true
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedTextField(
                                value = eventDate,
                                onValueChange = { eventDate = it },
                                label = { Text("Fecha") },
                                placeholder = { Text("AAAA-MM-DD") },
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { datePicker.show() },
                                enabled = false,
                                shape = RoundedCornerShape(12.dp),
                                trailingIcon = { Icon(Icons.Default.DateRange, contentDescription = "Fecha") }
                            )

                            OutlinedTextField(
                                value = eventTime,
                                onValueChange = { eventTime = it },
                                label = { Text("Hora") },
                                placeholder = { Text("HH:MM") },
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { timePicker.show() },
                                enabled = false,
                                shape = RoundedCornerShape(12.dp),
                                trailingIcon = { Icon(Icons.Default.AccessTime, contentDescription = "Hora") }
                            )
                        }

                        OutlinedTextField(
                            value = eventExpense,
                            onValueChange = { eventExpense = it },
                            label = { Text("Importe COP (opcional)") },
                            placeholder = { Text("ej. 85000") },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            singleLine = true
                        )

                        // Vet Clinic Location
                        OutlinedTextField(
                            value = location,
                            onValueChange = { location = it },
                            label = { Text("Veterinario / Ubicación") },
                            placeholder = { Text("ej. Dr. García - Clínica Vet Norte") },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp)
                        )

                        // Notes
                        OutlinedTextField(
                            value = notes,
                            onValueChange = { notes = it },
                            label = { Text("Notas") },
                            placeholder = { Text("ej. Llevar carnet de vacunación") },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp)
                        )

                        // Reminder Switch
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Notifications, contentDescription = "Notif", tint = AccentOrange)
                                Spacer(modifier = Modifier.width(8.dp))
                                Column {
                                    Text("Activar Recordatorio", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = NeutralTextDark)
                                    Text("1 día antes a las 9:00 AM", fontSize = 11.sp, color = NeutralTextGrey)
                                }
                            }
                            Switch(
                                checked = reminderEnabled,
                                onCheckedChange = { reminderEnabled = it },
                                colors = SwitchDefaults.colors(checkedTrackColor = GreenPrimary)
                            )
                        }

                        // Buttons
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            OutlinedButton(
                                onClick = { showAddDialog = false },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text("Cancelar")
                            }

                            Button(
                                onClick = {
                                    if (title.isNotBlank() && eventDate.isNotBlank()) {
                                        val newEvent = AgendaEvent(
                                            id = UUID.randomUUID().toString(),
                                            type = eventType,
                                            title = title,
                                            date = eventDate,
                                            time = if (eventTime.isBlank()) "09:00" else eventTime,
                                            location = if (location.isBlank()) "Clínica Vet Norte" else location,
                                            notes = notes,
                                            reminderEnabled = reminderEnabled
                                        )
                                        val expenseAmount = com.proyecto.petpulseia.data.VetExpenseSummary.parseAmount(eventExpense)
                                        coroutineScope.launch {
                                            repository.addAgendaEvent(newEvent, expenseAmount)
                                            title = ""
                                            location = ""
                                            notes = ""
                                            eventDate = ""
                                            eventTime = ""
                                            eventExpense = ""
                                            showAddDialog = false
                                        }
                                    }
                                },
                                modifier = Modifier
                                    .weight(1.2f)
                                    .height(48.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = GreenPrimary),
                                shape = RoundedCornerShape(12.dp),
                                enabled = title.isNotBlank() && eventDate.isNotBlank()
                            ) {
                                Text("Guardar", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }

        if (showWellnessLogDialog) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.5f))
                    .clickable { showWellnessLogDialog = false },
                contentAlignment = Alignment.Center
            ) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth(0.92f)
                        .padding(16.dp)
                        .clickable(enabled = false) {},
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White)
                ) {
                    Column(
                        modifier = Modifier
                            .padding(20.dp)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Text(
                            text = "Bitácora de bienestar",
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            color = GreenDark
                        )
                        Text(
                            text = "Registro clínico preventivo de ${pet.name} para el día seleccionado.",
                            fontSize = 12.sp,
                            color = NeutralTextGrey
                        )

                        Text("Estado de ánimo", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = NeutralTextDark)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf("Feliz" to "😊", "Juguetón" to "🤪", "Decaído" to "😔", "Asustado" to "😰", "Enfermo" to "🤢").forEach { (moodOpt, emoji) ->
                                WellnessOptionChip(
                                    label = "$emoji $moodOpt",
                                    selected = logMood == moodOpt,
                                    onClick = { logMood = moodOpt }
                                )
                            }
                        }

                        Text("Alimentación", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = NeutralTextDark)
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(
                                WellnessLabels.APPETITE_ADEQUATE to "🍽️",
                                WellnessLabels.APPETITE_REDUCED to "⚠️",
                                WellnessLabels.APPETITE_ABSENT to "📋"
                            ).forEach { (appOpt, emoji) ->
                                WellnessOptionChip(
                                    label = "$emoji $appOpt",
                                    selected = logAppetite == appOpt,
                                    onClick = { logAppetite = appOpt },
                                    fullWidth = true
                                )
                            }
                        }

                        Text("Actividad física", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = NeutralTextDark)
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            listOf(
                                "Actividad elevada" to "⚡",
                                "Actividad habitual" to "🐕",
                                "Actividad disminuida" to "💤"
                            ).forEach { (actOpt, emoji) ->
                                WellnessOptionChip(
                                    label = "$emoji $actOpt",
                                    selected = logActivity == actOpt,
                                    onClick = { logActivity = actOpt },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }

                        Text("Calidad del sueño", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = NeutralTextDark)
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            listOf("Normal" to "😴", "Poco" to "⏰", "Anormal" to "⚠️").forEach { (sleepOpt, emoji) ->
                                WellnessOptionChip(
                                    label = "$emoji $sleepOpt",
                                    selected = logSleep == sleepOpt,
                                    onClick = { logSleep = sleepOpt },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Temperatura corporal", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = NeutralTextDark)
                            Text(
                                text = String.format(Locale.US, "%.1f", logTemp) + " °C",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = GreenPrimary
                            )
                        }
                        Slider(
                            value = logTemp,
                            onValueChange = { logTemp = it },
                            valueRange = 37.0f..41.0f,
                            colors = SliderDefaults.colors(
                                thumbColor = GreenPrimary,
                                activeTrackColor = GreenSecondary
                            )
                        )
                        Text(
                            text = "Rango de referencia: 38.0 °C – 39.2 °C",
                            fontSize = 10.sp,
                            color = NeutralTextGrey
                        )

                        if (pet.gender == "Femenino") {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(GreenLight)
                                    .padding(10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = "Ciclo reproductivo",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = GreenDark
                                    )
                                    Text(
                                        text = "Marcar si presenta celo activo",
                                        fontSize = 10.sp,
                                        color = NeutralTextGrey
                                    )
                                }
                                Switch(
                                    checked = logInHeat,
                                    onCheckedChange = { logInHeat = it },
                                    colors = SwitchDefaults.colors(checkedTrackColor = GreenPrimary)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            OutlinedButton(
                                onClick = { showWellnessLogDialog = false },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(44.dp),
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = GreenPrimary)
                            ) {
                                Text("Cancelar")
                            }

                            Button(
                                onClick = {
                                    val existingWalk = dailyLogForDay
                                    val newLog = DailyLog(
                                        date = selectedDateStr,
                                        mood = logMood,
                                        appetite = logAppetite,
                                        activity = logActivity,
                                        sleep = logSleep,
                                        temperature = logTemp,
                                        inHeat = if (pet.gender == "Femenino") logInHeat else false,
                                        notes = existingWalk?.notes?.takeIf { it.isNotBlank() }
                                            ?: "Bitácora integrada en agenda",
                                        walkSteps = existingWalk?.walkSteps,
                                        walkDurationSeconds = existingWalk?.walkDurationSeconds
                                    )
                                    coroutineScope.launch {
                                        repository.addDailyLog(newLog)
                                        showWellnessLogDialog = false
                                    }
                                },
                                modifier = Modifier
                                    .weight(1.2f)
                                    .height(44.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = GreenPrimary),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text("Guardar", fontWeight = FontWeight.Bold, color = Color.White)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AgendaEventRow(event: AgendaEvent, onDelete: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                // Event Emoji Icon
                val (emoji, bg) = when (event.type) {
                    "Consulta" -> "🩺" to Color(0xFFE8F5E9)
                    "Vacuna" -> "💉" to Color(0xFFE3F2FD)
                    "Desparasitar" -> "🪱" to Color(0xFFFFEBEE)
                    else -> "🧼" to Color(0xFFFFF3E0)
                }

                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(bg),
                    contentAlignment = Alignment.Center
                ) {
                    Text(emoji, fontSize = 24.sp)
                }

                Spacer(modifier = Modifier.width(16.dp))

                Column {
                    Text(
                        text = event.title,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = NeutralTextDark
                    )
                    Text(
                        text = "${event.time} - ${event.location}",
                        fontSize = 12.sp,
                        color = NeutralTextGrey
                    )
                    if (event.notes.isNotBlank()) {
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = event.notes,
                            fontSize = 11.sp,
                            color = AccentOrange,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

        }
    }
}

@Composable
fun WellnessOptionChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    fullWidth: Boolean = false
) {
    Box(
        modifier = modifier
            .then(if (fullWidth) Modifier.fillMaxWidth() else Modifier)
            .clip(RoundedCornerShape(10.dp))
            .background(if (selected) GreenPrimary else GreenLight)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = if (selected) Color.White else GreenDark,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center
        )
    }
}

@Composable
fun WellnessMetricChip(
    label: String,
    value: String,
    emoji: String,
    color: Color,
    textColor: Color
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(color)
            .padding(horizontal = 10.dp, vertical = 6.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(emoji, fontSize = 14.sp)
            Column {
                Text(label, fontSize = 9.sp, fontWeight = FontWeight.Bold, color = textColor.copy(alpha = 0.7f))
                Text(value, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = textColor)
            }
        }
    }
}

@Composable
fun ClinicalAdviceCard(
    title: String,
    description: String,
    color: Color,
    borderColor: Color
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = color),
        border = androidx.compose.foundation.BorderStroke(1.dp, borderColor)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = title,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = NeutralTextDark
            )
            Text(
                text = description,
                fontSize = 12.sp,
                color = NeutralTextGrey,
                lineHeight = 16.sp
            )
        }
    }
}

