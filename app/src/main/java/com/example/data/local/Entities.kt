package com.example.data.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Fts4
import androidx.room.PrimaryKey

@Entity(tableName = "sermons")
data class SermonEntity(
    @PrimaryKey val id: String,
    val title: String,
    val topic: String,
    val hijriDate: String,
    val gregorianDate: String,
    val mosqueName: String,
    val audienceId: String,
    val styleId: String,
    val durationMinutes: Int,
    val sourceModeId: String,
    val verificationStatusId: String,
    val diacriticsEnabled: Boolean,
    val pronunciationAlertsJson: String,
    val sectionsJson: String,
    val citationIdsJson: String,
    /**
     * فهرس نصي موحّد (دون تشكيل وبأحرف مطبّعة) للبحث السريع عبر FTS4.
     */
    val plainTextIndex: String,
    val isFavorite: Boolean,
    val syncStateId: String,
    val createdAt: Long,
    val updatedAt: Long,
    val lastDeliveredAt: Long?
)

/**
 * جدول البحث الفوري الكامل (Full-Text Search) مرتبط بجدول sermons.
 */
@Fts4(contentEntity = SermonEntity::class)
@Entity(tableName = "sermons_fts")
data class SermonFtsEntity(
    @PrimaryKey @ColumnInfo(name = "rowid") val rowId: Int,
    val title: String,
    val topic: String,
    val mosqueName: String,
    val plainTextIndex: String
)

@Entity(tableName = "citations")
data class CitationEntity(
    @PrimaryKey val id: String,
    val typeId: String,
    val literalText: String,
    val plainTextNormalized: String,
    val plainText: String,
    val reference: String,
    val authenticityGrade: String,
    val topic: String,
    val sourceStatus: String
)

@Entity(tableName = "mosque_logs")
data class MosqueLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val sermonId: String,
    val sermonTitle: String,
    val mosqueName: String,
    val mosqueNormalized: String,
    val deliveredAt: Long,
    val hijriDate: String,
    val reflectionNote: String = ""
)

@Entity(tableName = "audio_recordings")
data class AudioRecordingEntity(
    @PrimaryKey val id: String,
    val sermonId: String,
    val sermonTitle: String,
    val scopeLabel: String,
    val styleId: String,
    val filePath: String,
    val durationSeconds: Int,
    val fileSizeBytes: Long,
    val createdAt: Long,
    val sourceEngine: String
)

@Entity(tableName = "sync_queue")
data class SyncQueueEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val entityType: String,
    val entityId: String,
    val operation: String,
    val createdAt: Long
)
