package com.proyecto.petpulseia.ui.components

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.proyecto.petpulseia.data.PetProfile
import com.proyecto.petpulseia.data.ai.UrgentCheckResult
import com.proyecto.petpulseia.data.groq.UrgentCheckLoader
import com.proyecto.petpulseia.theme.*
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UrgentCheckSheet(
    pet: PetProfile,
    onDismiss: () -> Unit
) {
    val scope = rememberCoroutineScope()
    var symptom by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var photoAttached by remember { mutableStateOf(false) }
    var loading by remember { mutableStateOf(false) }
    var result by remember { mutableStateOf<UrgentCheckResult?>(null) }

    val pickImage = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) {
        photoAttached = it != null
        if (photoAttached) notes = (notes + " [Foto adjunta para contexto]").trim()
    }

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 8.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("¿Es urgente?", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = GreenDark)
            Text(
                "Describe el síntoma. Puedes adjuntar una foto. Respuesta orientativa, no diagnóstico.",
                fontSize = 12.sp,
                color = NeutralTextGrey
            )
            OutlinedTextField(
                value = symptom,
                onValueChange = { symptom = it },
                label = { Text("Síntoma principal") },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            )
            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text("Detalles (opcional)") },
                modifier = Modifier.fillMaxWidth(),
                minLines = 2,
                shape = RoundedCornerShape(12.dp)
            )
            OutlinedButton(
                onClick = { pickImage.launch("image/*") },
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Default.CameraAlt, contentDescription = null, tint = GreenPrimary)
                Spacer(Modifier.width(8.dp))
                Text(if (photoAttached) "Foto adjunta ✓" else "Adjuntar foto")
            }
            Button(
                onClick = {
                    loading = true
                    scope.launch {
                        result = UrgentCheckLoader.load(pet, symptom, notes, photoAttached)
                        loading = false
                    }
                },
                enabled = symptom.isNotBlank() && !loading,
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = AccentOrange)
            ) {
                if (loading) {
                    CircularProgressIndicator(modifier = Modifier.size(22.dp), color = Color.White)
                } else {
                    Text("Evaluar urgencia", color = Color.White, fontWeight = FontWeight.Bold)
                }
            }
            result?.let { r ->
                val color = when (r.urgencyLevel) {
                    "ALTO" -> Color.Red
                    "MEDIO" -> AccentOrange
                    else -> GreenPrimary
                }
                Card(colors = CardDefaults.cardColors(containerColor = color.copy(alpha = 0.1f))) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("${r.urgencyLevel} — ${r.headline}", fontWeight = FontWeight.Bold, color = color)
                        Text(r.summary, fontSize = 13.sp, lineHeight = 18.sp)
                        Text("Ahora: ${r.actionNow}", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        Text(
                            if (r.poweredByGroq) "Groq ✓" else "Evaluación local",
                            fontSize = 10.sp,
                            color = NeutralTextGrey
                        )
                    }
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}
