package com.example.data.audio

import android.content.Context
import android.media.MediaMetadataRetriever
import android.media.MediaRecorder
import android.os.Build
import com.example.domain.SavedAudioRecording
import com.example.domain.Sermon
import com.example.domain.VoiceDeliveryStyle
import java.io.File
import java.util.UUID

/**
 * مسجّل بروفة الخطيب الشخصي (MediaRecorder AAC/M4A) يعمل 100% دون إنترنت.
 * يتيح للخطيب تسجيل نفسه واختبار إلقائه ثم الاستماع أو التحليل بالذكاء الاصطناعي.
 */
class SelfVoiceRecorder(private val context: Context) {
    private var recorder: MediaRecorder? = null
    private var activeFile: File? = null
    private var startedAtMillis: Long = 0L

    fun startRecording(): Result<File> = runCatching {
        stopSilently()
        val dir = File(context.filesDir, "audio_exports").apply { mkdirs() }
        val file = File(dir, "rec_${UUID.randomUUID().toString().take(8)}.m4a")

        val mr = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            MediaRecorder(context)
        } else {
            @Suppress("DEPRECATION")
            MediaRecorder()
        }

        mr.apply {
            setAudioSource(MediaRecorder.AudioSource.MIC)
            setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            setAudioSamplingRate(22_050)
            setAudioEncodingBitRate(64_000)
            setOutputFile(file.absolutePath)
            prepare()
            start()
        }
        recorder = mr
        activeFile = file
        startedAtMillis = System.currentTimeMillis()
        file
    }

    fun pauseRecording(): Boolean = runCatching {
        recorder?.pause()
        true
    }.getOrDefault(false)

    fun resumeRecording(): Boolean = runCatching {
        recorder?.resume()
        true
    }.getOrDefault(false)

    /**
     * يقرأ شدة الصوت اللحظية (0f..1f) لرسم موجة الصوت الحية أثناء تسجيل البروفة.
     */
    fun getNormalizedAmplitude(): Float = runCatching {
        val raw = recorder?.maxAmplitude ?: 0
        (raw / 32767f).coerceIn(0.05f, 1f)
    }.getOrDefault(0.05f)

    fun stopAndSave(sermon: Sermon, style: VoiceDeliveryStyle): Result<SavedAudioRecording> = runCatching {
        val mr = recorder ?: throw IllegalStateException("لا يوجد تسجيل نشط.")
        val file = activeFile ?: throw IllegalStateException("لم يُعثر على ملف التسجيل.")
        mr.stop()
        mr.release()
        recorder = null

        val durationSec = readDurationSeconds(file)
        activeFile = null

        SavedAudioRecording(
            id = "self_${UUID.randomUUID().toString().take(8)}",
            sermonId = sermon.id,
            sermonTitle = sermon.title,
            scopeLabel = "تسجيل شخصي (بروفة)",
            style = style,
            filePath = file.absolutePath,
            durationSeconds = durationSec,
            fileSizeBytes = file.length(),
            createdAt = System.currentTimeMillis(),
            sourceEngine = "USER_MIC"
        )
    }

    fun stopSilently() {
        runCatching {
            recorder?.stop()
        }
        runCatching {
            recorder?.release()
        }
        recorder = null
        activeFile = null
    }

    private fun readDurationSeconds(file: File): Int {
        runCatching {
            val mmr = MediaMetadataRetriever()
            mmr.setDataSource(file.absolutePath)
            val ms = mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull()
            mmr.release()
            if (ms != null && ms > 0) return maxOf(1, (ms / 1000L).toInt())
        }
        val elapsed = ((System.currentTimeMillis() - startedAtMillis) / 1000L).toInt()
        return maxOf(1, elapsed)
    }
}
