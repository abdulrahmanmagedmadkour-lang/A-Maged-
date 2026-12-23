package com.example.util

import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.pdf.PdfDocument
import android.text.Layout
import android.text.StaticLayout
import android.text.TextDirectionHeuristics
import android.text.TextPaint
import androidx.core.content.FileProvider
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.domain.BlockKind
import com.example.domain.Sermon
import java.io.File
import java.io.FileOutputStream

/**
 * تصدير الخطبة محلياً إلى ملف PDF عربي منسّق للطباعة الورقية (A4)
 * باستخدام الخطوط المضمّنة (Amiri / Cairo) مع تمييز الآيات والأحاديث والملاحظات.
 */
object PdfExporter {

    private const val PAGE_WIDTH = 595 // A4 @ 72dpi
    private const val PAGE_HEIGHT = 842
    private const val MARGIN = 44f
    private const val CONTENT_WIDTH = (PAGE_WIDTH - MARGIN * 2).toInt()

    fun generateAndSharePdf(
        context: Context,
        sermon: Sermon,
        showDiacritics: Boolean,
        includeSpeakerNotes: Boolean
    ): Result<File> = runCatching {
        val amiri = ResourcesCompat.getFont(context, R.font.amiri)
        val cairo = ResourcesCompat.getFont(context, R.font.cairo)

        val emerald = Color.parseColor("#0E4D3A")
        val gold = Color.parseColor("#A98234")
        val ink = Color.parseColor("#1C231F")
        val muted = Color.parseColor("#56605A")
        val quranBg = Color.parseColor("#EAF4EE")
        val hadithBg = Color.parseColor("#F8F0DC")
        val noteBg = Color.parseColor("#F6ECE8")

        val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 20f
            typeface = amiri
            isFakeBoldText = true
        }
        val metaPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#E6F2EC")
            textSize = 10.5f
            typeface = cairo
        }
        val sectionPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = emerald
            textSize = 14f
            typeface = cairo
            isFakeBoldText = true
        }
        val bodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = ink
            textSize = 13.5f
            typeface = amiri
        }
        val citationPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0D3B2C")
            textSize = 13f
            typeface = amiri
        }
        val refPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = muted
            textSize = 9.5f
            typeface = cairo
        }
        val notePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#6E3A28")
            textSize = 10.5f
            typeface = cairo
        }
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        val accentPaint = Paint(Paint.ANTI_ALIAS_FLAG)

        val doc = PdfDocument()
        var pageNum = 1
        var page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNum).create())
        var canvas = page.canvas
        var cursorY = MARGIN

        fun drawFooter(c: Canvas, pNumber: Int) {
            accentPaint.color = gold
            c.drawLine(MARGIN, PAGE_HEIGHT - 36f, PAGE_WIDTH - MARGIN, PAGE_HEIGHT - 36f, accentPaint)
            val footerText = "الخطيب الذكي — ${sermon.verificationStatus.labelAr} • صفحة $pNumber"
            val layout = buildRtlLayout(footerText, refPaint, CONTENT_WIDTH)
            c.save()
            c.translate(MARGIN, PAGE_HEIGHT - 30f)
            layout.draw(c)
            c.restore()
        }

        fun newPage() {
            drawFooter(canvas, pageNum)
            doc.finishPage(page)
            pageNum++
            page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNum).create())
            canvas = page.canvas
            cursorY = MARGIN
        }

        fun ensureSpace(needed: Float) {
            if (cursorY + needed > PAGE_HEIGHT - 56f) {
                newPage()
            }
        }

        // ترويسة الصفحة الأولى
        val headerRect = RectF(MARGIN, cursorY, PAGE_WIDTH - MARGIN, cursorY + 86f)
        bgPaint.color = emerald
        canvas.drawRoundRect(headerRect, 14f, 14f, bgPaint)
        accentPaint.color = gold
        canvas.drawRoundRect(RectF(MARGIN, cursorY + 80f, PAGE_WIDTH - MARGIN, cursorY + 86f), 4f, 4f, accentPaint)

        val titleLayout = buildRtlLayout(sermon.title, titlePaint, CONTENT_WIDTH - 28)
        canvas.save()
        canvas.translate(MARGIN + 14f, cursorY + 14f)
        titleLayout.draw(canvas)
        canvas.restore()

        val metaText = "${sermon.hijriDate}  |  ${sermon.mosqueName}  |  ${sermon.durationMinutes} دقيقة  |  ${sermon.style.labelAr}"
        val metaLayout = buildRtlLayout(metaText, metaPaint, CONTENT_WIDTH - 28)
        canvas.save()
        canvas.translate(MARGIN + 14f, cursorY + 52f)
        metaLayout.draw(canvas)
        canvas.restore()
        cursorY += 106f

        sermon.sections.forEach { sec ->
            val secLayout = buildRtlLayout(sec.title, sectionPaint, CONTENT_WIDTH - 8)
            ensureSpace(secLayout.height + 28f)

            accentPaint.color = gold
            canvas.drawRect(PAGE_WIDTH - MARGIN - 4f, cursorY + 2f, PAGE_WIDTH - MARGIN, cursorY + secLayout.height + 2f, accentPaint)
            canvas.save()
            canvas.translate(MARGIN, cursorY)
            secLayout.draw(canvas)
            canvas.restore()
            cursorY += secLayout.height + 10f

            sec.blocks.forEach { b ->
                if (b.kind == BlockKind.SPEAKER_NOTE && !includeSpeakerNotes) return@forEach
                val textBody = if (showDiacritics) b.text else b.textPlain
                when (b.kind) {
                    BlockKind.QURAN, BlockKind.HADITH -> {
                        val framed = if (b.kind == BlockKind.QURAN) "﴿ $textBody ﴾" else "« $textBody »"
                        val boxLayout = buildRtlLayout(framed, citationPaint, CONTENT_WIDTH - 26)
                        val refText = listOfNotNull(b.reference, b.authenticityGrade).joinToString(" • ")
                        val refLayout = if (refText.isNotBlank()) buildRtlLayout(refText, refPaint, CONTENT_WIDTH - 26) else null
                        val boxHeight = boxLayout.height + (refLayout?.height?.plus(6f) ?: 0f) + 20f
                        ensureSpace(boxHeight + 8f)

                        bgPaint.color = if (b.kind == BlockKind.QURAN) quranBg else hadithBg
                        canvas.drawRoundRect(RectF(MARGIN, cursorY, PAGE_WIDTH - MARGIN, cursorY + boxHeight), 8f, 8f, bgPaint)
                        accentPaint.color = if (b.kind == BlockKind.QURAN) emerald else gold
                        canvas.drawRect(PAGE_WIDTH - MARGIN - 4f, cursorY + 6f, PAGE_WIDTH - MARGIN, cursorY + boxHeight - 6f, accentPaint)

                        canvas.save()
                        canvas.translate(MARGIN + 12f, cursorY + 10f)
                        boxLayout.draw(canvas)
                        if (refLayout != null) {
                            canvas.translate(0f, boxLayout.height + 6f)
                            refLayout.draw(canvas)
                        }
                        canvas.restore()
                        cursorY += boxHeight + 10f
                    }
                    BlockKind.SPEAKER_NOTE -> {
                        val noteLayout = buildRtlLayout("ملاحظة للخطيب (لا تُقرأ): $textBody", notePaint, CONTENT_WIDTH - 22)
                        val boxHeight = noteLayout.height + 14f
                        ensureSpace(boxHeight + 8f)
                        bgPaint.color = noteBg
                        canvas.drawRoundRect(RectF(MARGIN, cursorY, PAGE_WIDTH - MARGIN, cursorY + boxHeight), 6f, 6f, bgPaint)
                        canvas.save()
                        canvas.translate(MARGIN + 10f, cursorY + 7f)
                        noteLayout.draw(canvas)
                        canvas.restore()
                        cursorY += boxHeight + 8f
                    }
                    BlockKind.PROSE -> {
                        val proseLayout = buildRtlLayout(textBody, bodyPaint, CONTENT_WIDTH)
                        ensureSpace(proseLayout.height + 10f)
                        canvas.save()
                        canvas.translate(MARGIN, cursorY)
                        proseLayout.draw(canvas)
                        canvas.restore()
                        cursorY += proseLayout.height + 10f
                    }
                }
            }
            cursorY += 10f
        }

        drawFooter(canvas, pageNum)
        doc.finishPage(page)

        val exportsDir = File(context.cacheDir, "exports").apply { mkdirs() }
        val safeName = sermon.id.replace(Regex("[^a-zA-Z0-9_-]"), "_")
        val file = File(exportsDir, "khatib_$safeName.pdf")
        FileOutputStream(file).use { out ->
            doc.writeTo(out)
        }
        doc.close()

        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, sermon.title)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(shareIntent, "مشاركة أو طباعة الخطبة (PDF)"))
        file
    }

    private fun buildRtlLayout(text: String, paint: TextPaint, width: Int): StaticLayout =
        StaticLayout.Builder.obtain(text, 0, text.length, paint, maxOf(100, width))
            .setAlignment(Layout.Alignment.ALIGN_NORMAL)
            .setTextDirection(TextDirectionHeuristics.RTL)
            .setLineSpacing(2f, 1.18f)
            .setIncludePad(true)
            .build()
}
