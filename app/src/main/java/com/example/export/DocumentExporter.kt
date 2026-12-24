package com.example.export

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.os.Bundle
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import android.text.Layout
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.StaticLayout
import android.text.TextDirectionHeuristics
import android.text.TextPaint
import android.text.style.BackgroundColorSpan
import android.text.style.ForegroundColorSpan
import android.text.style.StrikethroughSpan
import android.text.style.StyleSpan
import android.text.style.UnderlineSpan
import androidx.core.content.FileProvider
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.data.RichTextCodec
import com.example.database.DocumentEntity
import com.example.models.TextAlignMode
import com.example.models.WritingLanguage
import com.example.utilities.TextUtilities
import java.io.File
import java.io.FileOutputStream
import java.io.OutputStream

object DocumentExporter {
    private const val PAGE_WIDTH_PT = 595
    private const val PAGE_HEIGHT_PT = 842
    private const val MARGIN_PT = 48f

    fun buildPlainText(document: DocumentEntity): String {
        val title = document.title.trim()
        return buildString {
            if (document.headerText.isNotBlank()) {
                append(document.headerText.trim()).append("\n")
                append("—".repeat(24)).append("\n\n")
            }
            if (title.isNotEmpty()) {
                append(title).append("\n\n")
            }
            append(document.content)
            if (document.footerText.isNotBlank()) {
                append("\n\n").append("—".repeat(24)).append("\n")
                append(document.footerText.trim())
            }
        }
    }

    fun writeTxt(outputStream: OutputStream, document: DocumentEntity): Result<Unit> = runCatching {
        outputStream.bufferedWriter(Charsets.UTF_8).use { writer ->
            writer.write(buildPlainText(document))
            writer.flush()
        }
    }

    fun exportTxtToCache(context: Context, document: DocumentEntity): Result<File> = runCatching {
        val dir = File(context.cacheDir, "exports").apply { mkdirs() }
        val fileName = "${TextUtilities.sanitizeFileName(document.title)}.txt"
        val file = File(dir, fileName)
        FileOutputStream(file).use { out ->
            out.write(buildPlainText(document).toByteArray(Charsets.UTF_8))
        }
        file
    }

    fun writePdf(context: Context, outputStream: OutputStream, document: DocumentEntity): Result<Unit> = runCatching {
        val pdf = renderPdfDocument(context, document)
        try {
            pdf.writeTo(outputStream)
        } finally {
            pdf.close()
        }
    }

    fun exportPdfToCache(context: Context, document: DocumentEntity): Result<File> = runCatching {
        val dir = File(context.cacheDir, "exports").apply { mkdirs() }
        val fileName = "${TextUtilities.sanitizeFileName(document.title)}.pdf"
        val file = File(dir, fileName)
        FileOutputStream(file).use { out ->
            val pdf = renderPdfDocument(context, document)
            try {
                pdf.writeTo(out)
            } finally {
                pdf.close()
            }
        }
        file
    }

