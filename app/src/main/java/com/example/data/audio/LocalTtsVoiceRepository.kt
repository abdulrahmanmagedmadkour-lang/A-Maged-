package com.example.data.audio

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.media.MediaMetadataRetriever
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import androidx.core.content.FileProvider
import com.example.domain.BlockKind
import com.example.domain.SavedAudioRecording
import com.example.domain.SectionType
import com.example.domain.Sermon
import com.example.domain.VoiceDeliveryStyle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.util.Locale
import java.util.UUID
import kotlin.coroutines.resume

/**
 * واجهة موحّدة لتوليد الصوت للخطب.
 * عند تفعيل Firebase AI Logic مستقبلاً يمكن ربط مزوّد Gemini TTS سحابياً عبر نفس الواجهة
 * دون تغيير طبقة العرض (UI) ودون وضع أي مفاتيح API داخل APK.
 */
interface AiVoiceRepository {
    val isCloudAiEnabled: Boolean
    val noticeBannerAr: String

    suspend fun synthesizeToAudioFile(
        sermon: Sermon,
        style: VoiceDeliveryStyle,
        customRate: Float,
        customPitch: Float,
        useDiacritics: Boolean,
        sectionFilter: SectionType?
    ): Result<SavedAudioRecording>

    fun speakPreview(
        text: String,
        style: VoiceDeliveryStyle,
        rate: Float,
        pitch: Float,
        onStart: () -> Unit,
        onDone: () -> Unit,
        onError: (String) -> Unit
    )

    fun stopSpeaking()
    fun release()
}

/**
 * التنفيذ المحلي 100% أوفلاين باستخدام محرك النطق المدمج بأندرويد (Android TextToSpeech)
 * مع تصدير حقيقي لملف صوتي WAV قابل للاستماع والمشاركة والحفظ في التنزيلات.
 */
class LocalTtsVoiceRepository(private val context: Context) : AiVoiceRepository {

    override val isCloudAiEnabled: Boolean = false
    override val noticeBannerAr: String =
        "توليد الصوت السحابي بالذكاء الاصطناعي (Gemini TTS) يتطلب تفعيل Firebase. يعمل التطبيق حالياً بالمحرك الصوتي المحلي المدمج بالجهاز (أوفلاين) مع حفظ ملف WAV حقيقي."

    @Volatile
    private var tts: TextToSpeech? = null
    @Volatile
    private var isInitialized = false
    @Volatile
    private var arabicReady = false

    private suspend fun ensureTtsReady(): Pair<TextToSpeech?, String?> = suspendCancellableCoroutine { cont ->
        val existing = tts
        if (existing != null && isInitialized) {
            if (!arabicReady) {
                cont.resume(null to "حزمة الصوت العربية غير مثبّتة على محرك النطق بالجهاز. يمكنك تنزيلها من إعدادات النظام (تحويل النص إلى كلام).")
            } else {
                cont.resume(existing to null)
            }
            return@suspendCancellableCoroutine
        }

        var resumed = false
        val engine = TextToSpeech(context.applicationContext) { status ->
            if (resumed) return@TextToSpeech
            resumed = true
            if (status == TextToSpeech.SUCCESS) {
                val created = tts
                if (created != null) {
                    val arLocale = Locale("ar")
                    val langRes = created.setLanguage(arLocale)
                    val arMissing = langRes == TextToSpeech.LANG_MISSING_DATA ||
                        langRes == TextToSpeech.LANG_NOT_SUPPORTED
                    isInitialized = true
                    arabicReady = !arMissing
                    if (arMissing) {
                        cont.resume(null to "حزمة اللغة العربية غير متوفرة حالياً في محرك تحويل النص إلى كلام على الجهاز.")
                    } else {
                        cont.resume(created to null)
                    }
                } else {
                    cont.resume(null to "تعذّر تهيئة محرك النطق بالجهاز.")
                }
            } else {
                isInitialized = false
                arabicReady = false
                cont.resume(null to "محرك النطق المدمج غير متاح على هذا الجهاز.")
            }
        }
        tts = engine
    }

