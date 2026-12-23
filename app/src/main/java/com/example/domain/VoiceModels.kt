package com.example.domain

/**
 * أساليب الإلقاء الصوتي للخطبة (تضبط السرعة وطبقة الصوت والنبرة الإلقائية).
 */
enum class VoiceDeliveryStyle(
    val id: String,
    val labelAr: String,
    val descriptionAr: String,
    val speechRate: Float,
    val pitch: Float,
    val pauseBetweenBlocksMs: Long
) {
    SOFT_GENTLE(
        id = "soft_gentle",
        labelAr = "رقيق مؤثّر",
        descriptionAr = "نبرة دافئة هادئة مع وقفات تأملية تناسب الرقائق والدعاء.",
        speechRate = 0.84f,
        pitch = 0.94f,
        pauseBetweenBlocksMs = 700L
    ),
    FORMAL_ELOQUENT(
        id = "formal_eloquent",
        labelAr = "فصيح رصين",
        descriptionAr = "إيقاع خطابي وقور متزن، واضح المخارج على نهج المنابر الكلاسيكية.",
        speechRate = 0.93f,
        pitch = 0.98f,
        pauseBetweenBlocksMs = 550L
    ),
    CALM_ANALYTICAL(
        id = "calm_analytical",
        labelAr = "هادئ تحليلي",
        descriptionAr = "سرعة متوسطة واضحة تلائم الخطب التربوية والعلمية ومساجد الجامعات.",
        speechRate = 1.02f,
        pitch = 1.0f,
        pauseBetweenBlocksMs = 450L
    ),
    ENERGETIC_PULPIT(
        id = "energetic_pulpit",
        labelAr = "جهوري منبري",
        descriptionAr = "حماس خطابي متماسك وأكثر حيوية لمواضيع الهمة والعمل والأعياد.",
        speechRate = 1.08f,
        pitch = 1.05f,
        pauseBetweenBlocksMs = 380L
    );

    companion object {
        fun fromId(id: String): VoiceDeliveryStyle =
            entries.firstOrNull { it.id == id } ?: SOFT_GENTLE
    }
}

data class SavedAudioRecording(
    val id: String,
    val sermonId: String,
    val sermonTitle: String,
    val scopeLabel: String,
    val style: VoiceDeliveryStyle,
    val filePath: String,
    val durationSeconds: Int,
    val fileSizeBytes: Long,
    val createdAt: Long,
    val sourceEngine: String // "LOCAL_TTS" أو "CLOUD_AI_TTS" لاحقاً عند تفعيل Firebase
)

data class PacingReport(
    val totalWords: Int,
    val estimatedMinutesAtStyle: Int,
    val targetMinutes: Int,
    val quranAndHadithCount: Int,
    val longParagraphCount: Int,
    val tips: List<String>
)

/**
 * تحليل إيقاع الإلقاء وتوازن الخطبة لمساعدة الخطيب قبل صعود المنبر.
 */
object PacingCoach {
    fun analyze(sermon: Sermon, style: VoiceDeliveryStyle): PacingReport {
        val spokenBlocks = sermon.sections.flatMap { it.blocks }.filter { it.readAloud }
        val totalWords = spokenBlocks.sumOf { block ->
            block.textPlain.trim().split(Regex("\\s+")).count { it.isNotBlank() }
        }
        val wordsPerMinute = (115f * style.speechRate).coerceAtLeast(80f)
        val estMinutes = maxOf(1, kotlin.math.ceil(totalWords / wordsPerMinute).toInt())
        val citationsCount = spokenBlocks.count { it.kind == BlockKind.QURAN || it.kind == BlockKind.HADITH }
        val longParagraphs = spokenBlocks.count { block ->
            block.kind == BlockKind.PROSE &&
                block.textPlain.trim().split(Regex("\\s+")).count { it.isNotBlank() } > 65
        }
        val tips = buildList {
            if (estMinutes > sermon.durationMinutes + 2) {
                add("النص أطول من الوقت المستهدف (${sermon.durationMinutes} د) بنحو ${estMinutes - sermon.durationMinutes} دقيقة؛ يُنصح بالإيجاز أو رفع الوتيرة قليلاً.")
            } else if (estMinutes < sermon.durationMinutes - 3 && totalWords > 40) {
                add("النص موجز مقارنة بالمدة المستهدفة (${sermon.durationMinutes} د)؛ يمكنك التوسع بقصة أو تطبيق عملي في الخطبة الأولى.")
            } else {
                add("توازن ممتاز بين طول النص والمدة المستهدفة (${sermon.durationMinutes} دقيقة) بأسلوب «${style.labelAr}».")
            }
            if (citationsCount == 0) {
                add("لا توجد شواهد قرآنية أو حديثية ظاهرة في الخطبة؛ يُنصح بإدراج نص موثّق من الموسوعة.")
            } else {
                add("عدد الشواهد الشرعية الموثّقة: $citationsCount (تُمنح وقفة تنفسية قبلها وبعدها).")
            }
            if (longParagraphs > 0) {
                add("توجد $longParagraphs فقرة طويلة نسبياً (>65 كلمة)؛ ضع فواصل صوتية قصيرة لالتقاط الأنفاس.")
            }
        }
        return PacingReport(
            totalWords = totalWords,
            estimatedMinutesAtStyle = estMinutes,
            targetMinutes = sermon.durationMinutes,
            quranAndHadithCount = citationsCount,
            longParagraphCount = longParagraphs,
            tips = tips
        )
    }
}
