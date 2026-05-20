package com.proyecto.petpulseia.ui.main

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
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
import com.proyecto.petpulseia.data.*
import com.proyecto.petpulseia.data.ai.VetSummaryContent
import com.proyecto.petpulseia.data.groq.VetSummaryLoader
import com.proyecto.petpulseia.theme.*
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun MedicationSubtabContent(
    pet: PetProfile,
    repository: DefaultPetPulseRepository,
    coroutineScope: kotlinx.coroutines.CoroutineScope
) {
    val today = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
    var showAdd by remember { mutableStateOf(false) }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Medicación", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = GreenDark)
                Text(
                    "Marca cuando ${pet.name} ya tomó su dosis de hoy.",
                    fontSize = 12.sp,
                    color = NeutralTextGrey
                )
                val active = pet.medications.filter { it.active }
                if (active.isEmpty()) {
                    Text(
                        "No hay medicamentos activos. Añade uno recetado por tu veterinario.",
                        fontSize = 12.sp,
                        color = NeutralTextGrey
                    )
                } else {
                    active.forEach { med ->
                        val takenToday = med.takenDates.contains(today)
                        Card(
                            colors = CardDefaults.cardColors(
                                containerColor = if (takenToday) GreenSecondary.copy(alpha = 0.4f) else GreenLight
                            ),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(med.name, fontWeight = FontWeight.Bold, color = GreenDark)
                                    Text("${med.dose} · ${med.schedule}", fontSize = 12.sp, color = NeutralTextGrey)
                                }
                                FilledTonalButton(
                                    onClick = {
                                        if (takenToday) return@FilledTonalButton
                                        val updated = pet.medications.map {
                                            if (it.id == med.id) {
                                                it.copy(takenDates = it.takenDates + today)
                                            } else it
                                        }
                                        coroutineScope.launch {
                                            repository.savePetProfile(pet.copy(medications = updated))
                                        }
                                    },
                                    enabled = !takenToday
                                ) {
                                    Text(if (takenToday) "✓ Hoy" else "Tomada")
                                }
                            }
                        }
                    }
                }
            }
        }
        Button(
            onClick = { showAdd = true },
            modifier = Modifier.fillMaxWidth().height(48.dp),
            colors = ButtonDefaults.buttonColors(containerColor = GreenPrimary),
            shape = RoundedCornerShape(12.dp)
        ) {
            Icon(Icons.Default.Add, contentDescription = null, tint = Color.White)
            Spacer(Modifier.width(8.dp))
            Text("Añadir medicamento", color = Color.White, fontWeight = FontWeight.Bold)
        }
    }

    if (showAdd) {
        var name by remember { mutableStateOf("") }
        var dose by remember { mutableStateOf("") }
        var schedule by remember { mutableStateOf("Mañana y noche") }
        AlertDialog(
            onDismissRequest = { showAdd = false },
            title = { Text("Nuevo medicamento", fontWeight = FontWeight.Bold, color = GreenDark) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(name, { name = it }, label = { Text("Nombre") }, singleLine = true)
                    OutlinedTextField(dose, { dose = it }, label = { Text("Dosis") }, singleLine = true)
                    OutlinedTextField(schedule, { schedule = it }, label = { Text("Horario") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (name.isNotBlank()) {
                            val med = Medication(
                                name = name.trim(),
                                dose = dose.ifBlank { "según vet" },
                                schedule = schedule,
                                startDate = today
                            )
                            coroutineScope.launch {
                                repository.savePetProfile(pet.copy(medications = pet.medications + med))
                            }
                        }
                        showAdd = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = GreenPrimary)
                ) { Text("Guardar", color = Color.White) }
            },
            dismissButton = {
                TextButton(onClick = { showAdd = false }) { Text("Cancelar") }
            },
            containerColor = Color.White
        )
    }
}

