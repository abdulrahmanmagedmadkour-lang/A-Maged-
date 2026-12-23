package com.example.data

import com.example.data.local.AppDatabase
import com.example.data.local.AudioRecordingEntity
import com.example.data.local.CitationEntity
import com.example.data.local.MosqueLogEntity
import com.example.data.local.SeedData
import com.example.data.local.SeedData.toEntity
import com.example.data.local.SermonEntity
import com.example.data.local.SyncQueueEntity
import com.example.domain.Audience
import com.example.domain.Citation
import com.example.domain.CitationType
import com.example.domain.MosqueDeliveryLog
import com.example.domain.RepeatAlert
import com.example.domain.SavedAudioRecording
import com.example.domain.Sermon
import com.example.domain.SermonStyle
import com.example.domain.SourceMode
import com.example.domain.SyncState
import com.example.domain.VerificationStatus
import com.example.domain.VoiceDeliveryStyle
import com.example.util.ArabicTextUtils
import com.example.util.HijriCalendarUtils
import com.example.util.SermonJsonCodec
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

/**
 * مستودع البيانات المحلي (Offline-first Repository).
 * يفصل طبقة UI/ViewModel عن Room ويدير البحث الفوري FTS وتنبيهات التكرار وطابور المزامنة.
 */
class KhatibRepository(private val db: AppDatabase) {

    private val sermonDao = db.sermonDao()
    private val citationDao = db.citationDao()
    private val mosqueLogDao = db.mosqueLogDao()
    private val audioDao = db.audioRecordingDao()
    private val syncQueueDao = db.syncQueueDao()

    suspend fun ensureSeeded() = withContext(Dispatchers.IO) {
        if (citationDao.count() == 0) {
            val citations = SeedData.initialCitations()
            citationDao.insertAll(citations.map { it.toEntity() })
        }
        if (sermonDao.count() == 0) {
            val citations = citationDao.getAll().map { it.toDomain() }
            val sermons = SeedData.initialSermons(citations)
            sermonDao.insertAll(sermons.map { it.toEntity() })
            mosqueLogDao.insertAll(SeedData.initialLogs(sermons))
        }
    }

    fun observeAllSermons(): Flow<List<Sermon>> =
        sermonDao.observeAll().map { list -> list.map { it.toDomain() } }

    fun observeSermonById(id: String): Flow<Sermon?> =
        sermonDao.observeById(id).map { it?.toDomain() }

    fun searchSermonsFts(rawQuery: String): Flow<List<Sermon>> {
        val fts = ArabicTextUtils.buildFtsQuery(rawQuery)
        return if (fts.isEmpty()) {
            observeAllSermons()
        } else {
            sermonDao.searchFts(fts).map { list -> list.map { it.toDomain() } }
        }
    }

    fun observeCitations(rawQuery: String): Flow<List<Citation>> {
        val normalized = ArabicTextUtils.normalizeForSearch(rawQuery)
        return if (normalized.isEmpty()) {
            citationDao.observeAll().map { list -> list.map { it.toDomain() } }
        } else {
            citationDao.search(normalized).map { list -> list.map { it.toDomain() } }
        }
    }

    fun observeMosqueLogs(): Flow<List<MosqueDeliveryLog>> =
        mosqueLogDao.observeAll().map { list -> list.map { it.toDomain() } }

    fun observePendingSyncCount(): Flow<Int> = syncQueueDao.observePendingCount()

    fun observeAudioRecordings(): Flow<List<SavedAudioRecording>> =
        audioDao.observeAll().map { list -> list.map { it.toDomain() } }

    suspend fun saveAudioRecording(recording: SavedAudioRecording) = withContext(Dispatchers.IO) {
        audioDao.insert(
            AudioRecordingEntity(
                id = recording.id,
                sermonId = recording.sermonId,
                sermonTitle = recording.sermonTitle,
                scopeLabel = recording.scopeLabel,
                styleId = recording.style.id,
                filePath = recording.filePath,
                durationSeconds = recording.durationSeconds,
                fileSizeBytes = recording.fileSizeBytes,
                createdAt = recording.createdAt,
                sourceEngine = recording.sourceEngine
            )
        )
    }

    suspend fun deleteAudioRecording(recording: SavedAudioRecording) = withContext(Dispatchers.IO) {
        audioDao.deleteById(recording.id)
        runCatching { java.io.File(recording.filePath).delete() }
    }

