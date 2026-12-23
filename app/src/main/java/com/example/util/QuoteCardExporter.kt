package com.example.util

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.text.Layout
import android.text.StaticLayout
import android.text.TextDirectionHeuristics
import android.text.TextPaint
import androidx.core.content.FileProvider
import androidx.core.content.res.ResourcesCompat
import com.example.R
import java.io.File
import java.io.FileOutputStream

/**
 * تصدير بطاقة «قبس الجمعة» المصوّرة عالية الدقة (1080×1080 PNG) بهوية زمردية وذهبية
 * جاهزة للمشاركة الفورية على واتساب وإنستغرام وتليجرام دون إنترنت.
 */
object QuoteCardExporter {

    private const val SIZE = 1080

    fun createAndShareQuoteCard(
        context: Context,
        badgeLabel: String,
        quoteText: String,
        referenceText: String,
        footerSubtitle: String = "تطبيق الخطيب الذكي"
    ): Result<File> = runCatching {
        val amiri = ResourcesCompat.getFont(context, R.font.amiri)
        val cairo = ResourcesCompat.getFont(context, R.font.cairo)

        val bitmap = Bitmap.createBitmap(SIZE, SIZE, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        // Deep emerald gradient background
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, SIZE.toFloat(), SIZE.toFloat(),
                intArrayOf(
                    Color.parseColor("#0A3B2C"),
                    Color.parseColor("#0E4D3A"),
                    Color.parseColor("#092F24")
                ),
                null,
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, SIZE.toFloat(), SIZE.toFloat(), bgPaint)

        // Subtle inner arch glow
        val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#18DFBE6E")
        }
        canvas.drawCircle(SIZE / 2f, SIZE / 2f - 40f, 380f, glowPaint)

        // Double antique gold ornamental frame
        val goldPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#DFBE6E")
            style = Paint.Style.STROKE
            strokeWidth = 5f
        }
        canvas.drawRoundRect(RectF(44f, 44f, SIZE - 44f, SIZE - 44f), 36f, 36f, goldPaint)

        val innerGoldPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#80DFBE6E")
            style = Paint.Style.STROKE
            strokeWidth = 2f
        }
        canvas.drawRoundRect(RectF(62f, 62f, SIZE - 62f, SIZE - 62f), 26f, 26f, innerGoldPaint)

        // Badge pill at top
        val badgePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#2CDFBE6E")
        }
        val badgeRect = RectF(SIZE / 2f - 190f, 128f, SIZE / 2f + 190f, 192f)
        canvas.drawRoundRect(badgeRect, 32f, 32f, badgePaint)

        val badgeTextPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#F6E6BE")
            textSize = 30f
            typeface = cairo
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(badgeLabel, SIZE / 2f, 171f, badgeTextPaint)

        // Main quote centered using StaticLayout RTL
        val quoteFontSize = when {
            quoteText.length > 220 -> 44f
            quoteText.length > 130 -> 52f
            else -> 62f
        }
        val quotePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#FFFDF8")
            textSize = quoteFontSize
            typeface = amiri
            isFakeBoldText = true
        }
        val quoteLayout = StaticLayout.Builder.obtain(
            quoteText,
            0,
            quoteText.length,
            quotePaint,
            SIZE - 200
        )
            .setAlignment(Layout.Alignment.ALIGN_CENTER)
            .setTextDirection(TextDirectionHeuristics.RTL)
            .setLineSpacing(12f, 1.24f)
            .build()

        val quoteTop = ((SIZE - quoteLayout.height) / 2f).coerceIn(220f, 440f)
        canvas.save()
        canvas.translate(100f, quoteTop)
        quoteLayout.draw(canvas)
        canvas.restore()

        // Divider + reference
        val dividerY = (quoteTop + quoteLayout.height + 54f).coerceAtMost(845f)
        val divPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#DFBE6E")
            strokeWidth = 3f
        }
        canvas.drawLine(SIZE / 2f - 110f, dividerY, SIZE / 2f + 110f, dividerY, divPaint)

        val refPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#DFBE6E")
            textSize = 34f
            typeface = cairo
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(referenceText, SIZE / 2f, dividerY + 56f, refPaint)

        // Footer app signature
        val footerPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#B9CFC5")
            textSize = 26f
            typeface = cairo
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(footerSubtitle, SIZE / 2f, SIZE - 96f, footerPaint)

        val dir = File(context.cacheDir, "quotes").apply { mkdirs() }
        val file = File(dir, "khatib_quote_${System.currentTimeMillis()}.png")
        FileOutputStream(file).use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 95, out)
        }
        bitmap.recycle()

        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_TEXT, "$quoteText\n— $referenceText")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "مشاركة بطاقة قبس الجمعة"))
        file
    }
}
