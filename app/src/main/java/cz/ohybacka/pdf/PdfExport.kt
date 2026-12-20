package cz.ohybacka.pdf

import android.graphics.pdf.PdfDocument
import android.os.Bundle
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import cz.ohybacka.geo.CalcResult
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream

/** Vytvoří PDF se šablonami v měřítku 1:1 na listech A4. */
object PdfExport {
    private const val PT = (72.0 / 25.4).toFloat()

    fun totalPages(res: CalcResult) = res.draws.sumOf { layout(it).pages }

    fun write(res: CalcResult, out: File) {
        val doc = PdfDocument()
        var num = 1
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