    suspend fun saveSermon(sermon: Sermon) = withContext(Dispatchers.IO) {
        sermonDao.insert(sermon.toEntity())
        syncQueueDao.enqueue(
            SyncQueueEntity(
                entityType = "sermon",
                entityId = sermon.id,
                operation = "UPSERT",
                createdAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun deleteSermon(id: String) = withContext(Dispatchers.IO) {
        sermonDao.deleteById(id)
        syncQueueDao.enqueue(
            SyncQueueEntity(
                entityType = "sermon",
                entityId = id,
                operation = "DELETE",
                createdAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun toggleFavorite(id: String, current: Boolean) = withContext(Dispatchers.IO) {
        sermonDao.setFavorite(id, !current, System.currentTimeMillis())
    }

    suspend fun setDiacriticsEnabled(id: String, enabled: Boolean) = withContext(Dispatchers.IO) {
        sermonDao.setDiacritics(id, enabled)
    }

    suspend fun logDelivery(
        sermonId: String,
        sermonTitle: String,
        mosqueName: String,
        reflectionNote: String = ""
    ) =
        withContext(Dispatchers.IO) {
            val cleanMosque = mosqueName.trim().ifBlank { "مسجد الحي" }
            val now = System.currentTimeMillis()
            val hijri = HijriCalendarUtils.getToday(now).formattedAr
            sermonDao.markDelivered(sermonId, cleanMosque, now)
            mosqueLogDao.insert(
                MosqueLogEntity(
                    sermonId = sermonId,
                    sermonTitle = sermonTitle,
                    mosqueName = cleanMosque,
                    mosqueNormalized = ArabicTextUtils.normalizeForSearch(cleanMosque),
                    deliveredAt = now,
                    hijriDate = hijri,
                    reflectionNote = reflectionNote.trim()
                )
            )
            syncQueueDao.enqueue(
                SyncQueueEntity(
                    entityType = "mosque_log",
                    entityId = sermonId,
                    operation = "DELIVERED",
                    createdAt = now
                )
            )
        }

    /**
     * يتحقق محلياً إن كان نفس الموضوع أو الخطبة أُلقي في نفس المسجد خلال آخر 90 يوماً.
     */
    suspend fun checkRepeatAlert(topicOrTitle: String, mosqueName: String): RepeatAlert? =
        withContext(Dispatchers.IO) {
            val normMosque = ArabicTextUtils.normalizeForSearch(mosqueName)
            val normQuery = ArabicTextUtils.normalizeForSearch(topicOrTitle)
            if (normMosque.isBlank() || normQuery.length < 3) return@withContext null

            val ninetyDaysAgo = System.currentTimeMillis() - (90L * 24L * 60L * 60L * 1000L)
            val logs = mosqueLogDao.getRecentLogsForMosque(normMosque, ninetyDaysAgo)
            val queryTokens = normQuery.split(Regex("\\s+")).filter { it.length >= 3 }.toSet()
            val match = logs.firstOrNull { log ->
                val logNorm = ArabicTextUtils.normalizeForSearch(log.sermonTitle)
                val logTokens = logNorm.split(Regex("\\s+")).filter { it.length >= 3 }.toSet()
                val overlap = queryTokens.intersect(logTokens).size
                overlap >= 1 || logNorm.contains(normQuery) || normQuery.contains(logNorm)
            } ?: return@withContext null

            RepeatAlert(
                sermonTitle = match.sermonTitle,
                mosqueName = match.mosqueName,
                daysAgo = ArabicTextUtils.daysBetween(match.deliveredAt),
                hijriDate = match.hijriDate
            )
        }

    private fun SermonEntity.toDomain(): Sermon = Sermon(
        id = id,
        title = title,
        topic = topic,
        hijriDate = hijriDate,
        gregorianDate = gregorianDate,
        mosqueName = mosqueName,
        audience = Audience.fromId(audienceId),
        style = SermonStyle.fromId(styleId),
        durationMinutes = durationMinutes,
        sourceMode = SourceMode.fromId(sourceModeId),
        verificationStatus = VerificationStatus.fromId(verificationStatusId),
        diacriticsEnabled = diacriticsEnabled,
        pronunciationAlerts = SermonJsonCodec.alertsFromJson(pronunciationAlertsJson),
        sections = SermonJsonCodec.sectionsFromJson(sectionsJson),
        citationIds = SermonJsonCodec.stringListFromJson(citationIdsJson),
        isFavorite = isFavorite,
        syncState = SyncState.fromId(syncStateId),
        createdAt = createdAt,
        updatedAt = updatedAt,
        lastDeliveredAt = lastDeliveredAt
    )

    private fun CitationEntity.toDomain(): Citation = Citation(
        id = id,
        type = CitationType.fromId(typeId),
        literalText = literalText,
        plainText = plainText,
        reference = reference,
        authenticityGrade = authenticityGrade,
        topic = topic,
        sourceStatus = sourceStatus
    )

    private fun MosqueLogEntity.toDomain(): MosqueDeliveryLog = MosqueDeliveryLog(
        id = id,
        sermonId = sermonId,
        sermonTitle = sermonTitle,
        mosqueName = mosqueName,
        deliveredAt = deliveredAt,
        hijriDate = hijriDate,
        reflectionNote = reflectionNote
    )

    private fun AudioRecordingEntity.toDomain(): SavedAudioRecording = SavedAudioRecording(
        id = id,
        sermonId = sermonId,
        sermonTitle = sermonTitle,
        scopeLabel = scopeLabel,
        style = VoiceDeliveryStyle.fromId(styleId),
        filePath = filePath,
        durationSeconds = durationSeconds,
        fileSizeBytes = fileSizeBytes,
        createdAt = createdAt,
        sourceEngine = sourceEngine
    )
}