    override suspend fun synthesizeToAudioFile(
        sermon: Sermon,
        style: VoiceDeliveryStyle,
        customRate: Float,
        customPitch: Float,
        useDiacritics: Boolean,
        sectionFilter: SectionType?
    ): Result<SavedAudioRecording> = withContext(Dispatchers.IO) {
        val (engine, err) = ensureTtsReady()
        if (engine == null) {
            return@withContext Result.failure(IllegalStateException(err ?: "محرك الصوت غير جاهز."))
        }

        val textToSpeak = buildSpokenText(sermon, useDiacritics, sectionFilter)
        if (textToSpeak.isBlank()) {
            return@withContext Result.failure(IllegalArgumentException("لا يوجد نص قابل للقراءة في القسم المحدد."))
        }

        val dir = File(context.filesDir, "audio_exports").apply { mkdirs() }
        val recId = "aud_${UUID.randomUUID().toString().take(8)}"
        val outFile = File(dir, "$recId.wav")

        engine.setSpeechRate(customRate.coerceIn(0.65f, 1.5f))
        engine.setPitch(customPitch.coerceIn(0.75f, 1.35f))

        // تقطيع النص الآمن إذا تجاوز الحد الأقصى لمحرك TTS (~3900 حرف)
        val safeText = if (textToSpeak.length > 3800) textToSpeak.take(3800) else textToSpeak

        val synthResult = suspendCancellableCoroutine { cont ->
            var done = false
            engine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                override fun onStart(utteranceId: String?) {}
                override fun onDone(utteranceId: String?) {
                    if (utteranceId == recId && !done) {
                        done = true
                        cont.resume(Result.success(Unit))
                    }
                }
                @Deprecated("Deprecated in Java")
                override fun onError(utteranceId: String?) {
                    if (utteranceId == recId && !done) {
                        done = true
                        cont.resume(Result.failure(RuntimeException("فشل توليد الملف الصوتي من محرك الجهاز.")))
                    }
                }
                override fun onError(utteranceId: String?, errorCode: Int) {
                    if (utteranceId == recId && !done) {
                        done = true
                        cont.resume(Result.failure(RuntimeException("تعذّر توليد الملف الصوتي (رمز: $errorCode).")))
                    }
                }
            })

