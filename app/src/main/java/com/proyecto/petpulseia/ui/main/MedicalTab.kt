package com.proyecto.petpulseia.ui.main

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.proyecto.petpulseia.data.AuthManager
import com.proyecto.petpulseia.data.DefaultPetPulseRepository
import com.proyecto.petpulseia.data.MedicalRecord
import com.proyecto.petpulseia.data.PetContextHelper
import com.proyecto.petpulseia.data.PetProfile
import com.proyecto.petpulseia.data.WeightEntry
import com.proyecto.petpulseia.data.WeightInsightsHelper
import com.proyecto.petpulseia.data.export.MedicalReportExporter
import com.proyecto.petpulseia.theme.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.*

private fun calculateAgeString(birthDateStr: String): String = PetContextHelper.formatAge(birthDateStr)

@Composable
fun MedicalTab(
    onExportPdf: () -> Unit
) {
    val context = LocalContext.current
    val repository = DefaultPetPulseRepository.getInstance(context)
    val petProfile by repository.petProfile.collectAsState()
    val dailyLogs by repository.dailyLogs.collectAsState()
    val agendaEvents by repository.agendaEvents.collectAsState()
    val authManager = remember { AuthManager.getInstance(context) }
    val userProfile by authManager.currentUserProfile.collectAsState()
    val ownerName = authManager.displayName()
    val ownerAddress = userProfile?.homeAddress.orEmpty()

    val pet = petProfile ?: return
    val coroutineScope = rememberCoroutineScope()

    var activeSubTab by remember { mutableStateOf("Resumen") }
    var showExportDialog by remember { mutableStateOf(false) }
    var exportProgress by remember { mutableStateOf(0f) }
    var exportComplete by remember { mutableStateOf(false) }
    var exportError by remember { mutableStateOf<String?>(null) }
    var exportedFile by remember { mutableStateOf<java.io.File?>(null) }
    var showEditMedicalDialog by remember { mutableStateOf(false) }

    val subTabs = listOf("Resumen", "Pasos", "Vacunas", "Peso", "Medicación", "Historial", "Gastos")

    fun runPdfExport() {
        showExportDialog = true
        exportProgress = 0f
        exportComplete = false
        exportError = null
        exportedFile = null
        coroutineScope.launch {
            exportProgress = 0.3f
            val result = withContext(Dispatchers.IO) {
                MedicalReportExporter.export(context, pet, dailyLogs, agendaEvents, 30)
            }
            exportProgress = 1f
            result.fold(
                onSuccess = { file ->
                    exportedFile = file
                    exportComplete = true
                },
                onFailure = {
                    exportError = it.message ?: "Error al generar PDF"
                    exportComplete = true
                }
            )
        }
    }

    val calculatedAge = calculateAgeString(pet.birthDate)
    val weightStr = if (pet.weight != null) "${pet.weight} kg" else "S/R"
    val bloodStr = pet.bloodType ?: "S/R"
    val vetStr = pet.vetName ?: "S/R"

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
                    text = "Expediente de ${pet.name}",
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    color = GreenDark
                )
                Text(
                    text = "Clínica de bolsillo y registros médicos",
                    fontSize = 13.sp,
                    color = NeutralTextGrey
                )
            }
            IconButton(
                onClick = { runPdfExport() },
                modifier = Modifier
                    .clip(CircleShape)
                    .background(GreenSecondary)
            ) {
                Icon(Icons.Default.Share, contentDescription = "Compartir", tint = GreenPrimary)
            }
        }

        // Ficha Médica Grid Cards (Clickable to Edit)
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { showEditMedicalDialog = true },
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White)
        ) {
            Box(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 20.dp, bottom = 16.dp, start = 16.dp, end = 16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    val items = listOf(
                        Triple("🎂", calculatedAge, "EDAD"),
                        Triple("⚖️", weightStr, "PESO"),
                        Triple("🩸", bloodStr, "SANGRE"),
                        Triple("🩺", vetStr, "VET")
                    )
                    items.forEach { (emoji, value, label) ->
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(emoji, fontSize = 22.sp)
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(value, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = NeutralTextDark)
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(label, fontSize = 9.sp, fontWeight = FontWeight.Bold, color = NeutralTextGrey)
                        }
                    }
                }
                
                // Small premium pencil edit icon at top-right
                Icon(
                    imageVector = Icons.Default.Edit,
                    contentDescription = "Editar Ficha",
                    tint = GreenPrimary.copy(alpha = 0.6f),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(12.dp)
                        .size(14.dp)
                )
            }
        }

        // Subtabs Selector
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                subTabs.forEach { tab ->
                    val isSelected = activeSubTab == tab
                    Box(
                        modifier = Modifier
                            .height(36.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (isSelected) GreenPrimary else Color.Transparent)
                            .clickable { activeSubTab = tab }
                            .padding(horizontal = 12.dp, vertical = 4.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = tab,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isSelected) Color.White else NeutralTextGrey,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        // Selected Subtab Content
        when (activeSubTab) {
            "Peso" -> {
                WeightSubtabContent(pet = pet, repository = repository, coroutineScope = coroutineScope)
            }
            "Vacunas" -> {
                VacunasSubtabContent(
                    pet = pet,
                    repository = repository,
                    coroutineScope = coroutineScope,
                    ownerName = ownerName,
                    ownerAddress = ownerAddress
                )
            }
            "Resumen" -> {
                ResumenSubtabContent(pet, dailyLogs, agendaEvents)
            }
            "Pasos" -> {
                DailyWalkSubtab(pet = pet, dailyLogs = dailyLogs)
            }
            "Medicación" -> {
                MedicationSubtabContent(pet, repository, coroutineScope)
            }
            "Historial" -> {
                HistorialSubtabContent(
                    pet = pet,
                    dailyLogs = dailyLogs,
                    repository = repository,
                    coroutineScope = coroutineScope
                )
            }
            "Gastos" -> {
                VetExpensesSubtab(pet = pet, repository = repository)
            }
        }

        Button(
            onClick = { runPdfExport() },
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .padding(bottom = 8.dp),
            colors = ButtonDefaults.buttonColors(containerColor = GreenPrimary),
            shape = RoundedCornerShape(16.dp)
        ) {
            Icon(Icons.Default.PictureAsPdf, contentDescription = "PDF")
            Spacer(modifier = Modifier.width(8.dp))
            Text("Exportar Reporte de 30 Días", fontSize = 16.sp, fontWeight = FontWeight.Bold)
        }
    }

    // PDF Export Progress Overlay Dialog
    if (showExportDialog) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.5f))
                .clickable { if (exportComplete) showExportDialog = false },
            contentAlignment = Alignment.Center
        ) {
            Card(
                modifier = Modifier
                    .fillMaxWidth(0.85f)
                    .padding(16.dp)
                    .clickable(enabled = false) {},
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White)
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Text(
                        text = if (exportComplete) "¡Reporte Compilado!" else "Generando Expediente PDF...",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = GreenDark
                    )

                    if (!exportComplete) {
                        Box(contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(
                                progress = { exportProgress },
                                strokeWidth = 6.dp,
                                color = GreenPrimary,
                                modifier = Modifier.size(90.dp)
                            )
                            Text(
                                text = "${(exportProgress * 100).toInt()}%",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = GreenPrimary
                            )
                        }
                        Text(
                            text = "Compilando exámenes de laboratorio, vacunas y registros de apetito...",
                            fontSize = 12.sp,
                            color = NeutralTextGrey,
                            textAlign = TextAlign.Center
                        )
                    } else if (exportError != null) {
                        Text(exportError!!, color = AccentOrange, textAlign = TextAlign.Center, fontSize = 13.sp)
                        OutlinedButton(onClick = { showExportDialog = false }, modifier = Modifier.fillMaxWidth()) {
                            Text("Cerrar", color = GreenPrimary)
                        }
                    } else {
                        Box(
                            modifier = Modifier
                                .size(64.dp)
                                .clip(CircleShape)
                                .background(GreenSecondary),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.Check, contentDescription = "Completado", tint = GreenPrimary, modifier = Modifier.size(36.dp))
                        }
                        Text(
                            text = exportedFile?.name ?: "PDF generado correctamente.",
                            fontSize = 13.sp,
                            color = NeutralTextDark,
                            textAlign = TextAlign.Center
                        )
                        Button(
                            onClick = {
                                exportedFile?.let { MedicalReportExporter.sharePdf(context, it) }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = GreenPrimary),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) {
                            Text("Compartir PDF", fontWeight = FontWeight.Bold, color = Color.White)
                        }
                        OutlinedButton(
                            onClick = { showExportDialog = false },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) {
                            Text("Listo", color = GreenPrimary)
                        }
                    }
                }
            }
        }
    }

    // Edit Medical Details Dialog
    if (showEditMedicalDialog) {
        var weightInput by remember { mutableStateOf(pet.weight?.toString() ?: "") }
        var bloodTypeInput by remember { mutableStateOf(pet.bloodType ?: "") }
        var microchipInput by remember { mutableStateOf(pet.microchipId ?: "") }
        var passportInput by remember { mutableStateOf(pet.passportId ?: "") }
        var vetNameInput by remember { mutableStateOf(pet.vetName ?: "") }
        var photoUriInput by remember { mutableStateOf(pet.photoUri) }
        val pickPetPhoto = com.proyecto.petpulseia.ui.components.rememberPetPhotoPicker { uri ->
            photoUriInput = uri
        }

        AlertDialog(
            onDismissRequest = { showEditMedicalDialog = false },
            title = {
                Text(
                    text = "Editar Ficha Médica",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = GreenDark
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = "Registra o edita los parámetros médicos reales de ${pet.name}.",
                        fontSize = 13.sp,
                        color = NeutralTextGrey
                    )
                    OutlinedTextField(
                        value = weightInput,
                        onValueChange = { weightInput = it },
                        label = { Text("Peso (kg)") },
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = GreenPrimary,
                            focusedLabelColor = GreenPrimary
                        ),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = bloodTypeInput,
                        onValueChange = { bloodTypeInput = it },
                        label = { Text("Grupo Sanguíneo") },
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = GreenPrimary,
                            focusedLabelColor = GreenPrimary
                        ),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = microchipInput,
                        onValueChange = { microchipInput = it },
                        label = { Text("Nº microchip") },
                        placeholder = { Text("985112004567890") },
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = GreenPrimary,
                            focusedLabelColor = GreenPrimary
                        ),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = passportInput,
                        onValueChange = { passportInput = it },
                        label = { Text("Pasaporte / registro") },
                        placeholder = { Text("ES-CAN-2021-00421") },
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = GreenPrimary,
                            focusedLabelColor = GreenPrimary
                        ),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = vetNameInput,
                        onValueChange = { vetNameInput = it },
                        label = { Text("Veterinario de Cabecera") },
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = GreenPrimary,
                            focusedLabelColor = GreenPrimary
                        ),
                        singleLine = true
                    )
                    OutlinedButton(
                        onClick = { pickPetPhoto() },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Default.AddAPhoto, contentDescription = null, tint = GreenPrimary)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            if (photoUriInput != null) "Cambiar foto del carnet" else "Añadir foto para el carnet",
                            color = GreenDark
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val parsedWeight = weightInput.toFloatOrNull()
                        val updatedHistory = if (parsedWeight != null && parsedWeight != pet.weight) {
                            val todayStr = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(Date())
                            pet.weightHistory + WeightEntry(todayStr, parsedWeight)
                        } else {
                            pet.weightHistory
                        }
                        val updatedPet = pet.copy(
                            weight = parsedWeight,
                            bloodType = bloodTypeInput.takeIf { it.isNotBlank() },
                            microchipId = microchipInput.takeIf { it.isNotBlank() },
                            passportId = passportInput.takeIf { it.isNotBlank() },
                            vetName = vetNameInput.takeIf { it.isNotBlank() },
                            photoUri = photoUriInput,
                            weightHistory = updatedHistory
                        )
                        coroutineScope.launch {
                            repository.savePetProfile(updatedPet)
                        }
                        showEditMedicalDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = GreenPrimary),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text("Guardar", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { showEditMedicalDialog = false }) {
                    Text("Cancelar", color = NeutralTextGrey)
                }
            },
            shape = RoundedCornerShape(20.dp),
            containerColor = Color.White
        )
    }
}

