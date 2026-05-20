package com.proyecto.petpulseia.data

import android.content.Context
import android.content.SharedPreferences
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import com.google.firebase.firestore.FirebaseFirestore
import com.proyecto.petpulseia.data.ai.ChatTriageResult
import com.proyecto.petpulseia.data.groq.GroqConfig
import com.proyecto.petpulseia.data.groq.GroqErrorMessages
import com.proyecto.petpulseia.data.groq.GroqWellnessService
import com.proyecto.petpulseia.reminders.ReminderScheduler
import com.proyecto.petpulseia.walks.formatWalkDuration
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

interface PetPulseRepository {
    val pets: StateFlow<List<PetProfile>>
    val petProfile: StateFlow<PetProfile?>
    val dailyLogs: StateFlow<List<DailyLog>>
    val agendaEvents: StateFlow<List<AgendaEvent>>
    val chatMessages: StateFlow<List<ChatMessage>>
    val appSettings: StateFlow<AppSettings>

    suspend fun savePetProfile(profile: PetProfile)
    suspend fun selectActivePet(petId: String)
    suspend fun deletePet(petId: String)
    suspend fun addDailyLog(log: DailyLog)
    suspend fun addAgendaEvent(event: AgendaEvent, expenseAmount: Float? = null)
    suspend fun toggleWeeklyPlanTask(taskText: String, allPlanItems: List<String>): WeeklyPlanTaskResult?
    suspend fun addVetExpense(expense: VetExpense)
    suspend fun removeVetExpense(expenseId: String)
    suspend fun recordCompletedWalk(steps: Int, durationSeconds: Long): WalkRecordResult
    suspend fun deleteAgendaEvent(eventId: String)
    suspend fun sendChatMessage(text: String)
    suspend fun clearChatMessages()
    suspend fun updateAppSettings(settings: AppSettings)
    suspend fun loadDemoProfile()
    suspend fun clearAll()
    fun loadDataForUserSync(email: String)
}

class DefaultPetPulseRepository(private val context: Context) : PetPulseRepository {

