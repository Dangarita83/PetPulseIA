package com.proyecto.petpulseia.ui.main



import androidx.compose.foundation.background

import androidx.compose.foundation.clickable

import androidx.compose.foundation.layout.*

import androidx.compose.foundation.lazy.LazyColumn

import androidx.compose.foundation.lazy.LazyRow

import androidx.compose.foundation.lazy.items

import androidx.compose.foundation.lazy.rememberLazyListState

import androidx.compose.foundation.rememberScrollState

import androidx.compose.foundation.shape.CircleShape

import androidx.compose.foundation.shape.RoundedCornerShape

import androidx.compose.foundation.verticalScroll

import androidx.compose.material.icons.Icons

import androidx.compose.material.icons.filled.Delete

import androidx.compose.material.icons.filled.Send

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

import com.proyecto.petpulseia.data.ChatMessage

import com.proyecto.petpulseia.data.DefaultPetPulseRepository

import com.proyecto.petpulseia.data.groq.GroqConfig
import com.proyecto.petpulseia.ui.components.UrgentCheckSheet
import com.proyecto.petpulseia.theme.*

import kotlinx.coroutines.launch



@OptIn(ExperimentalMaterial3Api::class)

@Composable

fun ChatTab() {

    val context = LocalContext.current

    val repository = DefaultPetPulseRepository.getInstance(context)

    val chatMessages by repository.chatMessages.collectAsState()

    val chatAiLoading by repository.chatAiLoading.collectAsState()

    val chatAiSourceLabel by repository.chatAiSourceLabel.collectAsState()

    val petProfile by repository.petProfile.collectAsState()



    val pet = petProfile ?: return

    val coroutineScope = rememberCoroutineScope()



    var queryText by remember { mutableStateOf("") }

    var showClearDialog by remember { mutableStateOf(false) }
    var showUrgentSheet by remember { mutableStateOf(false) }

    var showSymptomSheet by remember { mutableStateOf(false) }

    var selectedSymptom by remember { mutableStateOf<SymptomOption?>(null) }

    val listState = rememberLazyListState()



    LaunchedEffect(chatMessages.size) {

        if (chatMessages.isNotEmpty()) {

            listState.animateScrollToItem(chatMessages.size - 1)

        }

    }



    Column(

        modifier = Modifier

            .fillMaxSize()

            .padding(16.dp),

        verticalArrangement = Arrangement.SpaceBetween

    ) {

        Row(

            modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),

            horizontalArrangement = Arrangement.SpaceBetween,

            verticalAlignment = Alignment.Top

        ) {

            Column(modifier = Modifier.weight(1f)) {

                Text(

                    text = "Triaje Asistido por IA",

                    fontSize = 24.sp,

                    fontWeight = FontWeight.Bold,

                    color = GreenDark

                )

                Text(

                    text = "Guía de síntomas o escribe tu consulta",

                    fontSize = 13.sp,

                    color = NeutralTextGrey

                )

                Text(

                    text = when {

                        chatAiLoading -> "Consultando Groq…"

                        !GroqConfig.isConfigured() -> "⚠ Añade groq.api.key en local.properties y recompila"

                        else -> chatAiSourceLabel

                    },

                    fontSize = 11.sp,

                    color = when {

                        chatAiSourceLabel.contains("Groq ✓") -> GreenPrimary

                        chatAiSourceLabel.contains("Cuota") || chatAiSourceLabel.contains("motor local") -> AccentOrange

                        else -> NeutralTextGrey

                    },

                    modifier = Modifier.padding(top = 4.dp)

                )

            }

            TextButton(

                onClick = { showClearDialog = true },

                enabled = chatMessages.isNotEmpty() && !chatAiLoading

            ) {

                Icon(

                    imageVector = Icons.Default.Delete,

                    contentDescription = null,

                    tint = if (chatMessages.isNotEmpty()) AccentOrange else NeutralTextGrey,

                    modifier = Modifier.size(18.dp)

                )

                Spacer(modifier = Modifier.width(4.dp))

                Text(

                    text = "Vaciar chat",

                    fontSize = 12.sp,

                    color = if (chatMessages.isNotEmpty()) AccentOrange else NeutralTextGrey

                )

            }

        }



        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Triaje guiado", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = GreenDark)
            TextButton(onClick = { showUrgentSheet = true }) {
                Text("¿Es urgente?", color = AccentOrange, fontWeight = FontWeight.Bold, fontSize = 12.sp)
            }
        }

        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {

            items(SymptomGuide.options) { symptom ->

                AssistChip(

                    onClick = {

                        selectedSymptom = symptom

                        showSymptomSheet = true

                    },

                    label = { Text("${symptom.emoji} ${symptom.label}", fontSize = 12.sp) },

                    colors = AssistChipDefaults.assistChipColors(containerColor = GreenLight)

                )

            }

        }



        Spacer(modifier = Modifier.height(8.dp))



        if (showClearDialog) {

            AlertDialog(

                onDismissRequest = { showClearDialog = false },

                title = { Text("¿Vaciar el chat?") },

                text = { Text("Se borrarán todos los mensajes de esta mascota.") },

                confirmButton = {

                    TextButton(

                        onClick = {

                            showClearDialog = false

                            coroutineScope.launch { repository.clearChatMessages() }

                        }

                    ) { Text("Vaciar", color = AccentOrange) }

                },

                dismissButton = {

                    TextButton(onClick = { showClearDialog = false }) { Text("Cancelar") }

                }

            )

        }



        Box(

            modifier = Modifier

                .weight(1f)

                .fillMaxWidth()

                .clip(RoundedCornerShape(20.dp))

                .background(Color.White)

                .padding(8.dp)

        ) {

            if (chatMessages.isEmpty()) {

                Column(

                    modifier = Modifier.fillMaxSize(),

                    horizontalAlignment = Alignment.CenterHorizontally,

                    verticalArrangement = Arrangement.Center

                ) {

                    Text("🤖", fontSize = 48.sp)

                    Spacer(modifier = Modifier.height(12.dp))

                    Text(

                        text = "Elige un síntoma arriba",

                        fontSize = 16.sp,

                        fontWeight = FontWeight.Bold,

                        color = NeutralTextDark

                    )

                    Text(

                        text = "O describe qué le pasa a ${pet.name}. Usamos su edad, peso y bitácora real.",

                        fontSize = 12.sp,

                        color = NeutralTextGrey,

                        textAlign = androidx.compose.ui.text.style.TextAlign.Center,

                        modifier = Modifier.padding(horizontal = 24.dp)

                    )

                }

            } else {

                LazyColumn(

                    state = listState,

                    modifier = Modifier.fillMaxSize(),

                    verticalArrangement = Arrangement.spacedBy(10.dp)

                ) {

                    items(chatMessages) { message ->

                        ChatBubbleRow(message = message)

                    }

                }

            }

        }



        Spacer(modifier = Modifier.height(12.dp))



        Row(

            modifier = Modifier.fillMaxWidth(),

            horizontalArrangement = Arrangement.spacedBy(8.dp),

            verticalAlignment = Alignment.CenterVertically

        ) {

            OutlinedTextField(

                value = queryText,

                onValueChange = { queryText = it },

                placeholder = { Text("Escribe un síntoma o consulta...", fontSize = 14.sp) },

                modifier = Modifier.weight(1f),

                shape = RoundedCornerShape(16.dp),

                colors = OutlinedTextFieldDefaults.colors(

                    focusedBorderColor = GreenPrimary,

                    focusedLabelColor = GreenPrimary

                ),

                maxLines = 2,

                singleLine = false

            )



            IconButton(

                onClick = {

                    if (queryText.isNotBlank()) {

                        val text = queryText

                        queryText = ""

                        coroutineScope.launch { repository.sendChatMessage(text) }

                    }

                },

                enabled = queryText.isNotBlank() && !chatAiLoading,

                modifier = Modifier

                    .size(56.dp)

                    .clip(CircleShape)

                    .background(if (queryText.isNotBlank()) GreenPrimary else GreenSecondary.copy(alpha = 0.5f))

            ) {

                Icon(

                    imageVector = Icons.Default.Send,

                    contentDescription = "Enviar",

                    tint = if (queryText.isNotBlank()) Color.White else GreenDark.copy(alpha = 0.5f)

                )

            }

        }

    }



    if (showUrgentSheet) {
        UrgentCheckSheet(pet = pet, onDismiss = { showUrgentSheet = false })
    }

    if (showSymptomSheet && selectedSymptom != null) {

        SymptomGuideSheet(

            petName = pet.name,

            symptom = selectedSymptom!!,

            onDismiss = {

                showSymptomSheet = false

                selectedSymptom = null

            },

            onSubmit = { message ->

                showSymptomSheet = false

                selectedSymptom = null

                coroutineScope.launch { repository.sendChatMessage(message) }

            }

        )

    }

}



