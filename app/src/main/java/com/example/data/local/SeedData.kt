package com.example.data.local

import com.example.domain.Audience
import com.example.domain.BlockKind
import com.example.domain.Citation
import com.example.domain.CitationType
import com.example.domain.OutlineItem
import com.example.domain.SectionType
import com.example.domain.Sermon
import com.example.domain.SermonBlock
import com.example.domain.SermonSection
import com.example.domain.SermonStyle
import com.example.domain.SourceMode
import com.example.domain.SyncState
import com.example.domain.VerificationStatus
import com.example.util.ArabicTextUtils
import com.example.util.HijriCalendarUtils
import com.example.util.SermonJsonCodec

/**
 * مخزون محلي أوفلاين من الآيات القرآنية والأحاديث المعتمدة وخطب الجمعة الجاهزة
 * وبنك العناصر والقصص لتعمل المزايا الأساسية 100% دون إنترنت.
 */
object SeedData {

    fun initialCitations(): List<Citation> = listOf(
        // القرآن الكريم
        Citation(
            id = "q_nahl_90",
            type = CitationType.QURAN,
            literalText = "إِنَّ اللَّهَ يَأْمُرُ بِالْعَدْلِ وَالْإِحْسَانِ وَإِيتَاءِ ذِي الْقُرْبَىٰ وَيَنْهَىٰ عَنِ الْفَحْشَاءِ وَالْمُنكَرِ وَالْبَغْيِ ۚ يَعِظُكُمْ لَعَلَّكُمْ تَذَكَّرُونَ",
            plainText = "إن الله يأمر بالعدل والإحسان وإيتاء ذي القربى وينهى عن الفحشاء والمنكر والبغي يعظكم لعلكم تذكرون",
            reference = "سورة النحل: ٩٠",
            authenticityGrade = "نص قرآني متواتر",
            topic = "الإحسان والعدل والأخلاق"
        ),
        Citation(
            id = "q_asr_1_3",
            type = CitationType.QURAN,
            literalText = "وَالْعَصْرِ ۝ إِنَّ الْإِنسَانَ لَفِي خُسْرٍ ۝ إِلَّا الَّذِينَ آمَنُوا وَعَمِلُوا الصَّالِحَاتِ وَتَوَاصَوْا بِالْحَقِّ وَتَوَاصَوْا بِالصَّبْرِ",
            plainText = "والعصر إن الإنسان لفي خسر إلا الذين آمنوا وعملوا الصالحات وتواصوا بالحق وتواصوا بالصبر",
            reference = "سورة العصر: ١–٣",
            authenticityGrade = "نص قرآني متواتر",
            topic = "الوقت والصبر والعمل الصالح"
        ),
        Citation(
            id = "q_sharh_5_6",
            type = CitationType.QURAN,
            literalText = "فَإِنَّ مَعَ الْعُسْرِ يُسْرًا ۝ إِنَّ مَعَ الْعُسْرِ يُسْرًا",
            plainText = "فإن مع العسر يسرا إن مع العسر يسرا",
            reference = "سورة الشرح: ٥–٦",
            authenticityGrade = "نص قرآني متواتر",
            topic = "الفرج والصبر والأمل"
        ),
        Citation(
            id = "q_baqarah_155_156",
            type = CitationType.QURAN,
            literalText = "وَبَشِّرِ الصَّابِرِينَ ۝ الَّذِينَ إِذَا أَصَابَتْهُم مُّصِيبَةٌ قَالُوا إِنَّا لِلَّهِ وَإِنَّا إِلَيْهِ رَاجِعُونَ",
            plainText = "وبشر الصابرين الذين إذا أصابتهم مصيبة قالوا إنا لله وإنا إليه راجعون",
            reference = "سورة البقرة: ١٥٥–١٥٦",
            authenticityGrade = "نص قرآني متواتر",
            topic = "الصبر والابتلاء والرضا"
        ),
        Citation(
            id = "q_isra_23",
            type = CitationType.QURAN,
            literalText = "وَقَضَىٰ رَبُّكَ أَلَّا تَعْبُدُوا إِلَّا إِيَّاهُ وَبِالْوَالِدَيْنِ إِحْسَانًا",
            plainText = "وقضى ربك ألا تعبدوا إلا إياه وبالوالدين إحسانا",
            reference = "سورة الإسراء: ٢٣",
            authenticityGrade = "نص قرآني متواتر",
            topic = "بر الوالدين والإحسان"
        ),
        Citation(
            id = "q_isra_53",
            type = CitationType.QURAN,
            literalText = "وَقُل لِّعِبَادِي يَقُولُوا الَّتِي هِيَ أَحْسَنُ ۚ إِنَّ الشَّيْطَانَ يَنزَغُ بَيْنَهُمْ",
            plainText = "وقل لعبادي يقولوا التي هي أحسن إن الشيطان ينزغ بينهم",
            reference = "سورة الإسراء: ٥٣",
            authenticityGrade = "نص قرآني متواتر",
            topic = "أمانة الكلمة وحسن القول"
        ),
        Citation(
            id = "q_hujurat_6",
            type = CitationType.QURAN,
            literalText = "يَا أَيُّهَا الَّذِينَ آمَنُوا إِن جَاءَكُمْ فَاسِقٌ بِنَبَإٍ فَتَبَيَّنُوا أَن تُصِيبُوا قَوْمًا بِجَهَالَةٍ",
            plainText = "يا أيها الذين آمنوا إن جاءكم فاسق بنبإ فتبينوا أن تصيبوا قوما بجهالة",
            reference = "سورة الحجرات: ٦",
            authenticityGrade = "نص قرآني متواتر",
            topic = "التثبت وأمانة الكلمة"
        ),
        Citation(
            id = "q_imran_103",
            type = CitationType.QURAN,
            literalText = "وَاعْتَصِمُوا بِحَبْلِ اللَّهِ جَمِيعًا وَلَا تَفَرَّقُوا",
            plainText = "واعتصموا بحبل الله جميعا ولا تفرقوا",
            reference = "سورة آل عمران: ١٠٣",
            authenticityGrade = "نص قرآني متواتر",
            topic = "الوحدة والأخوة والتآلف"
        ),
        Citation(
            id = "q_ahzab_56",
            type = CitationType.QURAN,
            literalText = "إِنَّ اللَّهَ وَمَلَائِكَتَهُ يُصَلُّونَ عَلَى النَّبِيِّ ۚ يَا أَيُّهَا الَّذِينَ آمَنُوا صَلُّوا عَلَيْهِ وَسَلِّمُوا تَسْلِيمًا",
            plainText = "إن الله وملائكته يصلون على النبي يا أيها الذين آمنوا صلوا عليه وسلموا تسليما",
            reference = "سورة الأحزاب: ٥٦",
            authenticityGrade = "نص قرآني متواتر",
            topic = "الصلاة على النبي والخاتمة"
        ),
        Citation(
            id = "q_talaq_2_3",
            type = CitationType.QURAN,
            literalText = "وَمَن يَتَّقِ اللَّهَ يَجْعَل لَّهُ مَخْرَجًا ۝ وَيَرْزُقْهُ مِنْ حَيْثُ لَا يَحْتَسِبُ",
            plainText = "ومن يتق الله يجعل له مخرجا ويرزقه من حيث لا يحتسب",
            reference = "سورة الطلاق: ٢–٣",
            authenticityGrade = "نص قرآني متواتر",
            topic = "التقوى والرزق والفرج"
        ),
        Citation(
            id = "q_maidah_2",
            type = CitationType.QURAN,
            literalText = "وَتَعَاوَنُوا عَلَى الْبِرِّ وَالتَّقْوَىٰ ۖ وَلَا تَعَاوَنُوا عَلَى الْإِثْمِ وَالْعُدْوَانِ",
            plainText = "وتعاونوا على البر والتقوى ولا تعاونوا على الإثم والعدوان",
            reference = "سورة المائدة: ٢",
            authenticityGrade = "نص قرآني متواتر",
            topic = "التكافل والبر والعمل الجماعي"
        ),
        Citation(
            id = "q_zumar_53",
            type = CitationType.QURAN,
            literalText = "قُلْ يَا عِبَادِيَ الَّذِينَ أَسْرَفُوا عَلَىٰ أَنفُسِهِمْ لَا تَقْنَطُوا مِن رَّحْمَةِ اللَّهِ ۚ إِنَّ اللَّهَ يَغْفِرُ الذُّنُوبَ جَمِيعًا",
            plainText = "قل يا عبادي الذين أسرفوا على أنفسهم لا تقنطوا من رحمة الله إن الله يغفر الذنوب جميعا",
            reference = "سورة الزمر: ٥٣",
            authenticityGrade = "نص قرآني متواتر",
            topic = "الرحمة والتوبة والأمل"
        ),

        // الأحاديث النبوية المعتمدة
        Citation(
            id = "h_bukhari_niyyah",
            type = CitationType.HADITH,
            literalText = "إِنَّمَا الأَعْمَالُ بِالنِّيَّاتِ، وَإِنَّمَا لِكُلِّ امْرِئٍ مَا نَوَى",
            plainText = "إنما الأعمال بالنيات وإنما لكل امرئ ما نوى",
            reference = "متفق عليه (البخاري: ١، ومسلم: ١٩٠٧)",
            authenticityGrade = "صحيح",
            topic = "الإخلاص والنية والعمل"
        ),
        Citation(
            id = "h_bukhari_kalimah",
            type = CitationType.HADITH,
            literalText = "مَنْ كَانَ يُؤْمِنُ بِاللَّهِ وَالْيَوْمِ الآخِرِ فَلْيَقُلْ خَيْرًا أَوْ لِيَصْمُتْ",
            plainText = "من كان يؤمن بالله واليوم الآخر فليقل خيرا أو ليصمت",
            reference = "متفق عليه (البخاري: ٦٠١٨، ومسلم: ٤٧)",
            authenticityGrade = "صحيح",
            topic = "أمانة الكلمة وحفظ اللسان"
        ),
        Citation(
            id = "h_muslim_sabr",
            type = CitationType.HADITH,
            literalText = "عَجَبًا لِأَمْرِ الْمُؤْمِنِ، إِنَّ أَمْرَهُ كُلَّهُ خَيْرٌ، إِنْ أَصَابَتْهُ سَرَّاءُ شَكَرَ فَكَانَ خَيْرًا لَهُ، وَإِنْ أَصَابَتْهُ ضَرَّاءُ صَبَرَ فَكَانَ خَيْرًا لَهُ",
            plainText = "عجبا لأمر المؤمن إن أمره كله خير إن أصابته سراء شكر فكان خيرا له وإن أصابته ضراء صبر فكان خيرا له",
            reference = "رواه مسلم: ٢٩٩٩",
            authenticityGrade = "صحيح",
            topic = "الصبر والشكر والرضا"
        ),
        Citation(
            id = "h_muslim_rahmah",
            type = CitationType.HADITH,
            literalText = "مَن نَفَّسَ عن مُؤْمِنٍ كُرْبَةً مِن كُرَبِ الدُّنْيَا، نَفَّسَ اللَّهُ عنْه كُرْبَةً مِن كُرَبِ يَومِ القِيَامَةِ",
            plainText = "من نفس عن مؤمن كربة من كرب الدنيا نفس الله عنه كربة من كرب يوم القيامة",
            reference = "رواه مسلم: ٢٦٩٩",
            authenticityGrade = "صحيح",
            topic = "الإحسان والتكافل وتفريج الكروب"
        ),
        Citation(
            id = "h_bukhari_waqt",
            type = CitationType.HADITH,
            literalText = "نِعْمَتَانِ مَغْبُونٌ فِيهِمَا كَثِيرٌ مِنَ النَّاسِ: الصِّحَّةُ وَالْفَرَاغُ",
            plainText = "نعمتان مغبون فيهما كثير من الناس الصحة والفراغ",
            reference = "رواه البخاري: ٦٤١٢",
            authenticityGrade = "صحيح",
            topic = "اغتنام الوقت والصحة"
        ),
        Citation(
            id = "h_bukhari_khair",
            type = CitationType.HADITH,
            literalText = "خَيْرُكُمْ مَنْ تَعَلَّمَ الْقُرْآنَ وَعَلَّمَهُ",
            plainText = "خيركم من تعلم القرآن وعلمه",
            reference = "رواه البخاري: ٥٠٢٧",
            authenticityGrade = "صحيح",
            topic = "القرآن والعلم والتعليم"
        ),
        Citation(
            id = "h_muslim_salah",
            type = CitationType.HADITH,
            literalText = "مَنْ صَلَّى عَلَيَّ صَلَاةً صَلَّى اللَّهُ عَلَيْهِ بِهَا عَشْرًا",
            plainText = "من صلى علي صلاة صلى الله عليه بها عشرا",
            reference = "رواه مسلم: ٤٠٨",
            authenticityGrade = "صحيح",
            topic = "الصلاة على النبي"
        ),
        Citation(
            id = "h_bukhari_birr",
            type = CitationType.HADITH,
            literalText = "الرَّاحِمُونَ يَرْحَمُهُمُ الرَّحْمَنُ، ارْحَمُوا مَنْ فِي الأَرْضِ يَرْحَمْكُمْ مَنْ فِي السَّمَاءِ",
            plainText = "الراحمون يرحمهم الرحمن ارحموا من في الأرض يرحمكم من في السماء",
            reference = "رواه الترمذي: ١٩٢٤ (صحيح)",
            authenticityGrade = "صحيح",
            topic = "الرحمة والبر والتراحم"
        )
    )

