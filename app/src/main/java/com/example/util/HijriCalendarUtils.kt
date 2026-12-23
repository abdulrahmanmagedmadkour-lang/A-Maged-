package com.example.util

import com.example.domain.HijriDateInfo
import com.example.domain.SeasonalSuggestion
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/**
 * تقويم هجري وميلادي محلي 100% دون إنترنت (يعمل من API 24 فصاعداً بخوارزمية كويتية دقيقة)
 * ويقترح المواسم والمناسبات الإسلامية تلقائياً.
 */
object HijriCalendarUtils {
    private val HIJRI_MONTHS = listOf(
        "محرّم",
        "صفر",
        "ربيع الأول",
        "ربيع الآخر",
        "جمادى الأولى",
        "جمادى الآخرة",
        "رجب",
        "شعبان",
        "رمضان",
        "شوّال",
        "ذو القعدة",
        "ذو الحجة"
    )

    private val WEEKDAYS_AR = listOf(
        "الأحد",
        "الإثنين",
        "الثلاثاء",
        "الأربعاء",
        "الخميس",
        "الجمعة",
        "السبت"
    )

    fun getToday(millis: Long = System.currentTimeMillis()): HijriDateInfo {
        val cal = Calendar.getInstance().apply { timeInMillis = millis }
        val (hDay, hMonth, hYear) = gregorianToHijri(
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH) + 1,
            cal.get(Calendar.DAY_OF_MONTH)
        )
        val weekday = WEEKDAYS_AR[(cal.get(Calendar.DAY_OF_WEEK) - 1).coerceIn(0, 6)]
        val monthName = HIJRI_MONTHS[(hMonth - 1).coerceIn(0, 11)]
        val gregFormat = SimpleDateFormat("d MMMM yyyy", Locale("ar"))
        val gregStr = "$weekday، ${gregFormat.format(Date(millis))}"
        val hijriStr = "$hDay $monthName $hYear هـ"
        return HijriDateInfo(
            day = hDay,
            month = hMonth,
            year = hYear,
            monthNameAr = monthName,
            formattedAr = hijriStr,
            gregorianFormattedAr = gregStr
        )
    }

    /**
     * خوارزمية تحويل ميلادي إلى هجري محلية (لا تتطلب API 26 أو إنترنت).
     */
    private fun gregorianToHijri(year: Int, month: Int, day: Int): Triple<Int, Int, Int> {
        var y = year
        var m = month
        if (m < 3) {
            y -= 1
            m += 12
        }
        var a = y / 100
        var b = 2 - a + (a / 4)
        if (y < 1583) b = 0
        if (y == 1582 && (m > 10 || (m == 10 && day > 4))) b = -10
        val jd = kotlin.math.floor(365.25 * (y + 4716)).toLong() +
            kotlin.math.floor(30.6001 * (m + 1)).toLong() +
            day + b - 1524

        val iYear = 10631.0 / 30.0
        val epochAstro = 1948084L
        val shift1 = 8.01 / 60.0
        var z = jd - epochAstro
        val cyc = kotlin.math.floor(z / 10631.0).toLong()
        z -= 10631 * cyc
        val j = kotlin.math.floor((z - shift1) / iYear).toLong()
        val hYear = 30 * cyc + j
        z -= kotlin.math.floor(j * iYear + shift1).toLong()
        var hMonth = kotlin.math.floor((z + 28.5001) / 29.5).toInt()
        if (hMonth == 13) hMonth = 12
        val hDay = (z - kotlin.math.floor(29.5001 * hMonth - 29).toLong()).toInt()
        return Triple(hDay.coerceIn(1, 30), hMonth.coerceIn(1, 12), hYear.toInt())
    }

    fun getSeasonalSuggestions(info: HijriDateInfo): List<SeasonalSuggestion> = when (info.month) {
        1 -> listOf(
            SeasonalSuggestion("بداية العام الهجري", "حديث الهجرة وبناء الأمة والتخطيط الصادق.", "الهجرة وبداية العام الجديد", "محرّم"),
            SeasonalSuggestion("يوم عاشوراء", "فضل الصيام واستحضار معاني الثبات والتوكل.", "فضل عاشوراء والثبات على الحق", "موسم")
        )
        3 -> listOf(
            SeasonalSuggestion("السيرة النبوية والرحمة", "استلهام الرحمة والقدوة من سيرة النبي ﷺ.", "الرحمة في السيرة النبوية", "ربيع الأول"),
            SeasonalSuggestion("أدب الاختلاف وحسن الخلق", "أخلاق النبوة في البيت والعمل والمجتمع.", "حسن الخلق والرفق بالناس", "أخلاق")
        )
        7 -> listOf(
            SeasonalSuggestion("الاستعداد المبكر للمواسم", "القلوب التي تُسقى في رجب تحصد في رمضان.", "الاستعداد الإيماني لشهر رمضان", "رجب"),
            SeasonalSuggestion("مكانة الصلاة والخشوع", "تأملات في معراج القلوب وأثر الصلاة في الحياة.", "الخشوع في الصلاة وأثرها", "عبادات")
        )
        8 -> listOf(
            SeasonalSuggestion("إصلاح القلوب في شعبان", "صفاء السريرة ورفع الأحقاد قبل رمضان.", "سلامة الصدر والاستعداد لرمضان", "شعبان"),
            SeasonalSuggestion("بر الوالدين وصلة الرحم", "مبادرة لتصفية القلوب وتقوية الروابط.", "بر الوالدين وصلة الأرحام", "أسرة")
        )
        9 -> listOf(
            SeasonalSuggestion("رمضان شهر القرآن والتغيير", "تحويل الصيام إلى تقوى وسلوك يومي.", "اغتنام رمضان والتقوى", "رمضان"),
            SeasonalSuggestion("العشر الأواخر والجود", "تحري ليلة القدر وتفقد الأسر المتعففة.", "الجود والإحسان في العشر الأواخر", "موسم")
        )
        12 -> listOf(
            SeasonalSuggestion("عشر ذي الحجة", "فضل العمل الصالح والتكبير والصدقة.", "اغتنام عشر ذي الحجة", "ذو الحجة"),
            SeasonalSuggestion("التضحية وبذل الخير", "معاني الأضحية والتكافل الاجتماعي في العيد.", "التكافل والبر في أيام العيد", "عيد")
        )
        else -> listOf(
            SeasonalSuggestion("اغتنام الوقت والأعمار", "قيمة الساعات والعمل المثمر للآخرة والدنيا.", "اغتنام الأوقات وإصلاح القلب", "مقترح"),
            SeasonalSuggestion("أمانة الكلمة والسلم المجتمعي", "مسؤولية اللسان في الواقع والمنصات الرقمية.", "أمانة الكلمة وحفظ اللسان", "واقعي"),
            SeasonalSuggestion("البر والإحسان إلى الناس", "مفاتيح تفريج الكروب وخدمة المجتمع.", "البر والإحسان والتراحم", "رقائق")
        )
    }
}
