package cz.ohybacka.pdf

import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.os.Bundle
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.text.Layout as TextLayout
import android.text.StaticLayout
import android.text.TextPaint
import cz.ohybacka.geo.CalcResult
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream

/** Vytvoří PDF se šablonami v měřítku 1:1 na listech A4. */
object PdfExport {
    private const val PT = (72.0 / 25.4).toFloat()

    fun totalPages(res: CalcResult) = 1 + res.draws.sumOf { layout(it).pages }

    fun write(res: CalcResult, out: File) {
        val doc = PdfDocument()
        var num = 1
        // úvodní list s postupem
        run {
            val page = doc.startPage(PdfDocument.PageInfo.Builder(595, 842, num++).create())
            cover(page.canvas, res)
            doc.finishPage(page)
        }
        for (d in res.draws) {
            val o = layout(d)
            val reg = regMarks(d, o)
            var k = 0
            for (r in 0 until o.ny) for (c in 0 until o.nx) {
                k++
                val wpt = Math.round(o.pw * PT).toInt()
                val hpt = Math.round(o.ph * PT).toInt()
                val page = doc.startPage(PdfDocument.PageInfo.Builder(wpt, hpt, num++).create())
                val cv = page.canvas
                cv.save()
                cv.scale(PT, PT)
                val x0 = c * (o.cw - OVERLAP)
                val y0 = r * (o.ch - OVERLAP)
                cv.save()
                cv.clipRect(PAGE_MARGIN.toFloat(), PAGE_MARGIN.toFloat(), (PAGE_MARGIN + o.cw).toFloat(), (PAGE_MARGIN + o.ch).toFloat())
                cv.translate((PAGE_MARGIN - x0).toFloat(), (PAGE_MARGIN - y0).toFloat())
                Render.drawing(cv, d)
                Render.prims(cv, reg)
                cv.restore()
                Render.prims(cv, pageChrome(d, o, r, c, k))
                cv.restore()
                doc.finishPage(page)
            }
        }
        FileOutputStream(out).use { doc.writeTo(it) }
        doc.close()
    }

    private fun cover(c: android.graphics.Canvas, res: CalcResult) {
        val left = 42f
        var y = 60f
        val tp = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF000000.toInt() }
        tp.textSize = 20f; tp.typeface = Typeface.DEFAULT_BOLD
        c.drawText("Ohýbačka – ${res.title}", left, y, tp)
        y += 26f
        tp.textSize = 10.5f
        val line = Paint().apply { color = 0xFFCCCCCC.toInt(); strokeWidth = 0.5f }
        for ((k, v) in res.params) {
            tp.typeface = Typeface.DEFAULT
            c.drawText(k, left, y, tp)
            tp.typeface = Typeface.DEFAULT_BOLD
            c.drawText(v, left + 230f, y, tp)
            c.drawLine(left, y + 4f, left + 511f, y + 4f, line)
            y += 17f
        }
        y += 6f
        Render.side(c, res.polys, left, y, 511f, 220f, 0.8f, 0xFFE6EDF5.toInt(), 0xFFC9D6E6.toInt(), 0xFF10131A.toInt())
        y += 236f
        tp.typeface = Typeface.DEFAULT_BOLD
        c.drawText("Postup", left, y, tp)
        y += 8f
        tp.typeface = Typeface.DEFAULT
        val txt = res.steps.mapIndexed { i, s -> "${i + 1}. $s" }.joinToString("\n") +
            "\n\nŠablony: " + res.draws.joinToString(", ") { "${it.title} – ${layout(it).pages} ${if (layout(it).pages == 1) "list" else "listy"}" } + "."
        val sl = StaticLayout.Builder.obtain(txt, 0, txt.length, tp, 511)
            .setAlignment(TextLayout.Alignment.ALIGN_NORMAL).setLineSpacing(2f, 1f).build()
        c.save(); c.translate(left, y); sl.draw(c); c.restore()
        // kontrolní úsečka (mm)
        c.save(); c.scale(PT, PT)
        Render.prims(c, rulerPrims(15.0, 297.0 - 16.0))
        c.restore()
    }
}

/** Předá hotové PDF systémovému tisku. */
class PdfFileAdapter(private val file: File, private val name: String) : PrintDocumentAdapter() {
    override fun onLayout(old: PrintAttributes?, new: PrintAttributes?, cancel: CancellationSignal?, cb: LayoutResultCallback, extras: Bundle?) {
        if (cancel?.isCanceled == true) { cb.onLayoutCancelled(); return }
        cb.onLayoutFinished(PrintDocumentInfo.Builder(name).setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT).build(), true)
    }

    override fun onWrite(pages: Array<out PageRange>?, dest: ParcelFileDescriptor, cancel: CancellationSignal?, cb: WriteResultCallback) {
        try {
            FileInputStream(file).use { i -> FileOutputStream(dest.fileDescriptor).use { o -> i.copyTo(o) } }
            cb.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
        } catch (e: Exception) {
            cb.onWriteFailed(e.message)
        }
    }
}
