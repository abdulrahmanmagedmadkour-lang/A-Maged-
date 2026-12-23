package com.example.data.prayer

import android.content.Context
import android.util.Log
import com.example.notifications.PrayerScheduler
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.Calendar

private const val TAG = "PrayerTimesRepo"
private const val PREFS_NAME = "prayer_prefs"

data class CityOption(
    val id: String,
    val nameAr: String,
    val cityEn: String,
    val countryEn: String,
    val method: Int
)

data class PrayerTimings(
    val cityId: String,
    val cityAr: String,
    val fajr: String,
    val sunrise: String,
    val dhuhr: String,
    val asr: String,
    val maghrib: String,
    val isha: String,
    val dateLabel: String,
    val fetchedAtMillis: Long
)

data class ReminderSettings(
    val adhanEnabled: Boolean = false,
    val morningAdhkarEnabled: Boolean = false,
    val eveningAdhkarEnabled: Boolean = false
)

/**
 * مستودع مواقيت الصلاة الحقيقي عبر منصة AlAdhan API مع حفظ آخر مواقيت للعرض أوفلاين.
 */
class PrayerTimesRepository(context: Context) {

    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    val cities: List<CityOption> = listOf(
        CityOption("cairo", "القاهرة", "Cairo", "Egypt", 5),
        CityOption("alex", "الإسكندرية", "Alexandria", "Egypt", 5),
        CityOption("giza", "الجيزة", "Giza", "Egypt", 5),
        CityOption("makkah", "مكة المكرمة", "Makkah", "Saudi Arabia", 4),
        CityOption("madinah", "المدينة المنورة", "Madinah", "Saudi Arabia", 4),
        CityOption("riyadh", "الرياض", "Riyadh", "Saudi Arabia", 4),
        CityOption("jeddah", "جدة", "Jeddah", "Saudi Arabia", 4),
        CityOption("dubai", "دبي", "Dubai", "UAE", 16),
        CityOption("doha", "الدوحة", "Doha", "Qatar", 10),
        CityOption("kuwait", "الكويت", "Kuwait", "Kuwait", 9),
        CityOption("amman", "عمّان", "Amman", "Jordan", 23),
        CityOption("casablanca", "الدار البيضاء", "Casablanca", "Morocco", 21),
        CityOption("tunis", "تونس", "Tunis", "Tunisia", 18),
        CityOption("algiers", "الجزائر", "Algiers", "Algeria", 19),
        CityOption("istanbul", "إسطنبول", "Istanbul", "Turkey", 13)
    )

    fun selectedCity(): CityOption {
        val savedId = prefs.getString("selected_city_id", "cairo")
        return cities.find { it.id == savedId } ?: cities.first()
    }

    fun saveSelectedCity(city: CityOption) {
        prefs.edit().putString("selected_city_id", city.id).apply()
    }

    fun loadCachedTimings(): PrayerTimings? {
        val raw = prefs.getString("cached_timings_json", null) ?: return null
        return runCatching {
            val obj = JSONObject(raw)
            PrayerTimings(
                cityId = obj.getString("cityId"),
                cityAr = obj.getString("cityAr"),
                fajr = obj.getString("fajr"),
                sunrise = obj.getString("sunrise"),
                dhuhr = obj.getString("dhuhr"),
                asr = obj.getString("asr"),
                maghrib = obj.getString("maghrib"),
                isha = obj.getString("isha"),
                dateLabel = obj.optString("dateLabel", ""),
                fetchedAtMillis = obj.optLong("fetchedAtMillis", 0L)
            )
        }.getOrNull()
    }

    fun loadReminderSettings(): ReminderSettings = ReminderSettings(
        adhanEnabled = prefs.getBoolean("adhan_enabled", false),
        morningAdhkarEnabled = prefs.getBoolean("morning_adhkar_enabled", false),
        eveningAdhkarEnabled = prefs.getBoolean("evening_adhkar_enabled", false)
    )

