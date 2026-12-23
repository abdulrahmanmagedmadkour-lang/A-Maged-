package com.example.data.cloud

import android.content.Context
import com.example.R
import com.example.data.local.AppDatabase
import com.example.data.local.MosqueLogEntity
import com.example.data.local.SermonEntity
import com.example.domain.SyncState
import com.example.util.ArabicTextUtils
import com.example.util.SermonJsonCodec
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

data class SyncSummary(
    val uploadedSermons: Int,
    val downloadedSermons: Int,
    val uploadedLogs: Int,
    val downloadedLogs: Int,
    val deletedRemote: Int
)

/**
 * مستودع المزامنة السحابية الثنائية (Room <-> Firestore) مع عزل كامل لكل مستخدم تحت /users/{uid}.
 * يلتزم دائماً باسم قاعدة البيانات المُخصّصة R.string.firestore_database_id ولا يستخدم (default) أبداً.
 */
class FirestoreSyncRepository(
    private val firestore: FirebaseFirestore,
    private val localDb: AppDatabase,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context, localDb: AppDatabase) : this(
        firestore = FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        ),
        localDb = localDb
    )

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("يلزم تسجيل الدخول بحساب Google قبل الوصول إلى المزامنة السحابية.")

    private fun sanitizeId(raw: String): String {
        val cleaned = raw.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(120)
        return cleaned.ifBlank { "item_${System.currentTimeMillis()}" }
    }

    private fun buildPlainIndex(entity: SermonEntity): String {
        val body = SermonJsonCodec.sectionsFromJson(entity.sectionsJson)
            .flatMap { it.blocks }
            .joinToString(" ") { it.textPlain }
        return ArabicTextUtils.normalizeForSearch(
            "${entity.title} ${entity.topic} ${entity.mosqueName} $body"
        )
    }

    /**
     * مراقبة حية لخطب المستخدم على السحابة عبر snapshots() مع معالجة ServerTimestampBehavior.ESTIMATE.
     */
    fun observeCloudSermons(userId: String): Flow<List<CloudSermon>> = flow {
        require(userId.isNotBlank()) { "userId must not be blank" }
        val path = "users/$userId/sermons"
        emitAll(
            firestore.collection("users").document(userId).collection("sermons")
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        CloudSermon::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    /**
     * رفع/تحديث خطبة محلية إلى Firestore مع احترام عدم تعديل createdAt و userId بعد الإنشاء.
     */
    suspend fun upsertSermon(entity: SermonEntity): Result<Unit> = withContext(Dispatchers.IO) {
        val docId = sanitizeId(entity.id)
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/sermons/$docId"
        try {
            val uid = requireUserId()
            val ref = firestore.collection("users").document(uid).collection("sermons").document(docId)
            docPath = ref.path
            val existingSnap = ref.get().await()

            val commonFields = mapOf<String, Any?>(
                "title" to entity.title.trim().ifBlank { "خطبة جمعة" }.take(200),
                "topic" to entity.topic.trim().take(300),
                "hijriDate" to entity.hijriDate.take(100),
                "gregorianDate" to entity.gregorianDate.take(60),
                "mosqueName" to entity.mosqueName.take(150),
                "audienceId" to entity.audienceId.ifBlank { "NEIGHBORHOOD" }.take(60),
                "styleId" to entity.styleId.ifBlank { "SOFT_PREACHING" }.take(60),
                "durationMinutes" to entity.durationMinutes.coerceIn(1, 120).toLong(),
                "sourceModeId" to entity.sourceModeId.ifBlank { "OFFLINE_TEMPLATE" }.take(60),
                "verificationStatusId" to entity.verificationStatusId.ifBlank { "VERIFIED_LOCAL" }.take(60),
                "diacriticsEnabled" to entity.diacriticsEnabled,
                "pronunciationAlertsJson" to entity.pronunciationAlertsJson.take(10_000),
                "sectionsJson" to entity.sectionsJson.take(200_000),
                "citationIdsJson" to entity.citationIdsJson.take(5_000),
                "favorite" to entity.isFavorite,
                "localUpdatedAtMs" to maxOf(0L, entity.updatedAt),
                "lastDeliveredAtMs" to entity.lastDeliveredAt?.takeIf { it >= 0L },
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }

            if (existingSnap.exists()) {
                ref.update(commonFields).await()
            } else {
                val createPayload = HashMap<String, Any>()
                createPayload.putAll(commonFields as Map<String, Any>)
                createPayload["userId"] = uid
                createPayload["createdAt"] = FieldValue.serverTimestamp()
                ref.set(createPayload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteSermon(sermonId: String): Result<Unit> = withContext(Dispatchers.IO) {
        val docId = sanitizeId(sermonId)
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/sermons/$docId"
        try {
            val uid = requireUserId()
            val ref = firestore.collection("users").document(uid).collection("sermons").document(docId)
            docPath = ref.path
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun upsertMosqueLog(log: MosqueLogEntity): Result<Unit> = withContext(Dispatchers.IO) {
        val logDocId = sanitizeId("log_${log.sermonId}_${log.deliveredAt}")
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/mosqueLogs/$logDocId"
        try {
            val uid = requireUserId()
            val ref = firestore.collection("users").document(uid).collection("mosqueLogs").document(logDocId)
            docPath = ref.path
            val existingSnap = ref.get().await()
            if (existingSnap.exists()) {
                ref.update(
                    mapOf(
                        "sermonTitle" to log.sermonTitle.trim().ifBlank { "خطبة جمعة" }.take(200),
                        "mosqueName" to log.mosqueName.trim().ifBlank { "مسجد الحي" }.take(150),
                        "hijriDate" to log.hijriDate.take(100),
                        "reflectionNote" to log.reflectionNote.take(1000),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                ref.set(
                    mapOf(
                        "userId" to uid,
                        "sermonId" to sanitizeId(log.sermonId),
                        "sermonTitle" to log.sermonTitle.trim().ifBlank { "خطبة جمعة" }.take(200),
                        "mosqueName" to log.mosqueName.trim().ifBlank { "مسجد الحي" }.take(150),
                        "deliveredAtMs" to maxOf(0L, log.deliveredAt),
                        "hijriDate" to log.hijriDate.take(100),
                        "reflectionNote" to log.reflectionNote.take(1000),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    /**
     * مزامنة ثنائية كاملة:
     * 1. تفريغ طابور الحذف المعلّق.
     * 2. دمج الخطب المحلية مع السحابية بالأحدث تعديلاً (Last-Write-Wins).
     * 3. دمج سجلات المساجد مع تجنّب التكرار.
     */
    suspend fun syncAll(expectedUserId: String): Result<SyncSummary> = withContext(Dispatchers.IO) {
        val sermonDao = localDb.sermonDao()
        val logDao = localDb.mosqueLogDao()
        val queueDao = localDb.syncQueueDao()

        var uploadedSermons = 0
        var downloadedSermons = 0
        var uploadedLogs = 0
        var downloadedLogs = 0
        var deletedRemote = 0

        try {
            val uid = requireUserId()
            check(uid == expectedUserId) { "تغيّر الحساب المسجّل أثناء المزامنة." }

            // 1. Process pending deletions first
            val pendingQueue = queueDao.getPending()
            for (item in pendingQueue) {
                if (item.entityType == "sermon" && item.operation == "DELETE") {
                    if (deleteSermon(item.entityId).isSuccess) {
                        deletedRemote++
                        queueDao.deleteById(item.id)
                    }
                }
            }

            // 2. Pull remote sermons
            val remoteSermonsSnap = firestore.collection("users").document(uid)
                .collection("sermons").get().await()
            val remoteMap = remoteSermonsSnap.toObjects(
                CloudSermon::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            ).associateBy { it.id }

            val localList = sermonDao.getAll()
            val localMap = localList.associateBy { sanitizeId(it.id) }

            // Push newer local sermons to cloud
            for (local in localList) {
                val safeId = sanitizeId(local.id)
                val remote = remoteMap[safeId]
                if (remote == null || local.updatedAt > remote.localUpdatedAtMs) {
                    val res = upsertSermon(local)
                    if (res.isSuccess) {
                        uploadedSermons++
                        sermonDao.setSyncState(local.id, SyncState.SYNCED.name)
                    }
                }
            }

            // Pull newer remote sermons into local Room
            for ((remoteId, remote) in remoteMap) {
                val local = localMap[remoteId]
                if (local == null || remote.localUpdatedAtMs > local.updatedAt) {
                    val entity = SermonEntity(
                        id = remoteId,
                        title = remote.title,
                        topic = remote.topic,
                        hijriDate = remote.hijriDate,
                        gregorianDate = remote.gregorianDate,
                        mosqueName = remote.mosqueName,
                        audienceId = remote.audienceId,
                        styleId = remote.styleId,
                        durationMinutes = remote.durationMinutes.toInt().coerceIn(1, 120),
                        sourceModeId = remote.sourceModeId,
                        verificationStatusId = remote.verificationStatusId,
                        diacriticsEnabled = remote.diacriticsEnabled,
                        pronunciationAlertsJson = remote.pronunciationAlertsJson,
                        sectionsJson = remote.sectionsJson,
                        citationIdsJson = remote.citationIdsJson,
                        plainTextIndex = "",
                        isFavorite = remote.favorite,
                        syncStateId = SyncState.SYNCED.name,
                        createdAt = remote.createdAt?.toDate()?.time ?: remote.localUpdatedAtMs,
                        updatedAt = remote.localUpdatedAtMs,
                        lastDeliveredAt = remote.lastDeliveredAtMs
                    )
                    sermonDao.insert(entity.copy(plainTextIndex = buildPlainIndex(entity)))
                    downloadedSermons++
                }
            }

            // 3. Sync mosque delivery logs
            val remoteLogsSnap = firestore.collection("users").document(uid)
                .collection("mosqueLogs").get().await()
            val remoteLogs = remoteLogsSnap.toObjects(
                CloudMosqueLog::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            )
            val remoteLogKeys = remoteLogs.map { "${it.sermonId}_${it.deliveredAtMs}" }.toSet()

            val localLogs = logDao.getAll()
            val localLogKeys = localLogs.map { "${sanitizeId(it.sermonId)}_${it.deliveredAt}" }.toSet()

            for (log in localLogs) {
                val key = "${sanitizeId(log.sermonId)}_${log.deliveredAt}"
                if (key !in remoteLogKeys) {
                    if (upsertMosqueLog(log).isSuccess) uploadedLogs++
                }
            }

            for (remoteLog in remoteLogs) {
                val key = "${remoteLog.sermonId}_${remoteLog.deliveredAtMs}"
                if (key !in localLogKeys) {
                    logDao.insert(
                        MosqueLogEntity(
                            sermonId = remoteLog.sermonId,
                            sermonTitle = remoteLog.sermonTitle,
                            mosqueName = remoteLog.mosqueName,
                            mosqueNormalized = ArabicTextUtils.normalizeForSearch(remoteLog.mosqueName),
                            deliveredAt = remoteLog.deliveredAtMs,
                            hijriDate = remoteLog.hijriDate,
                            reflectionNote = remoteLog.reflectionNote
                        )
                    )
                    downloadedLogs++
                }
            }

            // Clear remaining processed queue items
            queueDao.clearAll()

            Result.success(
                SyncSummary(
                    uploadedSermons = uploadedSermons,
                    downloadedSermons = downloadedSermons,
                    uploadedLogs = uploadedLogs,
                    downloadedLogs = downloadedLogs,
                    deletedRemote = deletedRemote
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "users/$expectedUserId")
            Result.failure(e)
        }
    }
}
