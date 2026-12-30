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
import kotlin.math.roundToInt

/** Vytvoří PDF se šablonami v měřítku 1:1 na listech A4. */
object PdfExport {
    private const val PT = (72.0 / 25.4).toFloat()

    fun write(res: CalcResult, out: File) {
        val pl = plan(res.draws) ?: throw IllegalStateException("Šablonu nelze rozložit na A4.")
        val regs = res.draws.mapIndexed { i, d -> regMarks(d, pl.splits[i]) }
        val doc = PdfDocument()
        val wpt = (pl.pw * PT).roundToInt()
        val hpt = (pl.ph * PT).roundToInt()
        pl.pages.forEachIndexed { pi, items ->
            val page = doc.startPage(PdfDocument.PageInfo.Builder(wpt, hpt, pi + 1).create())
            val cv = page.canvas
            cv.save()
            cv.scale(PT, PT)
            for (it in items) {
                val pc = it.p; val sp = pc.sp; val d = res.draws[pc.di]
                val x = (PAGE_MARGIN + it.x).toFloat(); val y = (PAGE_MARGIN + it.y).toFloat()
                cv.save()
                if (it.rot) { cv.translate(x + sp.h.toFloat(), y); cv.rotate(90f) } else cv.translate(x, y + LABEL_H.toFloat())
                cv.save()
                cv.clipRect(0f, 0f, sp.w.toFloat(), sp.h.toFloat())
                cv.translate(-sp.x0(pc.c).toFloat(), -sp.y0(pc.r).toFloat())
                Render.drawing(cv, d)
                Render.prims(cv, regs[pc.di])
                cv.restore()
                Render.prims(cv, pieceChrome(d, pc))
                cv.restore()
            }
            Render.prims(cv, pageFooter(pl, pi))
            cv.restore()
            doc.finishPage(page)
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