@Composable
fun WeightSubtabContent(
    pet: PetProfile,
    repository: DefaultPetPulseRepository,
    coroutineScope: kotlinx.coroutines.CoroutineScope
) {
    val currentWeight = pet.weight ?: 0f
    val weightHistory = pet.weightHistory
    var showAddWeightDialog by remember { mutableStateOf(false) }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("Evolución de Peso", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = NeutralTextDark)
                        if (weightHistory.size >= 2) {
                            val last = weightHistory.last().weight
                            val prev = weightHistory[weightHistory.size - 2].weight
                            val diff = last - prev
                            val diffStr = if (diff >= 0) "+${String.format(Locale.US, "%.1f", diff)} kg" else "${String.format(Locale.US, "%.1f", diff)} kg"
                            Text("$diffStr desde la última medición", fontSize = 12.sp, color = AccentOrange, fontWeight = FontWeight.Bold)
                        } else {
                            Text("Rango saludable • Agrega mediciones", fontSize = 12.sp, color = AccentOrange, fontWeight = FontWeight.Bold)
                        }
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(GreenSecondary)
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text("Óptimo", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = GreenDark)
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = WeightInsightsHelper.insight(pet),
                    fontSize = 12.sp,
                    color = GreenDark,
                    lineHeight = 16.sp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(GreenLight)
                        .padding(10.dp)
                )

                Spacer(modifier = Modifier.height(12.dp))

                if (weightHistory.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(180.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Aún no hay mediciones registradas.\nRegistra tu primer peso para ver la gráfica.",
                            color = NeutralTextGrey,
                            fontSize = 13.sp,
                            textAlign = TextAlign.Center
                        )
                    }
                } else {
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(180.dp)
                    ) {
                        val width = size.width
                        val height = size.height

                        val weights = weightHistory.map { it.weight }
                        val minW = (weights.minOrNull() ?: 0f) - 1.0f
                        val maxW = (weights.maxOrNull() ?: 10f) + 1.0f
                        val range = maxW - minW

                        val points = weightHistory.mapIndexed { index, entry ->
                            val x = if (weightHistory.size > 1) {
                                index * (width / (weightHistory.size - 1))
                            } else {
                                width / 2f
                            }
                            val ratio = if (range > 0) (entry.weight - minW) / range else 0.5f
                            val y = height - (ratio * height * 0.75f) - (height * 0.1f)
                            Offset(x, y.toFloat())
                        }

                        // 1. Draw horizontal guide lines
                        val guideCount = 4
                        for (i in 0..guideCount) {
                            val y = height * 0.1f + i * (height * 0.75f / guideCount)
                            drawLine(
                                color = BorderLight.copy(alpha = 0.5f),
                                start = Offset(0f, y),
                                end = Offset(width, y),
                                strokeWidth = 1.dp.toPx()
                            )
                        }

                        // 2. Draw curved path if size > 1
                        if (weightHistory.size > 1) {
                            val path = Path().apply {
                                moveTo(points.first().x, points.first().y)
                                for (i in 0 until points.size - 1) {
                                    val p0 = points[i]
                                    val p1 = points[i + 1]
                                    val controlX1 = p0.x + (p1.x - p0.x) / 2f
                                    val controlY1 = p0.y
                                    val controlX2 = p0.x + (p1.x - p0.x) / 2f
                                    val controlY2 = p1.y
                                    cubicTo(controlX1, controlY1, controlX2, controlY2, p1.x, p1.y)
                                }
                            }

                            // 3. Draw gradient filled area under curve
                            val filledPath = Path().apply {
                                addPath(path)
                                lineTo(points.last().x, height)
                                lineTo(points.first().x, height)
                                close()
                            }

                            drawPath(
                                path = filledPath,
                                brush = Brush.verticalGradient(
                                    colors = listOf(
                                        GreenPrimary.copy(alpha = 0.35f),
                                        GreenPrimary.copy(alpha = 0.0f)
                                    )
                                )
                            )

                            // Draw curve line
                            drawPath(
                                path = path,
                                color = GreenPrimary,
                                style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round)
                            )
                        }

                        // 4. Draw highlighted points and labels
                        points.forEachIndexed { index, point ->
                            drawCircle(
                                color = Color.White,
                                radius = 6.dp.toPx(),
                                center = point
                            )
                            drawCircle(
                                color = GreenPrimary,
                                radius = 4.dp.toPx(),
                                center = point
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    // Month labels below Canvas
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        weightHistory.forEach { entry ->
                            val label = try {
                                val parsed = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).parse(entry.date)
                                if (parsed != null) {
                                    SimpleDateFormat("dd/MMM", Locale.getDefault()).format(parsed)
                                } else {
                                    entry.date
                                }
                            } catch (e: Exception) {
                                entry.date
                            }
                            Text(
                                text = label,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                color = NeutralTextGrey,
                                modifier = Modifier.width(50.dp),
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }
        }

        Button(
            onClick = { showAddWeightDialog = true },
            colors = ButtonDefaults.buttonColors(containerColor = GreenPrimary),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth().height(48.dp)
        ) {
            Icon(Icons.Default.Add, contentDescription = "Add")
            Spacer(modifier = Modifier.width(8.dp))
            Text("Registrar Nueva Medición", fontWeight = FontWeight.Bold, color = Color.White)
        }
    }

    if (showAddWeightDialog) {
        var weightInput by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAddWeightDialog = false },
            title = { Text("Registrar Peso", fontWeight = FontWeight.Bold, color = GreenDark) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Ingresa el peso medido hoy para registrar su evolución.", fontSize = 13.sp, color = NeutralTextGrey)
                    OutlinedTextField(
                        value = weightInput,
                        onValueChange = { weightInput = it },
                        label = { Text("Peso en kg (ej: 28.5)") },
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = GreenPrimary,
                            focusedLabelColor = GreenPrimary
                        ),
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val parsed = weightInput.toFloatOrNull()
                        if (parsed != null) {
                            val todayStr = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(Date())
                            val updatedHistory = pet.weightHistory + WeightEntry(todayStr, parsed)
                            val updatedPet = pet.copy(
                                weight = parsed,
                                weightHistory = updatedHistory
                            )
                            coroutineScope.launch {
                                repository.savePetProfile(updatedPet)
                            }
                        }
                        showAddWeightDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = GreenPrimary)
                ) {
                    Text("Registrar", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddWeightDialog = false }) {
                    Text("Cancelar", color = NeutralTextGrey)
                }
            },
            containerColor = Color.White
        )
    }
}

