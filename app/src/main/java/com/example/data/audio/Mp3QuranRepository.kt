package com.example.data.audio

import android.content.Context
import android.util.Log
import com.example.data.local.QuranMushafData
import com.example.data.local.SurahIndexEntry
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL

private const val TAG = "Mp3QuranRepository"
private const val RECITERS_API_URL = "https://mp3quran.net/api/v3/reciters?language=ar"
private const val CACHE_FILENAME = "mp3quran_reciters_cache.json"

data class MoshafInfo(
    val id: Int,
    val name: String,
    val server: String,
    val surahIds: List<Int>,
    val surahTotal: Int
) {
    val isMujawwad: Boolean
        get() = name.contains("مجود") || name.contains("مجوداً")

    fun surahUrl(surahId: Int): String {
        val base = server.trimEnd('/')
        return "$base/%03d.mp3".format(surahId)
    }
}

data class ReciterInfo(
    val id: Int,
    val name: String,
    val moshafs: List<MoshafInfo>
) {
    val hasMujawwad: Boolean get() = moshafs.any { it.isMujawwad }
}

data class DownloadedSurahInfo(
    val reciterId: Int,
    val moshafId: Int,
    val surahId: Int,
    val file: File,
    val sizeBytes: Long
)

/**
 * مستودع حقيقي لجلب قرّاء القرآن الكريم وتحميل التلاوات MP3 من منصة mp3quran.net الرسمية
 * مع دعم كامل للتخزين المحلي وتشغيل السور المحمّلة دون إنترنت.
 */
class Mp3QuranRepository(context: Context) {

    private val appContext = context.applicationContext
    private val cacheFile = File(appContext.filesDir, CACHE_FILENAME)
    private val downloadsRoot = File(appContext.filesDir, "quran_recitations").apply { mkdirs() }

    private val pinnedKeywords = listOf(
        "مصطفى إسماعيل" to 0,
        "مصطفى اسماعيل" to 0,
        "محمود خليل الحصري" to 1,
        "الحصري" to 1,
        "محمد صديق المنشاوي" to 2,
        "المنشاوي" to 2,
        "عبدالباسط عبدالصمد" to 3,
        "عبد الباسط" to 3,
        "محمود علي البنا" to 4,
        "محمد رفعت" to 5,
        "الطبلاوي" to 6,
        "مشاري العفاسي" to 7,
        "ماهر المعيقلي" to 8,
        "عبدالرحمن السديس" to 9,
        "سعود الشريم" to 10,
        "ياسر الدوسري" to 11,
        "ناصر القطامي" to 12,
        "أحمد العجمي" to 13
    )

    suspend fun fetchReciters(forceRefresh: Boolean = false): Result<List<ReciterInfo>> =
        withContext(Dispatchers.IO) {
            try {
                val jsonText = if (!forceRefresh && cacheFile.exists() && cacheFile.length() > 500) {
                    cacheFile.readText(Charsets.UTF_8)
                } else {
                    val fetched = httpGet(RECITERS_API_URL)
                    if (fetched.isNotBlank()) {
                        cacheFile.writeText(fetched, Charsets.UTF_8)
                    }
                    fetched
                }
                val parsed = parseReciters(jsonText)
                if (parsed.isEmpty()) {
                    Result.failure(IllegalStateException("تعذّر قراءة قائمة القرّاء من الخادم."))
                } else {
                    Result.success(sortWithPinned(parsed))
                }
            } catch (e: Exception) {
                Log.w(TAG, "Fetch reciters failed, trying cache fallback", e)
                if (cacheFile.exists() && cacheFile.length() > 500) {
                    runCatching { sortWithPinned(parseReciters(cacheFile.readText(Charsets.UTF_8))) }
                        .fold(
                            onSuccess = { if (it.isNotEmpty()) Result.success(it) else Result.failure(e) },
                            onFailure = { Result.failure(e) }
                        )
                } else {
                    Result.failure(e)
                }
            }
        }

    fun localSurahFile(reciterId: Int, moshafId: Int, surahId: Int): File {
        val dir = File(downloadsRoot, "${reciterId}_${moshafId}")
        return File(dir, "%03d.mp3".format(surahId))
    }

    fun isSurahDownloaded(reciterId: Int, moshafId: Int, surahId: Int): Boolean {
        val f = localSurahFile(reciterId, moshafId, surahId)
        return f.exists() && f.length() > 10_000L
    }

    fun downloadedSurahIds(reciterId: Int, moshafId: Int): Set<Int> {
        val dir = File(downloadsRoot, "${reciterId}_${moshafId}")
        if (!dir.exists()) return emptySet()
        return dir.listFiles()
            ?.filter { it.isFile && it.name.endsWith(".mp3") && it.length() > 10_000L }
            ?.mapNotNull { it.nameWithoutExtension.toIntOrNull() }
            ?.toSet()
            ?: emptySet()
    }

    fun listAllDownloaded(reciters: List<ReciterInfo>): List<DownloadedSurahInfo> {
        val result = mutableListOf<DownloadedSurahInfo>()
        downloadsRoot.listFiles()?.forEach { folder ->
            if (!folder.isDirectory) return@forEach
            val parts = folder.name.split("_")
            val rId = parts.getOrNull(0)?.toIntOrNull() ?: return@forEach
            val mId = parts.getOrNull(1)?.toIntOrNull() ?: return@forEach
            folder.listFiles()?.forEach { file ->
                val sId = file.nameWithoutExtension.toIntOrNull() ?: return@forEach
                if (file.extension.equals("mp3", ignoreCase = true) && file.length() > 10_000L) {
                    result.add(DownloadedSurahInfo(rId, mId, sId, file, file.length()))
                }
            }
        }
        return result.sortedWith(compareBy({ it.reciterId }, { it.moshafId }, { it.surahId }))
    }