    companion object {
        @Volatile
        private var INSTANCE: DefaultPetPulseRepository? = null

        fun getInstance(context: Context): DefaultPetPulseRepository {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: DefaultPetPulseRepository(context.applicationContext).also { INSTANCE = it }
            }
        }
    }

    private val sharedPrefs: SharedPreferences = context.getSharedPreferences("petpulse_prefs", Context.MODE_PRIVATE)
    private val json = Json { ignoreUnknownKeys = true }

    private val _pets = MutableStateFlow<List<PetProfile>>(emptyList())
    override val pets = _pets.asStateFlow()

    private val _petProfile = MutableStateFlow<PetProfile?>(null)
    override val petProfile = _petProfile.asStateFlow()

    private val _dailyLogs = MutableStateFlow<List<DailyLog>>(emptyList())
    override val dailyLogs = _dailyLogs.asStateFlow()

    private val _agendaEvents = MutableStateFlow<List<AgendaEvent>>(emptyList())
    override val agendaEvents = _agendaEvents.asStateFlow()

    private val _chatMessages = MutableStateFlow<List<ChatMessage>>(emptyList())
    override val chatMessages = _chatMessages.asStateFlow()

    private val _chatAiLoading = MutableStateFlow(false)
    val chatAiLoading = _chatAiLoading.asStateFlow()

    private val _chatAiSourceLabel = MutableStateFlow(
        if (GroqConfig.isConfigured()) "Groq listo" else "Local (añade groq.api.key y recompila)"
    )
    val chatAiSourceLabel = _chatAiSourceLabel.asStateFlow()

    private val _appSettings = MutableStateFlow(AppSettings())
    override val appSettings = _appSettings.asStateFlow()

    private val repositoryScope = CoroutineScope(Dispatchers.IO)
    private var currentEmail: String? = null

    private var firestore: FirebaseFirestore? = null
    private var isFirestoreAvailable = false

    init {
        // Try initializing Firestore safely (resilient to lack of services or toggles)
        try {
            val db = FirebaseFirestore.getInstance()
            firestore = db
            isFirestoreAvailable = true
        } catch (e: Exception) {
            e.printStackTrace()
            isFirestoreAvailable = false
        }

        // Synchronously load data for the currently logged in user (if any) to prevent startup async delays
        val initialEmail = AuthManager.getInstance(context).currentUserEmail.value
        currentEmail = initialEmail
        loadDataForUser(initialEmail)

        // Dynamically listen to currentUserEmail from AuthManager for future changes
        repositoryScope.launch {
            AuthManager.getInstance(context).currentUserEmail.collect { email ->
                if (email != currentEmail) {
                    currentEmail = email
                    loadDataForUser(email)
                }
            }
        }
    }

    private fun loadDataForUser(email: String?) {
        if (email == null) {
            // User logged out, clear memory state completely to avoid leaks
            _pets.value = emptyList()
            _petProfile.value = null
            _dailyLogs.value = emptyList()
            _agendaEvents.value = emptyList()
            _chatMessages.value = emptyList()
            _appSettings.value = AppSettings(pushEnabled = false, dailyReminderEnabled = false)
            return
        }

        try {
            // 1. Load app settings locally
            val settingsJson = sharedPrefs.getString("${email}_app_settings", null)
            _appSettings.value = settingsJson?.let { json.decodeFromString<AppSettings>(it) } ?: AppSettings()

            // 2. Load pet list locally
            val petsJson = sharedPrefs.getString("${email}_pets", null)
            val petList = petsJson?.let { json.decodeFromString<List<PetProfile>>(it) } ?: emptyList()
            _pets.value = petList

            // 3. Load active pet ID locally
            val activePetId = sharedPrefs.getString("${email}_active_pet_id", null)
            val activePet = petList.find { it.id == activePetId } ?: petList.firstOrNull()
            _petProfile.value = activePet

            // 4. Load active pet specific details locally
            if (activePet != null) {
                val logsJson = sharedPrefs.getString("${email}_${activePet.id}_daily_logs", null)
                val eventsJson = sharedPrefs.getString("${email}_${activePet.id}_agenda_events", null)
                val chatJson = sharedPrefs.getString("${email}_${activePet.id}_chat_messages", null)

                _dailyLogs.value = logsJson?.let { json.decodeFromString<List<DailyLog>>(it) } ?: emptyList()
                _agendaEvents.value = eventsJson?.let { json.decodeFromString<List<AgendaEvent>>(it) } ?: emptyList()
                _chatMessages.value = chatJson?.let { json.decodeFromString<List<ChatMessage>>(it) } ?: emptyList()
            } else {
                _dailyLogs.value = emptyList()
                _agendaEvents.value = emptyList()
                _chatMessages.value = emptyList()
            }

            // 5. Async Cloud Sync Down from Firestore (Updates cache when done)
            if (isFirestoreAvailable) {
                repositoryScope.launch {
                    try {
                        firestore?.collection("users")?.document(email)?.get()
                            ?.addOnSuccessListener { document ->
                                if (document != null && document.exists()) {
                                    val editor = sharedPrefs.edit()

                                    // Sync pets list
                                    val cloudPetsJson = document.getString("pets_json")
                                    if (!cloudPetsJson.isNullOrEmpty()) {
                                        editor.putString("${email}_pets", cloudPetsJson)
                                        val cloudPetList = json.decodeFromString<List<PetProfile>>(cloudPetsJson)
                                        _pets.value = cloudPetList
                                    }

                                    // Sync active pet
                                    val cloudActivePetId = document.getString("active_pet_id")
                                    if (!cloudActivePetId.isNullOrEmpty()) {
                                        editor.putString("${email}_active_pet_id", cloudActivePetId)
                                    }

                                    val finalActivePet = _pets.value.find { it.id == (cloudActivePetId ?: _petProfile.value?.id) }
                                        ?: _pets.value.firstOrNull()
                                    _petProfile.value = finalActivePet

                                    // Sync details for active pet
                                    if (finalActivePet != null) {
                                        val logsMap = document.get("logs_map") as? Map<String, String>
                                        val cloudLogsJson = logsMap?.get(finalActivePet.id)
                                        if (!cloudLogsJson.isNullOrEmpty()) {
                                            editor.putString("${email}_${finalActivePet.id}_daily_logs", cloudLogsJson)
                                            _dailyLogs.value = json.decodeFromString<List<DailyLog>>(cloudLogsJson)
                                        }

                                        val eventsMap = document.get("events_map") as? Map<String, String>
                                        val cloudEventsJson = eventsMap?.get(finalActivePet.id)
                                        if (!cloudEventsJson.isNullOrEmpty()) {
                                            editor.putString("${email}_${finalActivePet.id}_agenda_events", cloudEventsJson)
                                            _agendaEvents.value = json.decodeFromString<List<AgendaEvent>>(cloudEventsJson)
                                        }

                                        val chatsMap = document.get("chats_map") as? Map<String, String>
                                        val cloudChatJson = chatsMap?.get(finalActivePet.id)
                                        if (!cloudChatJson.isNullOrEmpty()) {
                                            editor.putString("${email}_${finalActivePet.id}_chat_messages", cloudChatJson)
                                            _chatMessages.value = json.decodeFromString<List<ChatMessage>>(cloudChatJson)
                                        }
                                    }

                                    // Sync app settings
                                    val cloudSettingsJson = document.getString("app_settings_json")
                                    if (!cloudSettingsJson.isNullOrEmpty()) {
                                        editor.putString("${email}_app_settings", cloudSettingsJson)
                                        _appSettings.value = json.decodeFromString<AppSettings>(cloudSettingsJson)
                                    }

                                    editor.apply()
                                }
                            }
                    } catch (e: Exception) {
                        e.printStackTrace()
                    }
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
        syncReminders()
    }

    private fun syncReminders() {
        ReminderScheduler.rescheduleAll(
            context,
            _petProfile.value,
            _appSettings.value,
            _agendaEvents.value
        )
    }

    private fun saveData() {
        val email = currentEmail ?: return
        val activePet = _petProfile.value

        // 1. Local-First: Save to SharedPreferences immediately for offline support
        sharedPrefs.edit().apply {
            putString("${email}_pets", json.encodeToString(_pets.value))
            putString("${email}_active_pet_id", activePet?.id)
            if (activePet != null) {
                putString("${email}_${activePet.id}_daily_logs", json.encodeToString(_dailyLogs.value))
                putString("${email}_${activePet.id}_agenda_events", json.encodeToString(_agendaEvents.value))
                putString("${email}_${activePet.id}_chat_messages", json.encodeToString(_chatMessages.value))
            }
            putString("${email}_app_settings", json.encodeToString(_appSettings.value))
            apply()
        }

        // 2. Cloud Sync: Push entire state to Cloud Firestore asynchronously
        if (isFirestoreAvailable) {
            repositoryScope.launch {
                try {
                    val cloudData = mutableMapOf<String, Any>()
                    cloudData["pets_json"] = json.encodeToString(_pets.value)
                    
                    if (activePet != null) {
                        cloudData["active_pet_id"] = activePet.id

                        val logsMap = mutableMapOf<String, String>()
                        val eventsMap = mutableMapOf<String, String>()
                        val chatsMap = mutableMapOf<String, String>()

                        for (pet in _pets.value) {
                            val petLogs = if (pet.id == activePet.id) {
                                json.encodeToString(_dailyLogs.value)
                            } else {
                                sharedPrefs.getString("${email}_${pet.id}_daily_logs", "[]") ?: "[]"
                            }

                            val petEvents = if (pet.id == activePet.id) {
                                json.encodeToString(_agendaEvents.value)
                            } else {
                                sharedPrefs.getString("${email}_${pet.id}_agenda_events", "[]") ?: "[]"
                            }

                            val petChats = if (pet.id == activePet.id) {
                                json.encodeToString(_chatMessages.value)
                            } else {
                                sharedPrefs.getString("${email}_${pet.id}_chat_messages", "[]") ?: "[]"
                            }

                            logsMap[pet.id] = petLogs
                            eventsMap[pet.id] = petEvents
                            chatsMap[pet.id] = petChats
                        }

                        cloudData["logs_map"] = logsMap
                        cloudData["events_map"] = eventsMap
                        cloudData["chats_map"] = chatsMap
                    }
                    
                    cloudData["app_settings_json"] = json.encodeToString(_appSettings.value)
                    cloudData["last_updated"] = System.currentTimeMillis()

                    firestore?.collection("users")?.document(email)?.set(cloudData)
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            }
        }
    }

    override suspend fun savePetProfile(profile: PetProfile) {
        val email = currentEmail ?: return
        val currentPets = _pets.value.toMutableList()
        val index = currentPets.indexOfFirst { it.id == profile.id }
        if (index != -1) {
            currentPets[index] = profile
        } else {
            currentPets.add(profile)
        }
        _pets.value = currentPets
        _petProfile.value = profile

        // Load logs and agenda for this pet specifically (will be empty if new)
        val logsJson = sharedPrefs.getString("${email}_${profile.id}_daily_logs", null)
        val eventsJson = sharedPrefs.getString("${email}_${profile.id}_agenda_events", null)
        val chatJson = sharedPrefs.getString("${email}_${profile.id}_chat_messages", null)

        _dailyLogs.value = logsJson?.let { json.decodeFromString<List<DailyLog>>(it) } ?: emptyList()
        _agendaEvents.value = eventsJson?.let { json.decodeFromString<List<AgendaEvent>>(it) } ?: emptyList()
        _chatMessages.value = chatJson?.let { json.decodeFromString<List<ChatMessage>>(it) } ?: emptyList()

        saveData()
        syncReminders()
    }

    override suspend fun selectActivePet(petId: String) {
        val email = currentEmail ?: return
        val pet = _pets.value.find { it.id == petId } ?: return

        // Save current active pet's data first
        saveData()

        // Swap active pet
        _petProfile.value = pet

        // Load new pet's specific data
        val logsJson = sharedPrefs.getString("${email}_${pet.id}_daily_logs", null)
        val eventsJson = sharedPrefs.getString("${email}_${pet.id}_agenda_events", null)
        val chatJson = sharedPrefs.getString("${email}_${pet.id}_chat_messages", null)

        _dailyLogs.value = logsJson?.let { json.decodeFromString<List<DailyLog>>(it) } ?: emptyList()
        _agendaEvents.value = eventsJson?.let { json.decodeFromString<List<AgendaEvent>>(it) } ?: emptyList()
        _chatMessages.value = chatJson?.let { json.decodeFromString<List<ChatMessage>>(it) } ?: emptyList()

        sharedPrefs.edit().putString("${email}_active_pet_id", petId).apply()
        syncReminders()
    }

    override suspend fun deletePet(petId: String) {
        val email = currentEmail ?: return
        val currentPets = _pets.value.filter { it.id != petId }
        _pets.value = currentPets

        // Remove SharedPreferences records for this pet
        sharedPrefs.edit().apply {
            remove("${email}_${petId}_daily_logs")
            remove("${email}_${petId}_agenda_events")
            remove("${email}_${petId}_chat_messages")
            apply()
        }

        if (_petProfile.value?.id == petId) {
            val newActive = currentPets.firstOrNull()
            _petProfile.value = newActive
            if (newActive != null) {
                selectActivePet(newActive.id)
            } else {
                _dailyLogs.value = emptyList()
                _agendaEvents.value = emptyList()
                _chatMessages.value = emptyList()
                sharedPrefs.edit().remove("${email}_active_pet_id").apply()
            }
        }
        saveData()
    }

    override suspend fun addDailyLog(log: DailyLog) {
        val currentLogs = _dailyLogs.value.toMutableList()
        val index = currentLogs.indexOfFirst { it.date == log.date }
        if (index != -1) {
            currentLogs[index] = log
        } else {
            currentLogs.add(0, log)
        }
        _dailyLogs.value = currentLogs

        // Award XP and update active pet's stats
        val profile = _petProfile.value
        if (profile != null) {
            var newXp = profile.xp + 50
            var newLevel = profile.level
            val badges = profile.unlockedBadges.toMutableList()

            if (newXp >= 4000) {
                newLevel += 1
                newXp -= 4000
            }

            var currentStreak = profile.currentStreak
            if (index == -1) {
                currentStreak += 1
            }
            val bestStreak = maxOf(profile.bestStreak, currentStreak)
            val consistency = minOf(100, 70 + (currentStreak * 2))

            if (!badges.contains("Primer Paseo")) badges.add("Primer Paseo")
            if (!badges.contains("Responsable")) badges.add("Responsable")
            if (!badges.contains("Vigilante")) badges.add("Vigilante")
            if (log.sleep == "Normal" && !badges.contains("Buen sueño")) badges.add("Buen sueño")
            if (currentStreak >= 7 && !badges.contains("Semana 1")) {
                badges.add("Semana 1")
                badges.add("Racha 7")
            }
            if (currentStreak >= 14 && !badges.contains("Racha 14")) badges.add("Racha 14")

            val updatedProfile = profile.copy(
                xp = newXp,
                level = newLevel,
                currentStreak = currentStreak,
                bestStreak = bestStreak,
                consistencyPercent = consistency,
                unlockedBadges = badges
            )

            // Update in pets list
            val currentPets = _pets.value.toMutableList()
            val petIndex = currentPets.indexOfFirst { it.id == profile.id }
            if (petIndex != -1) {
                currentPets[petIndex] = updatedProfile
            }
            _pets.value = currentPets
            _petProfile.value = updatedProfile
        }
        saveData()

        if (_appSettings.value.pushEnabled) {
            val petName = _petProfile.value?.name ?: "Tu mascota"
            val streak = _petProfile.value?.currentStreak ?: 1
            com.proyecto.petpulseia.NotificationHelper.sendNotification(
                context,
                "¡Registro Diario Guardado! 🌟",
                "$petName ha sumado +50 XP y mantiene una racha de $streak días."
            )
        }
    }

    private fun applyPetUpdate(updated: PetProfile) {
        val currentPets = _pets.value.toMutableList()
        val petIndex = currentPets.indexOfFirst { it.id == updated.id }
        if (petIndex != -1) {
            currentPets[petIndex] = updated
        }
        _pets.value = currentPets
        _petProfile.value = updated
    }

    private fun awardXp(profile: PetProfile, amount: Int): PetProfile {
        var newXp = profile.xp + amount
        var newLevel = profile.level
        while (newXp >= 4000) {
            newLevel += 1
            newXp -= 4000
        }
        return profile.copy(xp = newXp, level = newLevel)
    }

    override suspend fun addAgendaEvent(event: AgendaEvent, expenseAmount: Float?) {
        val currentEvents = _agendaEvents.value.toMutableList()
        currentEvents.add(event)
        currentEvents.sortWith(compareBy<AgendaEvent> { it.date }.thenBy { it.time })
        _agendaEvents.value = currentEvents

        if (expenseAmount != null && expenseAmount > 0f) {
            addVetExpense(
                VetExpense(
                    date = event.date,
                    title = event.title,
                    type = event.type,
                    amount = expenseAmount,
                    notes = event.notes,
                    linkedEventId = event.id
                )
            )
        }

        val profile = _petProfile.value
        if (profile != null && event.type == "Consulta") {
            val badges = profile.unlockedBadges.toMutableList()
            if (!badges.contains("Dr. Owner")) {
                badges.add("Dr. Owner")
                val updatedProfile = profile.copy(unlockedBadges = badges)
                
                // Update list
                val currentPets = _pets.value.toMutableList()
                val petIndex = currentPets.indexOfFirst { it.id == profile.id }
                if (petIndex != -1) {
                    currentPets[petIndex] = updatedProfile
                }
                _pets.value = currentPets
                _petProfile.value = updatedProfile
            }
        }

        saveData()

        if (_appSettings.value.pushEnabled) {
            val emoji = when (event.type) {
                "Consulta" -> "🩺"
                "Vacuna" -> "💉"
                "Desparasitar" -> "💊"
                "Baño" -> "🧼"
                else -> "📅"
            }
            com.proyecto.petpulseia.NotificationHelper.sendNotification(
                context,
                "Evento Programado $emoji",
                "Se agendó '${event.title}' para el ${event.date} a las ${event.time}."
            )
        }
        syncReminders()
    }

    override suspend fun deleteAgendaEvent(eventId: String) {
        _agendaEvents.value = _agendaEvents.value.filter { it.id != eventId }
        saveData()
        syncReminders()
    }

    override suspend fun toggleWeeklyPlanTask(
        taskText: String,
        allPlanItems: List<String>
    ): WeeklyPlanTaskResult? {
        val profile = _petProfile.value ?: return null
        val weekKey = WeeklyPlanHelper.currentWeekKey()
        val wasAllDone = WeeklyPlanHelper.allTasksCompleted(profile, allPlanItems)

        val completed = if (profile.weeklyPlanWeekKey == weekKey) {
            profile.weeklyPlanCompletedItems.toMutableList()
        } else {
            mutableListOf()
        }

        var xpGained = 0
        val checking = taskText !in completed
        if (checking) {
            completed.add(taskText)
            xpGained += 30
        } else {
            completed.remove(taskText)
        }

        var updated = profile.copy(
            weeklyPlanWeekKey = weekKey,
            weeklyPlanCompletedItems = completed
        )
        if (xpGained > 0) {
            updated = awardXp(updated, xpGained)
        }

        val nowAllDone = allPlanItems.isNotEmpty() && allPlanItems.all { it in completed }
        var planStreak = updated.weeklyPlanStreak
        var bonusMessage = ""
        if (nowAllDone && !wasAllDone) {
            xpGained += 70
            planStreak += 1
            val newDailyStreak = profile.currentStreak + 1
            updated = awardXp(updated, 70).copy(
                weeklyPlanStreak = planStreak,
                currentStreak = newDailyStreak,
                bestStreak = maxOf(profile.bestStreak, newDailyStreak)
            )
            val badges = updated.unlockedBadges.toMutableList()
            if (!badges.contains("Plan semanal")) badges.add("Plan semanal")
            updated = updated.copy(unlockedBadges = badges)
            bonusMessage = " ¡Semana completa! +70 XP y racha +1."
        }

        applyPetUpdate(updated)
        saveData()

        val message = if (checking) {
            "+$xpGained XP.$bonusMessage"
        } else {
            "Tarea desmarcada."
        }
        return WeeklyPlanTaskResult(
            xpGained = xpGained,
            allCompleted = nowAllDone,
            weeklyPlanStreak = updated.weeklyPlanStreak,
            message = message
        )
    }

    override suspend fun addVetExpense(expense: VetExpense) {
        val profile = _petProfile.value ?: return
        applyPetUpdate(profile.copy(vetExpenses = profile.vetExpenses + expense))
        saveData()
    }

    override suspend fun removeVetExpense(expenseId: String) {
        val profile = _petProfile.value ?: return
        applyPetUpdate(profile.copy(vetExpenses = profile.vetExpenses.filter { it.id != expenseId }))
        saveData()
    }

    override suspend fun recordCompletedWalk(steps: Int, durationSeconds: Long): WalkRecordResult {
        if (durationSeconds < 30 && steps < 20) {
            return WalkRecordResult(
                xpGained = 0,
                steps = steps,
                durationSeconds = durationSeconds,
                savedToBitacora = false,
                message = "Paseo muy corto; no se guardó en la bitácora."
            )
        }

        val today = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
        val logs = _dailyLogs.value.toMutableList()
        val index = logs.indexOfFirst { it.date == today }
        val durationLabel = formatWalkDuration(durationSeconds)
        val walkLine = "Paseo (podómetro): ~$steps pasos en $durationLabel."

        val activityLevel = when {
            steps >= 800 -> "Muy activo"
            steps >= 350 -> "Activo"
            else -> "Moderado"
        }

        val updatedLog = if (index >= 0) {
            val old = logs[index]
            val notes = if (old.notes.contains("Paseo (podómetro)")) {
                old.notes.replace(Regex("Paseo \\(podómetro\\):[^\\n]*"), walkLine.trim())
            } else {
                listOf(old.notes.trim(), walkLine).filter { it.isNotEmpty() }.joinToString("\n")
            }
            old.copy(
                walkSteps = steps,
                walkDurationSeconds = durationSeconds,
                activity = if (steps >= 350) activityLevel else old.activity,
                notes = notes
            )
        } else {
            DailyLog(
                date = today,
                mood = "Bien",
                appetite = "Ingesta adecuada",
                activity = activityLevel,
                notes = walkLine,
                walkSteps = steps,
                walkDurationSeconds = durationSeconds
            )
        }

        if (index >= 0) {
            logs[index] = updatedLog
        } else {
            logs.add(0, updatedLog)
        }
        _dailyLogs.value = logs

        var xpGained = 35
        if (steps >= 500) xpGained += 15
        if (durationSeconds >= 900) xpGained += 10

        val profile = _petProfile.value
        val isFirstLogToday = index < 0
        if (profile != null) {
            var updated = awardXp(profile, xpGained)
            val badges = updated.unlockedBadges.toMutableList()
            if (!badges.contains("Caminante")) badges.add("Caminante")
            if (!badges.contains("Primer Paseo")) badges.add("Primer Paseo")

            if (isFirstLogToday) {
                val newStreak = profile.currentStreak + 1
                updated = updated.copy(
                    currentStreak = newStreak,
                    bestStreak = maxOf(profile.bestStreak, newStreak),
                    consistencyPercent = minOf(100, 70 + (newStreak * 2)),
                    unlockedBadges = badges
                )
            } else {
                updated = updated.copy(unlockedBadges = badges)
            }
            applyPetUpdate(updated)
        }

        saveData()

        if (_appSettings.value.pushEnabled) {
            val petName = _petProfile.value?.name ?: "Tu mascota"
            com.proyecto.petpulseia.NotificationHelper.sendNotification(
                context,
                "¡Paseo registrado! 🐾",
                "$petName: ~$steps pasos · +$xpGained XP en la bitácora de hoy."
            )
        }

        return WalkRecordResult(
            xpGained = xpGained,
            steps = steps,
            durationSeconds = durationSeconds,
            savedToBitacora = true,
            message = "+$xpGained XP · Guardado en la bitácora de hoy"
        )
    }

    override suspend fun sendChatMessage(text: String) {
        val userMsg = ChatMessage(
            id = UUID.randomUUID().toString(),
            text = text,
            isFromUser = true,
            timestamp = System.currentTimeMillis()
        )
        _chatMessages.value = _chatMessages.value + userMsg
        saveData()

        // Easy unlock "AI Pro" badge when user asks a question
        val profile = _petProfile.value
        if (profile != null && !profile.unlockedBadges.contains("Pro con IA") && !profile.unlockedBadges.contains("AI Pro")) {
            val badges = profile.unlockedBadges.toMutableList()
            badges.add("Pro con IA")
            val updatedProfile = profile.copy(unlockedBadges = badges)
            val currentPets = _pets.value.toMutableList()
            val petIndex = currentPets.indexOfFirst { it.id == profile.id }
            if (petIndex != -1) {
                currentPets[petIndex] = updatedProfile
            }
            _pets.value = currentPets
            _petProfile.value = updatedProfile
            saveData()
        }

        repositoryScope.launch {
            _chatAiLoading.value = true
            try {
                val profileForChat = _petProfile.value
                val recentLogs = _dailyLogs.value
                val triageResult: ChatTriageResult = if (profileForChat != null && GroqConfig.isConfigured()) {
                    val groqResult = GroqWellnessService.getInstance()
                        .generateChatTriage(profileForChat, _chatMessages.value, text, recentLogs)
                    if (groqResult.isSuccess) {
                        _chatAiSourceLabel.value = "Última respuesta: Groq ✓"
                        groqResult.getOrThrow()
                    } else {
                        val err = groqResult.exceptionOrNull()?.message ?: "error desconocido"
                        Log.e("PetPulseGroq", "Chat Groq falló: $err")
                        _chatAiSourceLabel.value =
                            "Motor local — ${GroqErrorMessages.toShortUserMessage(err)}"
                        generateAiResponse(text)
                    }
                } else {
                    _chatAiSourceLabel.value = if (!GroqConfig.isConfigured()) {
                        "Motor local — falta groq.api.key en el build instalado"
                    } else {
                        "Motor local — sin perfil de mascota"
                    }
                    delay(400)
                    generateAiResponse(text)
                }
                val aiMsg = ChatMessage(
                    id = UUID.randomUUID().toString(),
                    text = triageResult.displayText,
                    isFromUser = false,
                    timestamp = System.currentTimeMillis(),
                    urgencyLevel = triageResult.urgencyLevel
                )
                _chatMessages.value = _chatMessages.value + aiMsg
                saveData()
            } finally {
                _chatAiLoading.value = false
            }
        }
    }

    override suspend fun clearChatMessages() {
        _chatMessages.value = emptyList()
        _chatAiSourceLabel.value = "Chat vaciado"
        saveData()
    }

    private data class TriageResult(
        val riskLevel: String,
        val riskLabel: String,
        val analysis: String,
        val advice: String
    )

    private fun generateAiResponse(query: String): ChatTriageResult {
        val pet = _petProfile.value ?: return ChatTriageResult(
            "BAJO",
            "¡Hola! Registra primero el perfil de tu mascota para un triaje personalizado."
        )
        val age = PetContextHelper.formatAge(pet.birthDate)
        val normalized = query.lowercase()

        val result = when {
            normalized.contains("sangre") || normalized.contains("hemorragia") || 
            normalized.contains("convulsion") || normalized.contains("convulsión") || 
            normalized.contains("ahogo") || normalized.contains("respirar") || normalized.contains("asfixia") ||
            normalized.contains("veneno") || normalized.contains("intoxic") || normalized.contains("envenena") ||
            normalized.contains("atropella") || normalized.contains("accidente") || normalized.contains("fractura") ||
            normalized.contains("inconsciente") || normalized.contains("desmayo") || normalized.contains("no responde") ||
            normalized.contains("hinchado") || normalized.contains("abdomen inflado") || normalized.contains("torsion") || normalized.contains("torsión") -> {
                TriageResult(
                    "ALTO (Muy Peligroso 🚨)",
                    "Requiere atención médica inmediata de emergencia.",
                    "Los síntomas descritos en ${pet.name} sugieren una situación de riesgo vital crítico. Como es un ${pet.breed}, ciertas condiciones (como la torsión gástrica si el abdomen está inflamado, o hemorragias y shocks) progresan extremadamente rápido y ponen en riesgo su vida en cuestión de minutos u horas.",
                    "1. Mantén la calma y evita mover bruscamente a ${pet.name}.\n" +
                    "2. No intentes inducir el vómito ni le des remedios caseros o medicamentos humanos (pueden ser letales).\n" +
                    "3. En caso de asfixia, verifica si hay un objeto visible en su garganta con extremo cuidado, o prepárate para transportarlo de inmediato a urgencias."
                )
            }

            normalized.contains("vomito") || normalized.contains("vómito") || normalized.contains("vómitos") || 
            normalized.contains("diarrea") || normalized.contains("daño de estomago") ||
            normalized.contains("fiebre") || normalized.contains("caliente") ||
            normalized.contains("cojera") || normalized.contains("cojea") || normalized.contains("pata") || normalized.contains("dolor") ||
            normalized.contains("tos") || normalized.contains("gripe") || normalized.contains("resfriado") ||
            normalized.contains("alergia") || normalized.contains("ronchas") || normalized.contains("roncha") ||
            normalized.contains("decaido") || normalized.contains("decaído") || normalized.contains("triste") ||
            normalized.contains("no come") || normalized.contains("sin apetito") || normalized.contains("inapet") -> {
                TriageResult(
                    "MEDIO (Precaución ⚠️)",
                    "Requiere monitoreo constante y una consulta veterinaria a la brevedad.",
                    "Los síntomas de ${pet.name} (${pet.breed}, $age) no representan una emergencia inmediata, pero indican un desbalance clínico que conviene tratar pronto.",
                    "1. Ofrece agua limpia y fresca en pequeñas dosis para evitar la deshidratación.\n" +
                    "2. Si presenta vómito o diarrea, suspende el alimento sólido durante 4-6 horas y luego introduce una dieta blanda (arroz blanco cocido y pechuga de pollo desmechada sin sal ni condimentos).\n" +
                    "3. Monitorea su temperatura y nivel de actividad física (actualmente registrados en tu bitácora de bienestar)."
                )
            }

            normalized.contains("estornudo") || normalized.contains("rasca") || normalized.contains("picazon") || 
            normalized.contains("pulga") || normalized.contains("garrapata") || normalized.contains("mal aliento") || 
            normalized.contains("gas") || normalized.contains("gases") || normalized.contains("sucio") || 
            normalized.contains("baño") || normalized.contains("uñas") || normalized.contains("oido") || 
            normalized.contains("oído") || normalized.contains("legaña") || normalized.contains("paseo") || 
            normalized.contains("calor") || normalized.contains("caminar") || normalized.contains("sol") ||
            normalized.contains("comida") || normalized.contains("comer") || normalized.contains("alimento") || normalized.contains("dieta") ||
            normalized.contains("hola") || normalized.contains("buenos dias") || normalized.contains("buenas tardes") -> {
                TriageResult(
                    "BAJO (Control Preventivo ✅)",
                    "Monitorea en casa y agenda una cita de control rutinario.",
                    "La consulta sobre ${pet.name} se asocia con cuidados habituales o síntomas menores. Como ${pet.breed} de $age, conviene mantener vacunas, desparasitación y paseos seguros al día.",
                    "1. Mantén al día su calendario de vacunas y desparasitación externa para evitar picaduras de pulgas o garrapatas.\n" +
                    "2. Evita pasearlo en Bogotá en horas pico de calor (asfalto > 50°C, riesgo de quemaduras en almohadillas).\n" +
                    "3. Continúa registrando su estado de ánimo y apetito diariamente para establecer sus patrones saludables históricos."
                )
            }

            else -> {
                TriageResult(
                    "DETERMINANDO (Evaluación de Triaje 🩺)",
                    "Por favor, describe los síntomas específicos para clasificar el nivel de riesgo.",
                    "Hola. Soy tu Asistente de Triaje de PetPulse IA, diseñado para actuar con el rigor de un médico veterinario preventivo. Para darte una orientación exacta sobre ${pet.name}, por favor detalla qué síntomas físicos o cambios de comportamiento presenta (por ejemplo: vómito, sangre, decaimiento, tos, cojera o picazón).",
                    "1. Revisa si ${pet.name} responde activamente a tu llamado.\n" +
                    "2. Verifica el color de sus encías (deben ser rosadas; encías pálidas, azuladas o muy rojas son signo de emergencia).\n" +
                    "3. Monitorea su nivel de apetito y consumo de agua diario."
                )
            }
        }

        val level = when {
            result.riskLevel.contains("ALTO") -> "ALTO"
            result.riskLevel.contains("MEDIO") -> "MEDIO"
            else -> "BAJO"
        }
        val display = ChatTriageResult.fromDto(
            com.proyecto.petpulseia.data.ai.ChatTriageAiDto(
                urgencyLevel = level,
                analysis = "${result.analysis}\n\n${result.riskLabel}",
                homeCare = result.advice.split("\n").map { it.trim() }.filter { it.isNotEmpty() },
                whenToSeeVet = if (level == "ALTO") "Acude a urgencias veterinarias de inmediato." else "Agenda consulta en 24-48 h si empeora.",
                disclaimer = "Orientación preventiva PetPulse IA. Consulta siempre a un veterinario colegiado."
            ),
            pet.name,
            pet.breed,
            age
        )
        return display
    }

    override suspend fun updateAppSettings(settings: AppSettings) {
        _appSettings.value = settings
        saveData()
        syncReminders()
    }

    override suspend fun loadDemoProfile() {
        val max = PetProfile(
            name = "Max",
            species = "Perro",
            breed = "Golden Retriever",
            birthDate = "12/03/2021",
            gender = "Masculino",
            photoUri = null,
            level = 7,
            xp = 3420,
            currentStreak = 14,
            bestStreak = 47,
            consistencyPercent = 89,
            unlockedBadges = listOf("Primer Paseo", "Semana 1", "Racha 7", "Racha 14", "Dr. Owner", "Analista", "Vigilante", "Responsable", "AI Pro", "Buen sueño"),
            weight = 28.5f,
            bloodType = "DEA 1.1+",
            microchipId = "985112004567890",
            passportId = "ES-CAN-2021-00421",
            vetName = "Dr. García",
            weeklyPlanStreak = 3,
            vetExpenses = listOf(
                VetExpense(date = "2026-05-02", title = "Consulta anual", type = "Consulta", amount = 85000f),
                VetExpense(date = "2026-04-10", title = "Refuerzo polivalente", type = "Vacuna", amount = 72000f)
            ),
            weightHistory = listOf(
                WeightEntry("15/01/2026", 27.0f),
                WeightEntry("15/02/2026", 27.3f),
                WeightEntry("15/03/2026", 27.8f),
                WeightEntry("15/04/2026", 28.2f),
                WeightEntry("15/05/2026", 28.5f)
            ),
            medicalHistory = listOf(
                MedicalRecord("15 Nov 2025", "Control de desparasitación interna. Peso: 27.8 kg.", "Consulta"),
                MedicalRecord("03 Ago 2025", "Limpieza dental preventiva en Clínica Vet Norte.", "Consulta"),
                MedicalRecord("12 Mar 2025", "Consulta por otitis leve. Tratado con gotas óticas. Curado.", "Consulta")
            ),
            medications = listOf(
                Medication(
                    name = "Omega 3",
                    dose = "1 cápsula",
                    schedule = "Con la cena",
                    startDate = "2026-01-10"
                )
            ),
            completedVaccines = listOf("Triple Felina", "Polivalente (Séxtuple)", "Parvovirus Canino", "Leucemia Felina")
        )

        val luna = PetProfile(
            name = "Luna",
            species = "Gato",
            breed = "Siamés",
            birthDate = "18/07/2022",
            gender = "Femenino",
            photoUri = null,
            level = 4,
            xp = 1850,
            currentStreak = 8,
            bestStreak = 23,
            consistencyPercent = 94,
            unlockedBadges = listOf("Primer Paseo", "Semana 1", "Responsable", "Vigilante"),
            weight = 4.5f,
            bloodType = "A",
            microchipId = "985112009876543",
            vetName = "Dra. Martínez",
            vetExpenses = listOf(
                VetExpense(date = "2026-05-08", title = "Control felino", type = "Consulta", amount = 65000f)
            ),
            weightHistory = listOf(
                WeightEntry("18/01/2026", 4.0f),
                WeightEntry("18/02/2026", 4.1f),
                WeightEntry("18/03/2026", 4.2f),
                WeightEntry("18/04/2026", 4.4f),
                WeightEntry("18/05/2026", 4.5f)
            ),
            medicalHistory = listOf(
                MedicalRecord("18 Nov 2025", "Control de peso y desparasitación. Peso: 4.0 kg."),
                MedicalRecord("20 Sep 2025", "Vacunación Triple Felina de refuerzo.")
            ),
            completedVaccines = listOf("Triple Felina", "Leucemia Felina")
        )

        _pets.value = listOf(max, luna)
        _petProfile.value = max

        // Load demo data for Max specifically
        val email = currentEmail ?: "demo@petpulse.com"
        
        val maxLogs = listOf(
            DailyLog("2026-05-19", "Bien", "Completo", "Normal", "Moderado", "Max durmió muy bien y corrió feliz por la mañana.", sleep = "Normal", temperature = 38.4f, inHeat = false),
            DailyLog("2026-05-18", "Genial", "Completo", "Normal", "Activo", "Excelente día en el parque, muy activo.", sleep = "Normal", temperature = 38.6f, inHeat = false),
            DailyLog("2026-05-17", "Normal", "Completo", "Normal", "Moderado", "Paseo habitual por la tarde.", sleep = "Normal", temperature = 38.5f, inHeat = false),
            DailyLog("2026-05-16", "Bien", "Completo", "Elevado", "Muy activo", "Hizo calor, tomó mucha agua y corrió bastante.", sleep = "Poco", temperature = 38.9f, inHeat = false)
        )
        val maxEvents = listOf(
            AgendaEvent(
                id = "1",
                type = "Baño",
                title = "Baño y peluquería",
                date = "2026-05-23",
                time = "10:00",
                location = "Pet Grooming Canino",
                notes = "Recordatorio: 1 día antes",
                reminderEnabled = true
            ),
            AgendaEvent(
                id = "2",
                type = "Vacuna",
                title = "Vacuna Rabia",
                date = "2026-05-26",
                time = "09:00",
                location = "Clínica Vet Norte",
                notes = "Llevar carnet de vacunación",
                reminderEnabled = true
            )
        )
        val maxChats = listOf(
            ChatMessage("1", "¡Hola Sarah! La frecuencia cardíaca de Bella se ve genial hoy. ¿Quieres que te sugiera una rutina de juego?", false, System.currentTimeMillis() - 600000),
            ChatMessage("2", "Sí, por favor, algo de bajo impacto para la tarde", true, System.currentTimeMillis() - 300000),
            ChatMessage("3", "Prueba un paseo de olfateo de 15 min + un comedero de rompecabezas. Lo añadiré a la agenda de hoy.", false, System.currentTimeMillis() - 100000)
        )

        // Save demo records for Max
        sharedPrefs.edit().apply {
            putString("${email}_${max.id}_daily_logs", json.encodeToString(maxLogs))
            putString("${email}_${max.id}_agenda_events", json.encodeToString(maxEvents))
            putString("${email}_${max.id}_chat_messages", json.encodeToString(maxChats))
            
            // Empty records for Luna
            putString("${email}_${luna.id}_daily_logs", json.encodeToString(emptyList<DailyLog>()))
            putString("${email}_${luna.id}_agenda_events", json.encodeToString(emptyList<AgendaEvent>()))
            putString("${email}_${luna.id}_chat_messages", json.encodeToString(emptyList<ChatMessage>()))
            
            apply()
        }

        _dailyLogs.value = maxLogs
        _agendaEvents.value = maxEvents
        _chatMessages.value = maxChats

        _appSettings.value = AppSettings(
            pushEnabled = true,
            dailyReminderEnabled = true,
            dailyReminderTime = "08:00",
            reminderDays = listOf("L", "M", "X", "J", "V", "S", "D"),
            medicalAlerts = true,
            vaccineAlerts = true,
            climateAlerts = true
        )

        saveData()
    }

    override suspend fun clearAll() {
        // Just clear memory states, they will be reloaded/created when another user logs in
        _pets.value = emptyList()
        _petProfile.value = null
        _dailyLogs.value = emptyList()
        _agendaEvents.value = emptyList()
        _chatMessages.value = emptyList()
        _appSettings.value = AppSettings(pushEnabled = false, dailyReminderEnabled = false)
    }

    override fun loadDataForUserSync(email: String) {
        currentEmail = email
        loadDataForUser(email)
    }
}

