package com.example.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.RingtoneManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R

/**
 * مستقبل إشعارات الأذان وأذكار الصباح والمساء المجدولة يومياً.
 */
class PrayerReminderReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val title = intent.getStringExtra(EXTRA_TITLE) ?: "تذكير إسلامي"
        val body = intent.getStringExtra(EXTRA_BODY) ?: "حان وقت الذكر والصلاة."
        val notificationId = intent.getIntExtra(EXTRA_ID, 2001)
        val reminderKey = intent.getStringExtra(EXTRA_KEY) ?: ""
        val hour = intent.getIntExtra(EXTRA_HOUR, -1)
        val minute = intent.getIntExtra(EXTRA_MINUTE, -1)

        showNotification(context, notificationId, title, body)

        // إعادة الجدولة التلقائية لليوم التالي
        if (reminderKey.isNotBlank() && hour in 0..23 && minute in 0..59) {
            PrayerScheduler.scheduleDaily(
                context = context,
                key = reminderKey,
                requestCode = notificationId,
                hour = hour,
                minute = minute,
                title = title,
                body = body,
                forceTomorrow = true
            )
        }
    }

    companion object {
        const val CHANNEL_ID = "khatib_reminders"
        const val EXTRA_TITLE = "extra_title"
        const val EXTRA_BODY = "extra_body"
        const val EXTRA_ID = "extra_id"
        const val EXTRA_KEY = "extra_key"
        const val EXTRA_HOUR = "extra_hour"
        const val EXTRA_MINUTE = "extra_minute"

        fun ensureChannel(context: Context) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val manager = context.getSystemService(NotificationManager::class.java) ?: return
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    "تنبيهات الأذان والأذكار",
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = "إشعارات مواقيت الصلاة والأذان وأذكار الصباح والمساء"
                    enableVibration(true)
                }
                manager.createNotificationChannel(channel)
            }
        }

        fun showNotification(context: Context, id: Int, title: String, body: String): Boolean {
            ensureChannel(context)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                val granted = ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED
                if (!granted) return false
            }

            val openIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val contentPendingIntent = PendingIntent.getActivity(
                context,
                id,
                openIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            val soundUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)

            val notification = NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.mipmap.ic_launcher)
                .setContentTitle(title)
                .setContentText(body)
                .setStyle(NotificationCompat.BigTextStyle().bigText(body))
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setSound(soundUri)
                .setAutoCancel(true)
                .setContentIntent(contentPendingIntent)
                .build()

            return runCatching {
                NotificationManagerCompat.from(context).notify(id, notification)
                true
            }.getOrDefault(false)
        }
    }
}
