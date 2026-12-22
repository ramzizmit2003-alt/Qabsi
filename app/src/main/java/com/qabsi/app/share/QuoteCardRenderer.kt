package com.qabsi.app.share

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.FileProvider
import com.qabsi.app.R
import com.qabsi.app.data.NoteEntity
import java.io.File
import java.io.FileOutputStream

enum class QuoteCardStyle {
    PAPER,
    OBSIDIAN_GOLD
}

object QuoteCardRenderer {

    fun shareQuoteCard(
        context: Context,
        note: NoteEntity,
        style: QuoteCardStyle
    ) {
        val bitmap = renderBitmap(context, note, style)
        val outDir = File(context.cacheDir, "shared_cards").apply { mkdirs() }
        val file = File(outDir, "qabsi_card_${System.currentTimeMillis()}.png")
        FileOutputStream(file).use { stream ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 95, stream)
        }
        bitmap.recycle()

        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_TEXT, "“${note.content}” — ${note.bookTitle}")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(
            Intent.createChooser(shareIntent, context.getString(R.string.share_card_title))
        )
    }

    private fun renderBitmap(
        context: Context,
        note: NoteEntity,
        style: QuoteCardStyle
    ): Bitmap {
        val width = 1080
        val height = 1350
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val isDark = style == QuoteCardStyle.OBSIDIAN_GOLD
        val bgColor = if (isDark) Color.parseColor("#1C1917") else Color.parseColor("#FAF7F2")
        val cardColor = if (isDark) Color.parseColor("#292524") else Color.parseColor("#FFFDF9")
        val accentColor = if (isDark) Color.parseColor("#F59E0B") else Color.parseColor("#D97706")
        val textColor = if (isDark) Color.parseColor("#F5F2EC") else Color.parseColor("#1C1917")
        val mutedColor = if (isDark) Color.parseColor("#A8A29E") else Color.parseColor("#78716C")

        canvas.drawColor(bgColor)

        // Framed inner card
        val margin = 76f
        val rect = RectF(margin, margin, width - margin, height - margin)
        val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = cardColor }
        canvas.drawRoundRect(rect, 44f, 44f, cardPaint)

        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accentColor
            this.style = Paint.Style.STROKE
            strokeWidth = 4f
            alpha = 150
        }
        canvas.drawRoundRect(rect, 44f, 44f, strokePaint)

        // Top amber bar
        val barPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accentColor }
        canvas.drawRoundRect(RectF(width / 2f - 70f, margin + 70f, width / 2f + 70f, margin + 80f), 8f, 8f, barPaint)

        // Large quote text using StaticLayout (handles Arabic RTL & wrapping natively)
        val quotePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = textColor
            textSize = when {
                note.content.length > 260 -> 38f
                note.content.length > 150 -> 46f
                else -> 54f
            }
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        }
        val contentWidth = (width - margin * 2 - 140).toInt()
        val displayText = "“${note.content.trim()}”"
        val quoteLayout = StaticLayout.Builder
            .obtain(displayText, 0, displayText.length, quotePaint, contentWidth)
            .setAlignment(Layout.Alignment.ALIGN_CENTER)
            .setLineSpacing(16f, 1.15f)
            .build()

        val quoteTop = (height - quoteLayout.height) / 2f - 30f
        canvas.save()
        canvas.translate(margin + 70f, quoteTop.coerceAtLeast(margin + 150f))
        quoteLayout.draw(canvas)
        canvas.restore()

        // Book title footer
        val bookPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accentColor
            textSize = 36f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        val bookLine = if (note.pageNumber.isNotBlank()) {
            "${note.bookTitle} • ${context.getString(R.string.page_short, note.pageNumber)}"
        } else {
            note.bookTitle
        }
        canvas.drawText(bookLine, width / 2f, height - margin - 145f, bookPaint)

        // Subtle brand stamp
        val brandPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = mutedColor
            textSize = 28f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(context.getString(R.string.app_name), width / 2f, height - margin - 80f, brandPaint)

        return bitmap
    }
}
