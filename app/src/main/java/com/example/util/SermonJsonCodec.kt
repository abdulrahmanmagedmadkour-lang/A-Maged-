package com.example.util

import com.example.domain.Audience
import com.example.domain.BlockKind
import com.example.domain.Citation
import com.example.domain.PronunciationAlert
import com.example.domain.SectionType
import com.example.domain.Sermon
import com.example.domain.SermonBlock
import com.example.domain.SermonSection
import com.example.domain.SermonStyle
import com.example.domain.SourceMode
import com.example.domain.SyncState
import com.example.domain.VerificationStatus
import org.json.JSONArray
import org.json.JSONObject

/**
 * ترميز وفك ترميز الخطبة وفق JSON Schema الموحد للتطبيق
 * مع حفظ وسوم التحقق والملاحظات الهامشية وحالة المصدر (Local / AI).
 */
object SermonJsonCodec {

    fun sectionsToJson(sections: List<SermonSection>): String {
        val arr = JSONArray()
        sections.forEach { sec ->
            val obj = JSONObject()
            obj.put("order", sec.order)
            obj.put("type", sec.type.id)
            obj.put("title", sec.title)
            val blocksArr = JSONArray()
            sec.blocks.forEach { b ->
                val bObj = JSONObject()
                bObj.put("kind", b.kind.id)
                bObj.put("text", b.text)
                bObj.put("textPlain", b.textPlain)
                if (b.citationId != null) bObj.put("citationId", b.citationId)
                if (b.reference != null) bObj.put("reference", b.reference)
                if (b.authenticityGrade != null) bObj.put("authenticityGrade", b.authenticityGrade)
                bObj.put("verificationBadge", b.verificationBadge.id)
                bObj.put("readAloud", b.readAloud)
                blocksArr.put(bObj)
            }
            obj.put("blocks", blocksArr)
            arr.put(obj)
        }
        return arr.toString()
    }

