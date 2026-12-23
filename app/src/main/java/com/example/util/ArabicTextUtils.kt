package com.example.util

import com.example.domain.PronunciationAlert

/**
 * أدوات معالجة النص العربي: إزالة التشكيل، توحيد البحث، وحساب زمن الإلقاء وتنبيهات ضبط اللسان.
 */
object ArabicTextUtils {
    private val TASHKEEL_REGEX = Regex("[\\u0610-\\u061A\\u064B-\\u065F\\u0670\\u06D6-\\u06ED\\u0640]")
    private val ALEF_REGEX = Regex("[أإآٱ]")
    private val NON_SEARCH_CHARS = Regex("[^\\p{L}\\p{N}\\s]")

    fun stripDiacritics(text: String): String =
        text.replace(TASHKEEL_REGEX, "")

    fun normalizeForSearch(text: String): String =
        stripDiacritics(text)
            .replace(ALEF_REGEX, "ا")
            .replace("ى", "ي")
            .replace("ة", "ه")
            .replace("ؤ", "و")
            .replace("ئ", "ي")
            .lowercase()
            .trim()

    /**
     * يبني استعلام Room FTS4 آمن مع مطابقة البادئة (prefix matching) دون رمي استثناءات.
     */
    fun buildFtsQuery(rawQuery: String): String {
        val cleaned = normalizeForSearch(rawQuery)
            .replace(NON_SEARCH_CHARS, " ")
            .split(Regex("\\s+"))
            .filter { it.length >= 2 || it.isNotEmpty() }
            .distinct()
        if (cleaned.isEmpty()) return ""
        return cleaned.joinToString(" ") { "$it*" }
    }

    /**
     * قاموس مصغّر للألفاظ التي يكثر فيها زلَل اللسان أو اختلاف الضبط على المنبر.
     */
    private val COMMON_PRONUNCIATION_HINTS = listOf(
        "البر" to "البِرّ (بكسر الباء وتشديد الراء): الطاعة والخير والإحسان.",
        "المنة" to "المِنَّة (بكسر الميم): الفضل أو تذكير المعطى بما أُعطي.",
        "بؤسا" to "بُؤسًا (بضم الباء): الشدة والفقر.",
        "نعمت" to "نِعْمَتَ (بكسر النون وسكون العين).",
        "أولى" to "أَوْلَى (بفتح الهمزة) بمعنى أحق، وأُولَى (بضمها) مؤنث أول.",
        "أمانات" to "الأَمَانَات (بفتح الهمزة والميم).",
        "الرحم" to "الرَّحِم (بفتح الراء وكسر الحاء): القرابة.",
        "الفتن" to "الفِتَن (بكسر الفاء وفتح التاء).",
        "السكينة" to "السَّكِينَة (بفتح السين وتشديدها وكسر الكاف).",
        "التقوى" to "التَّقْوَى (بفتح التاء وسكون القاف).",
        "بصائر" to "بَصَائِرَ (بفتح الباء وممنوعة من الصرف فتُجر بالفتحة).",
        "مساجد" to "مَسَاجِدَ (ممنوعة من الصرف؛ لا تُنوّن).",
        "الحلم" to "الحِلْم (بكسر الحاء): الأناة والعقل، أما الحُلُم (بضمها) فالرؤيا.",
        "شح" to "شُحَّ (بضم الشين وتشديد الحاء): شدة البخل.",
        "بلاء" to "بَلَاء (بفتح الباء ممدودة).",
        "تؤوب" to "تَؤُوب (بفتح التاء وهمزة مضمومة): ترجع.",
        "الإيثار" to "الإِيثَار (بكسر الهمزة): تفضيل الغير على النفس.",
        "الجزع" to "الجَزَع (بفتح الجيم والزاي): ضد الصبر."
    )

    fun detectPronunciationAlerts(plainText: String): List<PronunciationAlert> {
        val normalized = normalizeForSearch(plainText)
        return COMMON_PRONUNCIATION_HINTS
            .filter { (key, _) -> normalized.contains(normalizeForSearch(key)) }
            .take(6)
            .map { (word, hint) -> PronunciationAlert(word = word, hint = hint) }
    }

    fun formatDurationMmSs(seconds: Int): String {
        val safe = maxOf(0, seconds)
        val m = safe / 60
        val s = safe % 60
        return "%02d:%02d".format(m, s)
    }

    fun daysBetween(fromMillis: Long, toMillis: Long = System.currentTimeMillis()): Long {
        val diff = maxOf(0L, toMillis - fromMillis)
        return diff / (1000L * 60L * 60L * 24L)
    }
}
