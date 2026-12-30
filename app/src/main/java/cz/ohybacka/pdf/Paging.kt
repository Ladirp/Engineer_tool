package cz.ohybacka.pdf

import cz.ohybacka.geo.Anchor
import cz.ohybacka.geo.Circle
import cz.ohybacka.geo.Col
import cz.ohybacka.geo.Drawing
import cz.ohybacka.geo.Label
import cz.ohybacka.geo.Poly
import cz.ohybacka.geo.Prim
import cz.ohybacka.geo.Pt

private const val A4_SHORT = 210.0
private const val A4_LONG = 297.0
private const val OVERLAP = 12.0
const val PAGE_MARGIN = 6.0
private const val FOOTER = 6.0
const val LABEL_H = 4.0
private const val GAP = 3.0
const val LETTERS = "ABCDEFGH"

private fun pageW(landscape: Boolean) = if (landscape) A4_LONG else A4_SHORT
private fun pageH(landscape: Boolean) = if (landscape) A4_SHORT else A4_LONG

/** Rozdělení šablony na k sloupců × m řad dílů (díly se překrývají o OVERLAP). */
data class Split(val k: Int, val m: Int, val w: Double, val h: Double) {
    val count get() = k * m
    fun x0(c: Int) = c * (w - OVERLAP)
    fun y0(r: Int) = r * (h - OVERLAP)
}

data class Piece(val di: Int, val n: Int, val r: Int, val c: Int, val sp: Split) {
    val bw get() = sp.w
    val bh get() = sp.h + LABEL_H
}

data class Placed(val p: Piece, val x: Double, val y: Double, val rot: Boolean)

data class Plan(val landscape: Boolean, val splits: List<Split>, val pages: List<List<Placed>>) {
    val pw get() = pageW(landscape)
    val ph get() = pageH(landscape)
}

private fun splits(d: Drawing): List<Split> {
    val out = ArrayList<Split>()
    val minD = A4_SHORT - 2 * PAGE_MARGIN
    val maxD = A4_LONG - 2 * PAGE_MARGIN
    for (k in 1..8) for (m in 1..4) {
        val w = (d.w + (k - 1) * OVERLAP) / k
        val h = (d.h + (m - 1) * OVERLAP) / m
        if (minOf(w, h + LABEL_H) > minD || maxOf(w, h + LABEL_H) > maxD) continue
        if ((k > 1 && w < OVERLAP * 3) || (m > 1 && h < OVERLAP * 3)) continue
        out += Split(k, m, w, h)
    }
    return out
}

/** Skládání dílů do řádků („polic“) na nejvýš [maxPages] listů; díl se smí otočit o 90°. Vrací null, když se nevejdou. */
private fun pack(pieces: List<Piece>, landscape: Boolean, maxPages: Int): List<List<Placed>>? {
    val uw = pageW(landscape) - 2 * PAGE_MARGIN + 1e-6
    val uh = pageH(landscape) - 2 * PAGE_MARGIN - FOOTER + 1e-6
    val pages = ArrayList<MutableList<Placed>>()
    var pg: MutableList<Placed>? = null
    var sx = 0.0; var sy = 0.0; var sh = 0.0
    for (p in pieces) {
        val dims = listOf(Triple(p.bw, p.bh, false), Triple(p.bh, p.bw, true))
        var done = false
        if (pg != null) for ((w, h, rot) in dims) if (sx + w <= uw && sy + h <= uh) {
            pg.add(Placed(p, sx, sy, rot)); sx += w + GAP; sh = maxOf(sh, h); done = true; break
        }
        if (!done && pg != null) {
            val ny = sy + sh + GAP
            for ((w, h, rot) in dims) if (w <= uw && ny + h <= uh) {
                sy = ny; sh = h; pg.add(Placed(p, 0.0, sy, rot)); sx = w + GAP; done = true; break
            }
        }
        if (!done && pages.size < maxPages) for ((w, h, rot) in dims) if (w <= uw && h <= uh) {
            pg = ArrayList(); pages.add(pg); sy = 0.0; sh = h; pg.add(Placed(p, 0.0, 0.0, rot)); sx = w + GAP; done = true; break
        }
        if (!done) return null
    }
    return pages
}