    fun sharePlainText(context: Context, document: DocumentEntity): Result<Unit> = runCatching {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, document.title.ifBlank { "SONINKE TEXT Document" })
            putExtra(Intent.EXTRA_TEXT, buildPlainText(document))
        }
        val chooser = Intent.createChooser(intent, "Share text").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
    }

    fun shareFile(context: Context, file: File, mimeType: String, chooserTitle: String): Result<Unit> = runCatching {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(intent, chooserTitle).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
    }

    fun printDocument(context: Context, document: DocumentEntity): Result<Unit> = runCatching {
        val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager
            ?: error("Print service unavailable on this device")
        val jobName = document.title.ifBlank { "SONINKE TEXT Document" }
        printManager.print(jobName, UnicodePdfPrintAdapter(context, document), PrintAttributes.Builder().build())
    }

    private fun renderPdfDocument(context: Context, document: DocumentEntity): PdfDocument {
        val language = WritingLanguage.fromCode(document.languageCode)
        val useArabicFont = document.fontFamily == "arabic" ||
            language.isRtl || TextUtilities.containsArabic(document.content) || TextUtilities.containsArabic(document.title)
        val bodyTypeface = when {
            useArabicFont -> safeFont(context, R.font.noto_sans_arabic)
            document.fontFamily == "serif" -> Typeface.SERIF
            document.fontFamily == "mono" -> Typeface.MONOSPACE
            else -> safeFont(context, R.font.noto_sans)
        }

        val contentWidth = (PAGE_WIDTH_PT - MARGIN_PT * 2).toInt()
        val align = when (TextAlignMode.fromCode(document.textAlignment)) {
            TextAlignMode.CENTER -> Layout.Alignment.ALIGN_CENTER
            TextAlignMode.END -> Layout.Alignment.ALIGN_OPPOSITE
            TextAlignMode.START -> Layout.Alignment.ALIGN_NORMAL
        }
        val direction = if (language.isRtl) TextDirectionHeuristics.RTL else TextDirectionHeuristics.FIRSTSTRONG_LTR

        val titlePaint = TextPaint().apply {
            isAntiAlias = true
            color = Color.parseColor("#101827")
            textSize = 20f
            typeface = Typeface.create(bodyTypeface, Typeface.BOLD)
        }
        val metaPaint = TextPaint().apply {
            isAntiAlias = true
            color = Color.parseColor("#64748B")
            textSize = 9.5f
            typeface = bodyTypeface
        }
        val accentPaint = TextPaint().apply {
            isAntiAlias = true
            color = Color.parseColor("#0284C7")
            strokeWidth = 2f
        }
        val bodyPaint = TextPaint().apply {
            isAntiAlias = true
            color = Color.parseColor("#101827")
            textSize = (document.fontSizeSp * 0.78f).coerceIn(10.5f, 20f)
            typeface = bodyTypeface
        }

        val spannable = SpannableStringBuilder(document.content)
        val spans = RichTextCodec.decodeSpans(document.richSpansJson, document.content.length)
        spans.forEach { span ->
            val start = span.start.coerceIn(0, spannable.length)
            val end = span.end.coerceIn(0, spannable.length)
            if (end > start) {
                when {
                    span.bold && span.italic -> spannable.setSpan(StyleSpan(Typeface.BOLD_ITALIC), start, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                    span.bold -> spannable.setSpan(StyleSpan(Typeface.BOLD), start, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                    span.italic -> spannable.setSpan(StyleSpan(Typeface.ITALIC), start, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                }
                if (span.underline) spannable.setSpan(UnderlineSpan(), start, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                if (span.strikethrough) spannable.setSpan(StrikethroughSpan(), start, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                span.textColorHex?.let { hex ->
                    try { spannable.setSpan(ForegroundColorSpan(Color.parseColor(hex)), start, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE) } catch (_: Exception) {}
                }
                span.highlightColorHex?.let { hex ->
                    try { spannable.setSpan(BackgroundColorSpan(Color.parseColor(hex)), start, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE) } catch (_: Exception) {}
                }
            }
        }

        val displayTitle = document.title.trim().ifEmpty { "Untitled Document" }
        val titleLayout = StaticLayout.Builder
            .obtain(displayTitle, 0, displayTitle.length, titlePaint, contentWidth)
            .setAlignment(align)
            .setTextDirection(direction)
            .build()

        val bodyLayout = StaticLayout.Builder
            .obtain(spannable, 0, spannable.length, bodyPaint, contentWidth)
            .setAlignment(align)
            .setTextDirection(direction)
            .setLineSpacing(4f, 1.18f)
            .build()

        val pdf = PdfDocument()
        var currentLine = 0
        var pageNumber = 1
        val totalLines = bodyLayout.lineCount.coerceAtLeast(1)

        while (currentLine < totalLines || pageNumber == 1) {
            val pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH_PT, PAGE_HEIGHT_PT, pageNumber).create()
            val page = pdf.startPage(pageInfo)
            val canvas = page.canvas
            var yCursor = MARGIN_PT

            // Custom Header
            if (document.headerText.isNotBlank()) {
                canvas.drawText(document.headerText.trim(), MARGIN_PT, 26f, metaPaint)
            }

            if (pageNumber == 1) {
                canvas.save()
                canvas.translate(MARGIN_PT, yCursor)
                titleLayout.draw(canvas)
                canvas.restore()
                yCursor += titleLayout.height + 6f

                val metaText = "${language.displayName} (${language.code})  •  ${TextUtilities.formatFullDate(document.modifiedAt)}"
                canvas.drawText(metaText, MARGIN_PT, yCursor + 10f, metaPaint)
                yCursor += 18f
                canvas.drawLine(MARGIN_PT, yCursor, PAGE_WIDTH_PT - MARGIN_PT, yCursor, accentPaint)
                yCursor += 14f
            }

            val availableForBody = (PAGE_HEIGHT_PT - MARGIN_PT - 24f) - yCursor
            val sliceTopPx = if (currentLine < bodyLayout.lineCount) bodyLayout.getLineTop(currentLine) else 0
            var endLine = currentLine
            while (endLine < bodyLayout.lineCount) {
                val lineBottom = bodyLayout.getLineBottom(endLine)
                if (lineBottom - sliceTopPx > availableForBody && endLine > currentLine) break
                endLine++
            }
            val sliceBottomPx = if (endLine > currentLine && endLine - 1 < bodyLayout.lineCount) {
                bodyLayout.getLineBottom(endLine - 1)
            } else 0

            if (bodyLayout.lineCount > 0 && sliceBottomPx > sliceTopPx) {
                canvas.save()
                canvas.translate(MARGIN_PT, yCursor - sliceTopPx)
                canvas.clipRect(0, sliceTopPx, contentWidth, sliceBottomPx)
                bodyLayout.draw(canvas)
                canvas.restore()
            }

            // Footer + optional Page Numbering
            val footerY = PAGE_HEIGHT_PT - 24f
            val leftFooter = document.footerText.trim().ifEmpty { "SONINKE TEXT • SG Group" }
            canvas.drawText(leftFooter, MARGIN_PT, footerY, metaPaint)
            if (document.showPageNumbers) {
                val pageLabel = "Page $pageNumber"
                val labelWidth = metaPaint.measureText(pageLabel)
                canvas.drawText(pageLabel, PAGE_WIDTH_PT - MARGIN_PT - labelWidth, footerY, metaPaint)
            }

            pdf.finishPage(page)
            currentLine = endLine
            if (currentLine >= bodyLayout.lineCount) break
            pageNumber++
        }
        return pdf
    }

    private fun safeFont(context: Context, resId: Int): Typeface = try {
        ResourcesCompat.getFont(context, resId) ?: Typeface.DEFAULT
    } catch (_: Exception) {
        Typeface.DEFAULT
    }

    private class UnicodePdfPrintAdapter(
        private val context: Context,
        private val document: DocumentEntity
    ) : PrintDocumentAdapter() {
        override fun onLayout(
            oldAttributes: PrintAttributes?,
            newAttributes: PrintAttributes?,
            cancellationSignal: CancellationSignal?,
            callback: LayoutResultCallback?,
            extras: Bundle?
        ) {
            if (cancellationSignal?.isCanceled == true) {
                callback?.onLayoutCancelled()
                return
            }
            val info = PrintDocumentInfo.Builder("${TextUtilities.sanitizeFileName(document.title)}.pdf")
                .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
                .build()
            callback?.onLayoutFinished(info, true)
        }

        override fun onWrite(
            pages: Array<out PageRange>?,
            destination: ParcelFileDescriptor?,
            cancellationSignal: CancellationSignal?,
            callback: WriteResultCallback?
        ) {
            if (cancellationSignal?.isCanceled == true) {
                callback?.onWriteCancelled()
                return
            }
            if (destination == null) {
                callback?.onWriteFailed("Print destination unavailable")
                return
            }
            try {
                FileOutputStream(destination.fileDescriptor).use { out ->
                    val pdf = renderPdfDocument(context, document)
                    try { pdf.writeTo(out) } finally { pdf.close() }
                }
                callback?.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
            } catch (e: Exception) {
                callback?.onWriteFailed(e.message ?: "Failed to print document")
            }
        }
    }
}
