package com.proyecto.petpulseia.reminders

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.proyecto.petpulseia.NotificationReceiver
import com.proyecto.petpulseia.data.AgendaEvent
import com.proyecto.petpulseia.data.AppSettings
import com.proyecto.petpulseia.data.PetProfile
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

object ReminderScheduler {

    private const val PREFS = "petpulse_reminders"
    private const val KEY_CODES = "alarm_codes"

    private val dayLetters = mapOf(
        "L" to Calendar.MONDAY,
        "M" to Calendar.TUESDAY,
        "X" to Calendar.WEDNESDAY,
        "J" to Calendar.THURSDAY,
        "V" to Calendar.FRIDAY,
        "S" to Calendar.SATURDAY,
        "D" to Calendar.SUNDAY
    )

    fun rescheduleAll(
        context: Context,
        pet: PetProfile?,
        settings: AppSettings,
        events: List<AgendaEvent>
    ) {
        cancelAll(context)
        if (pet == null || !settings.pushEnabled) return

        if (settings.dailyReminderEnabled) {
            scheduleDailyLogReminders(context, settings, pet.name)
        }
        if (settings.medicalAlerts) {
            scheduleAgendaReminders(context, events, pet.name)
        }
        if (settings.medicationRemindersEnabled && pet.medications.any { it.active }) {
            scheduleMedicationReminders(context, pet)
        }
    }

    private fun cancelAll(context: Context) {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val codes = prefs.getStringSet(KEY_CODES, emptySet())?.mapNotNull { it.toIntOrNull() } ?: emptyList()
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        codes.forEach { code ->
            val intent = Intent(context, NotificationReceiver::class.java)
            val pi = PendingIntent.getBroadcast(
                context,
                code,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            alarmManager.cancel(pi)
        }
        prefs.edit().remove(KEY_CODES).apply()
    }

    private fun scheduleAlarm(
        context: Context,
        triggerAtMs: Long,
        requestCode: Int,
        title: String,
        message: String,
        kind: String
    ) {
        if (triggerAtMs <= System.currentTimeMillis() + 5_000) return
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val intent = Intent(context, NotificationReceiver::class.java).apply {
            putExtra("title", title)
            putExtra("message", message)
            putExtra("kind", kind)
        }
        val pi = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMs, pi)
            } else {
                alarmManager.setExact(AlarmManager.RTC_WAKEUP, triggerAtMs, pi)
            }
            val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            val updated = (prefs.getStringSet(KEY_CODES, emptySet()) ?: emptySet()) + requestCode.toString()
            prefs.edit().putStringSet(KEY_CODES, updated).apply()
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private fun scheduleDailyLogReminders(context: Context, settings: AppSettings, petName: String) {
        val (hour, minute) = parseTime(settings.dailyReminderTime)
        val selectedDays = settings.reminderDays.mapNotNull { dayLetters[it] }.toSet()
        if (selectedDays.isEmpty()) return

        var scheduled = 0
        val cal = Calendar.getInstance()
        repeat(21) {
            if (scheduled >= 8) return
            val dow = cal.get(Calendar.DAY_OF_WEEK)
            if (dow in selectedDays) {
                val trigger = (cal.clone() as Calendar).apply {
                    set(Calendar.HOUR_OF_DAY, hour)
                    set(Calendar.MINUTE, minute)
                    set(Calendar.SECOND, 0)
                    set(Calendar.MILLISECOND, 0)
                }
                if (trigger.timeInMillis > System.currentTimeMillis()) {
                    val code = "daily_${trigger.timeInMillis}".hashCode()
                    scheduleAlarm(
                        context,
                        trigger.timeInMillis,
                        code,
                        "Bitácora de $petName 📝",
                        "¿Cómo estuvo hoy? Registra ánimo, apetito y actividad en PetPulse.",
                        "daily_log"
                    )
                    scheduled++
                }
            }
            cal.add(Calendar.DAY_OF_YEAR, 1)
        }
    }

    private fun scheduleAgendaReminders(context: Context, events: List<AgendaEvent>, petName: String) {
        val fmt = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault())
        events.filter { it.reminderEnabled }.forEach { event ->
            try {
                val eventCal = Calendar.getInstance().apply {
                    time = fmt.parse("${event.date} ${event.time}") ?: return@forEach
                }
                val reminderCal = (eventCal.clone() as Calendar).apply {
                    add(Calendar.DAY_OF_YEAR, -1)
                }
                if (reminderCal.timeInMillis <= System.currentTimeMillis()) return@forEach
                val code = "agenda_${event.id}".hashCode()
                scheduleAlarm(
                    context,
                    reminderCal.timeInMillis,
                    code,
                    "Cita mañana — $petName 📅",
                    "${event.type}: ${event.title} el ${event.date} a las ${event.time}.",
                    "agenda"
                )
            } catch (_: Exception) {
            }
        }
    }

    private fun scheduleMedicationReminders(context: Context, pet: PetProfile) {
        val medNames = pet.medications.filter { it.active }.joinToString { it.name }
        listOf(9 to 0, 20 to 0).forEach { (hour, minute) ->
            var count = 0
            val cal = Calendar.getInstance()
            repeat(14) {
                if (count >= 4) return@forEach
                val trigger = cal.clone() as Calendar
                trigger.set(Calendar.HOUR_OF_DAY, hour)
                trigger.set(Calendar.MINUTE, minute)
                trigger.set(Calendar.SECOND, 0)
                if (trigger.timeInMillis > System.currentTimeMillis()) {
                    val code = "med_${pet.id}_${hour}_${trigger.timeInMillis}".hashCode()
                    scheduleAlarm(
                        context,
                        trigger.timeInMillis,
                        code,
                        "Medicación de ${pet.name} 💊",
                        "¿Ya le diste su medicación? ($medNames)",
                        "medication"
                    )
                    count++
                }
                cal.add(Calendar.DAY_OF_YEAR, 1)
            }
        }
    }

    private fun parseTime(time: String): Pair<Int, Int> {
        val parts = time.split(":")
        val h = parts.getOrNull(0)?.toIntOrNull() ?: 8
        val m = parts.getOrNull(1)?.toIntOrNull() ?: 0
        return h to m
    }
}