@Composable
fun VacunasSubtabContent(
    pet: PetProfile,
    repository: DefaultPetPulseRepository,
    coroutineScope: kotlinx.coroutines.CoroutineScope,
    ownerName: String,
    ownerAddress: String
) {
    val context = LocalContext.current
    var showCarnet by remember { mutableStateOf(false) }
    val species = pet.species
    val completedVaccines = pet.completedVaccines
    val completedVaccinesDates = pet.completedVaccinesDates

    // Periodic vaccines configuration (interval in months)
    fun getVaccineIntervalMonths(key: String): Int? {
        return when (key) {
            "Vacuna Rabia" -> 12
            "Desparasitación Externa" -> 1
            "Triple Felina" -> 12
            "Polivalente (Séxtuple)" -> 12
            "Leucemia Felina" -> 12
            else -> null
        }
    }

    if (showCarnet) {
        com.proyecto.petpulseia.ui.components.VaccineCarnetDialog(
            pet = pet,
            ownerName = ownerName,
            ownerAddress = ownerAddress,
            onDismiss = { showCarnet = false }
        )
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Button(
            onClick = { showCarnet = true },
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(containerColor = GreenPrimary),
            shape = RoundedCornerShape(12.dp)
        ) {
            Icon(Icons.Default.Badge, contentDescription = null, tint = Color.White)
            Spacer(Modifier.width(8.dp))
            Text("Ver carnet de vacunación", color = Color.White, fontWeight = FontWeight.Bold)
        }

        val vaccines = if (species.lowercase() == "gato") {
            listOf(
                Triple("Vacuna Rabia", "Refuerzo anual obligatorio felino", "Vacuna Rabia"),
                Triple("Triple Felina", "Protección contra panleucopenia, calicivirus y rinotraqueitis", "Triple Felina"),
                Triple("Leucemia Felina", "Inmunidad y prevención de leucemia", "Leucemia Felina"),
                Triple("Desparasitación Externa", "Pipeta antipulgas mensual felina", "Desparasitación Externa")
            )
        } else {
            listOf(
                Triple("Vacuna Rabia", "Refuerzo anual obligatorio canino", "Vacuna Rabia"),
                Triple("Polivalente (Séxtuple)", "Protección moquillo, parvovirus, etc.", "Polivalente (Séxtuple)"),
                Triple("Parvovirus Canino", "Inmunidad canina reforzada", "Parvovirus Canino"),
                Triple("Desparasitación Externa", "Pipeta antipulgas mensual canina", "Desparasitación Externa")
            )
        }

        vaccines.forEach { (name, desc, key) ->
            val isCompleted = completedVaccines.contains(key)
            val sdf = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
            
            // Calculate next dose if it is a periodic vaccine
            var nextDoseStr: String? = null
            val intervalMonths = getVaccineIntervalMonths(key)
            if (isCompleted && intervalMonths != null) {
                val appliedDateStr = completedVaccinesDates[key] ?: sdf.format(Date())
                try {
                    val date = sdf.parse(appliedDateStr) ?: Date()
                    val cal = Calendar.getInstance().apply {
                        time = date
                    }
                    cal.add(Calendar.MONTH, intervalMonths)
                    nextDoseStr = sdf.format(cal.time)
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            }
            
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                border = if (!isCompleted) BorderStroke(
                    width = 1.dp,
                    brush = Brush.linearGradient(listOf(AccentOrange.copy(alpha = 0.3f), Color.Transparent))
                ) else null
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
                        Icon(
                            imageVector = if (!isCompleted) Icons.Default.Warning else Icons.Default.Verified,
                            contentDescription = "Estado",
                            tint = if (!isCompleted) AccentOrange else GreenPrimary,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.width(16.dp))
                        Column {
                            Text(name, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = NeutralTextDark)
                            Text(desc, fontSize = 12.sp, color = NeutralTextGrey)
                            if (isCompleted && nextDoseStr != null) {
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "Próxima dosis: $nextDoseStr",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = GreenPrimary
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    if (!isCompleted) {
                        Button(
                            onClick = {
                                val todayStr = sdf.format(Date())
                                val updatedVaccines = completedVaccines + key
                                val updatedDates = completedVaccinesDates + (key to todayStr)
                                val updatedPet = pet.copy(
                                    completedVaccines = updatedVaccines,
                                    completedVaccinesDates = updatedDates
                                )
                                coroutineScope.launch {
                                    repository.savePetProfile(updatedPet)
                                }

                                // Schedule push notifications for periodic vaccines
                                if (intervalMonths != null) {
                                    val cal = Calendar.getInstance()
                                    cal.add(Calendar.MONTH, intervalMonths)
                                    val nextDoseDate = cal.time

                                    // 1. Alert 1 day before
                                    cal.add(Calendar.DAY_OF_YEAR, -1)
                                    cal.set(Calendar.HOUR_OF_DAY, 9)
                                    cal.set(Calendar.MINUTE, 0)
                                    cal.set(Calendar.SECOND, 0)

                                    val delayMs = cal.timeInMillis - System.currentTimeMillis()
                                    if (delayMs > 0) {
                                        com.proyecto.petpulseia.NotificationHelper.scheduleNotification(
                                            context,
                                            delayMs,
                                            "Próxima Dosis de Vacuna 💉",
                                            "¡Hola! Mañana corresponde la dosis de refuerzo de '$name' para ${pet.name}."
                                        )
                                    }

                                    // 2. Immediate feedback confirmation alert (after 3 seconds)
                                    com.proyecto.petpulseia.NotificationHelper.scheduleNotification(
                                        context,
                                        3000L,
                                        "¡Vacuna Registrada! 💉",
                                        "Siguiente dosis de '$name' para ${pet.name} recomendada el ${sdf.format(nextDoseDate)}. Te notificaremos un día antes."
                                    )
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = GreenPrimary),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.height(32.dp)
                        ) {
                            Text("Aplicar", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.White)
                        }
                    } else {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(GreenSecondary)
                                .clickable {
                                    val updatedVaccines = completedVaccines - key
                                    val updatedDates = completedVaccinesDates - key
                                    val updatedPet = pet.copy(
                                        completedVaccines = updatedVaccines,
                                        completedVaccinesDates = updatedDates
                                    )
                                    coroutineScope.launch {
                                        repository.savePetProfile(updatedPet)
                                    }
                                }
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = "Al día",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = GreenDark
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ResumenSubtabContent(
    pet: PetProfile,
    dailyLogs: List<com.proyecto.petpulseia.data.DailyLog>,
    agendaEvents: List<com.proyecto.petpulseia.data.AgendaEvent>
) {
    val calculatedAge = calculateAgeString(pet.birthDate)
    val currentWeight = pet.weight ?: 14.5f

    VetSummaryCard(pet, dailyLogs, agendaEvents)

    val walkInsight = remember(pet.id, dailyLogs) {
        com.proyecto.petpulseia.data.DailyWalkInsights.medicalInsight(pet, dailyLogs)
    }
    val walkSummary = remember(pet.id, dailyLogs) {
        com.proyecto.petpulseia.data.DailyWalkInsights.buildSummary(pet, dailyLogs)
    }
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = GreenLight.copy(alpha = 0.45f))
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("Actividad (podómetro)", fontWeight = FontWeight.Bold, color = GreenDark, fontSize = 14.sp)
            Text(
                "Hoy: ~${walkSummary.todaySteps} pasos · Semana: ~${walkSummary.weekAverageSteps} prom.",
                fontSize = 13.sp,
                color = NeutralTextDark
            )
            Text(walkInsight.activityLevel, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = GreenPrimary)
            Text("Ver pestaña Pasos para gráfico y detalle clínico.", fontSize = 11.sp, color = NeutralTextGrey)
        }
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(
                text = "Perfil Epidemiológico: ${pet.breed}",
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = GreenDark
            )
            
            val isCat = pet.species.lowercase() == "gato"
            val isGolden = pet.breed.lowercase().contains("golden")

            val introText = when {
                isCat -> "Los gatos de raza ${pet.breed} de $calculatedAge tienen predisposición a problemas renales, cardíacos y control de bolas de pelo. Para prevenir:"
                isGolden -> "Los Golden Retrievers de $calculatedAge tienen predisposición a displasia de cadera e irritaciones cutáneas. Para prevenir:"
                else -> "Los perros de raza ${pet.breed} de $calculatedAge tienen predisposición genética moderada. Requieren cuidados articulares y atención a su higiene dermatológica. Para prevenir:"
            }

            Text(
                text = introText,
                fontSize = 13.sp,
                color = NeutralTextDark,
                lineHeight = 18.sp
            )

            HorizontalDivider(color = BorderLight)

            if (isCat) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("💧", fontSize = 20.sp)
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text("Hidratación activa", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = NeutralTextDark)
                        Text("Su consumo diario de agua debe ser elevado para cuidar sus riñones.", fontSize = 12.sp, color = NeutralTextGrey)
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("🐱", fontSize = 20.sp)
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text("Higiene y cepillado", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = NeutralTextDark)
                        Text("Cepillar su pelaje regularmente para evitar la ingesta de pelo.", fontSize = 12.sp, color = NeutralTextGrey)
                    }
                }
            } else {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("🦴", fontSize = 20.sp)
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text("Cuidado articular", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = NeutralTextDark)
                        Text("Su peso ideal es de $currentWeight kg. No superar los ${currentWeight + 2f} kg.", fontSize = 12.sp, color = NeutralTextGrey)
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("🧼", fontSize = 20.sp)
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text("Higiene dermatológica", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = NeutralTextDark)
                        Text("Secar bien el pelaje tras el baño para evitar hongos.", fontSize = 12.sp, color = NeutralTextGrey)
                    }
                }
            }
        }
    }
}

