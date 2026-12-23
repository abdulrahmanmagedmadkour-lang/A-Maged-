package com.example.data.ai

import android.util.Log
import com.example.domain.Sermon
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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.json.JSONObject
import java.io.File

private const val TAG = "AiCoachTranslator"
private const val PRIMARY_TIMEOUT_MS = 28_000L
private const val FALLBACK_TIMEOUT_MS = 32_000L
private const val MAX_AUDIO_BYTES = 18 * 1024 * 1024 // keep safely below 20MB inline limit

data class DeliveryCoachingReport(
    val overallScore: Int,
    val paceFeedback: String,
    val clarityFeedback: String,
    val pausesFeedback: String,
    val toneFeedback: String,
    val strengths: List<String>,
    val improvements: List<String>
)

enum class TargetTranslationLanguage(val code: String, val labelAr: String, val nativeName: String) {
    ENGLISH("en", "الإنجليزية", "English"),
    URDU("ur", "الأردية", "اردو"),
    FRENCH("fr", "الفرنسية", "Français"),
    TURKISH("tr", "التركية", "Türkçe")
}

data class SermonTranslationSummary(
    val language: TargetTranslationLanguage,
    val translatedTitle: String,
    val summary: String,
    val keyTakeaways: List<String>,
    val note: String
)

/**
 * مُدرّب الإلقاء الصوتي + ملخّص ومترجم الخطبة للمساجد متعددة الجنسيات
 * عبر Firebase AI Logic (gemini-4-hydrogen مع تحويل احتياطي تلقائي إلى gemini-3.5-flash-lite).
 */
class FirebaseAiCoachAndTranslator {

    private val coachingSchema = Schema.obj(
        properties = mapOf(
            "overallScore" to Schema.integer(description = "Overall delivery score from 1 to 100"),
            "paceFeedback" to Schema.string(description = "Feedback on speaking speed and rhythm in Arabic"),
            "clarityFeedback" to Schema.string(description = "Feedback on Arabic articulation and clarity in Arabic"),
            "pausesFeedback" to Schema.string(description = "Feedback on breathing pauses and emphasis in Arabic"),
            "toneFeedback" to Schema.string(description = "Feedback on warmth, dignity, and emotional tone in Arabic"),
            "strengths" to Schema.array(items = Schema.string(), description = "2 to 3 key strengths in Arabic"),
            "improvements" to Schema.array(items = Schema.string(), description = "2 to 3 actionable improvements in Arabic")
        )
    )

    private val translationSchema = Schema.obj(
        properties = mapOf(
            "translatedTitle" to Schema.string(description = "Translated khutbah title"),
            "summary" to Schema.string(description = "Clear respectful summary of the khutbah in target language"),
            "keyTakeaways" to Schema.array(items = Schema.string(), description = "3 to 4 practical takeaways in target language"),
            "note" to Schema.string(description = "Brief reminder noting Quran/Hadith are kept as attributed references")
        )
    )