            val queued = engine.synthesizeToFile(safeText, null, outFile, recId)
            if (queued != TextToSpeech.SUCCESS && !done) {
                done = true
                cont.resume(Result.failure(RuntimeException("تعذّر بدء تسجيل الصوت على هذا الجهاز.")))
            }
        }

        if (synthResult.isFailure) {
            outFile.delete()
            return@withContext Result.failure(synthResult.exceptionOrNull() ?: RuntimeException("خطأ غير متوقع."))
        }

        val durationSec = readWavDurationSeconds(outFile, safeText, customRate)
        val scopeLabel = sectionFilter?.labelAr ?: "الخطبة كاملة"
        Result.success(
            SavedAudioRecording(
                id = recId,
                sermonId = sermon.id,
                sermonTitle = sermon.title,
                scopeLabel = scopeLabel,
                style = style,
                filePath = outFile.absolutePath,
                durationSeconds = durationSec,
                fileSizeBytes = outFile.length(),
                createdAt = System.currentTimeMillis(),
                sourceEngine = "LOCAL_TTS"
            )
        )
    }

    override fun speakPreview(
        text: String,
        style: VoiceDeliveryStyle,
        rate: Float,
        pitch: Float,
        onStart: () -> Unit,
        onDone: () -> Unit,
        onError: (String) -> Unit
    ) {
        val cleanText = text.trim()
        if (cleanText.isEmpty()) {
            onError("لا يوجد نص لقراءته.")
            return
        }
        val current = tts
        if (current != null && isInitialized) {
            if (!arabicReady) {
                onError("حزمة الصوت العربية غير مثبّتة في إعدادات تحويل النص إلى كلام بالجهاز.")
                return
            }
            speakInternal(current, cleanText, rate, pitch, onStart, onDone, onError)
        } else {
            tts = TextToSpeech(context.applicationContext) { status ->
                if (status == TextToSpeech.SUCCESS) {
                    val created = tts ?: return@TextToSpeech
                    val res = created.setLanguage(Locale("ar"))
                    isInitialized = true
                    arabicReady = res != TextToSpeech.LANG_MISSING_DATA && res != TextToSpeech.LANG_NOT_SUPPORTED
                    if (arabicReady) {
                        speakInternal(created, cleanText, rate, pitch, onStart, onDone, onError)
                    } else {
                        onError("حزمة الصوت العربية غير مثبّتة في إعدادات الجهاز (تحويل النص إلى كلام).")
                    }
                } else {
                    onError("محرك النطق المدمج غير متوفر على هذا الجهاز.")
                }
            }
        }
    }

    private fun speakInternal(
        engine: TextToSpeech,
        text: String,
        rate: Float,
        pitch: Float,
        onStart: () -> Unit,
        onDone: () -> Unit,
        onError: (String) -> Unit
    ) {
        val uttId = "preview_${System.currentTimeMillis()}"
        engine.setSpeechRate(rate.coerceIn(0.65f, 1.5f))
        engine.setPitch(pitch.coerceIn(0.75f, 1.35f))
        engine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) {
                if (utteranceId == uttId) onStart()
            }
            override fun onDone(utteranceId: String?) {
                if (utteranceId == uttId) onDone()
            }
            @Deprecated("Deprecated in Java")
            override fun onError(utteranceId: String?) {
                if (utteranceId == uttId) onError("تعذّر تشغيل القراءة الصوتية.")
            }
        })
        engine.speak(text.take(3500), TextToSpeech.QUEUE_FLUSH, null, uttId)
    }

    override fun stopSpeaking() {
        runCatching { tts?.stop() }
    }

    override fun release() {
        runCatching {
            tts?.stop()
            tts?.shutdown()
        }
        tts = null
        isInitialized = false
    }

    private fun readWavDurationSeconds(file: File, fallbackText: String, rate: Float): Int {
        runCatching {
            val mmr = MediaMetadataRetriever()
            mmr.setDataSource(file.absolutePath)
            val ms = mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull()
            mmr.release()
            if (ms != null && ms > 0) return maxOf(1, (ms / 1000L).toInt())
        }
        val words = fallbackText.split(Regex("\\s+")).count { it.isNotBlank() }
        return maxOf(2, (words / (2.0f * rate)).toInt())
    }

    companion object {
        /**
         * يبني النص المنطوق فقط (يستبعد ملاحظات الخطيب الهامشية دائماً!).
         */
        fun buildSpokenText(
            sermon: Sermon,
            useDiacritics: Boolean,
            sectionFilter: SectionType?
        ): String = buildString {
            val sections = if (sectionFilter == null) sermon.sections else sermon.sections.filter { it.type == sectionFilter }
            sections.forEach { sec ->
                sec.blocks.forEach { block ->
                    if (!block.readAloud || block.kind == BlockKind.SPEAKER_NOTE) return@forEach
                    val body = if (useDiacritics) block.text else block.textPlain
                    when (block.kind) {
                        BlockKind.QURAN -> append("قال الله تعالى: ").append(body).append(". ")
                        BlockKind.HADITH -> append("قال النبي صلى الله عليه وسلم: ").append(body).append(". ")
                        BlockKind.PROSE -> append(body).append(". ")
                        BlockKind.SPEAKER_NOTE -> Unit
                    }
                }
                append(" ")
            }
        }.trim()

        fun shareAudioFile(context: Context, recording: SavedAudioRecording): Result<Unit> = runCatching {
            val file = File(recording.filePath)
            require(file.exists()) { "الملف الصوتي غير موجود." }
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "audio/wav"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, "${recording.sermonTitle} (${recording.style.labelAr})")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(intent, "مشاركة أو حفظ تسجيل الخطبة"))
        }

        fun saveToDownloads(context: Context, recording: SavedAudioRecording): Result<String> = runCatching {
            val source = File(recording.filePath)
            require(source.exists()) { "الملف الصوتي غير موجود." }
            val fileName = "khatib_${recording.id}_${recording.style.id}.wav"
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = ContentValues().apply {
                    put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
                    put(MediaStore.MediaColumns.MIME_TYPE, "audio/wav")
                    put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS + "/AlKhatib")
                }
                val uri = context.contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                    ?: throw IllegalStateException("تعذّر إنشاء الملف في مجلد التنزيلات.")
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    FileInputStream(source).use { inp -> inp.copyTo(out) }
                } ?: throw IllegalStateException("تعذّر الكتابة إلى مجلد التنزيلات.")
                "حُفظ في Downloads/AlKhatib/$fileName"
            } else {
                shareAudioFile(context, recording).getOrThrow()
                "افتح قائمة المشاركة لحفظ الملف الصوتي."
            }
        }
    }
}