@Composable
fun HistorialSubtabContent(
    pet: PetProfile,
    dailyLogs: List<com.proyecto.petpulseia.data.DailyLog>,
    repository: DefaultPetPulseRepository,
    coroutineScope: kotlinx.coroutines.CoroutineScope
) {
    val context = LocalContext.current
    val medicalHistory = pet.medicalHistory
    var showAddRecordDialog by remember { mutableStateOf(false) }
    var pendingAttachmentUri by remember { mutableStateOf<String?>(null) }
    val pickImage = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: android.net.Uri? ->
        pendingAttachmentUri = uri?.toString()
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        MedicalTimelineSection(pet, dailyLogs)

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Antecedentes Clínicos", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = GreenDark)

                if (medicalHistory.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Aún no hay antecedentes registrados.\nRegistra visitas clínicas, cirugías o controles.",
                            fontSize = 12.sp,
                            color = NeutralTextGrey,
                            textAlign = TextAlign.Center
                        )
                    }
                } else {
                    medicalHistory.forEach { record ->
                        Column(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                            Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                Text(record.date, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = GreenPrimary, modifier = Modifier.width(85.dp))
                                Text(record.recordType, fontSize = 10.sp, color = GreenDark)
                            }
                            Text(record.description, fontSize = 12.sp, color = NeutralTextDark)
                            record.attachmentUri?.let { uri ->
                                Text(
                                    text = "📎 Ver adjunto",
                                    fontSize = 12.sp,
                                    color = GreenPrimary,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.clickable {
                                        context.startActivity(Intent(Intent.ACTION_VIEW, android.net.Uri.parse(uri)))
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }

        Button(
            onClick = { showAddRecordDialog = true },
            colors = ButtonDefaults.buttonColors(containerColor = GreenPrimary),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth().height(48.dp)
        ) {
            Icon(Icons.Default.Add, contentDescription = "Add Record")
            Spacer(modifier = Modifier.width(8.dp))
            Text("Añadir Antecedente", fontWeight = FontWeight.Bold, color = Color.White)
        }
    }

    if (showAddRecordDialog) {
        var descriptionInput by remember { mutableStateOf("") }
        var recordType by remember { mutableStateOf("Consulta") }
        AlertDialog(
            onDismissRequest = { showAddRecordDialog = false },
            title = { Text("Añadir Antecedente Clínico", fontWeight = FontWeight.Bold, color = GreenDark) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Describe el antecedente médico, consulta o diagnóstico de ${pet.name}.", fontSize = 13.sp, color = NeutralTextGrey)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("Consulta", "Laboratorio", "Receta", "Cirugía").forEach { type ->
                            val sel = recordType == type
                            FilterChip(
                                selected = sel,
                                onClick = { recordType = type },
                                label = { Text(type, fontSize = 10.sp) }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = descriptionInput,
                        onValueChange = { descriptionInput = it },
                        label = { Text("Descripción (ej: Limpieza dental preventiva)") },
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = GreenPrimary,
                            focusedLabelColor = GreenPrimary
                        ),
                        singleLine = false,
                        maxLines = 4
                    )
                    OutlinedButton(onClick = { pickImage.launch("image/*") }, modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.Default.AttachFile, contentDescription = null, tint = GreenPrimary)
                        Spacer(Modifier.width(8.dp))
                        Text(if (pendingAttachmentUri != null) "Foto adjunta ✓" else "Adjuntar foto (receta/examen)")
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (descriptionInput.isNotBlank()) {
                            val todayStr = SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).format(Date())
                            val newRecord = MedicalRecord(
                                date = todayStr,
                                description = descriptionInput,
                                recordType = recordType,
                                attachmentUri = pendingAttachmentUri
                            )
                            val updatedHistory = pet.medicalHistory + newRecord
                            val updatedPet = pet.copy(medicalHistory = updatedHistory)
                            coroutineScope.launch {
                                repository.savePetProfile(updatedPet)
                            }
                            pendingAttachmentUri = null
                        }
                        showAddRecordDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = GreenPrimary)
                ) {
                    Text("Guardar", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddRecordDialog = false }) {
                    Text("Cancelar", color = NeutralTextGrey)
                }
            },
            containerColor = Color.White
        )
    }
}


