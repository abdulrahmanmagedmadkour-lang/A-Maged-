package com.example.data.cloud

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

/**
 * نماذج Firestore المتوافقة 1:1 مع firebase-blueprint.json و firestore.rules.
 * - تستخدم @DocumentId دون إدراج "id" داخل خريطة الكتابة.
 * - تتجنّب البادئة "is" في حقول Boolean لمنع تعارض CustomClassMapper.
 * - جميع الطوابع الزمنية قابلة للـ null وتُكتب عبر FieldValue.serverTimestamp().
 */
@Keep
@IgnoreExtraProperties
data class CloudSermon(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val topic: String = "",
    val hijriDate: String = "",
    val gregorianDate: String = "",
    val mosqueName: String = "",
    val audienceId: String = "NEIGHBORHOOD",
    val styleId: String = "SOFT_PREACHING",
    val durationMinutes: Long = 15L,
    val sourceModeId: String = "OFFLINE_TEMPLATE",
    val verificationStatusId: String = "VERIFIED_LOCAL",
    val diacriticsEnabled: Boolean = true,
    val pronunciationAlertsJson: String = "[]",
    val sectionsJson: String = "[]",
    val citationIdsJson: String = "[]",
    val favorite: Boolean = false,
    val localUpdatedAtMs: Long = 0L,
    val lastDeliveredAtMs: Long? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CloudMosqueLog(
    @DocumentId val id: String = "",
    val userId: String = "",
    val sermonId: String = "",
    val sermonTitle: String = "",
    val mosqueName: String = "",
    val deliveredAtMs: Long = 0L,
    val hijriDate: String = "",
    val reflectionNote: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)
