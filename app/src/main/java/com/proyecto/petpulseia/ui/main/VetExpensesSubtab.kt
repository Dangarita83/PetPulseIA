package com.proyecto.petpulseia.ui.main

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.proyecto.petpulseia.data.DefaultPetPulseRepository
import com.proyecto.petpulseia.data.PetProfile
import com.proyecto.petpulseia.data.VetExpense
import com.proyecto.petpulseia.data.VetExpenseSummary
import com.proyecto.petpulseia.theme.*
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.UUID

@Composable
fun VetExpensesSubtab(
    pet: PetProfile,
    repository: DefaultPetPulseRepository
) {
    val scope = rememberCoroutineScope()
    var showAddDialog by remember { mutableStateOf(false) }
    var selectedMonthOffset by remember { mutableStateOf(0) }

    val cal = remember(selectedMonthOffset) {
        Calendar.getInstance(Locale.getDefault()).apply {
            add(Calendar.MONTH, selectedMonthOffset)
        }
    }
    val expenses = pet.vetExpenses
    val summary = remember(expenses, selectedMonthOffset) {
        VetExpenseSummary.forMonth(
            expenses,
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH)
        )
    }

    // Sin scroll propio: MedicalTab ya hace scroll; anidar scrollables provoca crash.
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = GreenLight.copy(alpha = 0.5f))
        ) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = { selectedMonthOffset-- }) {
                        Text("‹", fontSize = 20.sp, color = GreenPrimary)
                    }
                    Text(
                        summary.monthLabel,
                        fontWeight = FontWeight.Bold,
                        color = GreenDark,
                        fontSize = 15.sp
                    )
                    TextButton(
                        onClick = { if (selectedMonthOffset < 0) selectedMonthOffset++ },
                        enabled = selectedMonthOffset < 0
                    ) {
                        Text("›", fontSize = 20.sp, color = GreenPrimary)
                    }
                }
                Text(
                    "Total del mes",
                    fontSize = 12.sp,
                    color = NeutralTextGrey,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    VetExpenseSummary.formatAmount(summary.total),
                    fontSize = 28.sp,
                    fontWeight = FontWeight.Bold,
                    color = GreenDark
                )
                Text(
                    "${summary.count} gasto(s) registrado(s)",
                    fontSize = 12.sp,
                    color = NeutralTextGrey
                )
                if (summary.byType.isNotEmpty()) {
                    summary.byType.forEach { (type, amount) ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(type, fontSize = 12.sp, color = NeutralTextDark)
                            Text(
                                VetExpenseSummary.formatAmount(amount),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = GreenPrimary
                            )
                        }
                    }
                }
            }
        }

        Button(
            onClick = { showAddDialog = true },
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(containerColor = GreenPrimary),
            shape = RoundedCornerShape(12.dp)
        ) {
            Icon(Icons.Default.Add, contentDescription = null, tint = Color.White)
            Spacer(Modifier.width(8.dp))
            Text("Registrar gasto", color = Color.White, fontWeight = FontWeight.Bold)
        }

        if (summary.expenses.isEmpty()) {
            Text(
                "Sin gastos en este mes. Puedes añadir el importe al crear una cita en Agenda.",
                fontSize = 12.sp,
                color = NeutralTextGrey,
                lineHeight = 16.sp
            )
        } else {
            summary.expenses.forEach { expense ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(expense.title, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = NeutralTextDark)
                            Text(
                                "${expense.date} · ${expense.type}",
                                fontSize = 11.sp,
                                color = NeutralTextGrey
                            )
                            if (expense.notes.isNotBlank()) {
                                Text(expense.notes, fontSize = 11.sp, color = NeutralTextGrey, maxLines = 2)
                            }
                        }
                        Text(
                            VetExpenseSummary.formatAmount(expense.amount),
                            fontWeight = FontWeight.Bold,
                            color = GreenPrimary,
                            fontSize = 14.sp
                        )
                        IconButton(onClick = {
                            scope.launch { repository.removeVetExpense(expense.id) }
                        }) {
                            Icon(Icons.Default.Delete, contentDescription = "Eliminar", tint = AccentOrange)
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        var title by remember { mutableStateOf("") }
        var amount by remember { mutableStateOf("") }
        var type by remember { mutableStateOf("Consulta") }
        var date by remember {
            mutableStateOf(SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Calendar.getInstance().time))
        }
        var notes by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text("Nuevo gasto veterinario", fontWeight = FontWeight.Bold, color = GreenDark) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text("Concepto") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = amount,
                        onValueChange = { amount = it },
                        label = { Text("Importe (COP)") },
                        placeholder = { Text("ej. 85000 o 85.000") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = date,
                        onValueChange = { date = it },
                        label = { Text("Fecha (AAAA-MM-DD)") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = type,
                        onValueChange = { type = it },
                        label = { Text("Tipo") },
                        placeholder = { Text("Consulta, Vacuna…") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = notes,
                        onValueChange = { notes = it },
                        label = { Text("Notas") },
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 2
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val parsed = VetExpenseSummary.parseAmount(amount)
                        if (title.isNotBlank() && parsed != null && parsed > 0f) {
                            scope.launch {
                                repository.addVetExpense(
                                    VetExpense(
                                        id = UUID.randomUUID().toString(),
                                        date = date,
                                        title = title.trim(),
                                        type = type.ifBlank { "Otro" },
                                        amount = parsed,
                                        notes = notes.trim()
                                    )
                                )
                            }
                            showAddDialog = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = GreenPrimary)
                ) {
                    Text("Guardar", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddDialog = false }) {
                    Text("Cancelar", color = NeutralTextGrey)
                }
            }
        )
    }
}
