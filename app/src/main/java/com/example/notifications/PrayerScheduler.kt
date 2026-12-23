package com.example.notifications

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import com.example.data.prayer.PrayerTimings
import java.util.Calendar

/**
 * مجدول تنبيهات الأذان وأذكار الصباح والمساء باستخدام AlarmManager.setAndAllowWhileIdle
 * (آمن ومتوافق مع Android 12–16 دون الحاجة لأذونات منبهات دقيقة مقيّدة).
 */
object PrayerScheduler {

    private const val RC_FAJR = 4101
    private const val RC_DHUHR = 4102
    private const val RC_ASR = 4103
    private const val RC_MAGHRIB = 4104
    private const val RC_ISHA = 4105
    private const val RC_MORNING_ADHKAR = 4201
    private const val RC_EVENING_ADHKAR = 4202

    fun scheduleAllPrayers(context: Context, timings: PrayerTimings) {
        val entries = listOf(
            Triple(RC_FAJR, "fajr", "حان وقت أذان الفجر" to "الصلاة خير من النوم — أقم صلاتك ولا تنس أذكار بعد الصلاة."),
            Triple(RC_DHUHR, "dhuhr", "حان وقت أذان الظهر" to "الله أكبر.. حان موعد صلاة الظهر حسب توقيت ${timings.cityAr}."),
            Triple(RC_ASR, "asr", "حان وقت أذان العصر" to "حافظوا على الصلوات والصلاة الوسطى — أذان العصر الآن."),
            Triple(RC_MAGHRIB, "maghrib", "حان وقت أذان المغرب" to "حان موعد صلاة المغرب — وتقبّل الله طاعتكم."),
            Triple(RC_ISHA, "isha", "حان وقت أذان العشاء" to "الله أكبر.. حان موعد صلاة العشاء في ${timings.cityAr}.")
        )
        val times = listOf(timings.fajr, timings.dhuhr, timings.asr, timings.maghrib, timings.isha)
        entries.zip(times).forEach { (meta, timeStr) ->
            val hm = parseHourMinute(timeStr) ?: return@forEach
            scheduleDaily(
                context = context,
                key = meta.second,
                requestCode = meta.first,
                hour = hm.first,
                minute = hm.second,
                title = meta.third.first,
                body = meta.third.second
            )
        }
    }

    fun cancelAllPrayers(context: Context) {
        listOf(RC_FAJR, RC_DHUHR, RC_ASR, RC_MAGHRIB, RC_ISHA).forEach { cancel(context, it) }
    }

    fun scheduleMorningAdhkar(context: Context, hour: Int = 6, minute: Int = 0) {
        scheduleDaily(
            context = context,
            key = "morning_adhkar",
            requestCode = RC_MORNING_ADHKAR,
            hour = hour,
            minute = minute,
            title = "أذكار الصباح",
            body = "أصبحنا وأصبح الملك لله — افتح حصن المسلم وابدأ يومك بذكر الله."
        )
    }

    fun cancelMorningAdhkar(context: Context) = cancel(context, RC_MORNING_ADHKAR)

    fun scheduleEveningAdhkar(context: Context, hour: Int = 17, minute: Int = 0) {
        scheduleDaily(
            context = context,
            key = "evening_adhkar",
            requestCode = RC_EVENING_ADHKAR,
            hour = hour,
            minute = minute,
            title = "أذكار المساء",
            body = "أمسينا وأمسى الملك لله — حصّن نفسك بأذكار المساء الآن."
        )
    }

    fun cancelEveningAdhkar(context: Context) = cancel(context, RC_EVENING_ADHKAR)

    fun scheduleDaily(
        context: Context,
        key: String,
        requestCode: Int,
        hour: Int,
        minute: Int,
        title: String,
        body: String,
        forceTomorrow: Boolean = false
    ) {
        val alarmManager = context.getSystemService(AlarmManager::class.java) ?: return
        PrayerReminderReceiver.ensureChannel(context)

        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (forceTomorrow || timeInMillis <= System.currentTimeMillis() + 5_000L) {
                add(Calendar.DAY_OF_YEAR, 1)
            }
        }

        val intent = Intent(context, PrayerReminderReceiver::class.java).apply {
            putExtra(PrayerReminderReceiver.EXTRA_ID, requestCode)
            putExtra(PrayerReminderReceiver.EXTRA_KEY, key)
            putExtra(PrayerReminderReceiver.EXTRA_HOUR, hour)
            putExtra(PrayerReminderReceiver.EXTRA_MINUTE, minute)
            putExtra(PrayerReminderReceiver.EXTRA_TITLE, title)
            putExtra(PrayerReminderReceiver.EXTRA_BODY, body)
        }
        val pi = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        runCatching {
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, cal.timeInMillis, pi)
        }
    }

    private fun cancel(context: Context, requestCode: Int) {
        val alarmManager = context.getSystemService(AlarmManager::class.java) ?: return
        val intent = Intent(context, PrayerReminderReceiver::class.java)
        val pi = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (pi != null) {
            alarmManager.cancel(pi)
            pi.cancel()
        }
    }

    fun parseHourMinute(raw: String): Pair<Int, Int>? {
        val clean = raw.trim().substringBefore(" ")
        val parts = clean.split(":")
        val h = parts.getOrNull(0)?.toIntOrNull() ?: return null
        val m = parts.getOrNull(1)?.toIntOrNull() ?: return null
        if (h !in 0..23 || m !in 0..59) return null
        return h to m
    }
}
