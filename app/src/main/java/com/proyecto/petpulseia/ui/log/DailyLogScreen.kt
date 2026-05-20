package com.proyecto.petpulseia.ui.log

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.proyecto.petpulseia.data.DailyLog
import com.proyecto.petpulseia.data.DefaultPetPulseRepository
import com.proyecto.petpulseia.data.WellnessLabels
import com.proyecto.petpulseia.theme.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DailyLogScreen(
    onBack: () -> Unit,
    onSaveSuccess: () -> Unit
) {
    val context = LocalContext.current
    val repository = DefaultPetPulseRepository.getInstance(context)
    val petProfile by repository.petProfile.collectAsState()

    val pet = petProfile ?: return
    val coroutineScope = rememberCoroutineScope()

    var mood by remember { mutableStateOf("Bien") } // Genial, Bien, Normal, Triste, Enfermo
    var appetite by remember { mutableStateOf(WellnessLabels.APPETITE_ADEQUATE) }
    var hydration by remember { mutableStateOf("Normal") } // Bajo, Normal, Elevado
    var activity by remember { mutableStateOf("Moderado") } // Sedentario, Moderado, Activo, Muy activo
    var notes by remember { mutableStateOf("") }

    var showXpOverlay by remember { mutableStateOf(false) }

    val sdfDisplay = SimpleDateFormat("d 'de' MMMM", Locale("es", "ES"))
    val sdfDb = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())

    val currentDateStr = sdfDisplay.format(Calendar.getInstance().time)

    Box(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = { Text("Registro del día - $currentDateStr", fontWeight = FontWeight.Bold, color = GreenDark) },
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
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                Spacer(modifier = Modifier.height(8.dp))

                // Mood caritas section
                Column(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "¿Cómo se siente ${pet.name} hoy?",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = GreenDark,
                        modifier = Modifier.padding(start = 4.dp, bottom = 12.dp)
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        val moods = listOf(
                            Pair("😁", "Genial"),
                            Pair("😊", "Bien"),
                            Pair("😐", "Normal"),
                            Pair("😞", "Triste"),
                            Pair("🤒", "Enfermo")
                        )
                        moods.forEach { (emoji, label) ->
                            val isSelected = mood == label
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { mood = label }
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(52.dp)
                                        .clip(CircleShape)
                                        .background(if (isSelected) GreenPrimary else Color.White),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(emoji, fontSize = 28.sp)
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = label,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isSelected) GreenPrimary else NeutralTextGrey
                                )
                            }
                        }
                    }
                }

                // Apetito Selector
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("🍽️ Alimentación", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = NeutralTextDark)

                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(
                                WellnessLabels.APPETITE_ADEQUATE,
                                WellnessLabels.APPETITE_REDUCED,
                                WellnessLabels.APPETITE_ABSENT
                            ).forEach { option ->
                                val isSelected = appetite == option
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(40.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(if (isSelected) GreenPrimary else GreenLight)
                                        .clickable { appetite = option },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = option,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isSelected) Color.White else GreenDark
                                    )
                                }
                            }
                        }
                    }
                }

                // Hidratación Selector
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("💧 Hidratación", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = NeutralTextDark)

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf("Bajo", "Normal", "Elevado").forEach { option ->
                                val isSelected = hydration == option
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(40.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(if (isSelected) GreenPrimary else GreenLight)
                                        .clickable { hydration = option },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = option,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isSelected) Color.White else GreenDark
                                    )
                                }
                            }
                        }
                    }
                }

                // Actividad Física Selector
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("⚡ Actividad Física", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = NeutralTextDark)

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf("Sedentario", "Moderado", "Activo", "Muy activo").forEach { option ->
                                val isSelected = activity == option
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(40.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(if (isSelected) GreenPrimary else GreenLight)
                                        .clickable { activity = option },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = option,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isSelected) Color.White else GreenDark
                                    )
                                }
                            }
                        }
                    }
                }

                // Notes input field
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("¿Notaste algo inusual?") },
                    placeholder = { Text("ej. Jugó mucho y durmió una siesta larga.") },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = GreenPrimary,
                        focusedLabelColor = GreenPrimary
                    ),
                    maxLines = 4
                )

                // Save button (+50 XP)
                Button(
                    onClick = {
                        val dbDate = sdfDb.format(Calendar.getInstance().time)
                        val log = DailyLog(
                            date = dbDate,
                            mood = mood,
                            appetite = appetite,
                            hydration = hydration,
                            activity = activity,
                            notes = notes
                        )
                        coroutineScope.launch {
                            repository.addDailyLog(log)
                            // Show premium success XP animation overlay
                            showXpOverlay = true
                            delay(1800) // Watch animation
                            showXpOverlay = false
                            Toast.makeText(context, "¡Bienestar Guardado! +50 XP", Toast.LENGTH_SHORT).show()
                            onSaveSuccess()
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                        .padding(bottom = 16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = GreenPrimary),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Text("Guardar Registro (+50 XP)", fontSize = 16.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        // Floating particle-like XP success overlay dialog
        if (showXpOverlay) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.65f)),
                contentAlignment = Alignment.Center
            ) {
                Card(
                    modifier = Modifier.padding(24.dp),
                    shape = RoundedCornerShape(28.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White)
                ) {
                    Column(
                        modifier = Modifier.padding(32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(80.dp)
                                .clip(CircleShape)
                                .background(GreenSecondary),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("⭐", fontSize = 48.sp)
                        }
                        Text(
                            text = "¡Registro Guardado!",
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Bold,
                            color = GreenDark
                        )
                        Text(
                            text = "+50 XP acumulados para ${pet.name}",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = AccentOrange
                        )
                        Text(
                            text = "Racha de días actualizada. ¡Sigamos cuidándolo juntos!",
                            fontSize = 12.sp,
                            color = NeutralTextGrey,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }
    }
}

