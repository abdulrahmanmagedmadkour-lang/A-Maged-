package com.example.data.ai

import android.util.Log
import com.example.data.local.QuizQuestion
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.json.JSONArray
import java.util.UUID

private const val TAG = "AiQuizAndMentor"
private const val PRIMARY_TIMEOUT_MS = 24_000L
private const val FALLBACK_TIMEOUT_MS = 28_000L

data class MentorChatMessage(
    val id: String = UUID.randomUUID().toString(),
    val role: String, // "user" or "assistant"
    val text: String,
    val timestampMs: Long = System.currentTimeMillis()
)

/**
 * محرك الذكاء الاصطناعي للمسابقة الإسلامية ومساعد الخطيب الذكي (Gemini عبر Firebase AI Logic)
 * يعمل على gemini-4-hydrogen (LOW) مع تحويل احتياطي تلقائي إلى gemini-3.5-flash-lite (MINIMAL).
 */
class FirebaseAiQuizAndMentor {

    private val quizListSchema = Schema.array(
        items = Schema.obj(
            properties = mapOf(
                "question" to Schema.string(description = "Clear verified Islamic question in Arabic"),
                "options" to Schema.array(items = Schema.string(), description = "Exactly 4 Arabic answer choices"),
                "correctIndex" to Schema.integer(description = "0-based index of the correct option (0..3)"),
                "explanation" to Schema.string(description = "Brief accurate explanation in Arabic"),
                "category" to Schema.string(description = "Category like قرآن, حديث, سيرة, فقه, خطابة"),
                "difficulty" to Schema.integer(description = "1=easy, 2=medium, 3=hard")
            )
        )
    )

    private val primaryQuizModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = quizListSchema
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig { thinkingLevel = ThinkingLevel.LOW }
            }
        )
    }

    private val fallbackQuizModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = quizListSchema
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig { thinkingLevel = ThinkingLevel.MINIMAL }
            }
        )
    }

    private val primaryTextModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = generationConfig {
                maxOutputTokens = 2048
                thinkingConfig = thinkingConfig { thinkingLevel = ThinkingLevel.LOW }
            }
        )
    }

    private val fallbackTextModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = generationConfig {
                maxOutputTokens = 2048
                thinkingConfig = thinkingConfig { thinkingLevel = ThinkingLevel.MINIMAL }
            }
        )
    }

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

    suspend fun generateFreshQuizSession(count: Int = 15): Result<List<QuizQuestion>> =
        withContext(Dispatchers.IO) {
            val prompt = """
                أنشئ بالضبط $count سؤالاً إسلامياً موثوقاً وصحيحاً علمياً باللغة العربية لمسابقة «من سيربح المليون الإسلامية».
                وزّع الصعوبة بالتدريج: أول ثلث سهل (difficulty=1)، الثاني متوسط (difficulty=2)، والأخير متقدم (difficulty=3).
                نوّع بين: القرآن الكريم، السيرة النبوية، الصحابة، الفقه، وفن الخطابة والبلاغة.
                لكل سؤال 4 اختيارات مختلفة، ورقم الإجابة الصحيحة correctIndex بين 0 و 3، مع شرح مختصر دقيق.
            """.trimIndent()
            try {
                val raw = runWithFallback(primaryQuizModel, fallbackQuizModel) { model ->
                    val sb = StringBuilder()
                    model.generateContentStream(prompt).collect { sb.append(it.text.orEmpty()) }
                    sb.toString()
                }
                val arr = JSONArray(raw)
                val list = buildList {
                    for (i in 0 until arr.length()) {
                        val obj = arr.optJSONObject(i) ?: continue
                        val qText = obj.optString("question").trim()
                        val optArr = obj.optJSONArray("options") ?: continue
                        val opts = (0 until optArr.length()).mapNotNull {
                            optArr.optString(it).trim().takeIf { s -> s.isNotBlank() }
                        }
                        if (qText.isBlank() || opts.size != 4) continue
                        val correctIdx = obj.optInt("correctIndex", 0).coerceIn(0, 3)
                        add(
                            QuizQuestion(
                                id = "ai_${System.currentTimeMillis()}_$i",
                                question = qText,
                                options = opts,
                                correctIndex = correctIdx,
                                explanation = obj.optString("explanation").trim(),
                                category = obj.optString("category", "إسلاميات").trim(),
                                difficulty = obj.optInt("difficulty", 1).coerceIn(1, 3)
                            )
                        )
                    }
                }.sortedBy { it.difficulty }
                if (list.size < 5) {
                    Result.failure(IllegalStateException("لم يُعِد الذكاء الاصطناعي عدداً كافياً من الأسئلة."))
                } else {
                    Result.success(list)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Failed generating AI quiz", e)
                Result.failure(e)
            }
        }

    suspend fun askLifelineHint(question: QuizQuestion): Result<String> =
        withContext(Dispatchers.IO) {
            val prompt = """
                أنت مساعد عالم لطيف في مسابقة إسلامية.
                قدّم تلميحاً ذكياً وموجزاً (جملة أو جملتين بالعربية) يساعد المتسابق على استنتاج الإجابة الصحيحة دون التصريح بها حرفياً مباشرةً.
                السؤال: ${question.question}
                الخيارات: ${question.options.joinToString(" | ")}
            """.trimIndent()
            try {
                val reply = runWithFallback(primaryTextModel, fallbackTextModel) { model ->
                    val sb = StringBuilder()
                    model.generateContentStream(prompt).collect { sb.append(it.text.orEmpty()) }
                    sb.toString().trim()
                }
                Result.success(reply.ifBlank { "تذكّر السياق التاريخي والقرآني للمسألة وستصل للإجابة الصحيحة بإذن الله." })
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Lifeline hint failed", e)
                Result.failure(e)
            }
        }

    suspend fun askKhatibMentor(
        history: List<MentorChatMessage>,
        userMessage: String
    ): Result<String> = withContext(Dispatchers.IO) {
        val recentHistory = history.takeLast(8).joinToString("\n") {
            val who = if (it.role == "user") "الخطيب الشاب" else "المرشد"
            "$who: ${it.text}"
        }
        val prompt = """
            أنت «المرشد المنبري» — أستاذ خطابة وإمامة مسلم حكيم ورحيم، مهمتك دعم وتدريب الشيوخ الشباب وطلبة العلم الجدد على طريق الخطابة والدعوة بثقة وأدب رفيع.
            أسلوبك: دافئ ومشجّع، عملي ومباشر، مرتّب بنقاط واضحة، باللغة العربية الفصحى السهلة المشرقة.
            قواعد الأمانة العلمية: لا تختلق آيات أو أحاديث أبداً؛ إن أوردت شاهداً فليكن صحيحاً ومشهوراً واذكر مصدره التقريبي، أو قل "يُراجع تخريجه".
            
            سجل المحادثة السابق:
            $recentHistory
            
            سؤال الخطيب الشاب الآن:
            $userMessage
            
            أجب بإرشاد عملي واضح ومُلهم.
        """.trimIndent()
        try {
            val reply = runWithFallback(primaryTextModel, fallbackTextModel) { model ->
                val sb = StringBuilder()
                model.generateContentStream(prompt).collect { sb.append(it.text.orEmpty()) }
                sb.toString().trim()
            }
            if (reply.isBlank()) {
                Result.failure(IllegalStateException("لم يصل رد واضح، حاول إعادة صياغة سؤالك."))
            } else {
                Result.success(reply)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Khatib mentor failed", e)
            Result.failure(e)
        }
    }
}