    private fun jsonModel(modelName: String, level: ThinkingLevel, schema: Schema): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = schema
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig { thinkingLevel = level }
            }
        )

    private val primaryCoach by lazy { jsonModel("gemini-4-hydrogen", ThinkingLevel.LOW, coachingSchema) }
    private val fallbackCoach by lazy { jsonModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL, coachingSchema) }

    private val primaryTranslator by lazy { jsonModel("gemini-4-hydrogen", ThinkingLevel.LOW, translationSchema) }
    private val fallbackTranslator by lazy { jsonModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL, translationSchema) }

    private fun isTransient(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val msg = e.message.orEmpty().lowercase()
            if ("app check" in msg || Regex("\\b(?:400|401|403)\\b").containsMatchIn(msg)) return false
            return Regex("\\b(?:429|503|504)\\b").containsMatchIn(msg) ||
                listOf("unavailable", "overloaded", "high demand", "quota", "rate limit", "deadline exceeded").any { it in msg }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary timed out; failing over", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransient(e)) throw e
            Log.w(TAG, "Primary transient failure; failing over", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    suspend fun analyzeRehearsalAudio(
        audioFile: File,
        sermonTitle: String,
        targetMinutes: Int
    ): Result<DeliveryCoachingReport> = withContext(Dispatchers.IO) {
        if (!audioFile.exists()) {
            return@withContext Result.failure(IllegalArgumentException("لم يُعثر على ملف التسجيل الصوتي."))
        }
        val bytes = audioFile.readBytes()
        if (bytes.size > MAX_AUDIO_BYTES) {
            return@withContext Result.failure(IllegalArgumentException("حجم التسجيل أكبر من الحد المسموح للتحليل السحابي (18MB). سجّل مقطعاً أقصر للاختبار."))
        }
        val mime = when {
            audioFile.name.endsWith(".m4a", true) -> "audio/mp4"
            audioFile.name.endsWith(".mp3", true) -> "audio/mpeg"
            else -> "audio/wav"
        }

        val prompt = content {
            inlineData(bytes, mime)
            text(
                "أنت مدرّب خطابة وإلقاء منبري عربي خبير. استمع جيداً إلى تسجيل بروفة الخطبة «$sermonTitle» " +
                    "(المدة المستهدفة للخطبة كاملة: $targetMinutes دقيقة)، وقدّم تقييماً عملياً رقيقاً ومشجّعاً باللغة العربية " +
                    "يشمل: تقييم السرعة، وضوح المخارج، الوقفات التنفسية، النبرة والخشوع، نقاط القوة، وتوصيات للتطوير."
            )
        }

        try {
            val jsonStr = runWithFallback(primaryCoach, fallbackCoach) { model ->
                val buffer = StringBuilder()
                model.generateContentStream(prompt).collect { chunk ->
                    buffer.append(chunk.text.orEmpty())
                }
                buffer.toString()
            }
            val obj = JSONObject(jsonStr)
            Result.success(
                DeliveryCoachingReport(
                    overallScore = obj.optInt("overallScore", 80).coerceIn(1, 100),
                    paceFeedback = obj.optString("paceFeedback"),
                    clarityFeedback = obj.optString("clarityFeedback"),
                    pausesFeedback = obj.optString("pausesFeedback"),
                    toneFeedback = obj.optString("toneFeedback"),
                    strengths = obj.optJSONArray("strengths").toStringList(),
                    improvements = obj.optJSONArray("improvements").toStringList()
                )
            )
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Coach analysis timed out", e)
            Result.failure(IllegalStateException("انتهت مهلة تحليل الصوت. جرّب مقطعاً أقصر (30–90 ثانية)."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Coach analysis failed", e)
            Result.failure(e)
        }
    }

    suspend fun summarizeAndTranslate(
        sermon: Sermon,
        language: TargetTranslationLanguage
    ): Result<SermonTranslationSummary> = withContext(Dispatchers.IO) {
        val bodyPlain = sermon.sections.joinToString("\n") { sec ->
            val lines = sec.blocks.filter { it.readAloud }.joinToString(" ") { b ->
                val ref = b.reference?.let { " [$it]" }.orEmpty()
                "${b.textPlain}$ref"
            }
            "${sec.title}: $lines"
        }.take(7_000)

        val prompt =
            "Provide a dignified, accurate summary and translation of this Arabic Friday khutbah into ${language.nativeName} (${language.code}) " +
                "for non-Arabic-speaking congregants. Keep Quran and Hadith references accurately attributed.\n\nTitle: ${sermon.title}\n\n$bodyPlain"

        try {
            val jsonStr = runWithFallback(primaryTranslator, fallbackTranslator) { model ->
                val buffer = StringBuilder()
                model.generateContentStream(prompt).collect { chunk ->
                    buffer.append(chunk.text.orEmpty())
                }
                buffer.toString()
            }
            val obj = JSONObject(jsonStr)
            Result.success(
                SermonTranslationSummary(
                    language = language,
                    translatedTitle = obj.optString("translatedTitle", sermon.title),
                    summary = obj.optString("summary"),
                    keyTakeaways = obj.optJSONArray("keyTakeaways").toStringList(),
                    note = obj.optString("note")
                )
            )
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Translation timed out", e)
            Result.failure(IllegalStateException("انتهت مهلة الترجمة. يرجى المحاولة مرة أخرى."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Translation failed", e)
            Result.failure(e)
        }
    }

    private fun org.json.JSONArray?.toStringList(): List<String> {
        if (this == null) return emptyList()
        return buildList {
            for (i in 0 until length()) {
                val s = optString(i)
                if (s.isNotBlank()) add(s)
            }
        }
    }
}
