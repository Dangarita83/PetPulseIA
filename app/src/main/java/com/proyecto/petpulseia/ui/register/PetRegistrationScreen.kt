package com.proyecto.petpulseia.ui.register

import android.app.DatePickerDialog
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddAPhoto
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Cake
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.ArrowDropDown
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
import com.proyecto.petpulseia.data.DefaultPetPulseRepository
import com.proyecto.petpulseia.data.PetProfile
import com.proyecto.petpulseia.theme.AccentOrange
import com.proyecto.petpulseia.theme.GreenDark
import com.proyecto.petpulseia.theme.GreenPrimary
import com.proyecto.petpulseia.theme.GreenSecondary
import com.proyecto.petpulseia.ui.components.PetPhotoAvatar
import com.proyecto.petpulseia.ui.components.rememberPetPhotoPicker
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PetRegistrationScreen(
    onBack: () -> Unit,
    onRegisterSuccess: () -> Unit
) {
    val context = LocalContext.current
    val repository = DefaultPetPulseRepository.getInstance(context)
    val coroutineScope = rememberCoroutineScope()
    var photoUri by remember { mutableStateOf<String?>(null) }
    val pickPhoto = rememberPetPhotoPicker { photoUri = it }

    val dogBreeds = listOf(
        "Criollo / Mestizo",
        "Golden Retriever",
        "Labrador Retriever",
        "Pastor Alemán",
        "Bulldog Francés",
        "Poodle (Caniche)",
        "Chihuahua",
        "Beagle",
        "Boxer",
        "Husky Siberiano",
        "Rottweiler",
        "Pug",
        "Yorkshire Terrier"
    )

    val catBreeds = listOf(
        "Criollo / Mestizo",
        "Siamés",
        "Persa",
        "Bengala",
        "Maine Coon",
        "Esfinge (Sphynx)",
        "Ragdoll",
        "Azul Ruso",
        "Angora",
        "Bombay"
    )

    var name by remember { mutableStateOf("") }
    var species by remember { mutableStateOf("Perro") } // Perro, Gato, Otro
    var gender by remember { mutableStateOf("Masculino") } // Masculino / Femenino
    var breed by remember { mutableStateOf("Criollo / Mestizo") }
    var dropdownExpanded by remember { mutableStateOf(false) }
    var customBreedEnabled by remember { mutableStateOf(false) }
    var customBreedText by remember { mutableStateOf("") }
    var birthDate by remember { mutableStateOf("12/03/2021") } // Default
    var calculatedAge by remember { mutableStateOf("5 años, 2 meses") }
    var weightStr by remember { mutableStateOf("") }
    var bloodType by remember { mutableStateOf("") }
    var vetName by remember { mutableStateOf("") }

    val calendar = Calendar.getInstance()
    val datePickerDialog = DatePickerDialog(
        context,
        { _, year, month, dayOfMonth ->
            val selectedCalendar = Calendar.getInstance().apply {
                set(Calendar.YEAR, year)
                set(Calendar.MONTH, month)
                set(Calendar.DAY_OF_MONTH, dayOfMonth)
            }
            val formatter = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
            birthDate = formatter.format(selectedCalendar.time)

            // Dynamic age calculation
            val diffMs = Calendar.getInstance().timeInMillis - selectedCalendar.timeInMillis
            val diffYears = (diffMs / (365.25 * 24 * 60 * 60 * 1000)).toInt()
            val remainingMs = diffMs % (365.25 * 24 * 60 * 60 * 1000)
            val diffMonths = (remainingMs / (30.4 * 24 * 60 * 60 * 1000)).toInt()

            calculatedAge = when {
                diffYears > 0 -> "$diffYears años, $diffMonths meses"
                diffMonths > 0 -> "$diffMonths meses"
                else -> "Recién nacido"
            }
        },
        calendar.get(Calendar.YEAR),
        calendar.get(Calendar.MONTH),
        calendar.get(Calendar.DAY_OF_MONTH)
    )

    // Initially trigger calculations
    LaunchedEffect(birthDate) {
        val parser = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
        try {
            val date = parser.parse(birthDate)
            if (date != null) {
                val diffMs = Calendar.getInstance().timeInMillis - date.time
                val diffYears = (diffMs / (365.25 * 24 * 60 * 60 * 1000)).toInt()
                val remainingMs = diffMs % (365.25 * 24 * 60 * 60 * 1000)
                val diffMonths = (remainingMs / (30.4 * 24 * 60 * 60 * 1000)).toInt()
                calculatedAge = "$diffYears años, $diffMonths meses"
            }
        } catch (e: Exception) {
            calculatedAge = "3 años, 2 meses"
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Registra a tu mascota", fontWeight = FontWeight.Bold, color = GreenDark) },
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
                .padding(horizontal = 24.dp)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.height(16.dp))

            PetPhotoAvatar(
                photoUri = photoUri,
                size = 110.dp,
                showAddHint = photoUri == null,
                onClick = { pickPhoto() },
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = if (photoUri != null) "Toca la foto para cambiarla" else "Toca para elegir una foto de tu mascota",
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f)
            )

            Spacer(modifier = Modifier.height(32.dp))

            // Name Field
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Nombre") },
                placeholder = { Text("ej. Max") },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = GreenPrimary,
                    focusedLabelColor = GreenPrimary
                ),
                singleLine = true
            )

            Spacer(modifier = Modifier.height(20.dp))

            // Species Toggle
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "Especie *",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = GreenDark,
                    modifier = Modifier.padding(start = 4.dp, bottom = 8.dp)
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    listOf("Perro" to "🐶 Perro", "Gato" to "🐱 Gato", "Otro" to "🐾 Otro").forEach { (type, label) ->
                        val isSelected = species == type
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (isSelected) GreenPrimary else Color.White)
                                .clickable { 
                                    species = type
                                    customBreedText = ""
                                    if (type == "Otro") {
                                        breed = ""
                                        customBreedEnabled = true
                                    } else {
                                        breed = "Criollo / Mestizo"
                                        customBreedEnabled = false
                                    }
                                }
                                .padding(horizontal = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = label,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isSelected) Color.White else GreenDark
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Gender Selection
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "Sexo *",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = GreenDark,
                    modifier = Modifier.padding(start = 4.dp, bottom = 8.dp)
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    listOf("Masculino" to "♂️ Macho", "Femenino" to "♀️ Hembra").forEach { (type, label) ->
                        val isSelected = gender == type
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (isSelected) GreenPrimary else Color.White)
                                .clickable { 
                                    gender = type
                                }
                                .padding(horizontal = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = label,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isSelected) Color.White else GreenDark
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Breed Selection
            Column(modifier = Modifier.fillMaxWidth()) {
                if (species == "Perro" || species == "Gato") {
                    val breedsList = if (species == "Perro") dogBreeds else catBreeds
                    
                    Box(modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(
                            value = if (customBreedEnabled) {
                                if (customBreedText.isEmpty()) "Otra (Escribir propia)" else customBreedText
                            } else {
                                breed
                            },
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Raza *") },
                            trailingIcon = {
                                Icon(
                                    imageVector = Icons.Default.ArrowDropDown,
                                    contentDescription = "Desplegar",
                                    modifier = Modifier.clickable { dropdownExpanded = true }
                                )
                            },
                            modifier = Modifier
                                .fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = GreenPrimary,
                                focusedLabelColor = GreenPrimary
                            ),
                            enabled = true
                        )
                        
                        Box(
                            modifier = Modifier
                                .matchParentSize()
                                .clickable { dropdownExpanded = true }
                        )

                        DropdownMenu(
                            expanded = dropdownExpanded,
                            onDismissRequest = { dropdownExpanded = false },
                            modifier = Modifier
                                .fillMaxWidth(0.85f)
                                .background(Color.White)
                        ) {
                            breedsList.forEach { predefinedBreed ->
                                DropdownMenuItem(
                                    text = { Text(predefinedBreed) },
                                    onClick = {
                                        breed = predefinedBreed
                                        customBreedEnabled = false
                                        dropdownExpanded = false
                                    }
                                )
                            }
                            HorizontalDivider()
                            DropdownMenuItem(
                                text = { Text("Otra raza (Escribir propia)") },
                                onClick = {
                                    customBreedEnabled = true
                                    breed = customBreedText
                                    dropdownExpanded = false
                                }
                            )
                        }
                    }

                    if (customBreedEnabled) {
                        Spacer(modifier = Modifier.height(16.dp))
                        OutlinedTextField(
                            value = customBreedText,
                            onValueChange = { 
                                customBreedText = it
                                breed = it
                            },
                            label = { Text("Escribe la raza de tu mascota") },
                            placeholder = { Text("ej. Maltés") },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = GreenPrimary,
                                focusedLabelColor = GreenPrimary
                            ),
                            singleLine = true
                        )
                    }
                } else {
                    OutlinedTextField(
                        value = breed,
                        onValueChange = { breed = it },
                        label = { Text("Raza (Opcional)") },
                        placeholder = { Text("ej. Conejo Enano, Hámster Ruso") },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = GreenPrimary,
                            focusedLabelColor = GreenPrimary
                        ),
                        singleLine = true
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // BirthDate DatePicker Button
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "Fecha de nacimiento *",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = GreenDark,
                    modifier = Modifier.padding(start = 4.dp, bottom = 8.dp)
                )

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color.White)
                        .clickable { datePickerDialog.show() }
                        .padding(horizontal = 16.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = birthDate,
                            fontSize = 16.sp,
                            color = GreenDark,
                            fontWeight = FontWeight.Medium
                        )
                        Icon(
                            imageVector = Icons.Default.Cake,
                            contentDescription = "Cumpleaños",
                            tint = GreenPrimary
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(start = 4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Info,
                        contentDescription = "Edad calculada",
                        tint = AccentOrange,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = calculatedAge,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = AccentOrange
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            Text(
                text = "Información Médica (Opcional)",
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = GreenDark,
                modifier = Modifier.align(Alignment.Start).padding(start = 4.dp, bottom = 8.dp)
            )

            // Weight Field
            OutlinedTextField(
                value = weightStr,
                onValueChange = { weightStr = it },
                label = { Text("Peso Inicial (kg)") },
                placeholder = { Text("ej. 12.5") },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = GreenPrimary,
                    focusedLabelColor = GreenPrimary
                ),
                singleLine = true
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Blood Type Field
            OutlinedTextField(
                value = bloodType,
                onValueChange = { bloodType = it },
                label = { Text("Tipo de Sangre") },
                placeholder = { Text(if (species.lowercase() == "gato") "ej. A, B, AB" else "ej. DEA 1.1+, DEA 1.2") },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = GreenPrimary,
                    focusedLabelColor = GreenPrimary
                ),
                singleLine = true
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Veterinarian Field
            OutlinedTextField(
                value = vetName,
                onValueChange = { vetName = it },
                label = { Text("Veterinario de Cabecera") },
                placeholder = { Text("ej. Dr. García") },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = GreenPrimary,
                    focusedLabelColor = GreenPrimary
                ),
                singleLine = true
            )

            Spacer(modifier = Modifier.height(48.dp))

            // Save Button
            Button(
                onClick = {
                    if (name.isNotBlank()) {
                        val weightVal = weightStr.toFloatOrNull()
                        val initialWeightHistory = if (weightVal != null) {
                            listOf(com.proyecto.petpulseia.data.WeightEntry(birthDate, weightVal))
                        } else {
                            emptyList()
                        }
                        val profile = PetProfile(
                            name = name,
                            species = species,
                            breed = if (breed.isBlank()) "Criollo" else breed,
                            birthDate = birthDate,
                            gender = gender,
                            level = 1,
                            xp = 0,
                            currentStreak = 0,
                            bestStreak = 0,
                            consistencyPercent = 0,
                            unlockedBadges = emptyList(),
                            weight = weightVal,
                            bloodType = if (bloodType.isBlank()) null else bloodType,
                            vetName = if (vetName.isBlank()) null else vetName,
                            weightHistory = initialWeightHistory,
                            photoUri = photoUri
                        )
                        coroutineScope.launch {
                            repository.savePetProfile(profile)
                            onRegisterSuccess()
                        }
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = GreenPrimary,
                    contentColor = Color.White
                ),
                shape = RoundedCornerShape(16.dp),
                enabled = name.isNotBlank()
            ) {
                Text(
                    text = "Continuar ->",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(modifier = Modifier.height(32.dp))
        }
    }
}

