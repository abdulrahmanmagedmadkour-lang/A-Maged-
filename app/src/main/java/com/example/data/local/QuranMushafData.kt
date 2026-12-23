package com.example.data.local

data class SurahIndexEntry(
    val number: Int,
    val nameAr: String,
    val startPage: Int,
    val ayahCount: Int,
    val isMakki: Boolean
)

/**
 * فهرس سور المصحف الشريف الكامل (114 سورة) وفق ترقيم مصحف المدينة المنورة (604 صفحات)
 * يعمل 100% دون إنترنت للانتقال السريع بين السور والأجزاء والصفحات.
 */
object QuranMushafData {
    const val TOTAL_PAGES = 604

    val surahs: List<SurahIndexEntry> = listOf(
        SurahIndexEntry(1, "الفاتحة", 1, 7, true),
        SurahIndexEntry(2, "البقرة", 2, 286, false),
        SurahIndexEntry(3, "آل عمران", 50, 200, false),
        SurahIndexEntry(4, "النساء", 77, 176, false),
        SurahIndexEntry(5, "المائدة", 106, 120, false),
        SurahIndexEntry(6, "الأنعام", 128, 165, true),
        SurahIndexEntry(7, "الأعراف", 151, 206, true),
        SurahIndexEntry(8, "الأنفال", 177, 75, false),
        SurahIndexEntry(9, "التوبة", 187, 129, false),
        SurahIndexEntry(10, "يونس", 208, 109, true),
        SurahIndexEntry(11, "هود", 221, 123, true),
        SurahIndexEntry(12, "يوسف", 235, 111, true),
        SurahIndexEntry(13, "الرعد", 249, 43, false),
        SurahIndexEntry(14, "إبراهيم", 255, 52, true),
        SurahIndexEntry(15, "الحجر", 262, 99, true),
        SurahIndexEntry(16, "النحل", 267, 128, true),
        SurahIndexEntry(17, "الإسراء", 282, 111, true),
        SurahIndexEntry(18, "الكهف", 293, 110, true),
        SurahIndexEntry(19, "مريم", 305, 98, true),
        SurahIndexEntry(20, "طه", 312, 135, true),
        SurahIndexEntry(21, "الأنبياء", 322, 112, true),
        SurahIndexEntry(22, "الحج", 332, 78, false),
        SurahIndexEntry(23, "المؤمنون", 342, 118, true),
        SurahIndexEntry(24, "النور", 350, 64, false),
        SurahIndexEntry(25, "الفرقان", 359, 77, true),
        SurahIndexEntry(26, "الشعراء", 367, 227, true),
        SurahIndexEntry(27, "النمل", 377, 93, true),
        SurahIndexEntry(28, "القصص", 385, 88, true),
        SurahIndexEntry(29, "العنكبوت", 396, 69, true),
        SurahIndexEntry(30, "الروم", 404, 60, true),
        SurahIndexEntry(31, "لقمان", 411, 34, true),
        SurahIndexEntry(32, "السجدة", 415, 30, true),
        SurahIndexEntry(33, "الأحزاب", 418, 73, false),
        SurahIndexEntry(34, "سبأ", 428, 54, true),
        SurahIndexEntry(35, "فاطر", 434, 45, true),
        SurahIndexEntry(36, "يس", 440, 83, true),
        SurahIndexEntry(37, "الصافات", 446, 182, true),
        SurahIndexEntry(38, "ص", 453, 88, true),
        SurahIndexEntry(39, "الزمر", 458, 75, true),
        SurahIndexEntry(40, "غافر", 467, 85, true),
        SurahIndexEntry(41, "فصلت", 477, 54, true),
        SurahIndexEntry(42, "الشورى", 483, 53, true),
        SurahIndexEntry(43, "الزخرف", 489, 89, true),
        SurahIndexEntry(44, "الدخان", 496, 59, true),
        SurahIndexEntry(45, "الجاثية", 499, 37, true),
        SurahIndexEntry(46, "الأحقاف", 502, 35, true),
        SurahIndexEntry(47, "محمد", 507, 38, false),
        SurahIndexEntry(48, "الفتح", 511, 29, false),
        SurahIndexEntry(49, "الحجرات", 515, 18, false),
        SurahIndexEntry(50, "ق", 518, 45, true),
        SurahIndexEntry(51, "الذاريات", 520, 60, true),
        SurahIndexEntry(52, "الطور", 523, 49, true),
        SurahIndexEntry(53, "النجم", 526, 62, true),
        SurahIndexEntry(54, "القمر", 528, 55, true),
        SurahIndexEntry(55, "الرحمن", 531, 78, false),
        SurahIndexEntry(56, "الواقعة", 534, 96, true),
        SurahIndexEntry(57, "الحديد", 537, 29, false),
        SurahIndexEntry(58, "المجادلة", 542, 22, false),
        SurahIndexEntry(59, "الحشر", 545, 24, false),
        SurahIndexEntry(60, "الممتحنة", 549, 13, false),
        SurahIndexEntry(61, "الصف", 551, 14, false),
        SurahIndexEntry(62, "الجمعة", 553, 11, false),
        SurahIndexEntry(63, "المنافقون", 554, 11, false),
        SurahIndexEntry(64, "التغابن", 556, 18, false),
        SurahIndexEntry(65, "الطلاق", 558, 12, false),
        SurahIndexEntry(66, "التحريم", 560, 12, false),
        SurahIndexEntry(67, "الملك", 562, 30, true),
        SurahIndexEntry(68, "القلم", 564, 52, true),
        SurahIndexEntry(69, "الحاقة", 566, 52, true),
        SurahIndexEntry(70, "المعارج", 568, 44, true),
        SurahIndexEntry(71, "نوح", 570, 28, true),
        SurahIndexEntry(72, "الجن", 572, 28, true),
        SurahIndexEntry(73, "المزمل", 574, 20, true),
        SurahIndexEntry(74, "المدثر", 575, 56, true),
        SurahIndexEntry(75, "القيامة", 577, 40, true),
        SurahIndexEntry(76, "الإنسان", 578, 31, false),
        SurahIndexEntry(77, "المرسلات", 580, 50, true),
        SurahIndexEntry(78, "النبأ", 582, 40, true),
        SurahIndexEntry(79, "النازعات", 583, 46, true),
        SurahIndexEntry(80, "عبس", 585, 42, true),
        SurahIndexEntry(81, "التكوير", 586, 29, true),
        SurahIndexEntry(82, "الانفطار", 587, 19, true),
        SurahIndexEntry(83, "المطففين", 587, 36, true),
        SurahIndexEntry(84, "الانشقاق", 589, 25, true),
        SurahIndexEntry(85, "البروج", 590, 22, true),
        SurahIndexEntry(86, "الطارق", 591, 17, true),
        SurahIndexEntry(87, "الأعلى", 591, 19, true),
        SurahIndexEntry(88, "الغاشية", 592, 26, true),
        SurahIndexEntry(89, "الفجر", 593, 30, true),
        SurahIndexEntry(90, "البلد", 594, 20, true),
        SurahIndexEntry(91, "الشمس", 595, 15, true),
        SurahIndexEntry(92, "الليل", 595, 21, true),
        SurahIndexEntry(93, "الضحى", 596, 11, true),
        SurahIndexEntry(94, "الشرح", 596, 8, true),
        SurahIndexEntry(95, "التين", 597, 8, true),
        SurahIndexEntry(96, "العلق", 597, 19, true),
        SurahIndexEntry(97, "القدر", 598, 5, true),
        SurahIndexEntry(98, "البينة", 598, 8, false),
        SurahIndexEntry(99, "الزلزلة", 599, 8, false),
        SurahIndexEntry(100, "العاديات", 599, 11, true),
        SurahIndexEntry(101, "القارعة", 600, 11, true),
        SurahIndexEntry(102, "التكاثر", 600, 8, true),
        SurahIndexEntry(103, "العصر", 601, 3, true),
        SurahIndexEntry(104, "الهمزة", 601, 9, true),
        SurahIndexEntry(105, "الفيل", 601, 5, true),
        SurahIndexEntry(106, "قريش", 602, 4, true),
        SurahIndexEntry(107, "الماعون", 602, 7, true),
        SurahIndexEntry(108, "الكوثر", 602, 3, true),
        SurahIndexEntry(109, "الكافرون", 603, 6, true),
        SurahIndexEntry(110, "النصر", 603, 3, false),
        SurahIndexEntry(111, "المسد", 603, 5, true),
        SurahIndexEntry(112, "الإخلاص", 604, 4, true),
        SurahIndexEntry(113, "الفلق", 604, 5, true),
        SurahIndexEntry(114, "الناس", 604, 6, true)
    )

    val juzStartPages: List<Int> = listOf(
        1, 22, 42, 62, 82, 102, 121, 142, 162, 182,
        201, 222, 242, 262, 282, 302, 322, 342, 362, 382,
        402, 422, 442, 462, 482, 502, 522, 542, 562, 582
    )

    fun surahForPage(page: Int): SurahIndexEntry =
        surahs.lastOrNull { it.startPage <= page } ?: surahs.first()

    fun juzForPage(page: Int): Int =
        (juzStartPages.indexOfLast { it <= page } + 1).coerceIn(1, 30)

    fun primaryPageUrl(page: Int): String =
        "https://android.quran.com/data/width_1260/page%03d.png".format(page.coerceIn(1, TOTAL_PAGES))

    fun fallbackPageUrl(page: Int): String =
        "https://surahquran.com/img/pages/${page.coerceIn(1, TOTAL_PAGES)}.png"
}
