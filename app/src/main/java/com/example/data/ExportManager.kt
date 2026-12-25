package com.example.data

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import androidx.core.content.FileProvider
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream

object ExportManager {
    private const val PAGE_W = 595 // A4 points
    private const val PAGE_H = 842

    private fun exportDir(context: Context): File {
        val dir = File(context.cacheDir, "exports")
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    fun generateBrandedPdf(
        context: Context,
        fileName: String,
        title: String,
        subtitle: String,
        metaLines: List<Pair<String, String>>,
        headers: List<String>,
        rows: List<List<String>>,
        footerTotals: List<Pair<String, String>> = emptyList()
    ): File {
        val doc = PdfDocument()
        val crimson = Color.rgb(139, 17, 26)
        val charcoal = Color.rgb(30, 26, 27)
        val muted = Color.rgb(95, 85, 87)
        val lightRow = Color.rgb(248, 245, 244)

        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        var pageNum = 1
        var page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_W, PAGE_H, pageNum).create())
        var canvas = page.canvas

        fun drawHeader() {
            paint.color = crimson
            canvas.drawRect(0f, 0f, PAGE_W.toFloat(), 84f, paint)
            paint.color = Color.WHITE
            paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            paint.textSize = 20f
            canvas.drawText("DALKASH MEAT SUPPLY", 32f, 38f, paint)
            paint.typeface = Typeface.DEFAULT
            paint.textSize = 10f
            canvas.drawText("Dar es Salaam & All Regions of Tanzania  •  Currency: TZS", 32f, 56f, paint)
            canvas.drawText(subtitle, 32f, 70f, paint)

            paint.color = charcoal
            paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            paint.textSize = 16f
            canvas.drawText(title, 32f, 114f, paint)
        }

        drawHeader()
        var y = 136f

        paint.textSize = 10f
        metaLines.forEach { (k, v) ->
            paint.color = muted
            paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            canvas.drawText("$k:", 32f, y, paint)
            paint.color = charcoal
            paint.typeface = Typeface.DEFAULT
            canvas.drawText(v.take(70), 145f, y, paint)
            y += 15f
        }
        y += 10f

        val colCount = headers.size.coerceAtLeast(1)
        val tableWidth = (PAGE_W - 64).toFloat()
        val colW = tableWidth / colCount

        fun drawTableHeader() {
            paint.color = charcoal
            canvas.drawRect(32f, y - 12f, PAGE_W - 32f, y + 10f, paint)
            paint.color = Color.WHITE
            paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            paint.textSize = 9.5f
            headers.forEachIndexed { i, h ->
                canvas.drawText(h.take(20), 38f + i * colW, y + 2f, paint)
            }
            y += 22f
        }

        drawTableHeader()
        paint.typeface = Typeface.DEFAULT
        paint.textSize = 9f

        rows.forEachIndexed { idx, row ->
            if (y > PAGE_H - 96f) {
                doc.finishPage(page)
                pageNum++
                page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_W, PAGE_H, pageNum).create())
                canvas = page.canvas
                drawHeader()
                y = 138f
                drawTableHeader()
                paint.typeface = Typeface.DEFAULT
                paint.textSize = 9f
            }
            if (idx % 2 == 1) {
                paint.color = lightRow
                canvas.drawRect(32f, y - 11f, PAGE_W - 32f, y + 6f, paint)
            }
            paint.color = charcoal
            row.forEachIndexed { c, cell ->
                if (c < colCount) {
                    canvas.drawText(cell.take(24), 38f + c * colW, y, paint)
                }
            }
            y += 18f
        }

        if (footerTotals.isNotEmpty()) {
            y += 12f
            paint.color = crimson
            canvas.drawLine(32f, y, PAGE_W - 32f, y, paint)
            y += 18f
            footerTotals.forEach { (label, value) ->
                paint.color = charcoal
                paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                paint.textSize = 11f
                canvas.drawText(label, 32f, y, paint)
                canvas.drawText(value, PAGE_W - 190f, y, paint)
                y += 17f
            }
        }

        paint.color = muted
        paint.typeface = Typeface.DEFAULT
        paint.textSize = 8.5f
        canvas.drawText(
            "Generated by DALKASH MEAT SUPPLY  •  ${formatDateTime(System.currentTimeMillis())}  •  Page $pageNum",
            32f,
            PAGE_H - 22f,
            paint
        )

        doc.finishPage(page)
        val out = File(exportDir(context), fileName)
        FileOutputStream(out).use { doc.writeTo(it) }
        doc.close()
        return out
    }

    fun generateExcelCsv(
        context: Context,
        fileName: String,
        headers: List<String>,
        rows: List<List<String>>
    ): File {
        val sb = StringBuilder()
        // UTF-8 BOM so Microsoft Excel opens characters & TZS labels properly
        sb.append('\uFEFF')
        fun esc(s: String): String = "\"${s.replace("\"", "\"\"")}\""
        sb.append(headers.joinToString(",") { esc(it) }).append("\r\n")
        rows.forEach { r ->
            sb.append(r.joinToString(",") { esc(it) }).append("\r\n")
        }
        val out = File(exportDir(context), fileName)
        out.writeText(sb.toString(), Charsets.UTF_8)
        return out
    }

    fun shareFile(context: Context, file: File, mimeType: String, title: String) {
        val uri: Uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, title)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, title))
    }

    fun shareTextWhatsApp(context: Context, message: String, phoneTz: String? = null) {
        val cleanPhone = phoneTz?.filter { it.isDigit() }?.takeIf { it.length >= 10 }
        val intent = if (cleanPhone != null) {
            Intent(
                Intent.ACTION_VIEW,
                Uri.parse("https://wa.me/$cleanPhone?text=${Uri.encode(message)}")
            )
        } else {
            Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, message)
            }
        }
        try {
            context.startActivity(intent)
        } catch (_: Exception) {
            val fallback = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, message)
            }
            context.startActivity(Intent.createChooser(fallback, "Share via WhatsApp"))
        }
    }

    fun printPdfFile(context: Context, file: File, jobName: String) {
        val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager ?: return
        printManager.print(jobName, object : PrintDocumentAdapter() {
            override fun onLayout(
                oldAttributes: PrintAttributes?,
                newAttributes: PrintAttributes?,
                cancellationSignal: CancellationSignal?,
                callback: LayoutResultCallback?,
                extras: android.os.Bundle?
            ) {
                if (cancellationSignal?.isCanceled == true) {
                    callback?.onLayoutCancelled()
                    return
                }
                val info = PrintDocumentInfo.Builder(file.name)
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
                try {
                    FileInputStream(file).use { input ->
                        FileOutputStream(destination?.fileDescriptor).use { output ->
                            input.copyTo(output)
                        }
                    }
                    callback?.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
                } catch (e: Exception) {
                    callback?.onWriteFailed(e.message)
                }
            }
        }, null)
    }
}
