package com.example.domain

import com.example.util.ArabicTextUtils
import com.example.util.HijriCalendarUtils
import java.util.UUID

/**
 * محرك تجميع وتركيب خطب محلي 100% دون إنترنت (Local Templates + Rule-based Composer).
 * يفصل نص الخطبة (مسودة قالب محلي) عن النصوص الشرعية المستخرجة حرفياً من قاعدة البيانات المحلية.
 */
object LocalSermonComposer {

    fun compose(
        topic: String,
        mosqueName: String,
        durationMinutes: Int,
        style: SermonStyle,
        audience: Audience,
        outlines: List<OutlineItem>,
        selectedCitations: List<Citation>,
        allCitations: List<Citation>
    ): Sermon {
        val cleanTopic = topic.trim().ifBlank { "التقوى وإصلاح القلوب" }
        val today = HijriCalendarUtils.getToday()
        val chosenCitations = if (selectedCitations.isNotEmpty()) {
            selectedCitations
        } else {
            autoPickCitations(cleanTopic, allCitations)
        }
        val salahAyah = allCitations.firstOrNull { it.id == "q_ahzab_56" }
        val effectiveCitations = buildList {
            addAll(chosenCitations)
            if (salahAyah != null && none { it.id == salahAyah.id }) add(salahAyah)
        }

        val activeOutlines = outlines.filter { it.selected && it.text.isNotBlank() }

        val greeting = when (audience) {
            Audience.UNIVERSITY -> "أَيُّهَا الشَّبَابُ وَطُلَّابُ العِلْمِ الكِرَامُ،"
            Audience.VILLAGE -> "أَهْلَنَا الكِرَامُ وَجِيرَانَنَا الأَعِزَّاءُ،"
            Audience.EID -> "اللَّهُ أَكْبَرُ اللَّهُ أَكْبَرُ لَا إِلَهَ إِلَّا اللَّهُ، أَيُّهَا المُصَلُّونَ فِي هَذَا اليَوْمِ المُبَارَكِ،"
            Audience.NEIGHBORHOOD -> "أَيُّهَا الإِخْوَةُ وَالأَخَوَاتُ فِي هَذَا الحَيِّ المُبَارَكِ،"
            Audience.FRIDAY -> "عِبَادَ اللَّهِ،"
        }

        val introProse = when (style) {
            SermonStyle.SOFT_PREACHING ->
                "إِنَّ الحَمْدَ لِلَّهِ نَحْمَدُهُ وَنَسْتَعِينُهُ وَنَسْتَغْفِرُهُ، وَنَسْأَلُهُ هُدًى يُطَمْئِنُ القُلُوبَ وَيُنِيرُ الدُّرُوبَ، وَأَشْهَدُ أَنَّ مُحَمَّدًا عَبْدُهُ وَرَسُولُهُ، بَعَثَهُ اللَّهُ رَحْمَةً لِلْعَالَمِينَ."
            SermonStyle.FORMAL_ELOQUENT ->
                "الحَمْدُ لِلَّهِ رَبِّ العَالَمِينَ، لَهُ الحَمْدُ الحَسَنُ وَالثَّنَاءُ الجَمِيلُ، وَالصَّلَاةُ وَالسَّلَامُ عَلَى سَيِّدِنَا مُحَمَّدٍ خَاتَمِ الأَنْبِيَاءِ وَالمُرْسَلِينَ."
            SermonStyle.ANALYTICAL_REALISTIC ->
                "الحَمْدُ لِلَّهِ الَّذِي جَعَلَ دِينَنَا هِدَايَةً لِلْقَلْبِ وَبَصِيرَةً فِي الوَاقِعِ، وَأَشْهَدُ أَنَّ مُحَمَّدًا رَسُولُ اللَّهِ صَلَّى اللَّهُ عَلَيْهِ وَسَلَّمَ."
        }

        val firstBlocks = mutableListOf<SermonBlock>()
        firstBlocks += proseBlock("$greeting إِنَّ حَدِيثَنَا اليَوْمَ عَنْ مَوْضُوعٍ يَمَسُّ حَيَاتَنَا كُلَّهَا، وَهُوَ: ($cleanTopic)، وَذَلِكَ لِأَنَّ صَلَاحَ الأَفْرَادِ وَالمُجْتَمَعَاتِ يَبْدَأُ حِينَ تَنْتَقِلُ المَعَانِي الإِيمَانِيَّةُ مِنَ القَوْلِ إِلَى العَمَلِ الصَّادِقِ.")

        // دمج الشاهد الأول من قاعدة البيانات المحلية حرفياً
        chosenCitations.firstOrNull()?.let { c ->
            firstBlocks += citationBlock(c)
        }

        // تفصيل العناصر المختارة من بنك العناصر والقصص
        activeOutlines.take(if (durationMinutes >= 15) 3 else 2).forEachIndexed { idx, item ->
            val lead = when (style) {
                SermonStyle.SOFT_PREACHING -> if (item.isStory) "وَتَأَمَّلُوا مَعِي فِي هَذَا المَشْهَدِ المُؤَثِّرِ:" else "وَمِنَ المَعَانِي الَّتِي تَلَامِسُ قُلُوبَنَا:"
                SermonStyle.FORMAL_ELOQUENT -> if (item.isStory) "وَفِي سِيَرِ السَّلَفِ شَاهِدٌ جَلِيلٌ:" else "وَيَتَّضِحُ الأَمْرُ مِنْ خِلَالِ مَا يَلِي:"
                SermonStyle.ANALYTICAL_REALISTIC -> if (item.isStory) "وَنَجِدُ أَثَرَ ذَلِكَ جَلِيًّا فِي وَاقِعِنَا:" else "وَمِنْ أَهَمِّ المَحَاوِرِ العَمَلِيَّةِ:"
            }
            if (item.isStory) {
                firstBlocks += noteBlock("موقف/قصة مقترحة (توسّع بها شفهياً بما يناسب المصلّين): ${item.text}")
            } else {
                val expansion = if (durationMinutes >= 20) {
                    " وَهَذَا المَعْنَى يَحْتَاجُ مِنَّا إِلَى مُحَاسَبَةٍ صَادِقَةٍ لِلنَّفْسِ فِي البَيْتِ وَالعَمَلِ وَالمُعَامَلَاتِ اليَوْمِيَّةِ، حَتَّى يَظْهَرَ أَثَرُ الهِدَايَةِ فِي سُلُوكِنَا."
                } else ""
                firstBlocks += proseBlock("$lead ${item.text}.$expansion")
            }
            if (idx == 0 && chosenCitations.size > 1) {
                firstBlocks += citationBlock(chosenCitations[1])
            }
        }

        if (durationMinutes >= 15) {
            firstBlocks += noteBlock("خذ وقفةً قصيرة بعد هذه الفكرة، وانظر إلى المؤقت للتأكد من الوصول إلى منتصف الوقت المخصّص ($durationMinutes د).")
        }

        val secondBlocks = mutableListOf<SermonBlock>()
        secondBlocks += proseBlock("الحَمْدُ لِلَّهِ رَبِّ العَالَمِينَ، وَالصَّلَاةُ وَالسَّلَامُ عَلَى رَسُولِ اللَّهِ. أَمَّا بَعْدُ، فَإِنَّ خُطْبَتَنَا لَا تَكْتَمِلُ إِلَّا بِخُطُوَاتٍ عَمَلِيَّةٍ نَحْمِلُهَا مَعَنَا عِنْدَ خُرُوجِنَا مِنَ المَسْجِدِ فِي مَوْضُوعِ ($cleanTopic).")

        activeOutlines.drop(if (durationMinutes >= 15) 3 else 2).forEach { item ->
            secondBlocks += proseBlock("▪ ${item.text}.")
        }
        chosenCitations.getOrNull(2)?.let { c ->
            secondBlocks += citationBlock(c)
        }
        secondBlocks += proseBlock("فَلْنَبْدَأْ مِنْ أَنْفُسِنَا وَبُيُوتِنَا، وَلْنَسْأَلِ اللَّهَ الثَّبَاتَ وَالتَّوْفِيقَ، فَإِنَّ أَحَبَّ الأَعْمَالِ إِلَى اللَّهِ أَدْوَمُهَا وَإِنْ قَلَّ.")
        secondBlocks += noteBlock("اختم الخطبة الثانية بعبارة موجزة واضحة، وخفّض الصوت قليلاً قبل الدعاء.")

        val conclusionBlocks = mutableListOf<SermonBlock>()
        conclusionBlocks += proseBlock("وَصَلُّوا وَسَلِّمُوا عَلَى مَنْ أَمَرَكُمُ اللَّهُ بِالصَّلَاةِ وَالسَّلَامِ عَلَيْهِ:")
        if (salahAyah != null) {
            conclusionBlocks += citationBlock(salahAyah)
        }

        val duaText = "اللَّهُمَّ أَصْلِحْ قُلُوبَنَا وَأَعْمَالَنَا، وَوَفِّقْنَا إِلَى مَا تُحِبُّ وَتَرْضَى فِي أَمْرِ ($cleanTopic)، وَاغْفِرْ لَنَا وَلِوَالِدِينَا وَلِجَمِيعِ المُسْلِمِينَ، وَاجْعَلْ هَذَا البَلَدَ آمِنًا مُطْمَئِنًّا."

        val sections = listOf(
            SermonSection(1, SectionType.INTRO, "المقدمة", listOf(proseBlock(introProse), noteBlock("ضبط الوقت المستهدف: $durationMinutes دقيقة — الأسلوب: ${style.labelAr}."))),
            SermonSection(2, SectionType.FIRST_SERMON, "الخطبة الأولى: $cleanTopic", firstBlocks),
            SermonSection(3, SectionType.PAUSE, "جلسة الاستراحة", listOf(proseBlock("أَقُولُ قَوْلِي هَذَا وَأَسْتَغْفِرُ اللَّهَ العَظِيمَ لِي وَلَكُمْ، فَاسْتَغْفِرُوهُ إِنَّهُ هُوَ الغَفُورُ الرَّحِيمُ."))),
            SermonSection(4, SectionType.SECOND_SERMON, "الخطبة الثانية: خطوات عملية", secondBlocks),
            SermonSection(5, SectionType.CONCLUSION, "الخاتمة", conclusionBlocks),
            SermonSection(6, SectionType.DUA, "الدعاء", listOf(proseBlock(duaText)))
        )

        val plainJoined = sections.flatMap { it.blocks }.joinToString(" ") { it.textPlain }
        val alerts = ArabicTextUtils.detectPronunciationAlerts(plainJoined)
        val now = System.currentTimeMillis()

        return Sermon(
            id = "sermon_${UUID.randomUUID().toString().take(8)}",
            title = cleanTopic,
            topic = cleanTopic,
            hijriDate = today.formattedAr,
            gregorianDate = today.gregorianFormattedAr,
            mosqueName = mosqueName.trim().ifBlank { "مسجد الحي" },
            audience = audience,
            style = style,
            durationMinutes = durationMinutes,
            sourceMode = SourceMode.LOCAL_TEMPLATE,
            verificationStatus = VerificationStatus.VERIFIED_LOCAL,
            diacriticsEnabled = true,
            pronunciationAlerts = alerts,
            sections = sections,
            citationIds = effectiveCitations.map { it.id },
            isFavorite = false,
            syncState = SyncState.LOCAL_ONLY,
            createdAt = now,
            updatedAt = now
        )
    }

