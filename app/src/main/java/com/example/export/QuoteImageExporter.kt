package com.example.export

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.res.ResourcesCompat
import com.example.R
import java.io.File
import java.io.FileOutputStream

/**
 * Renders branded SG GROUP quote cards as high-resolution PNG images so users can share
 * Soninke writing, poetry, and phrases across WhatsApp, Instagram, Telegram, and SMS.
 */
object QuoteImageExporter {
    fun renderAndShareQuote(
        context: Context,
        quoteText: String,
        subtitle: String = "",
        accentStyle: Int = 0
    ): Result<File> = runCatching {
        val width = 1080
        val height = 1350
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        // Gradient background matching official SG Group brand identity
        val bgColors = when (accentStyle % 3) {
            1 -> intArrayOf(Color.parseColor("#0C4A6E"), Color.parseColor("#101827"), Color.parseColor("#6B1043"))
            2 -> intArrayOf(Color.parseColor("#3B0764"), Color.parseColor("#6D28D9"), Color.parseColor("#DB2777"))
            else -> intArrayOf(Color.parseColor("#0A101B"), Color.parseColor("#101827"), Color.parseColor("#1E293B"))
        }
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(0f, 0f, width.toFloat(), height.toFloat(), bgColors, null, Shader.TileMode.CLAMP)
        }
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bgPaint)

        // Decorative glowing corner accents (Sky Blue #38BDF8 & DeepPink #FF1493)
        val glowBlue = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#3338BDF8")
        }
        val glowPink = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#2EFF1493")
        }
        canvas.drawCircle(width - 140f, 180f, 220f, glowBlue)
        canvas.drawCircle(140f, height - 180f, 240f, glowPink)

        // Frosted inner frame
        val cardRect = RectF(72f, 120f, width - 72f, height - 120f)
        val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#26FFFFFF")
        }
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 3f
            shader = LinearGradient(
                cardRect.left, cardRect.top, cardRect.right, cardRect.bottom,
                Color.parseColor("#AA38BDF8"), Color.parseColor("#AAFF1493"), Shader.TileMode.CLAMP
            )
        }
        canvas.drawRoundRect(cardRect, 48f, 48f, cardPaint)
        canvas.drawRoundRect(cardRect, 48f, 48f, borderPaint)

        val fontFamily = runCatching {
            ResourcesCompat.getFont(context, R.font.noto_sans)
        }.getOrNull() ?: Typeface.DEFAULT

        // Opening quotation mark
        val markPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#FF1493")
            textSize = 150f
            typeface = Typeface.create(fontFamily, Typeface.BOLD)
        }
        canvas.drawText("“", 128f, 300f, markPaint)

        // Body text using StaticLayout for full Unicode / RTL / multiline wrapping
        val textPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = if (quoteText.length > 180) 44f else if (quoteText.length > 90) 54f else 64f
            typeface = Typeface.create(fontFamily, Typeface.BOLD)
        }
        val contentWidth = width - 260
        val staticLayout = StaticLayout.Builder.obtain(
            quoteText.trim().ifEmpty { "SONINKE TEXT" },
            0,
            quoteText.trim().ifEmpty { "SONINKE TEXT" }.length,
            textPaint,
            contentWidth
        )
            .setAlignment(Layout.Alignment.ALIGN_CENTER)
            .setLineSpacing(14f, 1.15f)
            .build()

        val textY = (height / 2f) - (staticLayout.height / 2f) - 20f
        canvas.save()
        canvas.translate(130f, textY.coerceAtLeast(310f))
        staticLayout.draw(canvas)
        canvas.restore()

        if (subtitle.isNotBlank()) {
            val subPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#BAE6FD")
                textSize = 32f
                typeface = Typeface.create(fontFamily, Typeface.NORMAL)
                textAlign = Paint.Align.CENTER
            }
            canvas.drawText(subtitle.take(64), width / 2f, (textY + staticLayout.height + 90f).coerceAtMost(height - 270f), subPaint)
        }

        // Brand footer
        val brandPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#38BDF8")
            textSize = 34f
            typeface = Typeface.create(fontFamily, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        val sloganPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#CBD5E1")
            textSize = 24f
            typeface = Typeface.create(fontFamily, Typeface.NORMAL)
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText("SONINKE TEXT • SG GROUP", width / 2f, height - 200f, brandPaint)
        canvas.drawText("Our Language, Our Identity.", width / 2f, height - 158f, sloganPaint)

        val outDir = File(context.cacheDir, "shared_quotes").apply { mkdirs() }
        val file = File(outDir, "soninke_quote_${System.currentTimeMillis()}.png")
        FileOutputStream(file).use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 95, out)
        }
        bitmap.recycle()
        DocumentExporter.shareFile(context, file, "image/png", "Share Soninke Quote Card")
        file
    }
}
