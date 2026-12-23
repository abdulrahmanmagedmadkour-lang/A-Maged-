package com.example.domain

enum class Audience(val id: String, val labelAr: String) {
    NEIGHBORHOOD("neighborhood", "مسجد حي"),
    UNIVERSITY("university", "مسجد جامعة"),
    VILLAGE("village", "قرية"),
    EID("eid", "خطبة عيد"),
    FRIDAY("friday", "خطبة جمعة عامة");

    companion object {
        fun fromId(id: String): Audience = entries.firstOrNull { it.id == id } ?: FRIDAY
    }
}

enum class SermonStyle(val id: String, val labelAr: String, val descriptionAr: String) {
    SOFT_PREACHING("soft_preaching", "وعظية رقيقة", "أسلوب مؤثّر قريب من القلوب، مناسب للرقائق والأسرة."),
    FORMAL_ELOQUENT("formal_eloquent", "فصحى رصينة", "لغة خطابية عالية وموجزة، متماسكة العبارة والسبك."),
    ANALYTICAL_REALISTIC("analytical_realistic", "تحليلي واقعي", "معالجة هادئة للواقع بأسباب وحلول عملية واضحة.");

    companion object {
        fun fromId(id: String): SermonStyle = entries.firstOrNull { it.id == id } ?: SOFT_PREACHING
    }
}

enum class SourceMode(val id: String, val labelAr: String) {
    LOCAL_TEMPLATE("LOCAL_TEMPLATE", "قالب محلي أوفلاين"),
    USER_AUTHORED("USER_AUTHORED", "إعداد شخصي"),
    HYBRID_AI("HYBRID_AI", "مسودة ذكاء اصطناعي");

    companion object {
        fun fromId(id: String): SourceMode = entries.firstOrNull { it.id == id } ?: LOCAL_TEMPLATE
    }
}

enum class VerificationStatus(val id: String, val labelAr: String) {
    VERIFIED_LOCAL("VERIFIED_LOCAL", "موثّق من المصدر"),
    AI_DRAFT("AI_DRAFT", "مسودة تحتاج مراجعة"),
    NEEDS_REVIEW("NEEDS_REVIEW", "يحتاج مراجعة خارجية");

    companion object {
        fun fromId(id: String): VerificationStatus = entries.firstOrNull { it.id == id } ?: NEEDS_REVIEW
    }
}

enum class SectionType(val id: String, val labelAr: String) {
    INTRO("intro", "المقدمة"),
    FIRST_SERMON("first_sermon", "الخطبة الأولى"),
    PAUSE("pause", "جلسة الاستراحة"),
    SECOND_SERMON("second_sermon", "الخطبة الثانية"),
    CONCLUSION("conclusion", "الخاتمة"),
    DUA("dua", "الدعاء");

    companion object {
        fun fromId(id: String): SectionType = entries.firstOrNull { it.id == id } ?: FIRST_SERMON
    }
}

enum class BlockKind(val id: String, val labelAr: String) {
    PROSE("prose", "متن الخطبة"),
    QURAN("quran", "آية كريمة"),
    HADITH("hadith", "حديث شريف"),
    SPEAKER_NOTE("speaker_note", "ملاحظة للخطيب");

    companion object {
        fun fromId(id: String): BlockKind = entries.firstOrNull { it.id == id } ?: PROSE
    }
}

enum class CitationType(val id: String, val labelAr: String) {
    QURAN("quran", "القرآن الكريم"),
    HADITH("hadith", "الحديث الشريف");

    companion object {
        fun fromId(id: String): CitationType = entries.firstOrNull { it.id == id } ?: QURAN
    }
}

enum class SyncState(val id: String, val labelAr: String) {
    LOCAL_ONLY("LOCAL_ONLY", "محلي على الجهاز"),
    PENDING_SYNC("PENDING_SYNC", "بانتظار المزامنة"),
    SYNCED("SYNCED", "تمت المزامنة");

    companion object {
        fun fromId(id: String): SyncState = entries.firstOrNull { it.id == id } ?: LOCAL_ONLY
    }
}

data class SermonBlock(
    val kind: BlockKind,
    val text: String,
    val textPlain: String,
    val citationId: String? = null,
    val reference: String? = null,
    val authenticityGrade: String? = null,
    val verificationBadge: VerificationStatus = VerificationStatus.VERIFIED_LOCAL,
    val readAloud: Boolean = kind != BlockKind.SPEAKER_NOTE
)

data class SermonSection(
    val order: Int,
    val type: SectionType,
    val title: String,
    val blocks: List<SermonBlock>
)

data class PronunciationAlert(
    val word: String,
    val hint: String
)

data class Citation(
    val id: String,
    val type: CitationType,
    val literalText: String,
    val plainText: String,
    val reference: String,
    val authenticityGrade: String,
    val topic: String,
    val sourceStatus: String = "LOCAL_DB"
)

data class Sermon(
    val id: String,
    val title: String,
    val topic: String,
    val hijriDate: String,
    val gregorianDate: String,
    val mosqueName: String,
    val audience: Audience,
    val style: SermonStyle,
    val durationMinutes: Int,
    val sourceMode: SourceMode,
    val verificationStatus: VerificationStatus,
    val diacriticsEnabled: Boolean,
    val pronunciationAlerts: List<PronunciationAlert>,
    val sections: List<SermonSection>,
    val citationIds: List<String>,
    val isFavorite: Boolean,
    val syncState: SyncState,
    val createdAt: Long,
    val updatedAt: Long,
    val lastDeliveredAt: Long? = null
) {
    fun estimatedWordCount(): Int = sections
        .flatMap { it.blocks }
        .filter { it.readAloud }
        .sumOf { it.textPlain.trim().split(Regex("\\s+")).count { w -> w.isNotBlank() } }

    fun estimatedReadingMinutes(): Int {
        val words = estimatedWordCount()
        return maxOf(1, (words + 114) / 115)
    }
}

data class MosqueDeliveryLog(
    val id: Long = 0,
    val sermonId: String,
    val sermonTitle: String,
    val mosqueName: String,
    val deliveredAt: Long,
    val hijriDate: String,
    val reflectionNote: String = ""
)

data class RepeatAlert(
    val sermonTitle: String,
    val mosqueName: String,
    val daysAgo: Long,
    val hijriDate: String
)

data class OutlineItem(
    val id: String,
    val text: String,
    val isStory: Boolean = false,
    val selected: Boolean = true
)

data class HijriDateInfo(
    val day: Int,
    val month: Int,
    val year: Int,
    val monthNameAr: String,
    val formattedAr: String,
    val gregorianFormattedAr: String
)

data class SeasonalSuggestion(
    val title: String,
    val subtitle: String,
    val suggestedTopic: String,
    val tag: String
)
