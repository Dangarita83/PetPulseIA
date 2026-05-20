package com.proyecto.petpulseia.ui.walks

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DirectionsWalk
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.proyecto.petpulseia.data.DefaultPetPulseRepository
import com.proyecto.petpulseia.data.WalkRecordResult
import com.proyecto.petpulseia.theme.*
import com.proyecto.petpulseia.walks.WalkPedometerController
import com.proyecto.petpulseia.walks.formatWalkDuration
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun WalkPedometerCard(
    petName: String,
    repository: DefaultPetPulseRepository,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val pedometer = remember { WalkPedometerController(context) }
    val walkState by pedometer.state.collectAsState()

    var showDisclaimer by remember { mutableStateOf(false) }
    var showSummary by remember { mutableStateOf(false) }
    var lastSummary by remember { mutableStateOf<Triple<Int, Long, String>?>(null) }
    var walkRecordResult by remember { mutableStateOf<WalkRecordResult?>(null) }
    var savingWalk by remember { mutableStateOf(false) }
    var permissionDenied by remember { mutableStateOf(false) }

    DisposableEffect(Unit) {
        onDispose { pedometer.dispose() }
    }

    LaunchedEffect(walkState.isActive, walkState.isPaused) {
        while (walkState.isActive && !walkState.isPaused) {
            pedometer.tickElapsed()
            delay(1000L)
        }
    }

    val needsPermission = Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            permissionDenied = false
            if (pedometer.preferredMode != null) {
                pedometer.start()
            }
        } else {
            permissionDenied = true
        }
    }

    fun tryStartWalk() {
        if (pedometer.preferredMode == null) return
        if (needsPermission) {
            permissionLauncher.launch(Manifest.permission.ACTIVITY_RECOGNITION)
        } else {
            pedometer.start()
        }
    }

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.Default.DirectionsWalk,
                    contentDescription = null,
                    tint = GreenPrimary,
                    modifier = Modifier.size(28.dp)
                )
                Spacer(Modifier.width(10.dp))
                Column {
                    Text(
                        "Podómetro de paseo",
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        color = GreenDark
                    )
                    Text(
                        "Estimación de pasos de $petName",
                        fontSize = 12.sp,
                        color = NeutralTextGrey
                    )
                }
            }

            if (!walkState.isActive) {
                Text(
                    "Lleva el teléfono contigo mientras caminas junto a tu mascota. Los pasos se calculan con el movimiento del móvil.",
                    fontSize = 12.sp,
                    color = NeutralTextGrey,
                    lineHeight = 16.sp
                )
                if (pedometer.preferredMode == null) {
                    Text(
                        "Este dispositivo no tiene sensores de movimiento compatibles.",
                        fontSize = 12.sp,
                        color = AccentOrange
                    )
                } else if (permissionDenied) {
                    Text(
                        "Activa el permiso de actividad física para contar pasos.",
                        fontSize = 12.sp,
                        color = AccentOrange
                    )
                }
                Button(
                    onClick = { showDisclaimer = true },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = pedometer.preferredMode != null,
                    colors = ButtonDefaults.buttonColors(containerColor = GreenPrimary),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Default.PlayArrow, contentDescription = null, tint = Color.White)
                    Spacer(Modifier.width(8.dp))
                    Text("Iniciar paseo", color = Color.White, fontWeight = FontWeight.Bold)
                }
            } else {
                Text(
                    pedometer.modeLabel(walkState.mode),
                    fontSize = 11.sp,
                    color = GreenPrimary,
                    fontWeight = FontWeight.SemiBold
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            "${walkState.steps}",
                            fontSize = 36.sp,
                            fontWeight = FontWeight.Bold,
                            color = GreenDark
                        )
                        Text("pasos est.", fontSize = 12.sp, color = NeutralTextGrey)
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            formatWalkDuration(walkState.elapsedSeconds),
                            fontSize = 28.sp,
                            fontWeight = FontWeight.Bold,
                            color = GreenDark
                        )
                        Text("duración", fontSize = 12.sp, color = NeutralTextGrey)
                    }
                }
                if (walkState.isPaused) {
                    Text(
                        "Paseo en pausa",
                        modifier = Modifier.fillMaxWidth(),
                        textAlign = TextAlign.Center,
                        color = AccentOrange,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            if (walkState.isPaused) pedometer.resume() else pedometer.pause()
                        },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(
                            if (walkState.isPaused) Icons.Default.PlayArrow else Icons.Default.Pause,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(if (walkState.isPaused) "Reanudar" else "Pausar", fontSize = 12.sp)
                    }
                    Button(
                        onClick = {
                            val result = pedometer.stop()
                            lastSummary = Triple(
                                result.steps,
                                result.elapsedSeconds,
                                pedometer.modeLabel(result.mode)
                            )
                            savingWalk = true
                            scope.launch {
                                walkRecordResult = repository.recordCompletedWalk(
                                    result.steps,
                                    result.elapsedSeconds
                                )
                                savingWalk = false
                                showSummary = true
                            }
                        },
                        enabled = !savingWalk,
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(containerColor = AccentOrange),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Default.Stop, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Finalizar", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }

    if (showDisclaimer) {
        AlertDialog(
            onDismissRequest = { showDisclaimer = false },
            title = {
                Text("Antes de iniciar", fontWeight = FontWeight.Bold, color = GreenDark)
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "El contador es una estimación basada en el movimiento de tu teléfono, no en un collar GPS ni un podómetro canino.",
                        lineHeight = 18.sp,
                        fontSize = 14.sp
                    )
                    Text(
                        "Para que los datos se acerquen lo máximo a la realidad:",
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                    Text("• Camina junto a $petName, con el móvil en el bolsillo o en la mano.\n• No uses bicicleta ni coche con el paseo activo.\n• Mantén un ritmo de caminata constante.", lineHeight = 18.sp, fontSize = 13.sp)
                    Text(
                        "Los pasos mostrados son orientativos para tu bitácora de bienestar.",
                        fontSize = 12.sp,
                        color = NeutralTextGrey
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDisclaimer = false
                        tryStartWalk()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = GreenPrimary)
                ) {
                    Text("Entendido, iniciar", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDisclaimer = false }) {
                    Text("Cancelar", color = NeutralTextGrey)
                }
            }
        )
    }

    if (showSummary && lastSummary != null) {
        val (steps, seconds, mode) = lastSummary!!
        val record = walkRecordResult
        AlertDialog(
            onDismissRequest = { showSummary = false },
            title = { Text("Paseo terminado 🐾", fontWeight = FontWeight.Bold, color = GreenDark) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("$petName — resumen estimado", fontWeight = FontWeight.SemiBold)
                    Text("Pasos: $steps")
                    Text("Tiempo: ${formatWalkDuration(seconds)}")
                    Text("Método: $mode", fontSize = 12.sp, color = NeutralTextGrey)
                    if (record != null) {
                        HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                        if (record.savedToBitacora) {
                            Text(record.message, fontWeight = FontWeight.Bold, color = GreenPrimary, fontSize = 14.sp)
                            Text("Revisa la bitácora de hoy en Agenda.", fontSize = 12.sp, color = NeutralTextGrey)
                        } else {
                            Text(record.message, fontSize = 13.sp, color = AccentOrange)
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = { showSummary = false },
                    colors = ButtonDefaults.buttonColors(containerColor = GreenPrimary)
                ) {
                    Text("Listo", color = Color.White)
                }
            }
        )
    }
}
