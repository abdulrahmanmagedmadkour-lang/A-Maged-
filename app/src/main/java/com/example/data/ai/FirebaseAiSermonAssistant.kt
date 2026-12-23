package com.example.data.ai

import android.util.Log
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
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject
import java.util.UUID

private const val TAG = "AiSermonAssistant"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L
private val TRANSIENT_HTTP_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_PHRASES = listOf(
    "unavailable", "overloaded", "high demand", "resource exhausted",
    "resource_exhausted", "quota", "rate limit", "too many requests", "deadline exceeded"
)

/**
 * مساعد توليد وتوسيع الخطب بالذكاء الاصطناعي عبر Firebase AI Logic.
 * الأمانة العلمية: لا يولّد النموذج نصوص آيات أو أحاديث من ذاكرته؛ بل تُدمج النصوص الشرعية
 * حرفياً من قاعدة البيانات المحلية، وتُوسم المسودة بوضوح كـ AI_DRAFT.
 */
class FirebaseAiSermonAssistant {

    private val sermonSchema = Schema.obj(
        properties = mapOf(
            "title" to Schema.string(description = "Arabic title of the Friday khutbah"),
            "intro" to Schema.string(description = "Vocalized Arabic opening praise and introduction"),
            "firstSermon" to Schema.string(description = "Main Arabic prose of the first khutbah without inventing Quran or Hadith quotes"),
            "speakerNote1" to Schema.string(description = "Short delivery note not to be read aloud"),
            "secondSermon" to Schema.string(description = "Practical Arabic prose for the second khutbah"),
            "dua" to Schema.string(description = "Eloquent concise closing supplication in Arabic")
        )
    )

    private val systemPrompt = content {
        text(
            "أنت كاتب خطب جمعة عربي محترف تلتزم بالأمانة العلمية واللغة الرصينة المشكّلة تشكيلاً صحيحاً. " +
                "اكتب متن الخطبة فقط بأسلوب خطابي وقور متزن، وتجنّب تماماً اختراع أو اقتباس أي آية قرآنية أو حديث نبوي من ذاكرتك لأن التطبيق سيُدرج الشواهد الشرعية حرفياً من قاعدة البيانات المحلية الموثقة."
        )
    }