    fun outlineSuggestionsFor(topic: String): List<OutlineItem> {
        val norm = ArabicTextUtils.normalizeForSearch(topic)
        return when {
            norm.contains("صبر") || norm.contains("فرج") || norm.contains("بلاء") -> listOf(
                OutlineItem("o1", "معنى الصبر الجميل والفرق بينه وبين الاستسلام والجزع"),
                OutlineItem("o2", "سنّة الله في تعاقب العسر واليسر وتثبيت القلوب"),
                OutlineItem("o3", "شواهد من السيرة: صبر النبي ﷺ وأصحابه في عام الحزن", isStory = true),
                OutlineItem("o4", "خطوات عملية: الدعاء، وحسن الظن بالله، واللجوء إلى العمل الصالح")
            )
            norm.contains("كلمه") || norm.contains("لسان") || norm.contains("اعلام") -> listOf(
                OutlineItem("o1", "أثر الكلمة الطيبة في جمع القلوب وإشاعة السكينة"),
                OutlineItem("o2", "خطورة الشائعات والتسرّع في نقل الأخبار دون تثبّت"),
                OutlineItem("o3", "قصة واقعية عن كلمة أنقذت بيتاً أو أصلحت بين متخاصمين", isStory = true),
                OutlineItem("o4", "ميثاق اللسان في البيت والعمل والمنصات الرقمية")
            )
            norm.contains("وقت") || norm.contains("رمضان") || norm.contains("موسم") -> listOf(
                OutlineItem("o1", "الوقت هو عمر الإنسان ورأس ماله الذي لا يُعوّض"),
                OutlineItem("o2", "تبديد الأوقات بين التلهّي والغفلة وسبل استعادتها"),
                OutlineItem("o3", "نماذج من حرص السلف على دقائق العمر وأبواب الخير", isStory = true),
                OutlineItem("o4", "خطة عملية لأسبوع المسلم: قرآن، رحم، وإتقان عمل")
            )
            else -> listOf(
                OutlineItem("o1", "تأصيل الموضوع وبيان أثره في حياة الفرد والمجتمع"),
                OutlineItem("o2", "ربط المعنى بتقوى الله والالتزام بالأخلاق العملية"),
                OutlineItem("o3", "إيراد موقف أو قصة هادفة تلامس واقع المصلين", isStory = true),
                OutlineItem("o4", "وصايا تطبيقية واضحة يخرج بها المصلّي من المسجد")
            )
        }
    }