    fun deleteDownloadedSurah(reciterId: Int, moshafId: Int, surahId: Int): Boolean {
        val f = localSurahFile(reciterId, moshafId, surahId)
        return if (f.exists()) f.delete() else false
    }

    suspend fun downloadSurah(
        reciterId: Int,
        moshaf: MoshafInfo,
        surahId: Int,
        onProgress: (Float) -> Unit
    ): Result<File> = withContext(Dispatchers.IO) {
        val target = localSurahFile(reciterId, moshaf.id, surahId)
        target.parentFile?.mkdirs()
        val tempFile = File(target.parentFile, "${target.name}.part")
        var connection: HttpURLConnection? = null
        try {
            val url = URL(moshaf.surahUrl(surahId))
            connection = (url.openConnection() as HttpURLConnection).apply {
                connectTimeout = 15_000
                readTimeout = 40_000
                instanceFollowRedirects = true
                setRequestProperty("User-Agent", "AlKhatibAlThaki/1.0 Android")
            }
            connection.connect()
            if (connection.responseCode !in 200..299) {
                return@withContext Result.failure(
                    IllegalStateException("فشل التحميل (${connection.responseCode})")
                )
            }
            val total = connection.contentLengthLong
            var downloaded = 0L
            var lastReport = 0L
            connection.inputStream.use { input ->
                FileOutputStream(tempFile).use { output ->
                    val buffer = ByteArray(16 * 1024)
                    while (true) {
                        val read = input.read(buffer)
                        if (read == -1) break
                        output.write(buffer, 0, read)
                        downloaded += read
                        val now = System.currentTimeMillis()
                        if (now - lastReport >= 120L && total > 0L) {
                            lastReport = now
                            onProgress((downloaded.toFloat() / total.toFloat()).coerceIn(0f, 1f))
                        }
                    }
                    output.flush()
                }
            }
            if (tempFile.length() < 10_000L) {
                tempFile.delete()
                return@withContext Result.failure(IllegalStateException("الملف المحمّل غير مكتمل."))
            }
            if (target.exists()) target.delete()
            tempFile.renameTo(target)
            onProgress(1f)
            Result.success(target)
        } catch (e: Exception) {
            tempFile.delete()
            Log.e(TAG, "Download failed for reciter=$reciterId surah=$surahId", e)
            Result.failure(e)
        } finally {
            connection?.disconnect()
        }
    }

    fun surahEntry(surahId: Int): SurahIndexEntry? =
        QuranMushafData.surahs.find { it.number == surahId }

    fun totalStorageBytes(): Long {
        if (!downloadsRoot.exists()) return 0L
        return downloadsRoot.walkTopDown()
            .filter { it.isFile && it.name.endsWith(".mp3") }
            .sumOf { it.length() }
    }

    private fun httpGet(urlString: String): String {
        val conn = (URL(urlString).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 15_000
            readTimeout = 20_000
            setRequestProperty("Accept", "application/json")
            setRequestProperty("User-Agent", "AlKhatibAlThaki/1.0 Android")
        }
        try {
            if (conn.responseCode !in 200..299) {
                throw IllegalStateException("خطأ في الاتصال بالخادم (${conn.responseCode})")
            }
            return conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
        } finally {
            conn.disconnect()
        }
    }

    private fun parseReciters(jsonText: String): List<ReciterInfo> {
        val root = JSONObject(jsonText)
        val arr = root.optJSONArray("reciters") ?: return emptyList()
        return buildList {
            for (i in 0 until arr.length()) {
                val rObj = arr.optJSONObject(i) ?: continue
                val id = rObj.optInt("id", -1)
                val name = rObj.optString("name").trim()
                if (id < 0 || name.isBlank()) continue
                val mArr = rObj.optJSONArray("moshaf") ?: continue
                val moshafs = buildList {
                    for (j in 0 until mArr.length()) {
                        val mObj = mArr.optJSONObject(j) ?: continue
                        val mId = mObj.optInt("id", j)
                        val mName = mObj.optString("name").trim()
                        val server = mObj.optString("server").trim()
                        if (server.isBlank()) continue
                        val surahIds = mObj.optString("surah_list")
                            .split(",")
                            .mapNotNull { it.trim().toIntOrNull() }
                            .filter { it in 1..114 }
                            .sorted()
                        if (surahIds.isEmpty()) continue
                        add(
                            MoshafInfo(
                                id = mId,
                                name = mName.ifBlank { "مصحف مرتل" },
                                server = server,
                                surahIds = surahIds,
                                surahTotal = mObj.optInt("surah_total", surahIds.size)
                            )
                        )
                    }
                }
                if (moshafs.isNotEmpty()) {
                    // Put Mujawwad editions first inside each reciter (especially Mustafa Ismail)
                    add(ReciterInfo(id, name, moshafs.sortedByDescending { it.isMujawwad }))
                }
            }
        }
    }

    private fun sortWithPinned(reciters: List<ReciterInfo>): List<ReciterInfo> {
        return reciters.sortedWith(
            compareBy(
                { reciter ->
                    val normalized = normalizeArabic(reciter.name)
                    pinnedKeywords.firstOrNull { (kw, _) ->
                        normalized.contains(normalizeArabic(kw))
                    }?.second ?: 99
                },
                { !it.hasMujawwad },
                { it.name }
            )
        )
    }

    private fun normalizeArabic(text: String): String = text
        .replace('أ', 'ا')
        .replace('إ', 'ا')
        .replace('آ', 'ا')
        .replace('ة', 'ه')
        .replace('ى', 'ي')
        .replace(Regex("[\\u064B-\\u065F\\u0670]"), "")
        .trim()
}
