package com.proyecto.petpulseia.reminders

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.proyecto.petpulseia.data.DefaultPetPulseRepository

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val repo = DefaultPetPulseRepository.getInstance(context)
        val email = context.getSharedPreferences("petpulse_auth_fallback", Context.MODE_PRIVATE)
            .getString("logged_in_user", null)
        if (email != null) {
            repo.loadDataForUserSync(email)
        }
        val pet = repo.petProfile.value
        if (pet != null) {
            ReminderScheduler.rescheduleAll(
                context,
                pet,
                repo.appSettings.value,
                repo.agendaEvents.value
            )
        }
    }
}
