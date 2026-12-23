package com.example.data.audio

import android.content.Context
import android.media.MediaMetadataRetriever
import android.util.Log
import com.example.domain.SavedAudioRecording
import com.example.domain.SectionType
import com.example.domain.Sermon
import com.example.domain.VoiceDeliveryStyle
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.InlineDataPart
import com.google.firebase.ai.type.PublicPreviewAPI
import com.google.firebase.ai.type.ResponseModality
import com.google.firebase.ai.type.SpeechConfig
import com.google.firebase.ai.type.Voice
import com.google.firebase.ai.type.generationConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.UUID

private const val TAG = "FirebaseAiVoice"
private const val TTS_MODEL_NAME = "gemini-3.1-flash-tts-preview"
private const val CHUNK_TIMEOUT_MS = 50_000L
private const val MAX_CHUNK_CHARS = 1_350

/**
 * مولّد الصوت السحابي عبر Firebase AI Logic (نموذج gemini-3.1-flash-tts-preview).
 * يدعم تقطيع الخطب الطويلة (15–20 دقيقة) إلى مقاطع متوازنة ودمجها تلقائياً في ملف WAV واحد متّصل.
 */
class FirebaseAiVoiceRepository(
    private val context: Context
) {
    private fun voiceNameFor(style: VoiceDeliveryStyle): String = when (style) {
        VoiceDeliveryStyle.SOFT_GENTLE -> "Charon"
        VoiceDeliveryStyle.FORMAL_ELOQUENT -> "Orus"
        VoiceDeliveryStyle.CALM_ANALYTICAL -> "Puck"
        VoiceDeliveryStyle.ENERGETIC_PULPIT -> "Fenrir"
    }

    private fun deliveryDirectionFor(style: VoiceDeliveryStyle): String = when (style) {
        VoiceDeliveryStyle.SOFT_GENTLE ->
            "اقرأ النص العربي التالي بصوت خطيب جمعة رقيق مؤثّر وخاشع، بنبرة دافئة هادئة ووقفات تأملية لطيفة عند الفواصل والآيات والأحاديث، دون قراءة أي تعليمات:"
        VoiceDeliveryStyle.FORMAL_ELOQUENT ->
            "اقرأ النص العربي التالي بأسلوب فصيح رصين وقور ومخارج حروف واضحة ومتزنة على نهج كبار خطباء المنابر، دون قراءة أي تعليمات:"
        VoiceDeliveryStyle.CALM_ANALYTICAL ->
            "اقرأ النص العربي التالي بأسلوب هادئ تحليلي واضح ومرتب، بإيقاع متوسط مريح للمستمع في مسجد جامعي، دون قراءة أي تعليمات:"
        VoiceDeliveryStyle.ENERGETIC_PULPIT ->
            "اقرأ النص العربي التالي بأسلوب جهوري منبري حماسي متزن ومؤثّر يبعث الهمة والوقار، دون قراءة أي تعليمات:"
    }

    @OptIn(PublicPreviewAPI::class)
    private fun createTtsModel(style: VoiceDeliveryStyle): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = TTS_MODEL_NAME,
            generationConfig = generationConfig {
                responseModalities = listOf(ResponseModality.AUDIO)
                speechConfig = SpeechConfig(
                    voice = Voice(voiceNameFor(style))
                )
            }
        )

    suspend fun synthesizeWithGemini(
        sermon: Sermon,
        style: VoiceDeliveryStyle,
        useDiacritics: Boolean,
        sectionFilter: SectionType?,
        onProgress: (current: Int, total: Int) -> Unit = { _, _ -> }
    ): Result<SavedAudioRecording> = withContext(Dispatchers.IO) {
        val spokenText = LocalTtsVoiceRepository.buildSpokenText(sermon, useDiacritics, sectionFilter)
        if (spokenText.isBlank()) {
            return@withContext Result.failure(IllegalArgumentException("لا يوجد نص قابل للقراءة في القسم المحدد."))
        }

        val chunks = splitIntoArabicChunks(spokenText, MAX_CHUNK_CHARS)
        val model = createTtsModel(style)
        val pcmBuffer = ByteArrayOutputStream()
        var targetSampleRate = 24_000
        val pauseSamples = ByteArray((targetSampleRate * 2 * 0.45).toInt()) // 450ms silence between chunks

        try {
            chunks.forEachIndexed { index, chunkText ->
                onProgress(index + 1, chunks.size)
                val prompt = "${deliveryDirectionFor(style)}\n\n$chunkText"
                val response = withTimeout(CHUNK_TIMEOUT_MS) {
                    model.generateContent(prompt)
                }

                val audioPart = response.candidates
                    .flatMap { it.content.parts }
                    .filterIsInstance<InlineDataPart>()
                    .firstOrNull { it.mimeType.startsWith("audio/", ignoreCase = true) }

                if (audioPart == null || audioPart.inlineData.isEmpty()) {
                    throw IllegalStateException("لم يُرجِع النموذج صوتاً للجزء ${index + 1}.")
                }

                val mime = audioPart.mimeType.lowercase()
                val raw = audioPart.inlineData
                if (mime.contains("l16") || mime.contains("pcm")) {
                    if (index == 0) targetSampleRate = parseSampleRate(mime, 24_000)
                    pcmBuffer.write(raw)
                } else if (mime.contains("wav") && raw.size > 44) {
                    if (index == 0) targetSampleRate = readWavSampleRate(raw, 24_000)
                    // تجاهل ترويسة WAV لدمج العينات المتتالية بسلاسة
                    val dataStart = findWavDataOffset(raw)
                    pcmBuffer.write(raw, dataStart, raw.size - dataStart)
                } else {
                    // Fallback: write directly if non-PCM single chunk
                    if (chunks.size == 1) {
                        val dir = File(context.filesDir, "audio_exports").apply { mkdirs() }
                        val recId = "ai_aud_${UUID.randomUUID().toString().take(8)}"
                        val ext = if (mime.contains("mp3") || mime.contains("mpeg")) "mp3" else "m4a"
                        val outFile = File(dir, "$recId.$ext")
                        FileOutputStream(outFile).use { it.write(raw) }
                        return@withContext Result.success(
                            SavedAudioRecording(
                                id = recId,
                                sermonId = sermon.id,
                                sermonTitle = sermon.title,
                                scopeLabel = sectionFilter?.labelAr ?: "الخطبة كاملة",
                                style = style,
                                filePath = outFile.absolutePath,
                                durationSeconds = readAudioDurationSeconds(outFile, spokenText),
                                fileSizeBytes = outFile.length(),
                                createdAt = System.currentTimeMillis(),
                                sourceEngine = "GEMINI_TTS"
                            )
                        )
                    }
                    pcmBuffer.write(raw)
                }

                if (index < chunks.lastIndex) {
                    pcmBuffer.write(pauseSamples)
                }
            }

            val mergedWav = wrapPcm16MonoAsWav(pcmBuffer.toByteArray(), targetSampleRate)
            val dir = File(context.filesDir, "audio_exports").apply { mkdirs() }
            val recId = "ai_aud_${UUID.randomUUID().toString().take(8)}"
            val outFile = File(dir, "$recId.wav")
            FileOutputStream(outFile).use { it.write(mergedWav) }

            val scopeBase = sectionFilter?.labelAr ?: "الخطبة كاملة"
            val scopeLabel = if (chunks.size > 1) "$scopeBase (${chunks.size} مقاطع)" else scopeBase

            Result.success(
                SavedAudioRecording(
                    id = recId,
                    sermonId = sermon.id,
                    sermonTitle = sermon.title,
                    scopeLabel = scopeLabel,
                    style = style,
                    filePath = outFile.absolutePath,
                    durationSeconds = readAudioDurationSeconds(outFile, spokenText),
                    fileSizeBytes = outFile.length(),
                    createdAt = System.currentTimeMillis(),
                    sourceEngine = "GEMINI_TTS"
                )
            )
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Gemini TTS timed out", e)
            Result.failure(IllegalStateException("انتهت مهلة توليد أحد مقاطع الصوت؛ جرّب قسماً أقصر أو وضع الجهاز الأوفلاين."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Gemini TTS failed", e)
            Result.failure(e)
        }
    }

    /**
     * يقطّع النص العربي عند نهايات الجمل أو الفواصل حفاظاً على انسيابية القراءة.
     */
    private fun splitIntoArabicChunks(text: String, maxChars: Int): List<String> {
        if (text.length <= maxChars) return listOf(text)
        val sentences = text.split(Regex("(?<=[.؟!؛:])\\s+"))
        val chunks = mutableListOf<String>()
        val current = StringBuilder()
        sentences.forEach { s ->
            if (current.isNotEmpty() && current.length + s.length + 1 > maxChars) {
                chunks.add(current.toString().trim())
                current.clear()
            }
            if (s.length > maxChars) {
                // safety split on spaces for very long sentence
                s.split(" ").forEach { w ->
                    if (current.isNotEmpty() && current.length + w.length + 1 > maxChars) {
                        chunks.add(current.toString().trim())
                        current.clear()
                    }
                    if (current.isNotEmpty()) current.append(' ')
                    current.append(w)
                }
            } else {
                if (current.isNotEmpty()) current.append(' ')
                current.append(s)
            }
        }
        if (current.isNotBlank()) chunks.add(current.toString().trim())
        return chunks.ifEmpty { listOf(text.take(maxChars)) }
    }

    private fun parseSampleRate(mimeType: String, defaultRate: Int): Int {
        val match = Regex("rate=(\\d+)").find(mimeType)
        return match?.groupValues?.getOrNull(1)?.toIntOrNull()?.coerceIn(8_000, 48_000) ?: defaultRate
    }

    private fun readWavSampleRate(bytes: ByteArray, defaultRate: Int): Int =
        if (bytes.size >= 28) {
            ByteBuffer.wrap(bytes, 24, 4).order(ByteOrder.LITTLE_ENDIAN).int.coerceIn(8_000, 48_000)
        } else defaultRate

    private fun findWavDataOffset(bytes: ByteArray): Int {
        for (i in 12 until minOf(bytes.size - 8, 128)) {
            if (bytes[i] == 'd'.code.toByte() &&
                bytes[i + 1] == 'a'.code.toByte() &&
                bytes[i + 2] == 't'.code.toByte() &&
                bytes[i + 3] == 'a'.code.toByte()
            ) {
                return i + 8
            }
        }
        return 44
    }

    private fun wrapPcm16MonoAsWav(pcmData: ByteArray, sampleRate: Int): ByteArray {
        val numChannels = 1
        val bitsPerSample = 16
        val byteRate = sampleRate * numChannels * bitsPerSample / 8
        val blockAlign = numChannels * bitsPerSample / 8
        val dataSize = pcmData.size
        val chunkSize = 36 + dataSize

        val header = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN).apply {
            put("RIFF".toByteArray(Charsets.US_ASCII))
            putInt(chunkSize)
            put("WAVE".toByteArray(Charsets.US_ASCII))
            put("fmt ".toByteArray(Charsets.US_ASCII))
            putInt(16)
            putShort(1.toShort())
            putShort(numChannels.toShort())
            putInt(sampleRate)
            putInt(byteRate)
            putShort(blockAlign.toShort())
            putShort(bitsPerSample.toShort())
            put("data".toByteArray(Charsets.US_ASCII))
            putInt(dataSize)
        }.array()

        return ByteArrayOutputStream(header.size + dataSize).apply {
            write(header)
            write(pcmData)
        }.toByteArray()
    }

    private fun readAudioDurationSeconds(file: File, fallbackText: String): Int {
        runCatching {
            val mmr = MediaMetadataRetriever()
            mmr.setDataSource(file.absolutePath)
            val ms = mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull()
            mmr.release()
            if (ms != null && ms > 0) return maxOf(1, (ms / 1000L).toInt())
        }
        val words = fallbackText.split(Regex("\\s+")).count { it.isNotBlank() }
        return maxOf(2, (words / 2.0f).toInt())
    }
}
