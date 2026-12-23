package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface SermonDao {
    @Query("SELECT * FROM sermons ORDER BY updatedAt DESC")
    fun observeAll(): Flow<List<SermonEntity>>

    @Query("SELECT * FROM sermons WHERE id = :id LIMIT 1")
    fun observeById(id: String): Flow<SermonEntity?>

    @Query("SELECT * FROM sermons WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): SermonEntity?

    @Query("SELECT * FROM sermons ORDER BY updatedAt DESC")
    suspend fun getAll(): List<SermonEntity>

    /**
     * بحث فوري FTS4 في العنوان والموضوع واسم المسجد وكامل متن الخطبة.
     */
    @Query(
        """
        SELECT sermons.* FROM sermons
        INNER JOIN sermons_fts ON sermons.rowid = sermons_fts.rowid
        WHERE sermons_fts MATCH :ftsQuery
        ORDER BY sermons.updatedAt DESC
        """
    )
    fun searchFts(ftsQuery: String): Flow<List<SermonEntity>>

    @Query("SELECT COUNT(*) FROM sermons")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: SermonEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(entities: List<SermonEntity>)

    @Update
    suspend fun update(entity: SermonEntity)

    @Query("DELETE FROM sermons WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("UPDATE sermons SET isFavorite = :favorite, updatedAt = :updatedAt WHERE id = :id")
    suspend fun setFavorite(id: String, favorite: Boolean, updatedAt: Long)

    @Query("UPDATE sermons SET diacriticsEnabled = :enabled WHERE id = :id")
    suspend fun setDiacritics(id: String, enabled: Boolean)

    @Query("UPDATE sermons SET mosqueName = :mosqueName, lastDeliveredAt = :deliveredAt, updatedAt = :deliveredAt WHERE id = :id")
    suspend fun markDelivered(id: String, mosqueName: String, deliveredAt: Long)

    @Query("UPDATE sermons SET syncStateId = :syncStateId WHERE id = :id")
    suspend fun setSyncState(id: String, syncStateId: String)
}

@Dao
interface CitationDao {
    @Query("SELECT * FROM citations ORDER BY typeId DESC, reference ASC")
    fun observeAll(): Flow<List<CitationEntity>>

    @Query("SELECT * FROM citations")
    suspend fun getAll(): List<CitationEntity>

    @Query("SELECT COUNT(*) FROM citations")
    suspend fun count(): Int

    @Query(
        """
        SELECT * FROM citations
        WHERE plainTextNormalized LIKE '%' || :query || '%'
           OR topic LIKE '%' || :query || '%'
           OR reference LIKE '%' || :query || '%'
        ORDER BY typeId DESC, reference ASC
        """
    )
    fun search(query: String): Flow<List<CitationEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(entities: List<CitationEntity>)
}

@Dao
interface MosqueLogDao {
    @Query("SELECT * FROM mosque_logs ORDER BY deliveredAt DESC")
    fun observeAll(): Flow<List<MosqueLogEntity>>

    @Query(
        """
        SELECT * FROM mosque_logs
        WHERE mosqueNormalized = :mosqueNormalized
          AND deliveredAt >= :sinceMillis
        ORDER BY deliveredAt DESC
        """
    )
    suspend fun getRecentLogsForMosque(mosqueNormalized: String, sinceMillis: Long): List<MosqueLogEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(log: MosqueLogEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(logs: List<MosqueLogEntity>)

    @Query("SELECT * FROM mosque_logs ORDER BY deliveredAt DESC")
    suspend fun getAll(): List<MosqueLogEntity>
}

@Dao
interface AudioRecordingDao {
    @Query("SELECT * FROM audio_recordings ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<AudioRecordingEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: AudioRecordingEntity)

    @Query("DELETE FROM audio_recordings WHERE id = :id")
    suspend fun deleteById(id: String)
}

@Dao
interface SyncQueueDao {
    @Query("SELECT COUNT(*) FROM sync_queue")
    fun observePendingCount(): Flow<Int>

    @Query("SELECT * FROM sync_queue ORDER BY createdAt ASC")
    suspend fun getPending(): List<SyncQueueEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun enqueue(item: SyncQueueEntity)

    @Query("DELETE FROM sync_queue WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM sync_queue")
    suspend fun clearAll()
}