@Composable
fun MedicalTimelineSection(pet: PetProfile, dailyLogs: List<DailyLog>) {
    val timeline = remember(pet, dailyLogs) { MedicalTimelineHelper.build(pet, dailyLogs) }
    val concernDays = remember(dailyLogs) { MedicalTimelineHelper.consecutiveConcernDays(dailyLogs) }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Línea de tiempo", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = GreenDark)
            if (concernDays >= 2) {
                Text(
                    "⚠️ $concernDays días seguidos con signos de alerta en la bitácora.",
                    fontSize = 12.sp,
                    color = AccentOrange,
                    fontWeight = FontWeight.SemiBold
                )
            }
            if (timeline.isEmpty()) {
                Text("Registra bitácora o antecedentes para ver el historial.", fontSize = 12.sp, color = NeutralTextGrey)
            } else {
                timeline.take(12).forEach { item ->
                    val dotColor = when (item.severity) {
                        "ALTO" -> Color.Red.copy(alpha = 0.8f)
                        "MEDIO" -> AccentOrange
                        else -> GreenPrimary
                    }
                    Row(modifier = Modifier.fillMaxWidth()) {
                        Box(
                            modifier = Modifier
                                .padding(top = 6.dp)
                                .size(8.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(dotColor)
                        )
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(item.title, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = NeutralTextDark)
                                Text(item.category, fontSize = 10.sp, color = GreenPrimary)
                            }
                            Text(item.dateLabel, fontSize = 11.sp, color = NeutralTextGrey)
                            Text(item.subtitle, fontSize = 12.sp, color = NeutralTextDark, lineHeight = 16.sp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun VetSummaryCard(
    pet: PetProfile,
    dailyLogs: List<DailyLog>,
    agendaEvents: List<AgendaEvent>
) {
    val coroutineScope = rememberCoroutineScope()
    var loading by remember { mutableStateOf(false) }
    var summary by remember { mutableStateOf<VetSummaryContent?>(null) }
    var showDialog by remember { mutableStateOf(false) }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = GreenPrimary.copy(alpha = 0.12f))
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Resumen para el veterinario", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = GreenDark)
            Text(
                "IA resume la semana con datos reales de ${pet.name} para tu próxima cita.",
                fontSize = 12.sp,
                color = NeutralTextGrey
            )
            Button(
                onClick = {
                    loading = true
                    coroutineScope.launch {
                        summary = VetSummaryLoader.load(
                            pet,
                            dailyLogs.sortedByDescending { it.date }.take(14),
                            agendaEvents.filter { it.date >= SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date()) }
                        )
                        loading = false
                        showDialog = true
                    }
                },
                enabled = !loading,
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = GreenPrimary),
                shape = RoundedCornerShape(12.dp)
            ) {
                if (loading) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp), color = Color.White, strokeWidth = 2.dp)
                } else {
                    Icon(Icons.Default.Summarize, contentDescription = null, tint = Color.White)
                    Spacer(Modifier.width(8.dp))
                    Text("Generar resumen semanal", color = Color.White, fontWeight = FontWeight.Bold)
                }
            }
        }
    }

    if (showDialog && summary != null) {
        val s = summary!!
        AlertDialog(
            onDismissRequest = { showDialog = false },
            title = {
                Column {
                    Text(s.headline, fontWeight = FontWeight.Bold, color = GreenDark)
                    Text(
                        if (s.poweredByGroq) "Groq ✓" else "Resumen local",
                        fontSize = 10.sp,
                        color = if (s.poweredByGroq) GreenPrimary else AccentOrange
                    )
                }
            },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("Prioridad: ${s.priorityLevel}", fontWeight = FontWeight.Bold, color = AccentOrange)
                    Text(s.summary, fontSize = 13.sp)
                    Text("Hallazgos:", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    s.keyFindings.forEach { Text("• $it", fontSize = 12.sp) }
                    Text("Pregunta al vet:", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    s.questionsForVet.forEach { Text("• $it", fontSize = 12.sp) }
                }
            },
            confirmButton = {
                TextButton(onClick = { showDialog = false }) { Text("Cerrar", color = GreenPrimary) }
            },
            containerColor = Color.White
        )
    }
}