/** Najde rozdělení a rozložení s nejmenším počtem listů (při shodě nejméně dílů). */
fun plan(draws: List<Drawing>): Plan? {
    val opts = draws.map { splits(it) }
    var best: Plan? = null
    var bestPages = Int.MAX_VALUE
    var bestPieces = Int.MAX_VALUE
    fun rec(i: Int, ch: List<Split>) {
        if (i == draws.size) {
            val pieces = ArrayList<Piece>()
            ch.forEachIndexed { di, sp ->
                var n = 0
                for (r in 0 until sp.m) for (c in 0 until sp.k) pieces += Piece(di, ++n, r, c, sp)
            }
            for (land in listOf(false, true)) {
                // horší rozložení než dosud nejlepší nemá smysl dokončovat
                val limit = if (pieces.size < bestPieces) bestPages else bestPages - 1
                val pages = pack(pieces, land, limit) ?: continue
                bestPages = pages.size; bestPieces = pieces.size; best = Plan(land, ch, pages)
            }
            return
        }
        for (sp in opts[i]) rec(i + 1, ch + sp)
    }
    rec(0, emptyList())
    return best
}

/** Soutiskové křížky v souřadnicích šablony – na obou sousedních dílech na stejném místě. */
fun regMarks(d: Drawing, sp: Split): List<Prim> {
    val out = ArrayList<Prim>()
    fun cross(x: Double, y: Double) {
        out += Circle(x, y, 2.2)
        out += Poly(listOf(Pt(x - 4, y), Pt(x + 4, y)), width = 0.2)
        out += Poly(listOf(Pt(x, y - 4), Pt(x, y + 4)), width = 0.2)
    }
    for (c in 1 until sp.k) {
        val xm = sp.x0(c) + OVERLAP / 2
        var y = 15.0
        while (y < d.h - 5) { cross(xm, y); y += 40 }
    }
    for (r in 1 until sp.m) {
        val ym = sp.y0(r) + OVERLAP / 2
        var x = 15.0
        while (x < d.w - 5) { cross(x, ym); x += 40 }
    }
    return out
}

private val CUT_DASH = floatArrayOf(3f, 2f)

/** Popisek a čáry střihu dílu v lokálních souřadnicích dílu (0,0 = levý horní roh obsahu). */
fun pieceChrome(d: Drawing, pc: Piece): List<Prim> {
    val p = ArrayList<Prim>()
    val sp = pc.sp
    p += Poly(listOf(Pt(0.0, 0.0), Pt(sp.w, 0.0), Pt(sp.w, sp.h), Pt(0.0, sp.h)), 0xFFBBBBBB.toInt(), 0.2, closed = true)
    if (pc.c > 0) {
        p += Poly(listOf(Pt(OVERLAP / 2, 0.0), Pt(OVERLAP / 2, sp.h)), width = 0.25, dash = CUT_DASH)
        p += Label(OVERLAP / 2 - 1, sp.h - 3, "✂", 3.5, anchor = Anchor.MIDDLE)
    }
    if (pc.r > 0) {
        p += Poly(listOf(Pt(0.0, OVERLAP / 2), Pt(sp.w, OVERLAP / 2)), width = 0.25, dash = CUT_DASH)
        p += Label(3.0, OVERLAP / 2 - 1, "✂", 3.5)
    }
    val id = "${LETTERS[pc.di]}${pc.n}"
    var lab = if (sp.count > 1) "$id · ${d.title} · díl ${pc.n}/${sp.count}" else "$id · ${d.title}"
    if (pc.c > 0) lab += " · ustřihni po ✂ a přilož na ${LETTERS[pc.di]}${pc.n - 1}"
    else if (pc.r > 0) lab += " · ustřihni po ✂ a přilož na ${LETTERS[pc.di]}${pc.n - sp.k}"
    p += Label(0.0, -1.6, lab, 2.8, Col.BLUE, bold = true)
    return p
}

/** Patička listu: číslo listu a kontrolní úsečka 50 mm (souřadnice listu v mm). */
fun pageFooter(pl: Plan, pageIndex: Int): List<Prim> {
    val p = ArrayList<Prim>()
    val fy = pl.ph - PAGE_MARGIN - 1.5
    p += Label(PAGE_MARGIN, fy, "Ohýbačka · list ${pageIndex + 1}/${pl.pages.size} · tisknout ve skutečné velikosti 100 %", 2.8)
    val rx = pl.pw - PAGE_MARGIN - 50
    p += Poly(listOf(Pt(rx, fy - 4), Pt(rx + 50, fy - 4)), width = 0.3)
    for (t in 0..50 step 10) p += Poly(listOf(Pt(rx + t, fy - 4 - if (t % 50 == 0) 3.0 else 1.5), Pt(rx + t, fy - 4)), width = 0.3)
    p += Label(rx + 25, fy, "kontrola měřítka: přesně 50 mm", 2.6, anchor = Anchor.MIDDLE)
    return p
}