    private fun autoPickCitations(topic: String, all: List<Citation>): List<Citation> {
        val norm = ArabicTextUtils.normalizeForSearch(topic)
        val tokens = norm.split(Regex("\\s+")).filter { it.length >= 3 }
        val scored = all
            .filter { it.id != "q_ahzab_56" }
            .map { c ->
                val haystack = ArabicTextUtils.normalizeForSearch("${c.topic} ${c.plainText}")
                val score = tokens.count { haystack.contains(it) }
                c to score
            }
            .sortedByDescending { it.second }
        val matched = scored.filter { it.second > 0 }.map { it.first }
        return (if (matched.isNotEmpty()) matched else all.filter { it.id != "q_ahzab_56" }).take(3)
    }

    private fun proseBlock(text: String) = SermonBlock(
        kind = BlockKind.PROSE,
        text = text,
        textPlain = ArabicTextUtils.stripDiacritics(text),
        verificationBadge = VerificationStatus.VERIFIED_LOCAL,
        readAloud = true
    )

    private fun noteBlock(text: String) = SermonBlock(
        kind = BlockKind.SPEAKER_NOTE,
        text = text,
        textPlain = ArabicTextUtils.stripDiacritics(text),
        verificationBadge = VerificationStatus.VERIFIED_LOCAL,
        readAloud = false
    )

    private fun citationBlock(c: Citation) = SermonBlock(
        kind = if (c.type == CitationType.QURAN) BlockKind.QURAN else BlockKind.HADITH,
        text = c.literalText,
        textPlain = c.plainText,
        citationId = c.id,
        reference = c.reference,
        authenticityGrade = c.authenticityGrade,
        verificationBadge = VerificationStatus.VERIFIED_LOCAL,
        readAloud = true
    )
}
