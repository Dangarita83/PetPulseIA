package com.proyecto.petpulseia.ui.settings

import android.app.TimePickerDialog
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Notifications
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
import com.proyecto.petpulseia.data.AppSettings
import com.proyecto.petpulseia.data.DefaultPetPulseRepository
import com.proyecto.petpulseia.theme.*
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val repository = DefaultPetPulseRepository.getInstance(context)
    val appSettings by repository.appSettings.collectAsState()

    val coroutineScope = rememberCoroutineScope()

    var pushEnabled by remember { mutableStateOf(true) }
    var dailyReminderEnabled by remember { mutableStateOf(true) }
    var dailyReminderTime by remember { mutableStateOf("08:00") }
    var selectedDays by remember { mutableStateOf(listOf("L", "M", "X", "J", "V", "S", "D")) }
    var medicalAlerts by remember { mutableStateOf(true) }
    var vaccineAlerts by remember { mutableStateOf(true) }
    var climateAlerts by remember { mutableStateOf(true) }
    var medicationReminders by remember { mutableStateOf(true) }
    var darkModeEnabled by remember { mutableStateOf(false) }

    // Sync state initially
    LaunchedEffect(appSettings) {
        pushEnabled = appSettings.pushEnabled
        dailyReminderEnabled = appSettings.dailyReminderEnabled
        dailyReminderTime = appSettings.dailyReminderTime
        selectedDays = appSettings.reminderDays
        medicalAlerts = appSettings.medicalAlerts
        vaccineAlerts = appSettings.vaccineAlerts
        climateAlerts = appSettings.climateAlerts
        medicationReminders = appSettings.medicationRemindersEnabled
        darkModeEnabled = appSettings.darkModeEnabled
    }

    val timePickerDialog = TimePickerDialog(
        context,
        { _, hour, minute ->
            val h = if (hour < 10) "0$hour" else "$hour"
            val m = if (minute < 10) "0$minute" else "$minute"
            dailyReminderTime = "$h:$m"
        },
        8,
        0,
        true
    )

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Configuración", fontWeight = FontWeight.Bold, color = GreenDark) },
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
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                // Section Title
                Text(
                    text = "Alertas y Notificaciones",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = GreenDark
                )

                // Master Push Toggle
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Notifications, contentDescription = "Push", tint = GreenPrimary)
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text("Notificaciones Push", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = NeutralTextDark)
                                Text("Activas • Permiso concedido", fontSize = 12.sp, color = GreenPrimary, fontWeight = FontWeight.SemiBold)
                            }
                        }
                        Switch(
                            checked = pushEnabled,
                            onCheckedChange = { pushEnabled = it },
                            colors = SwitchDefaults.colors(checkedTrackColor = GreenPrimary)
                        )
                    }
                }

                // Daily Reminder Section
                if (pushEnabled) {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.White)
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text("Recordatorio diario", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = NeutralTextDark)
                                    Text("Te avisamos para registrar el día", fontSize = 12.sp, color = NeutralTextGrey)
                                }
                                Switch(
                                    checked = dailyReminderEnabled,
                                    onCheckedChange = { dailyReminderEnabled = it },
                                    colors = SwitchDefaults.colors(checkedTrackColor = GreenPrimary)
                                )
                            }

                            if (dailyReminderEnabled) {
                                // Time picker
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(GreenLight)
                                        .clickable { timePickerDialog.show() }
                                        .padding(12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("Hora del recordatorio", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = NeutralTextDark)
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(dailyReminderTime, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = GreenPrimary)
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Icon(Icons.Default.AccessTime, contentDescription = "Time", tint = GreenPrimary, modifier = Modifier.size(18.dp))
                                    }
                                }

                                // Days picker L, M, X, J, V, S, D
                                Text("Días de la semana", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = NeutralTextDark)

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    listOf("L", "M", "X", "J", "V", "S", "D").forEach { day ->
                                        val isSelected = selectedDays.contains(day)
                                        Box(
                                            modifier = Modifier
                                                .size(36.dp)
                                                .clip(CircleShape)
                                                .background(if (isSelected) GreenPrimary else BorderLight)
                                                .clickable {
                                                    selectedDays = if (isSelected) {
                                                        selectedDays.filter { it != day }
                                                    } else {
                                                        selectedDays + day
                                                    }
                                                },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = day,
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = if (isSelected) Color.White else NeutralTextGrey
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Text(
                        text = "Apariencia",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = GreenDark
                    )
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.White)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Modo oscuro", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                            Switch(
                                checked = darkModeEnabled,
                                onCheckedChange = { darkModeEnabled = it },
                                colors = SwitchDefaults.colors(checkedTrackColor = GreenPrimary)
                            )
                        }
                    }

                    Text(
                        text = "Categorías de Alertas",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = GreenDark
                    )

                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.White)
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            // Medical Toggles
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Próximas citas (24h antes)", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = NeutralTextDark)
                                Switch(
                                    checked = medicalAlerts,
                                    onCheckedChange = { medicalAlerts = it },
                                    colors = SwitchDefaults.colors(checkedTrackColor = GreenPrimary)
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Vacunas por vencer (7 días)", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = NeutralTextDark)
                                Switch(
                                    checked = vaccineAlerts,
                                    onCheckedChange = { vaccineAlerts = it },
                                    colors = SwitchDefaults.colors(checkedTrackColor = GreenPrimary)
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Medicación (mañana y noche)", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = NeutralTextDark)
                                Switch(
                                    checked = medicationReminders,
                                    onCheckedChange = { medicationReminders = it },
                                    colors = SwitchDefaults.colors(checkedTrackColor = GreenPrimary)
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Alertas Climáticas (Paseos)", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = NeutralTextDark)
                                Switch(
                                    checked = climateAlerts,
                                    onCheckedChange = { climateAlerts = it },
                                    colors = SwitchDefaults.colors(checkedTrackColor = GreenPrimary)
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Send Test Notification Button
            if (pushEnabled) {
                OutlinedButton(
                    onClick = {
                        com.proyecto.petpulseia.NotificationHelper.sendNotification(
                            context,
                            "¡Alerta de PetpulseIA! 🐾",
                            "Las notificaciones push están configuradas y funcionando al 100%."
                        )
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .padding(bottom = 8.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = GreenPrimary),
                    border = BorderStroke(1.dp, GreenPrimary),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Text("Enviar Notificación de Prueba", fontSize = 14.sp, fontWeight = FontWeight.Bold)
                }
            }

            // Save Button
            Button(
                onClick = {
                    val newSettings = AppSettings(
                        pushEnabled = pushEnabled,
                        dailyReminderEnabled = dailyReminderEnabled,
                        dailyReminderTime = dailyReminderTime,
                        reminderDays = selectedDays,
                        medicalAlerts = medicalAlerts,
                        vaccineAlerts = vaccineAlerts,
                        climateAlerts = climateAlerts,
                        medicationRemindersEnabled = medicationReminders,
                        darkModeEnabled = darkModeEnabled
                    )
                    coroutineScope.launch {
                        repository.updateAppSettings(newSettings)
                        Toast.makeText(context, "Configuración guardada", Toast.LENGTH_SHORT).show()
                        onBack()
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .padding(bottom = 8.dp),
                colors = ButtonDefaults.buttonColors(containerColor = GreenPrimary),
                shape = RoundedCornerShape(16.dp)
            ) {
                Text("Guardar Cambios", fontSize = 16.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

