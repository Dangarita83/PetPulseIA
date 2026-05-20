package com.proyecto.petpulseia
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class NotificationReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val title = intent.getStringExtra("title") ?: "Recordatorio de PetpulseIA"
        val message = intent.getStringExtra("message") ?: "Tienes un recordatorio pendiente para tu mascota."
        
        NotificationHelper.sendNotification(context, title, message)
    }
}