    fun initialSermons(citations: List<Citation>): List<Sermon> {
        val byId = citations.associateBy { it.id }
        val today = HijriCalendarUtils.getToday()
        val now = System.currentTimeMillis()
        val dayMs = 24L * 60L * 60L * 1000L

        fun qBlock(id: String): SermonBlock {
            val c = byId.getValue(id)
            return SermonBlock(
                kind = BlockKind.QURAN,
                text = c.literalText,
                textPlain = c.plainText,
                citationId = c.id,
                reference = c.reference,
                authenticityGrade = c.authenticityGrade,
                verificationBadge = VerificationStatus.VERIFIED_LOCAL,
                readAloud = true
            )
        }

        fun hBlock(id: String): SermonBlock {
            val c = byId.getValue(id)
            return SermonBlock(
                kind = BlockKind.HADITH,
                text = c.literalText,
                textPlain = c.plainText,
                citationId = c.id,
                reference = c.reference,
                authenticityGrade = c.authenticityGrade,
                verificationBadge = VerificationStatus.VERIFIED_LOCAL,
                readAloud = true
            )
        }

        fun pBlock(text: String) = SermonBlock(
            kind = BlockKind.PROSE,
            text = text,
            textPlain = ArabicTextUtils.stripDiacritics(text),
            verificationBadge = VerificationStatus.VERIFIED_LOCAL,
            readAloud = true
        )

        fun nBlock(text: String) = SermonBlock(
            kind = BlockKind.SPEAKER_NOTE,
            text = text,
            textPlain = ArabicTextUtils.stripDiacritics(text),
            verificationBadge = VerificationStatus.VERIFIED_LOCAL,
            readAloud = false
        )

        val s1 = Sermon(
            id = "sermon_birr_ihsan",
            title = "البِرُّ والإحسان ومفاتيحُ السَّكينة",
            topic = "الإحسان والتراحم وتفريج الكروب",
            hijriDate = today.formattedAr,
            gregorianDate = today.gregorianFormattedAr,
            mosqueName = "مسجد النور",
            audience = Audience.NEIGHBORHOOD,
            style = SermonStyle.SOFT_PREACHING,
            durationMinutes = 15,
            sourceMode = SourceMode.LOCAL_TEMPLATE,
            verificationStatus = VerificationStatus.VERIFIED_LOCAL,
            diacriticsEnabled = true,
            pronunciationAlerts = ArabicTextUtils.detectPronunciationAlerts("البر الاحسان الرحم التقوى السكينة مساجد"),
            citationIds = listOf("q_nahl_90", "q_isra_23", "h_muslim_rahmah", "h_bukhari_birr", "q_ahzab_56"),
            sections = listOf(
                SermonSection(
                    1, SectionType.INTRO, "المقدمة وحمد الله", listOf(
                        pBlock("إِنَّ الحَمْدَ لِلَّهِ نَحْمَدُهُ وَنَسْتَعِينُهُ وَنَسْتَغْفِرُهُ، وَنَعُوذُ بِاللَّهِ مِنْ شُرُورِ أَنْفُسِنَا وَمِنْ سَيِّئَاتِ أَعْمَالِنَا، وَأَشْهَدُ أَنَّ مُحَمَّدًا عَبْدُهُ وَرَسُولُهُ، صَلَّى اللَّهُ عَلَيْهِ وَسَلَّمَ."),
                        nBlock("تمهّل في المقدمة، واضبط نبرة الصوت هادئةً دافئة تهيّئ القلوب.")
                    )
                ),
                SermonSection(
                    2, SectionType.FIRST_SERMON, "الخطبة الأولى: منزلة الإحسان والرحمة", listOf(
                        pBlock("عِبَادَ اللَّهِ، إِنَّ أَعْظَمَ مَا يُطَمْئِنُ القُلُوبَ وَيَجْمَعُ الكَلِمَةَ فِي هَذَا الزَّمَانِ أَنْ نَعُودَ إِلَى قِيَمِ العَدْلِ وَالإِحْسَانِ وَالتَّرَاحُمِ، قَالَ اللَّهُ تَعَالَى:"),
                        qBlock("q_nahl_90"),
                        pBlock("وَمِنْ أَوْلَى النَّاسِ بِبِرِّنَا وَإِحْسَانِنَا الوَالِدَانِ اللَّذَانِ قَرَنَ اللَّهُ حَقَّهُمَا بِتَوْحِيدِهِ سُبْحَانَهُ:"),
                        qBlock("q_isra_23"),
                        pBlock("ثُمَّ يَمْتَدُّ هَذَا الإِحْسَانُ إِلَى الجَارِ، وَالمُحْتَاجِ، وَالمَهْمُومِ، فَكَمْ مِنْ كُرْبَةٍ زَالَتْ بِكَلِمَةٍ طَيِّبَةٍ أَوْ يَدٍ حَانِيَةٍ! وَقَدْ قَالَ النَّبِيُّ ﷺ:"),
                        hBlock("h_muslim_rahmah"),
                        nBlock("اذكر هنا مثالاً محلياً قريباً عن التكافل بين الجيران أو مساعدة الأسر المتعففة.")
                    )
                ),
                SermonSection(
                    3, SectionType.PAUSE, "جلسة الاستراحة", listOf(
                        pBlock("أَقُولُ قَوْلِي هَذَا وَأَسْتَغْفِرُ اللَّهَ العَظِيمَ لِي وَلَكُمْ وَلِسَائِرِ المُسْلِمِينَ، فَاسْتَغْفِرُوهُ إِنَّهُ هُوَ الغَفُورُ الرَّحِيمُ."),
                        nBlock("اجلس برهةً قصيرة والتقط أنفاسك واطّلع على المؤقت.")
                    )
                ),
                SermonSection(
                    4, SectionType.SECOND_SERMON, "الخطبة الثانية: الرحمة سلوكٌ يومي", listOf(
                        pBlock("الحَمْدُ لِلَّهِ رَبِّ العَالَمِينَ، وَالصَّلَاةُ وَالسَّلَامُ عَلَى أَشْرَفِ المُرْسَلِينَ. أَمَّا بَعْدُ، فَاتَّقُوا اللَّهَ عِبَادَ اللَّهِ وَاجْعَلُوا الرَّحْمَةَ خُلُقًا يُرَى فِي بُيُوتِكُمْ وَأَسْوَاقِكُمْ، فَقَدْ صَحَّ عَنِ النَّبِيِّ ﷺ أَنَّهُ قَالَ:"),
                        hBlock("h_bukhari_birr"),
                        pBlock("وَتَذَكَّرُوا أَنَّ الكَلِمَةَ الطَّيِّبَةَ وَتَفَقُّدَ المَكْرُوبِينَ صَدَقَاتٌ لَا تُكَلِّفُ مَالًا كَثِيرًا وَلَكِنَّ أَثَرَهَا عَظِيمٌ عِنْدَ اللَّهِ.")
                    )
                ),
                SermonSection(
                    5, SectionType.CONCLUSION, "الخاتمة", listOf(
                        pBlock("وَصَلُّوا وَسَلِّمُوا عَلَى مَنْ أَمَرَكُمُ اللَّهُ بِالصَّلَاةِ وَالسَّلَامِ عَلَيْهِ، فَقَالَ سُبْحَانَهُ:"),
                        qBlock("q_ahzab_56")
                    )
                ),
                SermonSection(
                    6, SectionType.DUA, "الدعاء", listOf(
                        pBlock("اللَّهُمَّ اغْفِرْ لِلْمُؤْمِنِينَ وَالمُؤْمِنَاتِ، وَأَلِّفْ بَيْنَ قُلُوبِنَا، وَأَصْلِحْ ذَاتَ بَيْنِنَا، وَارْزُقْنَا البِرَّ وَالإِحْسَانَ، وَاجْعَلْ هَذَا البَلَدَ آمِنًا مُطْمَئِنًّا، وَسَائِرَ بِلَادِ المُسْلِمِينَ."),
                        nBlock("اخفض الصوت قليلاً واجعل الدعاء جامعاً وموجزاً.")
                    )
                )
            ),
            isFavorite = true,
            syncState = SyncState.LOCAL_ONLY,
            createdAt = now - (14 * dayMs),
            updatedAt = now - (14 * dayMs),
            lastDeliveredAt = now - (14 * dayMs)
        )

        val s2 = Sermon(
            id = "sermon_sabr_faraj",
            title = "الصبرُ الجميل وبشائرُ الفرج",
            topic = "الصبر والابتلاء وحسن الظن بالله",
            hijriDate = today.formattedAr,
            gregorianDate = today.gregorianFormattedAr,
            mosqueName = "مسجد الفتح",
            audience = Audience.FRIDAY,
            style = SermonStyle.FORMAL_ELOQUENT,
            durationMinutes = 15,
            sourceMode = SourceMode.LOCAL_TEMPLATE,
            verificationStatus = VerificationStatus.VERIFIED_LOCAL,
            diacriticsEnabled = true,
            pronunciationAlerts = ArabicTextUtils.detectPronunciationAlerts("الجزع الحلم بلاء التقوى السكينة"),
            citationIds = listOf("q_baqarah_155_156", "q_sharh_5_6", "h_muslim_sabr", "q_talaq_2_3", "q_ahzab_56"),
            sections = listOf(
                SermonSection(
                    1, SectionType.INTRO, "المقدمة", listOf(
                        pBlock("الحَمْدُ لِلَّهِ مُفَرِّجِ الكُرُوبِ، وَجَابِرِ القُلُوبِ، وَأَشْهَدُ أَنَّ لَا إِلَهَ إِلَّا اللَّهُ وَحْدَهُ لَا شَرِيكَ لَهُ، وَأَشْهَدُ أَنَّ مُحَمَّدًا عَبْدُهُ وَرَسُولُهُ."),
                        nBlock("استحضر وقار المقام، وابرز بشارة القرآن باليسر.")
                    )
                ),
                SermonSection(
                    2, SectionType.FIRST_SERMON, "الخطبة الأولى: حقيقة الصبر وسُنّة الفرج", listOf(
                        pBlock("أَيُّهَا المُؤْمِنُونَ، إِنَّ الدُّنْيَا دَارُ ابْتِلَاءٍ وَتَمْحِيصٍ، وَلَكِنَّ اللَّهَ تَعَالَى لَمْ يَتْرُكِ القُلُوبَ بِغَيْرِ سُلْوَانٍ وَلَا بُشْرَى، فَقَالَ:"),
                        qBlock("q_baqarah_155_156"),
                        pBlock("وَلَيْسَ العُسْرُ غَالِبًا أَبَدًا، بَلْ مَعَ الضِّيقِ مَخْرَجٌ وَمَعَ الشِّدَّةِ فَرَجٌ، تَقْرَأُونَهَا فِي كِتَابِ اللَّهِ:"),
                        qBlock("q_sharh_5_6"),
                        pBlock("وَفِي صَحِيحِ مُسْلِمٍ يَقُولُ النَّبِيُّ ﷺ:"),
                        hBlock("h_muslim_sabr")
                    )
                ),
                SermonSection(
                    3, SectionType.PAUSE, "جلسة الاستراحة", listOf(
                        pBlock("أَقُولُ مَا تَسْمَعُونَ، وَأَسْتَغْفِرُ اللَّهَ لِي وَلَكُمْ، فَاسْتَغْفِرُوهُ إِنَّهُ كَانَ غَفَّارًا.")
                    )
                ),
                SermonSection(
                    4, SectionType.SECOND_SERMON, "الخطبة الثانية: التقوى مفتاح المخارج", listOf(
                        pBlock("الحَمْدُ لِلَّهِ وَكَفَى، وَسَلَامٌ عَلَى عِبَادِهِ الَّذِينَ اصْطَفَى. اعْلَمُوا أَنَّ أَعْظَمَ مَا يُسْتَجْلَبُ بِهِ الفَرَجُ تَقْوَى اللَّهِ، قَالَ سُبْحَانَهُ:"),
                        qBlock("q_talaq_2_3"),
                        nBlock("ركّز على التوازن بين التوكل والعمل بالأسباب دون يأس أو جزع."),
                        qBlock("q_ahzab_56")
                    )
                ),
                SermonSection(
                    5, SectionType.DUA, "الدعاء", listOf(
                        pBlock("اللَّهُمَّ اشْرَحْ صُدُورَنَا، وَيَسِّرْ أُمُورَنَا، وَفَرِّجْ هَمَّ المَهْمُومِينَ، وَاشْفِ مَرْضَانَا، وَارْزُقْنَا صَبْرًا جَمِيلًا وَفَرَجًا قَرِيبًا.")
                    )
                )
            ),
            isFavorite = false,
            syncState = SyncState.LOCAL_ONLY,
            createdAt = now - (35 * dayMs),
            updatedAt = now - (35 * dayMs),
            lastDeliveredAt = now - (35 * dayMs)
        )

        val s3 = Sermon(
            id = "sermon_amanat_kalimah",
            title = "أمانةُ الكلمة وحفظُ اللِّسان في عصر المنصّات",
            topic = "أمانة الكلمة والتثبت وحفظ اللسان",
            hijriDate = today.formattedAr,
            gregorianDate = today.gregorianFormattedAr,
            mosqueName = "مسجد الجامعة",
            audience = Audience.UNIVERSITY,
            style = SermonStyle.ANALYTICAL_REALISTIC,
            durationMinutes = 12,
            sourceMode = SourceMode.LOCAL_TEMPLATE,
            verificationStatus = VerificationStatus.VERIFIED_LOCAL,
            diacriticsEnabled = false,
            pronunciationAlerts = ArabicTextUtils.detectPronunciationAlerts("الفتن أمانات بصائر التقوى"),
            citationIds = listOf("q_isra_53", "q_hujurat_6", "h_bukhari_kalimah", "q_imran_103", "q_ahzab_56"),
            sections = listOf(
                SermonSection(
                    1, SectionType.INTRO, "المقدمة", listOf(
                        pBlock("الحَمْدُ لِلَّهِ الَّذِي عَلَّمَ بِالقَلَمِ، وَأَنَارَ البَصَائِرَ بِالعِلْمِ وَالحِكْمَةِ، وَالصَّلَاةُ وَالسَّلَامُ عَلَى نَبِيِّنَا مُحَمَّدٍ الَّذِي أُوتِيَ جَوَامِعَ الكَلِمِ.")
                    )
                ),
                SermonSection(
                    2, SectionType.FIRST_SERMON, "الخطبة الأولى: الكلمة مسؤولية وبناء", listOf(
                        pBlock("مَعَاشِرَ الشَّبَابِ وَالمُصَلِّينَ، لَمْ تَعُدِ الكَلِمَةُ تَنْتَهِي عِنْدَ مَجْلِسِهَا، بَلْ صَارَتْ تَجُوبُ الآفَاقَ فِي ثَوَانٍ. لِذَا أَمَرَنَا اللَّهُ بِحُسْنِ القَوْلِ:"),
                        qBlock("q_isra_53"),
                        pBlock("وَقَبْلَ أَنْ نُشَارِكَ خَبَرًا أَوْ نَحْكُمَ عَلَى إِنْسَانٍ، نَقِفُ أَمَامَ قَاعِدَةِ التَّثَبُّتِ القُرْآنِيَّةِ:"),
                        qBlock("q_hujurat_6"),
                        pBlock("وَهِيَ نَفْسُ الوَصِيَّةِ النَّبَوِيَّةِ الجَامِعَةِ:"),
                        hBlock("h_bukhari_kalimah"),
                        nBlock("خاطب الشباب بلغة واقعية قريبة من تجربتهم اليومية مع الأخبار والمجموعات الرقمية.")
                    )
                ),
                SermonSection(
                    3, SectionType.PAUSE, "جلسة الاستراحة", listOf(
                        pBlock("أَقُولُ قَوْلِي هَذَا وَأَسْتَغْفِرُ اللَّهَ لِي وَلَكُمْ.")
                    )
                ),
                SermonSection(
                    4, SectionType.SECOND_SERMON, "الخطبة الثانية: الاجتماع على الحق لا على الجدل", listOf(
                        pBlock("إِنَّ الكَلِمَةَ المَسْؤُولَةَ تَبْنِي الأُخُوَّةَ وَتَحْفَظُ كَرَامَةَ النَّاسِ، وَاللَّهُ تَعَالَى يَقُولُ:"),
                        qBlock("q_imran_103"),
                        qBlock("q_ahzab_56")
                    )
                ),
                SermonSection(
                    5, SectionType.DUA, "الدعاء", listOf(
                        pBlock("اللَّهُمَّ سَدِّدْ أَلْسِنَتَنَا، وَطَهِّرْ قُلُوبَنَا، وَاجْعَلْنَا مَفَاتِيحَ لِلْخَيْرِ مَغَالِيقَ لِلشَّرِّ.")
                    )
                )
            ),
            isFavorite = true,
            syncState = SyncState.LOCAL_ONLY,
            createdAt = now - (62 * dayMs),
            updatedAt = now - (62 * dayMs),
            lastDeliveredAt = now - (62 * dayMs)
        )

        val s4 = Sermon(
            id = "sermon_waqt_mawasim",
            title = "اغتنامُ الأوقات وإصلاحُ القلوب",
            topic = "قيمة الوقت والمبادرة إلى العمل الصالح",
            hijriDate = today.formattedAr,
            gregorianDate = today.gregorianFormattedAr,
            mosqueName = "مسجد النور",
            audience = Audience.FRIDAY,
            style = SermonStyle.SOFT_PREACHING,
            durationMinutes = 10,
            sourceMode = SourceMode.LOCAL_TEMPLATE,
            verificationStatus = VerificationStatus.VERIFIED_LOCAL,
            diacriticsEnabled = true,
            pronunciationAlerts = ArabicTextUtils.detectPronunciationAlerts("نعمت التقوى الإيثار"),
            citationIds = listOf("q_asr_1_3", "h_bukhari_waqt", "h_bukhari_niyyah", "q_ahzab_56"),
            sections = listOf(
                SermonSection(
                    1, SectionType.INTRO, "المقدمة", listOf(
                        pBlock("الحَمْدُ لِلَّهِ مُقَلِّبِ اللَّيْلِ وَالنَّهَارِ، وَأَشْهَدُ أَنَّ مُحَمَّدًا عَبْدُهُ وَرَسُولُهُ.")
                    )
                ),
                SermonSection(
                    2, SectionType.FIRST_SERMON, "الخطبة الأولى: العمر رأس مال المسلم", listOf(
                        pBlock("أَقْسَمَ اللَّهُ تَعَالَى بِالزَّمَانِ فِي سُورَةٍ قَصِيرَةٍ عَظِيمَةِ المَعْنَى:"),
                        qBlock("q_asr_1_3"),
                        pBlock("وَنَبَّهَنَا النَّبِيُّ ﷺ إِلَى نِعْمَتَيْنِ يَكْثُرُ فِيهِمَا التَّفْرِيطُ:"),
                        hBlock("h_bukhari_waqt"),
                        nBlock("ركّز على اقتراح ورد يومي بسيط من القرآن والذكر وبر الوالدين.")
                    )
                ),
                SermonSection(
                    3, SectionType.SECOND_SERMON, "الخطبة الثانية: تصحيح النية", listOf(
                        pBlock("مَا أَجْمَلَ أَنْ تَتَحَوَّلَ عَادَاتُنَا اليَوْمِيَّةُ إِلَى عِبَادَاتٍ بِصَادِقِ النِّيَّةِ، قَالَ ﷺ:"),
                        hBlock("h_bukhari_niyyah"),
                        qBlock("q_ahzab_56")
                    )
                ),
                SermonSection(
                    4, SectionType.DUA, "الدعاء", listOf(
                        pBlock("اللَّهُمَّ بَارِكْ لَنَا فِي أَوْقَاتِنَا وَأَعْمَارِنَا، وَأَعِنَّا عَلَى ذِكْرِكَ وَشُكْرِكَ وَحُسْنِ عِبَادَتِكَ.")
                    )
                )
            ),
            isFavorite = false,
            syncState = SyncState.LOCAL_ONLY,
            createdAt = now - (120 * dayMs),
            updatedAt = now - (120 * dayMs),
            lastDeliveredAt = now - (120 * dayMs)
        )

        return listOf(s1, s2, s3, s4)
    }