    fun saveReminderSettings(settings: ReminderSettings) {
        prefs.edit()
            .putBoolean("adhan_enabled", settings.adhanEnabled)
            .putBoolean("morning_adhkar_enabled", settings.morningAdhkarEnabled)
            .putBoolean("evening_adhkar_enabled", settings.eveningAdhkarEnabled)
            .apply()
    }

    suspend fun fetchTimings(city: CityOption): Result<PrayerTimings> = withContext(Dispatchers.IO) {
        var conn: HttpURLConnection? = null
        try {
            val cityEnc = URLEncoder.encode(city.cityEn, "UTF-8")
            val countryEnc = URLEncoder.encode(city.countryEn, "UTF-8")
            val urlStr = "https://api.aladhan.com/v1/timingsByCity?city=$cityEnc&country=$countryEnc&method=${city.method}"
            conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 15_000
                readTimeout = 15_000
                setRequestProperty("Accept", "application/json")
            }
            if (conn.responseCode !in 200..299) {
                return@withContext Result.failure(IllegalStateException("فشل جلب المواقيت (${conn.responseCode})"))
            }
            val body = conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            val data = JSONObject(body).getJSONObject("data")
            val t = data.getJSONObject("timings")
            val dateReadable = data.optJSONObject("date")?.optString("readable", "").orEmpty()

            fun cleanTime(k: String) = t.optString(k, "00:00").substringBefore(" ")

            val result = PrayerTimings(
                cityId = city.id,
                cityAr = city.nameAr,
                fajr = cleanTime("Fajr"),
                sunrise = cleanTime("Sunrise"),
                dhuhr = cleanTime("Dhuhr"),
                asr = cleanTime("Asr"),
                maghrib = cleanTime("Maghrib"),
                isha = cleanTime("Isha"),
                dateLabel = dateReadable,
                fetchedAtMillis = System.currentTimeMillis()
            )
            saveSelectedCity(city)
            saveCachedTimings(result)
            Result.success(result)
        } catch (e: Exception) {
            Log.w(TAG, "Prayer times fetch failed", e)
            Result.failure(e)
        } finally {
            conn?.disconnect()
        }
    }

    private fun saveCachedTimings(t: PrayerTimings) {
        val obj = JSONObject().apply {
            put("cityId", t.cityId)
            put("cityAr", t.cityAr)
            put("fajr", t.fajr)
            put("sunrise", t.sunrise)
            put("dhuhr", t.dhuhr)
            put("asr", t.asr)
            put("maghrib", t.maghrib)
            put("isha", t.isha)
            put("dateLabel", t.dateLabel)
            put("fetchedAtMillis", t.fetchedAtMillis)
        }
        prefs.edit().putString("cached_timings_json", obj.toString()).apply()
    }

    fun nextPrayerInfo(timings: PrayerTimings): Pair<String, String> {
        val now = Calendar.getInstance()
        val nowMinutes = now.get(Calendar.HOUR_OF_DAY) * 60 + now.get(Calendar.MINUTE)
        val prayers = listOf(
            "الفجر" to timings.fajr,
            "الظهر" to timings.dhuhr,
            "العصر" to timings.asr,
            "المغرب" to timings.maghrib,
            "العشاء" to timings.isha
        )
        for ((label, timeStr) in prayers) {
            val hm = PrayerScheduler.parseHourMinute(timeStr) ?: continue
            val pMinutes = hm.first * 60 + hm.second
            if (pMinutes > nowMinutes) {
                val diff = pMinutes - nowMinutes
                val h = diff / 60
                val m = diff % 60
                return label to "بعد ${h} س و ${m} د"
            }
        }
        // Next is tomorrow's Fajr
        val fajrHm = PrayerScheduler.parseHourMinute(timings.fajr) ?: return "الفجر" to timings.fajr
        val diff = (24 * 60 - nowMinutes) + (fajrHm.first * 60 + fajrHm.second)
        val h = diff / 60
        val m = diff % 60
        return "الفجر" to "بعد ${h} س و ${m} د"
    }
}
