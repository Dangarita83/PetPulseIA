package com.proyecto.petpulseia.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Pets
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.proyecto.petpulseia.data.PetContextHelper
import com.proyecto.petpulseia.data.PetProfile
import com.proyecto.petpulseia.theme.*

@Composable
fun VaccineCarnetDialog(
    pet: PetProfile,
    ownerName: String,
    ownerAddress: String,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val age = remember(pet.birthDate) { PetContextHelper.formatAge(pet.birthDate) }
    val photoBitmap = rememberPetPhotoBitmap(pet.photoUri)

    val vaccineRows = remember(pet) {
        buildVaccineRows(pet)
    }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(8.dp),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.horizontalGradient(
                                listOf(GreenDark, GreenPrimary)
                            )
                        )
                        .padding(horizontal = 16.dp, vertical = 14.dp)
                ) {
                    Column {
                        Text(
                            "CARNET DE VACUNACIÓN",
                            color = Color.White,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.2.sp
                        )
                        Text(
                            "PetPulse · Identificación sanitaria",
                            color = Color.White.copy(alpha = 0.85f),
                            fontSize = 11.sp
                        )
                    }
                }

                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(96.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .border(2.dp, GreenSecondary, RoundedCornerShape(12.dp))
                                .background(GreenLight),
                            contentAlignment = Alignment.Center
                        ) {
                            if (photoBitmap != null) {
                                Image(
                                    bitmap = photoBitmap!!.asImageBitmap(),
                                    contentDescription = "Foto de ${pet.name}",
                                    modifier = Modifier.fillMaxSize(),
                                    contentScale = ContentScale.Crop
                                )
                            } else {
                                Icon(
                                    Icons.Default.Pets,
                                    contentDescription = null,
                                    tint = GreenPrimary,
                                    modifier = Modifier.size(48.dp)
                                )
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                pet.name.uppercase(),
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold,
                                color = GreenDark,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                "${pet.species} · ${pet.breed}",
                                fontSize = 13.sp,
                                color = NeutralTextDark,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text("Edad: $age", fontSize = 12.sp, color = NeutralTextGrey)
                            Text(
                                "Sexo: ${pet.gender}",
                                fontSize = 12.sp,
                                color = NeutralTextGrey
                            )
                        }
                    }

                    HorizontalDivider(color = GreenSecondary.copy(alpha = 0.6f))

                    CarnetFieldRow(label = "Tutor responsable", value = ownerName.ifBlank { "Sin registrar" })
                    CarnetFieldRow(
                        label = "Tipo de sangre",
                        value = pet.bloodType?.takeIf { it.isNotBlank() } ?: "Sin registrar"
                    )
                    CarnetFieldRow(
                        label = "Microchip",
                        value = pet.microchipId?.takeIf { it.isNotBlank() } ?: "Sin registrar"
                    )
                    if (!pet.passportId.isNullOrBlank()) {
                        CarnetFieldRow(label = "Pasaporte / registro", value = pet.passportId!!)
                    }
                    CarnetFieldRow(
                        label = "Domicilio",
                        value = ownerAddress.ifBlank { "Sin registrar (edítalo en Perfil)" }
                    )
                    if (!pet.vetName.isNullOrBlank()) {
                        CarnetFieldRow(label = "Veterinario", value = pet.vetName!!)
                    }

                    HorizontalDivider(color = GreenSecondary.copy(alpha = 0.6f))

                    Text(
                        "Vacunas aplicadas",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = GreenDark
                    )

                    if (vaccineRows.isEmpty()) {
                        Text(
                            "Aún no hay vacunas marcadas. Actívalas en la lista de abajo para completar el carnet.",
                            fontSize = 12.sp,
                            color = NeutralTextGrey,
                            lineHeight = 16.sp
                        )
                    } else {
                        vaccineRows.forEach { (name, date) ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(GreenLight.copy(alpha = 0.45f))
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    name,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = NeutralTextDark,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    date,
                                    fontSize = 12.sp,
                                    color = GreenPrimary,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    Text(
                        "Documento orientativo. No sustituye el certificado oficial del veterinario.",
                        fontSize = 10.sp,
                        color = NeutralTextGrey,
                        lineHeight = 14.sp
                    )

                    Button(
                        onClick = onDismiss,
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = GreenPrimary),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("Cerrar", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun CarnetFieldRow(label: String, value: String) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(label.uppercase(), fontSize = 10.sp, fontWeight = FontWeight.Bold, color = NeutralTextGrey)
        Text(value, fontSize = 14.sp, fontWeight = FontWeight.Medium, color = NeutralTextDark, lineHeight = 18.sp)
    }
}

private fun buildVaccineRows(pet: PetProfile): List<Pair<String, String>> {
    if (pet.completedVaccines.isEmpty()) return emptyList()
    return pet.completedVaccines.map { key ->
        val date = pet.completedVaccinesDates[key] ?: "—"
        key to date
    }.sortedByDescending { it.second }
}
