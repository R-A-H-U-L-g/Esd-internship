package com.esd.internship.diary.notify

import android.Manifest
import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.esd.internship.diary.MainActivity
import com.esd.internship.diary.R
import com.esd.internship.diary.data.Handbook
import com.esd.internship.diary.data.Store
import java.time.LocalDate
import java.util.Calendar

object Reminder {

    const val ACTION_MORNING = "com.esd.internship.diary.MORNING"
    const val ACTION_EVENING = "com.esd.internship.diary.EVENING"
    private const val CHANNEL_ID = "daily_reminders"

    fun scheduleAll(context: Context) {
        schedule(context, ACTION_MORNING, 8, 30, 101)
        schedule(context, ACTION_EVENING, 21, 0, 102)
    }

    private fun schedule(context: Context, action: String, hour: Int, minute: Int, requestCode: Int) {
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, ReminderReceiver::class.java).setAction(action)
        val pi = PendingIntent.getBroadcast(
            context, requestCode, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val first = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (timeInMillis <= System.currentTimeMillis()) add(Calendar.DAY_OF_MONTH, 1)
        }
        am.setRepeating(AlarmManager.RTC_WAKEUP, first.timeInMillis, AlarmManager.INTERVAL_DAY, pi)
    }

    internal fun ensureChannel(context: Context) {
        val nm = context.getSystemService(NotificationManager::class.java)
        val channel = NotificationChannel(
            CHANNEL_ID,
            context.getString(R.string.notif_channel),
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = "Daily site + journal reminders"
        }
        nm.createNotificationChannel(channel)
    }
}

class ReminderReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        Store.init(context)
        Handbook.load(context)

        val evening = intent.action == Reminder.ACTION_EVENING
        Reminder.ensureChannel(context)

        if (Build.VERSION.SDK_INT >= 33 &&
            context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) return

        val title: String
        val text: String
        if (evening) {
            val streak = Store.currentStreak()
            title = "Evening journal · 5 lines"
            text = if (streak > 0)
                "Keep the $streak-day streak alive: place · observed · numbers · doubt · tomorrow."
            else
                "Write tonight's five lines — place · observed · numbers · doubt · tomorrow."
        } else {
            val today = LocalDate.now()
            val idx = Handbook.siteIndexFor(today)
            title = if (idx >= 0) {
                val site = Handbook.sites[idx]
                val day = Handbook.trainingDay(today)
                if (day > 0) "Day $day · Site ${site.number}: ${site.shortTitle}"
                else "Today · Site ${site.number}: ${site.shortTitle}"
            } else if (today.isBefore(Handbook.sites.first().start ?: today)) {
                "Training about to begin"
            } else {
                "Training complete 🎉"
            }
            text = if (idx >= 0)
                "Safety first: ${Handbook.sites[idx].safetyHeadline}. Open Today for your mission."
            else
                "Open your internship diary."
        }

        val content = PendingIntent.getActivity(
            context, 0,
            Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification: Notification = NotificationCompat.Builder(context, Reminder.CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setAutoCancel(true)
            .setContentIntent(content)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .build()

        try {
            NotificationManagerCompat.from(context).notify(
                if (evening) 202 else 201, notification
            )
        } catch (e: SecurityException) {
            // Permission revoked between check and notify — ignore.
        }
    }
}

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED) {
            Reminder.scheduleAll(context)
        }
    }
}
