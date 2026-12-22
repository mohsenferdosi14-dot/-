package com.example.core

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.FileProvider
import java.io.File
import java.io.FileOutputStream

object ReportExporter {

    fun sharePdfReport(
        context: Context,
        title: String,
        subtitle: String,
        lines: List<String>,
    ): Result<Unit> = runCatching {
        val dir = File(context.cacheDir, "exports").apply { mkdirs() }
        val file = File(dir, "hamrahkar_report_${System.currentTimeMillis()}.pdf")

        val pdf = PdfDocument()
        val pageWidth = 595
        val pageHeight = 842
        val margin = 40f
        val contentWidth = (pageWidth - margin * 2).toInt()

        var pageNumber = 1
        var page = pdf.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create())
        var canvas = page.canvas

        val headerBg = Paint().apply { color = Color.parseColor("#0E3B2E") }
        val goldLine = Paint().apply { color = Color.parseColor("#C4A259"); strokeWidth = 3f }
        val titlePaint = TextPaint().apply {
            color = Color.WHITE
            textSize = 18f
            isAntiAlias = true
            isFakeBoldText = true
            textAlign = Paint.Align.RIGHT
        }
        val subtitlePaint = TextPaint().apply {
            color = Color.parseColor("#E5D2A3")
            textSize = 11f
            isAntiAlias = true
            textAlign = Paint.Align.RIGHT
        }
        val bodyPaint = TextPaint().apply {
            color = Color.parseColor("#161D1A")
            textSize = 11f
            isAntiAlias = true
        }

        canvas.drawRect(0f, 0f, pageWidth.toFloat(), 90f, headerBg)
        canvas.drawLine(0f, 90f, pageWidth.toFloat(), 90f, goldLine)
        canvas.drawText(title, pageWidth - margin, 44f, titlePaint)
        canvas.drawText(subtitle, pageWidth - margin, 68f, subtitlePaint)

        var y = 116f
        lines.forEach { line ->
            val layout = StaticLayout.Builder.obtain(line, 0, line.length, bodyPaint, contentWidth)
                .setAlignment(Layout.Alignment.ALIGN_OPPOSITE)
                .setLineSpacing(4f, 1.2f)
                .build()
            if (y + layout.height > pageHeight - 48f) {
                pdf.finishPage(page)
                pageNumber++
                page = pdf.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create())
                canvas = page.canvas
                y = 48f
            }
            canvas.save()
            canvas.translate(margin, y)
            layout.draw(canvas)
            canvas.restore()
            y += layout.height + 10f
        }

        pdf.finishPage(page)
        FileOutputStream(file).use { pdf.writeTo(it) }
        pdf.close()

        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, title)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(shareIntent, "اشتراک‌گذاری گزارش PDF"))
    }

    fun shareCsvReport(
        context: Context,
        title: String,
        headers: List<String>,
        rows: List<List<String>>,
    ): Result<Unit> = runCatching {
        val dir = File(context.cacheDir, "exports").apply { mkdirs() }
        val file = File(dir, "hamrahkar_report_${System.currentTimeMillis()}.csv")

        val content = buildString {
            // UTF-8 BOM so Microsoft Excel displays Persian characters properly
            append('\uFEFF')
            appendLine(headers.joinToString(",") { escapeCsv(it) })
            rows.forEach { row ->
                appendLine(row.joinToString(",") { escapeCsv(it) })
            }
        }
        file.writeText(content, Charsets.UTF_8)

        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/csv"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, title)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(shareIntent, "خروجی اکسل (CSV)"))
    }

    private fun escapeCsv(value: String): String {
        val cleaned = value.replace("\"", "\"\"")
        return "\"$cleaned\""
    }
}