@OptIn(ExperimentalMaterial3Api::class)

@Composable

private fun SymptomGuideSheet(

    petName: String,

    symptom: SymptomOption,

    onDismiss: () -> Unit,

    onSubmit: (String) -> Unit

) {

    val answers = remember { mutableStateListOf(*Array(symptom.questions.size) { "" }) }

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)



    ModalBottomSheet(

        onDismissRequest = onDismiss,

        sheetState = sheetState,

        containerColor = Color.White

    ) {

        Column(

            modifier = Modifier

                .fillMaxWidth()

                .padding(horizontal = 20.dp, vertical = 8.dp)

                .verticalScroll(rememberScrollState()),

            verticalArrangement = Arrangement.spacedBy(12.dp)

        ) {

            Text(

                "${symptom.emoji} ${symptom.label} — $petName",

                fontSize = 18.sp,

                fontWeight = FontWeight.Bold,

                color = GreenDark

            )

            symptom.questions.forEachIndexed { index, question ->

                OutlinedTextField(

                    value = answers[index],

                    onValueChange = { answers[index] = it },

                    label = { Text(question, fontSize = 12.sp) },

                    modifier = Modifier.fillMaxWidth(),

                    shape = RoundedCornerShape(12.dp)

                )

            }

            Button(

                onClick = {

                    onSubmit(SymptomGuide.buildTriageMessage(petName, symptom, answers.toList()))

                },

                modifier = Modifier.fillMaxWidth().height(48.dp),

                colors = ButtonDefaults.buttonColors(containerColor = GreenPrimary),

                shape = RoundedCornerShape(12.dp)

            ) {

                Text("Enviar a triaje IA", color = Color.White, fontWeight = FontWeight.Bold)

            }

            Spacer(Modifier.height(24.dp))

        }

    }

}