    fun initialLogs(sermons: List<Sermon>): List<MosqueLogEntity> = sermons
        .filter { it.lastDeliveredAt != null && it.mosqueName.isNotBlank() }
        .map {
            MosqueLogEntity(
                sermonId = it.id,
                sermonTitle = it.title,
                mosqueName = it.mosqueName,
                mosqueNormalized = ArabicTextUtils.normalizeForSearch(it.mosqueName),
                deliveredAt = it.lastDeliveredAt ?: it.createdAt,
                hijriDate = it.hijriDate
            )
        }

    fun Citation.toEntity(): CitationEntity = CitationEntity(
        id = id,
        typeId = type.id,
        literalText = literalText,
        plainTextNormalized = ArabicTextUtils.normalizeForSearch("$plainText $topic $reference"),
        plainText = plainText,
        reference = reference,
        authenticityGrade = authenticityGrade,
        topic = topic,
        sourceStatus = sourceStatus
    )

    fun Sermon.toEntity(): SermonEntity = SermonEntity(
        id = id,
        title = title,
        topic = topic,
        hijriDate = hijriDate,
        gregorianDate = gregorianDate,
        mosqueName = mosqueName,
        audienceId = audience.id,
        styleId = style.id,
        durationMinutes = durationMinutes,
        sourceModeId = sourceMode.id,
        verificationStatusId = verificationStatus.id,
        diacriticsEnabled = diacriticsEnabled,
        pronunciationAlertsJson = SermonJsonCodec.alertsToJson(pronunciationAlerts),
        sectionsJson = SermonJsonCodec.sectionsToJson(sections),
        citationIdsJson = SermonJsonCodec.stringListToJson(citationIds),
        plainTextIndex = SermonJsonCodec.buildPlainTextIndex(title, topic, mosqueName, sections),
        isFavorite = isFavorite,
        syncStateId = syncState.id,
        createdAt = createdAt,
        updatedAt = updatedAt,
        lastDeliveredAt = lastDeliveredAt
    )
}