    fun sectionsFromJson(json: String): List<SermonSection> {
        val arr = runCatching { JSONArray(json) }.getOrNull() ?: return emptyList()
        val result = mutableListOf<SermonSection>()
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            val blocksArr = obj.optJSONArray("blocks") ?: JSONArray()
            val blocks = mutableListOf<SermonBlock>()
            for (j in 0 until blocksArr.length()) {
                val bObj = blocksArr.optJSONObject(j) ?: continue
                val kind = BlockKind.fromId(bObj.optString("kind", BlockKind.PROSE.id))
                val text = bObj.optString("text")
                blocks.add(
                    SermonBlock(
                        kind = kind,
                        text = text,
                        textPlain = bObj.optString("textPlain", ArabicTextUtils.stripDiacritics(text)),
                        citationId = bObj.optString("citationId").takeIf { it.isNotBlank() },
                        reference = bObj.optString("reference").takeIf { it.isNotBlank() },
                        authenticityGrade = bObj.optString("authenticityGrade").takeIf { it.isNotBlank() },
                        verificationBadge = VerificationStatus.fromId(bObj.optString("verificationBadge", VerificationStatus.VERIFIED_LOCAL.id)),
                        readAloud = bObj.optBoolean("readAloud", kind != BlockKind.SPEAKER_NOTE)
                    )
                )
            }
            result.add(
                SermonSection(
                    order = obj.optInt("order", i + 1),
                    type = SectionType.fromId(obj.optString("type", SectionType.FIRST_SERMON.id)),
                    title = obj.optString("title"),
                    blocks = blocks
                )
            )
        }
        return result.sortedBy { it.order }
    }

    fun alertsToJson(alerts: List<PronunciationAlert>): String {
        val arr = JSONArray()
        alerts.forEach {
            arr.put(JSONObject().put("word", it.word).put("hint", it.hint))
        }
        return arr.toString()
    }

    fun alertsFromJson(json: String): List<PronunciationAlert> {
        val arr = runCatching { JSONArray(json) }.getOrNull() ?: return emptyList()
        return buildList {
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                add(PronunciationAlert(o.optString("word"), o.optString("hint")))
            }
        }
    }

    fun stringListToJson(list: List<String>): String = JSONArray(list).toString()

    fun stringListFromJson(json: String): List<String> {
        val arr = runCatching { JSONArray(json) }.getOrNull() ?: return emptyList()
        return buildList {
            for (i in 0 until arr.length()) {
                val v = arr.optString(i)
                if (v.isNotBlank()) add(v)
            }
        }
    }

    /**
     * يصدّر الخطبة كاملة بصيغة JSON القياسية الموثّقة للتطبيق.
     */
    fun exportFullSermonJson(sermon: Sermon, citations: List<Citation>): String {
        val root = JSONObject()
        root.put("schemaVersion", "1.0")
        root.put("id", sermon.id)
        root.put("title", sermon.title)
        root.put("topic", sermon.topic)
        root.put("hijriDate", sermon.hijriDate)
        root.put("gregorianDate", sermon.gregorianDate)
        root.put("mosqueName", sermon.mosqueName)
        root.put("audience", sermon.audience.id)
        root.put("style", sermon.style.id)
        root.put("durationMinutes", sermon.durationMinutes)
        root.put("sourceMode", sermon.sourceMode.id)
        root.put("verificationStatus", sermon.verificationStatus.id)
        root.put("diacriticsEnabled", sermon.diacriticsEnabled)
        root.put("syncState", sermon.syncState.id)
        root.put("pronunciationAlerts", JSONArray(alertsToJson(sermon.pronunciationAlerts)))
        root.put("sections", JSONArray(sectionsToJson(sermon.sections)))

        val citArr = JSONArray()
        citations.filter { sermon.citationIds.contains(it.id) }.forEach { c ->
            citArr.put(
                JSONObject()
                    .put("id", c.id)
                    .put("type", c.type.id)
                    .put("literalText", c.literalText)
                    .put("reference", c.reference)
                    .put("authenticityGrade", c.authenticityGrade)
                    .put("sourceStatus", c.sourceStatus)
            )
        }
        root.put("citations", citArr)
        return root.toString(2)
    }

    /**
     * يبني نصاً عادياً مرتباً للمشاركة أو النسخ.
     */
    fun exportPlainText(sermon: Sermon, showDiacritics: Boolean, includeNotes: Boolean): String = buildString {
        appendLine(sermon.title)
        appendLine("${sermon.hijriDate} | ${sermon.gregorianDate}")
        if (sermon.mosqueName.isNotBlank()) appendLine("المسجد: ${sermon.mosqueName}")
        appendLine("الحالة: ${sermon.verificationStatus.labelAr} (${sermon.sourceMode.labelAr})")
        appendLine("────────────────────────")
        sermon.sections.forEach { sec ->
            appendLine()
            appendLine("【 ${sec.title} 】")
            sec.blocks.forEach { b ->
                if (b.kind == BlockKind.SPEAKER_NOTE && !includeNotes) return@forEach
                val body = if (showDiacritics) b.text else b.textPlain
                when (b.kind) {
                    BlockKind.QURAN -> appendLine("﴿ $body ﴾ ${b.reference?.let { "[$it]" }.orEmpty()}")
                    BlockKind.HADITH -> appendLine("« $body » ${b.reference?.let { "[$it]" }.orEmpty()}")
                    BlockKind.SPEAKER_NOTE -> appendLine("▪ ملاحظة لا تُقرأ: $body")
                    BlockKind.PROSE -> appendLine(body)
                }
            }
        }
    }

    fun buildPlainTextIndex(title: String, topic: String, mosque: String, sections: List<SermonSection>): String {
        val raw = buildString {
            append(title).append(' ')
            append(topic).append(' ')
            append(mosque).append(' ')
            sections.forEach { s ->
                append(s.title).append(' ')
                s.blocks.forEach { append(it.textPlain).append(' ') }
            }
        }
        return ArabicTextUtils.normalizeForSearch(raw)
    }

    // Helper aliases to avoid unused imports if referenced elsewhere
    @Suppress("unused")
    fun metadataSummary(sermon: Sermon): String =
        listOf(
            Audience.fromId(sermon.audience.id).labelAr,
            SermonStyle.fromId(sermon.style.id).labelAr,
            SourceMode.fromId(sermon.sourceMode.id).labelAr,
            SyncState.fromId(sermon.syncState.id).labelAr
        ).joinToString(" • ")
}
