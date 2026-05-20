package com.proyecto.petpulseia.data

import kotlinx.serialization.Serializable

@Serializable
data class WeightEntry(
    val date: String,
    val weight: Float
)

@Serializable
data class MedicalRecord(
    val date: String,
    val description: String,
    val recordType: String = "Consulta",
    val attachmentUri: String? = null
)

@Serializable
data class VetExpense(
    val id: String = java.util.UUID.randomUUID().toString(),
    val date: String, // YYYY-MM-DD
    val title: String,
    val type: String = "Consulta", // Consulta, Vacuna, Medicación, Cirugía, Otro
    val amount: Float,
    val notes: String = "",
    val linkedEventId: String? = null
)

@Serializable
data class Medication(
    val id: String = java.util.UUID.randomUUID().toString(),
    val name: String,
    val dose: String,
    val schedule: String,
    val startDate: String,
    val active: Boolean = true,
    val takenDates: List<String> = emptyList()
)

@Serializable
data class PetProfile(
    val id: String = java.util.UUID.randomUUID().toString(),
    val name: String,
    val species: String,
    val breed: String,
    val birthDate: String,
    val gender: String = "Masculino", // Masculino / Femenino
    val photoUri: String? = null,
    val level: Int = 1,
    val xp: Int = 0,
    val currentStreak: Int = 0,
    val bestStreak: Int = 0,
    val consistencyPercent: Int = 0,
    val unlockedBadges: List<String> = emptyList(),
    val weight: Float? = null,
    val bloodType: String? = null,
    val microchipId: String? = null,
    val passportId: String? = null,
    val vetName: String? = null,
    val weeklyPlanWeekKey: String = "",
    val weeklyPlanCompletedItems: List<String> = emptyList(),
    val weeklyPlanStreak: Int = 0,
    val weightHistory: List<WeightEntry> = emptyList(),
    val vetExpenses: List<VetExpense> = emptyList(),
    val medicalHistory: List<MedicalRecord> = emptyList(),
    val medications: List<Medication> = emptyList(),
    val completedVaccines: List<String> = emptyList(),
    val completedVaccinesDates: Map<String, String> = emptyMap()
)

@Serializable
data class DailyLog(
    val date: String, // format YYYY-MM-DD
    val mood: String, // Genial, Bien, Normal, Triste, Enfermo
    val appetite: String, // Ingesta adecuada, Ingesta reducida, Inapetencia
    val hydration: String = "Normal", // Bajo, Normal, Elevado
    val activity: String, // Sedentario, Moderado, Activo, Muy activo
    val notes: String = "",
    val sleep: String? = "Normal", // Normal, Poco, Anormal
    val temperature: Float? = 38.5f,
    val inHeat: Boolean? = false, // celo / menstruación en hembras
    val walkSteps: Int? = null,
    val walkDurationSeconds: Long? = null
)

@Serializable
data class AgendaEvent(
    val id: String,
    val type: String, // Consulta, Vacuna, Desparasitar, Baño
    val title: String,
    val date: String, // format YYYY-MM-DD
    val time: String, // format HH:MM
    val location: String, // e.g., Clínica Vet Norte
    val notes: String,
    val reminderEnabled: Boolean = true
)

@Serializable
data class ChatMessage(
    val id: String,
    val text: String,
    val isFromUser: Boolean,
    val timestamp: Long,
    val urgencyLevel: String? = null
)

@Serializable
data class AppSettings(
    val pushEnabled: Boolean = true,
    val dailyReminderEnabled: Boolean = true,
    val dailyReminderTime: String = "08:00",
    val reminderDays: List<String> = listOf("L", "M", "X", "J", "V", "S", "D"),
    val medicalAlerts: Boolean = true,
    val vaccineAlerts: Boolean = true,
    val climateAlerts: Boolean = true,
    val medicationRemindersEnabled: Boolean = true,
    val darkModeEnabled: Boolean = false
)

