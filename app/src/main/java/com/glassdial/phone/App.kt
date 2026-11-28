package com.glassdial.phone

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager

class App : Application() {
    override fun onCreate() {
        super.onCreate()
        val nm = getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(
            NotificationChannel(CHAN_CALLS, "Calls", NotificationManager.IMPORTANCE_HIGH).apply {
                description = "Incoming and ongoing calls"
                setSound(null, null)
                setShowBadge(false)
            }
        )
        nm.createNotificationChannel(
            NotificationChannel(CHAN_REMINDERS, "Call reminders", NotificationManager.IMPORTANCE_HIGH).apply {
                description = "Reminders to call someone back"
            }
        )
    }

    companion object {
        const val CHAN_CALLS = "calls"
        const val CHAN_REMINDERS = "reminders"
    }
}
