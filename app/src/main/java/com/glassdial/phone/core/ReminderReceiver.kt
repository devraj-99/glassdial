package com.glassdial.phone.core

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.app.NotificationCompat
import com.glassdial.phone.App

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val name = intent.getStringExtra(EXTRA_NAME) ?: return
        val number = intent.getStringExtra(EXTRA_NUMBER) ?: return
        val dial = PendingIntent.getActivity(
            context, number.hashCode(),
            Intent(Intent.ACTION_DIAL, Uri.parse("tel:${Uri.encode(number)}")),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val n = NotificationCompat.Builder(context, App.CHAN_REMINDERS)
            .setSmallIcon(android.R.drawable.sym_call_outgoing)
            .setContentTitle("Call back $name")
            .setContentText("Reminder you set during the missed call")
            .setContentIntent(dial)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .build()
        context.getSystemService(android.app.NotificationManager::class.java)
            ?.notify(REMINDER_BASE_ID + number.hashCode().mod(10000), n)
    }

    companion object {
        const val ACTION = "com.glassdial.phone.ACTION_REMIND_CALL"
        const val EXTRA_NAME = "name"
        const val EXTRA_NUMBER = "number"
        const val REMINDER_BASE_ID = 9000

        /** Reminder one hour from now; the notification dials the number on tap. */
        fun schedule(context: Context, name: String, number: String) {
            val i = Intent(context, ReminderReceiver::class.java).setAction(ACTION)
                .putExtra(EXTRA_NAME, name).putExtra(EXTRA_NUMBER, number)
            val pi = PendingIntent.getBroadcast(
                context, number.hashCode(), i,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            context.getSystemService(AlarmManager::class.java)
                ?.setAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    System.currentTimeMillis() + 60L * 60L * 1000L, pi
                )
        }
    }
}
