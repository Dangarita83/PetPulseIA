package com.proyecto.petpulseia.ui.main

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Logout
import androidx.compose.material.icons.filled.Pets
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.proyecto.petpulseia.data.AuthManager
import com.proyecto.petpulseia.data.DefaultPetPulseRepository
import com.proyecto.petpulseia.theme.*
import com.proyecto.petpulseia.ui.components.PetPhotoAvatar
import com.proyecto.petpulseia.ui.components.rememberPetPhotoPicker
import kotlinx.coroutines.launch

@Composable
fun ProfileTab(
    onSettingsClick: () -> Unit,
    onLogout: () -> Unit
) {
    val context = LocalContext.current
    val repository = DefaultPetPulseRepository.getInstance(context)
    val authManager = remember { AuthManager.getInstance(context) }
    val petProfile by repository.petProfile.collectAsState()
    val userEmail by authManager.currentUserEmail.collectAsState()
    val userProfile by authManager.currentUserProfile.collectAsState()

    val pet = petProfile ?: return
    val coroutineScope = rememberCoroutineScope()
    val pickPetPhoto = rememberPetPhotoPicker { uri ->
        coroutineScope.launch {
            repository.savePetProfile(pet.copy(photoUri = uri))
        }
    }

    var settingsMenuExpanded by remember { mutableStateOf(false) }
    var showEditNameDialog by remember { mutableStateOf(false) }
    var editFirstName by remember { mutableStateOf(userProfile?.firstName ?: "") }
    var editLastName by remember { mutableStateOf(userProfile?.lastName ?: "") }
    var editAddress by remember { mutableStateOf(userProfile?.homeAddress ?: "") }
    var nameError by remember { mutableStateOf<String?>(null) }

    var selectedBadgeForDialog by remember { mutableStateOf<Triple<String, String, String>?>(null) }

    LaunchedEffect(userProfile) {
        editFirstName = userProfile?.firstName ?: ""
        editLastName = userProfile?.lastName ?: ""
        editAddress = userProfile?.homeAddress ?: ""
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End
        ) {
            Box {
                IconButton(
                    onClick = { settingsMenuExpanded = true },
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(Color.White)
                ) {
                    Icon(Icons.Default.Settings, contentDescription = "Menú", tint = GreenPrimary)
                }
                DropdownMenu(
                    expanded = settingsMenuExpanded,
                    onDismissRequest = { settingsMenuExpanded = false }
                ) {
                    DropdownMenuItem(
                        text = { Text("Editar datos del tutor") },
                        onClick = {
                            settingsMenuExpanded = false
                            editFirstName = userProfile?.firstName ?: authManager.emailToDisplayName(userEmail)
                            editLastName = userProfile?.lastName ?: ""
                            editAddress = userProfile?.homeAddress ?: ""
                            nameError = null
                            showEditNameDialog = true
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Configuración") },
                        onClick = {
                            settingsMenuExpanded = false
                            onSettingsClick()
                        }
                    )
                }
            }
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("Tu cuenta", fontSize = 12.sp, color = NeutralTextGrey, fontWeight = FontWeight.Bold)
                Text(
                    text = authManager.displayName(),
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = GreenDark
                )
                userEmail?.let {
                    Text(it, fontSize = 12.sp, color = NeutralTextGrey)
                }
            }
        }

        // Profile Avatar Card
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
                PetPhotoAvatar(
                    photoUri = pet.photoUri,
                    size = 96.dp,
                    onClick = { pickPetPhoto() },
                )

                Spacer(modifier = Modifier.height(8.dp))

                TextButton(onClick = { pickPetPhoto() }) {
                    Text(
                        text = if (pet.photoUri != null) "Cambiar foto de ${pet.name}" else "Añadir foto de ${pet.name}",
                        color = GreenPrimary,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Name, Breed & Age
                Text(
                    text = pet.name,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    color = NeutralTextDark
                )
                Text(
                    text = "${pet.breed} • ${if (pet.gender == "Femenino") "Hembra" else "Macho"}",
                    fontSize = 14.sp,
                    color = NeutralTextGrey,
                    fontWeight = FontWeight.Medium
                )

                Spacer(modifier = Modifier.height(16.dp))

                // Badge level
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(AccentOrange.copy(alpha = 0.15f))
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = "⭐ Nivel ${pet.level} — Explorador ${if (pet.species.lowercase() == "gato") "Felino" else "Canino"}",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = GreenDark
                    )
                }

                Spacer(modifier = Modifier.height(20.dp))

                // XP Progress Bar
                val progress = pet.xp.toFloat() / 4000f
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("XP: ${pet.xp} / 4000", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = NeutralTextDark)
                    Text("${(progress * 100).toInt()}%", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = GreenPrimary)
                }

                Spacer(modifier = Modifier.height(6.dp))

                LinearProgressIndicator(
                    progress = progress,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(12.dp)
                        .clip(RoundedCornerShape(6.dp)),
                    color = GreenPrimary,
                    trackColor = BorderLight
                )
            }
        }

        // Stats Cards Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            val stats = listOf(
                Triple("🔥", "${pet.currentStreak} días", "Racha Actual"),
                Triple("🏆", "${pet.bestStreak} días", "Mejor Racha"),
                Triple("📊", "${pet.consistencyPercent}%", "Consistencia")
            )
            stats.forEach { (emoji, valStr, lblStr) ->
                Card(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(emoji, fontSize = 20.sp)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(valStr, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = NeutralTextDark)
                        Text(lblStr, fontSize = 10.sp, color = NeutralTextGrey, textAlign = TextAlign.Center)
                    }
                }
            }
        }

        // Badges Section
        val countUnlocked = pet.unlockedBadges.size
        Text(
            text = "Mis Insignias ($countUnlocked/10)",
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
            color = GreenDark
        )

        // Composable simple table for badges
        val availableBadges = listOf(
            Triple("🥇", "Primer Paseo", "Completar tu primer registro de bienestar diario para iniciar con el pie derecho."),
            Triple("🦮", "Caminante", "Finaliza un paseo con el podómetro en Paseos Seguros."),
            Triple("🗓️", "Semana 1", "Registrar de forma continua la salud de tu mascota durante 7 días seguidos."),
            Triple("🔥", "Racha 7", "Mantener una racha activa de 7 días consecutivos de cuidado."),
            Triple("🎖️", "Racha 14", "Mantener una racha activa de 14 días consecutivos de cuidado."),
            Triple("🩺", "Dr. Owner", "Programar un evento de tipo 'Consulta' veterinaria en la agenda."),
            Triple("📈", "Analista", "Registrar el peso o historial médico en el perfil de tu mascota."),
            Triple("👀", "Vigilante", "Monitorear el clima y verificar el medidor de temperatura de asfalto para paseos seguros."),
            Triple("❤️", "Responsable", "Mantener una consistencia promedio del cuidado de tu mascota superior al 80%."),
            Triple("🧠", "Pro con IA", "Haz una consulta de triaje en la pestaña Charla."),
            Triple("💤", "Buen sueño", "Registrar una calidad de sueño 'Normal' en la bitácora diaria de bienestar.")
        )

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Render badges row by row
                availableBadges.chunked(4).forEach { rowItems ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        rowItems.forEach { item ->
                            val (emoji, name, _) = item
                            val isUnlocked = pet.unlockedBadges.contains(name) || name == "Primer Paseo" || name == "Buen sueño"
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(4.dp)
                                    .clickable { selectedBadgeForDialog = item }
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(CircleShape)
                                        .background(if (isUnlocked) GreenSecondary else Color(0xFFEEEEEE)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = emoji,
                                        fontSize = 24.sp,
                                        modifier = Modifier.graphicsLayer(alpha = if (isUnlocked) 1f else 0.35f)
                                    )
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = name,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isUnlocked) NeutralTextDark else NeutralTextGrey,
                                    textAlign = TextAlign.Center,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Re-labeled premium logout button
        OutlinedButton(
            onClick = onLogout,
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .padding(bottom = 8.dp),
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = GreenDark),
            border = BorderStroke(1.dp, GreenPrimary.copy(alpha = 0.5f))
        ) {
            Icon(Icons.Default.Logout, contentDescription = "Cerrar Sesión")
            Spacer(modifier = Modifier.width(8.dp))
            Text("Cerrar Sesión", fontWeight = FontWeight.Bold, fontSize = 16.sp)
        }
    }

    if (showEditNameDialog) {
        AlertDialog(
            onDismissRequest = { showEditNameDialog = false },
            title = { Text("Datos del tutor", fontWeight = FontWeight.Bold, color = GreenDark) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = editFirstName,
                        onValueChange = { editFirstName = it; nameError = null },
                        label = { Text("Nombre") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = editLastName,
                        onValueChange = { editLastName = it; nameError = null },
                        label = { Text("Apellido") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = editAddress,
                        onValueChange = { editAddress = it },
                        label = { Text("Dirección de residencia") },
                        placeholder = { Text("Calle, número, ciudad…") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                    nameError?.let { Text(it, color = AccentOrange, fontSize = 12.sp) }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val result = authManager.updateUserProfile(editFirstName, editLastName, editAddress)
                        if (result.isSuccess) {
                            showEditNameDialog = false
                        } else {
                            nameError = result.exceptionOrNull()?.message
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = GreenPrimary)
                ) {
                    Text("Guardar", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { showEditNameDialog = false }) {
                    Text("Cancelar", color = NeutralTextGrey)
                }
            },
            containerColor = Color.White
        )
    }

    // Interactive Badge Details Dialog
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
