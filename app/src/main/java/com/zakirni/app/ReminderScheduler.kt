package com.zakirni.app

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build

object ReminderScheduler {
    private const val reminderIdKey = "reminder_id"
    private const val reminderTitleKey = "reminder_title"

    fun schedule(context: Context, reminder: Reminder) {
        if (reminder.isDone || reminder.dueAt <= System.currentTimeMillis()) return

        val alarmManager = context.getSystemService(AlarmManager::class.java)
        val pendingIntent = pendingIntent(context, reminder)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !alarmManager.canScheduleExactAlarms()) {
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, reminder.dueAt, pendingIntent)
        } else {
            alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, reminder.dueAt, pendingIntent)
        }
    }

    fun cancel(context: Context, reminder: Reminder) {
        val alarmManager = context.getSystemService(AlarmManager::class.java)
        alarmManager.cancel(pendingIntent(context, reminder))
    }

    private fun pendingIntent(context: Context, reminder: Reminder): PendingIntent {
        val intent = Intent(context, ReminderReceiver::class.java)
            .putExtra(reminderIdKey, reminder.id)
            .putExtra(reminderTitleKey, reminder.title)
            .setData(Uri.parse("zakirni://reminder/${reminder.id}"))
        return PendingIntent.getBroadcast(
            context,
            reminder.id.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    fun notificationData(intent: Intent): Pair<String, String> =
        intent.getStringExtra(reminderIdKey).orEmpty() to intent.getStringExtra(reminderTitleKey).orEmpty()
}