@Composable

fun ChatBubbleRow(message: ChatMessage) {

    val alignment = if (message.isFromUser) Alignment.End else Alignment.Start

    val bgColor = if (message.isFromUser) GreenPrimary else GreenSecondary.copy(alpha = 0.4f)

    val textColor = if (message.isFromUser) Color.White else NeutralTextDark



    val shape = if (message.isFromUser) {

        RoundedCornerShape(16.dp, 16.dp, 0.dp, 16.dp)

    } else {

        RoundedCornerShape(16.dp, 16.dp, 16.dp, 0.dp)

    }



    val urgencyColor = when (message.urgencyLevel) {

        "ALTO" -> Color.Red

        "MEDIO" -> AccentOrange

        "BAJO" -> GreenPrimary

        else -> null

    }



    Column(

        modifier = Modifier

            .fillMaxWidth()

            .padding(vertical = 2.dp),

        horizontalAlignment = alignment

    ) {

        Box(

            modifier = Modifier

                .widthIn(max = 280.dp)

                .clip(shape)

                .background(bgColor)

                .padding(12.dp)

        ) {

            Column {

                Row(

                    modifier = Modifier.fillMaxWidth(),

                    horizontalArrangement = Arrangement.SpaceBetween,

                    verticalAlignment = Alignment.CenterVertically

                ) {

                    Text(

                        text = if (message.isFromUser) "Tú" else "Asistente PetPulse",

                        fontSize = 11.sp,

                        fontWeight = FontWeight.Bold,

                        color = if (message.isFromUser) Color.White.copy(alpha = 0.7f) else GreenDark

                    )

                    urgencyColor?.let { color ->

                        Surface(

                            color = color.copy(alpha = 0.15f),

                            shape = RoundedCornerShape(6.dp)

                        ) {

                            Text(

                                text = message.urgencyLevel!!,

                                fontSize = 9.sp,

                                fontWeight = FontWeight.Bold,

                                color = color,

                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)

                            )

                        }

                    }

                }

                Text(

                    text = message.text,

                    fontSize = 13.sp,

                    color = textColor,

                    lineHeight = 18.sp

                )

            }

        }

    }

}


