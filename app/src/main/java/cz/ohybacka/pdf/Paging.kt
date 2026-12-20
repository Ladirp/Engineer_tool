package cz.ohybacka.pdf

import cz.ohybacka.geo.Anchor
import cz.ohybacka.geo.Circle
import cz.ohybacka.geo.Drawing
import cz.ohybacka.geo.Label
import cz.ohybacka.geo.Poly
import cz.ohybacka.geo.Prim
import cz.ohybacka.geo.Pt
import kotlin.math.ceil

const val OVERLAP = 12.0
const val PAGE_MARGIN = 10.0
const val FOOTER = 14.0

/** Rozvržení jedné šablony na listy A4 (s překryvem pro slepení). */
data class Layout(val landscape: Boolean, val pw: Double, val ph: Double, val cw: Double, val ch: Double, val nx: Int, val ny: Int) {
    val pages get() = nx * ny
}

fun layout(d: Drawing): Layout {
    fun opt(land: Boolean): Layout {
        val pw = if (land) 297.0 else 210.0
        val ph = if (land) 210.0 else 297.0
        val cw = pw - 2 * PAGE_MARGIN
        val ch = ph - 2 * PAGE_MARGIN - FOOTER
        val nx = if (d.w <= cw) 1 else ceil((d.w - OVERLAP) / (cw - OVERLAP)).toInt()
        val ny = if (d.h <= ch) 1 else ceil((d.h - OVERLAP) / (ch - OVERLAP)).toInt()
        return Layout(land, pw, ph, cw, ch, nx, ny)
    }
    val p = opt(false); val l = opt(true)
    return if (l.pages < p.pages) l else p
}

/** Soutiskové křížky v souřadnicích šablony – na obou sousedních listech na stejném místě. */
fun regMarks(d: Drawing, o: Layout): List<Prim> {
    val out = ArrayList<Prim>()
    fun cross(x: Double, y: Double) {
        out += Circle(x, y, 2.2)
        out += Poly(listOf(Pt(x - 4, y), Pt(x + 4, y)), width = 0.2)
        out += Poly(listOf(Pt(x, y - 4), Pt(x, y + 4)), width = 0.2)
    }
    for (c in 1 until o.nx) {
        val xm = c * (o.cw - OVERLAP) + OVERLAP / 2
        var y = 15.0
        while (y < d.h - 5) { cross(xm, y); y += 45 }
    }
    for (r in 1 until o.ny) {
        val ym = r * (o.ch - OVERLAP) + OVERLAP / 2
        var x = 15.0
        while (x < d.w - 5) { cross(x, ym); x += 45 }
    }
    return out
}

/** Prvky okraje listu (střih, popis, kontrolní úsečka) v souřadnicích listu (mm). */
fun pageChrome(d: Drawing, o: Layout, r: Int, c: Int, k: Int): List<Prim> {
    val p = ArrayList<Prim>()
    val m = PAGE_MARGIN
    if (c > 0) {
        p += Poly(listOf(Pt(m + OVERLAP / 2, m), Pt(m + OVERLAP / 2, m + o.ch)), width = 0.2, dash = floatArrayOf(3f, 2f))
        p += Label(7.5, m + o.ch / 2, "✂ ustřihnout a přiložit na list vlevo (křížky na sebe)", 2.6, 0xFF444444.toInt(), anchor = Anchor.MIDDLE, rot = -90.0)
    }
    if (r > 0) {
        p += Poly(listOf(Pt(m, m + OVERLAP / 2), Pt(m + o.cw, m + OVERLAP / 2)), width = 0.2, dash = floatArrayOf(3f, 2f))
        p += Label(m + o.cw / 2, 8.5, "✂ ustřihnout a přiložit na list nad ním (křížky na sebe)", 2.6, 0xFF444444.toInt(), anchor = Anchor.MIDDLE)
    }
    val fy = o.ph - m - 4
    val pos = if (o.pages > 1) " (řada ${r + 1}, sloupec ${c + 1})" else ""
    p += Label(m, fy, "Ohýbačka · ${d.title} · list $k/${o.pages}$pos", 3.0)
    p += Label(m, fy + 4.5, "Tisknout ve skutečné velikosti 100 %", 2.6, 0xFF555555.toInt())
    p += rulerPrims(o.pw - m - 50, fy)
    return p
}

fun rulerPrims(rx: Double, y: Double): List<Prim> {
    val p = ArrayList<Prim>()
    p += Poly(listOf(Pt(rx, y), Pt(rx + 50, y)), width = 0.3)
    for (t in 0..50 step 10) p += Poly(listOf(Pt(rx + t, y - if (t % 50 == 0) 3.0 else 1.5), Pt(rx + t, y)), width = 0.3)
    p += Label(rx + 25, y + 4.5, "kontrola měřítka: přesně 50 mm", 2.6, anchor = Anchor.MIDDLE)
    return p
}