    private fun buildConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = sermonSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = buildConfig(ThinkingLevel.LOW),
            systemInstruction = systemPrompt
        )
    }

    private val fallbackModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = buildConfig(ThinkingLevel.MINIMAL),
            systemInstruction = systemPrompt
        )
    }

    private fun isTransient(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val msg = e.message.orEmpty().lowercase()
            if ("app check" in msg || NON_TRANSIENT_HTTP_REGEX.containsMatchIn(msg)) return false
            return TRANSIENT_HTTP_REGEX.containsMatchIn(msg) || TRANSIENT_PHRASES.any { it in msg }
        }
        return false
    }

    private suspend fun <T> runWithFallback(block: suspend (GenerativeModel) -> T): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primaryModel) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out; failing over to flash-lite", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransient(e)) throw e
            Log.w(TAG, "Primary model transient error; failing over to flash-lite", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackModel) }
    }

    suspend fun generateHybridSermon(
        topic: String,
        mosqueName: String,
        durationMinutes: Int,
        style: SermonStyle,
        audience: Audience,
        outlines: List<OutlineItem>,
        selectedCitations: List<Citation>,
        allCitations: List<Citation>
    ): Result<Sermon> {
        val cleanTopic = topic.trim().ifBlank { "التقوى وإصلاح القلوب" }
        val activeOutlines = outlines.filter { it.selected && it.text.isNotBlank() }
        val chosenCitations = (if (selectedCitations.isNotEmpty()) selectedCitations else allCitations.filter { it.id != "q_ahzab_56" }.take(2))
        val salahAyah = allCitations.firstOrNull { it.id == "q_ahzab_56" }

        val prompt = buildString {
            appendLine("اكتب مسودة خطبة جمعة بالعربية الفصحى المشكّلة حول موضوع: «$cleanTopic».")
            appendLine("المدة المستهدفة: $durationMinutes دقيقة تقريباً.")
            appendLine("الأسلوب: ${style.labelAr} (${style.descriptionAr}).")
            appendLine("الجمهور: ${audience.labelAr}.")
            if (activeOutlines.isNotEmpty()) {
                appendLine("العناصر المطلوب تغطيتها:")
                activeOutlines.forEach { appendLine("- ${it.text}") }
            }
            appendLine("مهم جداً: لا تكتب آيات أو أحاديث حرفياً؛ اترك مجالاً للربط بالشواهد الموثقة التي سيدرجها التطبيق تلقائياً.")
        }

        return try {
            val jsonString = runWithFallback { model ->
                val buffer = StringBuilder()
                model.generateContentStream(prompt).collect { chunk ->
                    buffer.append(chunk.text.orEmpty())
                }
                buffer.toString()
            }

            if (jsonString.isBlank()) {
                return Result.failure(IllegalStateException("لم يُرجِع النموذج نصاً للخطبة."))
            }

            val obj = JSONObject(jsonString)
            val title = obj.optString("title", cleanTopic).ifBlank { cleanTopic }
            val intro = obj.optString("intro")
            val firstProse = obj.optString("firstSermon")
            val note1 = obj.optString("speakerNote1")
            val secondProse = obj.optString("secondSermon")
            val dua = obj.optString("dua")

            val today = HijriCalendarUtils.getToday()
            val firstBlocks = buildList {
                add(aiProseBlock(firstProse))
                chosenCitations.take(2).forEach { add(verifiedCitationBlock(it)) }
                if (note1.isNotBlank()) {
                    add(
                        SermonBlock(
                            kind = BlockKind.SPEAKER_NOTE,
                            text = note1,
                            textPlain = ArabicTextUtils.stripDiacritics(note1),
                            verificationBadge = VerificationStatus.AI_DRAFT,
                            readAloud = false
                        )
                    )
                }
            }
            val secondBlocks = buildList {
                add(aiProseBlock(secondProse))
                chosenCitations.getOrNull(2)?.let { add(verifiedCitationBlock(it)) }
            }
            val conclusionBlocks = buildList {
                add(aiProseBlock("وَصَلُّوا وَسَلِّمُوا عَلَى مَنْ أَمَرَكُمُ اللَّهُ بِالصَّلَاةِ وَالسَّلَامِ عَلَيْهِ:"))
                if (salahAyah != null) add(verifiedCitationBlock(salahAyah))
            }

            val sections = listOf(
                SermonSection(1, SectionType.INTRO, "المقدمة", listOf(aiProseBlock(intro))),
                SermonSection(2, SectionType.FIRST_SERMON, "الخطبة الأولى: $title", firstBlocks),
                SermonSection(3, SectionType.PAUSE, "جلسة الاستراحة", listOf(aiProseBlock("أَقُولُ قَوْلِي هَذَا وَأَسْتَغْفِرُ اللَّهَ العَظِيمَ لِي وَلَكُمْ، فَاسْتَغْفِرُوهُ إِنَّهُ هُوَ الغَفُورُ الرَّحِيمُ."))),
                SermonSection(4, SectionType.SECOND_SERMON, "الخطبة الثانية", secondBlocks),
                SermonSection(5, SectionType.CONCLUSION, "الخاتمة", conclusionBlocks),
                SermonSection(6, SectionType.DUA, "الدعاء", listOf(aiProseBlock(dua)))
            )

            val plain = sections.flatMap { it.blocks }.joinToString(" ") { it.textPlain }
            val now = System.currentTimeMillis()
            val usedCitationIds = (chosenCitations.map { it.id } + listOfNotNull(salahAyah?.id)).distinct()

            Result.success(
                Sermon(
                    id = "ai_sermon_${UUID.randomUUID().toString().take(8)}",
                    title = title,
                    topic = cleanTopic,
                    hijriDate = today.formattedAr,
                    gregorianDate = today.gregorianFormattedAr,
                    mosqueName = mosqueName.trim().ifBlank { "مسجد الحي" },
                    audience = audience,
                    style = style,
                    durationMinutes = durationMinutes,
                    sourceMode = SourceMode.HYBRID_AI,
                    verificationStatus = VerificationStatus.AI_DRAFT,
                    diacriticsEnabled = true,
                    pronunciationAlerts = ArabicTextUtils.detectPronunciationAlerts(plain),
                    sections = sections,
                    citationIds = usedCitationIds,
                    isFavorite = false,
                    syncState = SyncState.LOCAL_ONLY,
                    createdAt = now,
                    updatedAt = now
                )
            )
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "AI sermon generation timed out", e)
            Result.failure(IllegalStateException("انتهت مهلة التوليد الذكي. يمكنك التوليد من القوالب المحلية فوراً."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "AI sermon generation failed", e)
            Result.failure(e)
        }
    }

    private fun aiProseBlock(text: String) = SermonBlock(
        kind = BlockKind.PROSE,
        text = text,
        textPlain = ArabicTextUtils.stripDiacritics(text),
        verificationBadge = VerificationStatus.AI_DRAFT,
        readAloud = true
    )

    private fun verifiedCitationBlock(c: Citation) = SermonBlock(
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
