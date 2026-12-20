package cz.ohybacka.geo

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.round
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tan

fun f1(v: Double): String {
    val r = round(v * 10) / 10
    return if (abs(r - round(r)) < 1e-9) round(r).toLong().toString() else String.format("%.1f", r).replace('.', ',')
}

private const val RAD = PI / 180

data class ElbowParams(
    val prof: ProfType = ProfType.KRUH,
    val a: Double = 130.0,
    val b: Double = 60.0,
    val angle: Double = 90.0,
    val welds: Int = 3,
    val radius: Double = 130.0,
    val straight: Double = 40.0,
    val mode: PrintMode = PrintMode.FULL,
)

data class TeeParams(
    val mainRound: Boolean = true,
    val ma: Double = 130.0,
    val mb: Double = 100.0,
    val prof: ProfType = ProfType.KRUH,
    val a: Double = 100.0,
    val b: Double = 60.0,
    val angle: Double = 90.0,
    val length: Double = 40.0,
    val mode: PrintMode = PrintMode.FULL,
)

/** Způsob tisku šablony. */
enum class PrintMode(val label: String) {
    FULL("Celý profil (bez kompromisů, více listů)"),
    PAIR("Dvě poloviny zrcadlené přes vodorovnou osu (úspora papíru, slepit)"),
    HALF("Jen polovina (obkreslit 2× s překlopením)"),
}

private class Names(val inn: String, val out: String, val side: String) {
    fun of(k: MarkKind) = when (k) { MarkKind.IN -> inn; MarkKind.OUT -> out; MarkKind.SIDE -> side }
}

private fun dash(vararg v: Float) = v

/** Zrcadlení přes vodorovnou čáru y = yb; texty vzhůru nohama (po otočení dílu o 180° se čtou správně). */
private fun mirror(list: List<Prim>, yb: Double): List<Prim> = list.map { p ->
    when (p) {
        is Poly -> p.copy(pts = p.pts.map { Pt(it.x, 2 * yb - it.y) })
        is Circle -> p.copy(cy = 2 * yb - p.cy)
        is Label -> p.copy(
            y = 2 * yb - p.y, rot = p.rot + 180.0,
            anchor = when (p.anchor) { Anchor.START -> Anchor.END; Anchor.END -> Anchor.START; else -> Anchor.MIDDLE },
        )
    }
}

/** Šablona k obtočení kolem trubky: díl leží mezi křivkami bot(s) a top(s). */
private fun wrapTemplate(
    pr: Profile, mode: PrintMode, bot: (Double) -> Double, top: (Double) -> Double,
    title: String, sub: String, names: Names, count: Int,
    midZ: Double? = null, topLabel: String? = null, botLabel: String? = null, straight: Boolean = false,
): Drawing {
    val pair = mode == PrintMode.PAIR && straight
    val half = mode != PrintMode.FULL
    val s1 = if (half) pr.perimeter / 2 else pr.perimeter
    val tab = if (half) 0.0 else 12.0
    val all = pr.samples(0.0, s1 + tab)
    val main = all.filter { it <= s1 + 1e-9 }
    var zmax = -1e9; var zmin = 1e9
    for (s in all) { zmax = maxOf(zmax, top(s)); zmin = minOf(zmin, bot(s)) }
    val ml = if (pair) 15.0 else 8.0; val mr = 8.0
    val mt = if (pair) 1.5 else 14.0; val mb = if (pair) 0.0 else 6.0
    fun x(s: Double) = ml + s
    fun y(z: Double) = mt + (zmax - z)
    val yb = y(zmin)
    val w = ml + s1 + tab + mr
    val h = if (pair) 2 * yb else mt + (zmax - zmin) + mb
    val p = ArrayList<Prim>()
    val texts = ArrayList<Prim>()
    val tp = main.map { Pt(x(it), y(top(it))) }
    val bp = main.map { Pt(x(it), y(bot(it))) }
    p += Poly(tp + bp.reversed(), stroke = null, fill = Col.FILL, closed = true)
    if (tab > 0) {
        p += Poly(listOf(Pt(x(s1), mt - 3), Pt(x(s1) + tab, mt - 3), Pt(x(s1) + tab, mt + zmax - zmin + 3), Pt(x(s1), mt + zmax - zmin + 3)),
            stroke = 0xFF888888.toInt(), width = 0.25, dash = dash(1.5f, 1f), fill = Col.TAB, closed = true)
        texts += Label(x(s1) + tab / 2 + 1.2, mt + (zmax - zmin) / 2, "přesah – podlepit", 2.8, 0xFF555555.toInt(), anchor = Anchor.MIDDLE, rot = 90.0)
        val st = all.filter { it >= s1 - 1e-9 }
        p += Poly(st.map { Pt(x(it), y(top(it))) }, width = 0.3, dash = dash(1.2f, 0.8f))
        p += Poly(st.map { Pt(x(it), y(bot(it))) }, width = 0.3, dash = dash(1.2f, 0.8f))
    }
    for (c in pr.corners) if (c < s1) p += Poly(listOf(Pt(x(c), y(top(c))), Pt(x(c), y(bot(c)))), Col.GREY, 0.25, dash(3f, 1.5f))
    for (m in pr.marks) {
        if (m.s > s1 + 1e-9) continue
        val col = if (m.kind == MarkKind.SIDE) Col.BLUE else Col.RED
        val y1 = if (pair) y(top(m.s)) else mt - 4
        val y2 = if (pair) yb else h - mb + 3
        p += Poly(listOf(Pt(x(m.s), y1), Pt(x(m.s), y2)), col, 0.3, dash(5f, 1.2f, 1f, 1.2f))
        val an = when {
            m.s < 1e-6 -> Anchor.START
            abs(m.s - s1) < 1e-6 && tab == 0.0 -> Anchor.END
            else -> Anchor.MIDDLE
        }
        val lx = x(m.s) + when (an) { Anchor.START -> 0.8; Anchor.END -> -0.8; else -> 0.0 }
        texts += Label(lx, if (pair) yb - 2 else mt - 4.8, names.of(m.kind), 2.8, col, bold = true, anchor = an)
    }
    if (midZ != null) p += Poly(listOf(Pt(x(0.0), y(midZ)), Pt(x(s1), y(midZ))), 0xFF666666.toInt(), 0.2, dash(4f, 2f))
    p += Poly(tp, width = 0.5)
    p += Poly(bp, width = 0.5)
    p += Poly(listOf(Pt(x(0.0), y(top(0.0))), Pt(x(0.0), y(bot(0.0)))), width = 0.35)
    p += Poly(listOf(Pt(x(s1), y(top(s1))), Pt(x(s1), y(bot(s1)))), width = 0.35)
    if (pair) {
        texts += Label(x(4.0), yb - 8, title.substringBefore(" – vyrobit") + " – dvě poloviny", 3.0, bold = true)
        texts += Label(x(4.0), yb - 12.5, "rozstřihni po rovné čáře, dolní polovinu otoč o 180° a přilož vedle horní (vnější strana k vnější)", 2.4, Col.DARK)
        texts += Label(x(4.0), yb - 16, sub, 2.4, Col.DARK)
    } else {
        texts += Label(ml, 4.6, title, 3.4, bold = true)
        texts += Label(ml + title.length * 3.4 * 0.6 + 3, 4.6, sub, 2.7, Col.DARK)
        val sl = s1 * 0.125
        if (topLabel != null) texts += Label(x(sl), y(top(sl)) + 5, topLabel, 2.8, Col.DARK, anchor = Anchor.MIDDLE)
        if (botLabel != null) texts += Label(x(sl), y(bot(sl)) - 2, botLabel, 2.8, Col.DARK, anchor = Anchor.MIDDLE)
    }
    val out = ArrayList<Prim>(p + texts)
    if (pair) {
        out += mirror(p, yb)
        out += mirror(texts.filter { it is Label && it.rot == 0.0 }, yb)
        // přesah na lepení u dolní poloviny (po otočení bude u vnitřní strany)
        fun ly(s: Double) = 2 * yb - y(top(s))
        out += Poly(listOf(Pt(x(0.0), yb), Pt(x(0.0) - 12, yb), Pt(x(0.0) - 12, ly(12.0)), Pt(x(0.0), ly(0.0))),
            0xFF888888.toInt(), 0.25, dash(1.5f, 1f), fill = Col.TAB, closed = true)
        out += Poly(pr.samples(0.0, 12.0).map { Pt(x(0.0) - it, ly(it)) }, width = 0.3, dash = dash(1.2f, 0.8f))
        out += Label(x(0.0) - 5, yb + 20, "přesah – podlepit", 2.6, 0xFF555555.toInt(), anchor = Anchor.MIDDLE, rot = -90.0)
        out += Poly(listOf(Pt(x(0.0) - 12, yb), Pt(x(s1), yb)), width = 0.5)
        out += Label(x(s1) + 1, yb + 1, "✂", 4.0)
    }
    return Drawing(w, h, out, title, count)
}

private fun profText(t: ProfType, a: Double, b: Double) = when (t) {
    ProfType.KRUH -> "Ø ${f1(a)}"
    ProfType.CTVEREC -> "${f1(a)} × ${f1(a)}"
    ProfType.OBDELNIK -> "${f1(a)} × ${f1(b)}"
}

private fun svary(n: Int) = when { n == 1 -> "svar"; n < 5 -> "svary"; else -> "svarů" }

fun elbow(pp: ElbowParams): CalcResult {
    val warn = ArrayList<String>()
    // řez nejvýš 60° od kolmice, jinak by šablona nedávala smysl
    val nMin = kotlin.math.ceil(pp.angle / 120.0 - 1e-9).toInt().coerceAtLeast(1)
    val n = maxOf(pp.welds.coerceIn(1, 20), nMin)
    if (n > pp.welds) warn += "Pro ohyb ${f1(pp.angle)}° jsou potřeba aspoň $nMin ${svary(nMin)}, počítám s $n."
    val pr = Profile(pp.prof, pp.a, pp.b)
    val cutDeg = pp.angle / (2 * n)
    val t = tan(cutDeg * RAD)
    val hw = pr.ex
    val r = pp.radius
    val tt = pp.straight
    if (r < hw && n > 1) warn += "Poloměr ohybu je menší než polovina profilu (${f1(hw)} mm): střední segmenty by na vnitřní straně zanikly. Zvyš poloměr nebo sniž počet svarů."
    if (tt + (r - hw) * t < 0) warn += "Rovný konec je příliš krátký, na vnitřní straně by zanikl."
    val sub = "${profText(pp.prof, pp.a, pp.b)} mm · ohyb ${f1(pp.angle)}° · $n ${svary(n)} · řez pod ${f1(cutDeg)}°"
    fun x(s: Double) = pr.pt(s).x
    val midIn = 2 * (r - hw) * t; val midOut = 2 * (r + hw) * t
    val endIn = tt + (r - hw) * t; val endOut = tt + (r + hw) * t
    val names = Names("VNITŘNÍ STRANA", "VNĚJŠÍ STRANA", "BOK")
    val draws = ArrayList<Drawing>()
    draws += wrapTemplate(pr, pp.mode, { -tt }, { s -> r * t + x(s) * t },
        "Koncový segment – vyrobit 2×", "$sub · délka vnitřní ${f1(endIn)} / vnější ${f1(endOut)} mm", names, 2,
        topLabel = "řez – svar", botLabel = "rovný konec trubky", straight = true)
    if (n > 1) draws += wrapTemplate(pr, pp.mode, { s -> -(r * t + x(s) * t) }, { s -> r * t + x(s) * t },
        "Střední segment – vyrobit ${n - 1}×", "$sub · délka vnitřní ${f1(midIn)} / vnější ${f1(midOut)} mm", names, n - 1,
        midZ = 0.0, topLabel = "řez – svar", botLabel = "řez – svar")
    // boční pohled
    val d = pp.angle * RAD / n
    val polys = ArrayList<List<Pt>>()
    var c = Pt(0.0, 0.0)
    for (j in 0..n) {
        val ph = j * d
        val dx = cos(ph); val dy = sin(ph); val nx = sin(ph); val ny = -cos(ph)
        val len = if (j == 0 || j == n) tt + r * t else 2 * r * t
        val ts = if (j == 0) 0.0 else t
        val te = if (j == n) 0.0 else t
        val ce = Pt(c.x + len * dx, c.y + len * dy)
        fun q(p: Pt, k: Double, m: Double) = Pt(p.x + k * hw * nx + m * hw * dx, p.y + k * hw * ny + m * hw * dy)
        polys += listOf(q(c, 1.0, -ts), q(ce, 1.0, te), q(ce, -1.0, -te), q(c, -1.0, ts))
        c = ce
    }
    val tot = 2 * tt + 2 * n * r * t
    val stats = listOf(
        "${f1(cutDeg)}°" to "úhel řezu",
        "${n + 1} ks" to "segmentů",
        "${f1(tot)} mm" to "délka trubky v ose",
        "${f1(pr.perimeter)} mm" to "obvod profilu",
    )
    val steps = listOf(
        "Vytiskni šablony ve skutečné velikosti (měřítko 100 %) a přeměř kontrolní úsečku 50 mm.",
        "Vystřihni díly (A1, A2…) a slep je podle křížků: u navazujícího dílu ustřihni okraj po čárkované čáře ✂ a přilož ho na předchozí díl.",
        "Vystřihni šablonu po obrysu. Silné čáry jsou čáry řezu, modrošedá plocha je díl, který zůstává.",
        if (pp.mode == PrintMode.PAIR) "Koncový segment: rozstřihni šablonu po rovné čáře, dolní polovinu otoč o 180° a přilož ji vedle horní (vnější strana k vnější), spoj páskou. Pak ji obtoč kolem trubky a přelep přes přesah." +
            (if (n > 1) " Střední segment má poloviční šablonu: obtoč ji kolem poloviny trubky, obkresli, překlop na druhou polovinu a obkresli znovu." else "")
        else if (pp.mode == PrintMode.HALF) "Šablona je poloviční: obtoč ji kolem poloviny trubky od VNITŘNÍ k VNĚJŠÍ straně, obkresli, překlop podél krajních čar na druhou polovinu a obkresli znovu."
        else "Obtoč šablonu kolem trubky, přelož přes podlepovací přesah tak, aby čáry navazovaly, a přilep páskou. U hranatých profilů srovnej čárkované čáry s hranami.",
        "Na všech segmentech si fixou vyznač VNITŘNÍ a VNĚJŠÍ stranu, obkresli řezné čáry a ořízni bruskou.",
        "Segmenty lze řezat za sebou z jedné trubky: každý další segment se při skládání otočí o 180° kolem své osy.",
        "Slícuj segmenty vnitřní stranou k sobě, nastehuj, zkontroluj úhel ${f1(pp.angle)}° a svař.",
    )
    val params = listOf(
        "Profil" to "${profText(pp.prof, pp.a, pp.b)} mm",
        "Úhel ohybu" to "${f1(pp.angle)}°",
        "Počet svarů / segmentů" to "$n / ${n + 1}",
        "Poloměr ohybu (osa)" to "${f1(r)} mm",
        "Rovný konec" to "${f1(tt)} mm",
        "Úhel řezu (od kolmice)" to "${f1(cutDeg)}°",
        "Střední segment vnitřní / vnější" to if (n > 1) "${f1(midIn)} / ${f1(midOut)} mm" else "–",
        "Koncový segment vnitřní / vnější" to "${f1(endIn)} / ${f1(endOut)} mm",
        "Délka trubky v ose (řezy za sebou)" to "${f1(tot)} mm",
    )
    return CalcResult("Segmentové koleno", draws, warn, stats, polys, steps, params)
}

fun tee(pp: TeeParams): CalcResult {
    val pr = Profile(pp.prof, pp.a, pp.b)
    val warn = ArrayList<String>()
    val r1 = pp.ma / 2
    val w1 = pp.ma
    val h1 = if (pp.mainRound) pp.ma else pp.mb
    val ok = if (pp.mainRound) pr.ey <= r1 + 1e-9 else pr.ey <= w1 / 2 + 1e-9
    if (!ok) warn += "Odbočka je širší než hlavní trubka, zmenši rozměr odbočky napříč."
    val g = pp.angle.coerceIn(15.0, 90.0) * RAD
    val sg = sin(g); val cg = cos(g)
    fun zs(v: Double) = if (pp.mainRound) sqrt(maxOf(0.0, r1 * r1 - v * v)) else h1 / 2
    fun tt(s: Double): Double { val p = pr.pt(s); return (zs(p.y) - p.x * cg) / sg }
    var tmin = 1e9; var tmax = -1e9
    val samp = pr.samples(0.0, pr.perimeter)
    for (s in samp) { val q = tt(s); tmin = minOf(tmin, q); tmax = maxOf(tmax, q) }
    val names = if (pp.angle >= 89.99) Names("PODÉL OSY HL. TRUBKY", "PODÉL OSY HL. TRUBKY", "BOK (sedlo)")
    else Names("OSTRÝ ÚHEL", "TUPÝ ÚHEL", "BOK (sedlo)")
    val mainTxt = if (pp.mainRound) "Ø ${f1(pp.ma)}" else "${f1(pp.ma)} × ${f1(pp.mb)}"
    val sub = "odbočka ${profText(pp.prof, pp.a, pp.b)} mm na $mainTxt mm · úhel ${f1(pp.angle)}°"
    val draws = ArrayList<Drawing>()
    draws += wrapTemplate(pr, pp.mode, { 0.0 }, { s -> tt(s) - tmin + pp.length },
        "Odbočka – konec trubky (sedlo)", sub, names, 1,
        topLabel = "řez – svar na hlavní trubku", botLabel = "rovná referenční čára", straight = true)
    // otvor v hlavní trubce
    val pts = samp.map { s ->
        val p = pr.pt(s); val t = tt(s)
        val xx = t * cg - p.x * sg
        val aa = if (pp.mainRound) r1 * asin((p.y / r1).coerceIn(-1.0, 1.0)) else p.y
        Pt(xx, aa)
    }
    val x0 = pts.minOf { it.x }; val x1 = pts.maxOf { it.x }
    val a0 = pts.minOf { it.y }; val a1 = pts.maxOf { it.y }
    val m = 25.0
    val wd = x1 - x0 + 2 * m; val hd = a1 - a0 + 2 * m + 10
    fun px(v: Double) = m + v - x0
    fun py(v: Double) = m + 10 + (a1 - v)
    val hp = ArrayList<Prim>()
    hp += Poly(listOf(Pt(1.0, 1.0), Pt(wd - 1, 1.0), Pt(wd - 1, hd - 1), Pt(1.0, hd - 1)), 0xFF999999.toInt(), 0.25, dash(2f, 1f), closed = true)
    hp += Poly(listOf(Pt(2.0, py(0.0)), Pt(wd - 2, py(0.0))), Col.BLUE, 0.3, dash(5f, 1.2f, 1f, 1.2f))
    val xa = (if (pp.mainRound) r1 else h1 / 2) * cg / sg
    hp += Poly(listOf(Pt(px(xa), 2.0), Pt(px(xa), hd - 2)), Col.BLUE, 0.3, dash(5f, 1.2f, 1f, 1.2f))
    if (!pp.mainRound) for (aa in listOf(w1 / 2, -w1 / 2)) if (py(aa) > 2 && py(aa) < hd - 2)
        hp += Poly(listOf(Pt(2.0, py(aa)), Pt(wd - 2, py(aa))), Col.GREY, 0.25, dash(3f, 1.5f))
    hp += Poly(pts.map { Pt(px(it.x), py(it.y)) }, Col.BLACK, 0.5, fill = Col.HOLE, closed = true)
    hp += Label(3.0, 6.0, "Otvor v hlavní trubce", 4.0, bold = true)
    hp += Label(3.0, 11.0, sub, 3.0, Col.DARK)
    hp += Label(wd - 3, py(0.0) - 1.2, "horní přímka hlavní trubky (rovnoběžně s osou)", 2.6, Col.BLUE, anchor = Anchor.END)
    hp += Label(px(xa) + 1.2, hd - 4, "osa odbočky", 2.6, Col.BLUE)
    hp += Label(px((x0 + x1) / 2), py((a0 + a1) / 2), "vyříznout", 3.0, Col.RED, bold = true, anchor = Anchor.MIDDLE)
    hp += Label(3.0, hd - 4, "otvor ${f1(x1 - x0)} × ${f1(a1 - a0)} mm (po obvodu)", 2.6, Col.DARK)
    draws += Drawing(wd, hd, hp, "Otvor v hlavní trubce", 1)
    // boční pohled
    val ex = pr.ex
    fun p2(t: Double, u: Double) = Pt(t * cg - u * sg, t * sg + u * cg)
    val ta = (zs(0.0) - ex * cg) / sg
    val tb = (zs(0.0) + ex * cg) / sg
    val ttop = tmax + pp.length + 20
    val halfLen = maxOf(pp.ma, pp.a) * 1.2 + abs(ttop * cg)
    val polys = listOf(
        listOf(Pt(-halfLen, -h1 / 2), Pt(halfLen, -h1 / 2), Pt(halfLen, h1 / 2), Pt(-halfLen, h1 / 2)),
        listOf(p2(tb, -ex), p2(ttop, -ex), p2(ttop, ex), p2(ta, ex)),
    )
    val steps = listOf(
        "Vytiskni šablony ve skutečné velikosti (měřítko 100 %) a přeměř kontrolní úsečku 50 mm.",
        "Vystřihni díly (A1, A2…) a slep je podle křížků: u navazujícího dílu ustřihni okraj po čárkované čáře ✂ a přilož ho na předchozí díl.",
        if (pp.mode == PrintMode.PAIR) "Šablonu odbočky rozstřihni po rovné čáře, dolní polovinu otoč o 180° a přilož vedle horní, spoj páskou, obtoč kolem odbočky a přelep přes přesah."
        else if (pp.mode == PrintMode.HALF) "Šablona odbočky je poloviční: obtoč ji kolem poloviny odbočky, obkresli, překlop podél krajních čar a obkresli druhou polovinu."
        else "Šablonu odbočky obtoč kolem trubky odbočky tak, aby rovná referenční čára ležela v kolmé rovině, a slep přes přesah.",
        "Červené čáry natoč do roviny obou os. Modré čáry BOK leží na boku hlavní trubky, v nejhlubším místě sedla.",
        "Šablonu otvoru přilož na hlavní trubku: modrou vodorovnou čáru na horní přímku trubky, svislou na místo osy odbočky. Papír se ohýbá po obvodu.",
        "Obkresli, ořízni bruskou, slícuj, nastehuj a svař.",
    )
    val stats = listOf(
        "${f1(tmax - tmin)} mm" to "hloubka sedla",
        "${f1(x1 - x0)} mm" to "délka otvoru",
        "${f1(a1 - a0)} mm" to "šířka otvoru po obvodu",
        "${f1(pr.perimeter)} mm" to "obvod odbočky",
    )
    val params = listOf(
        "Hlavní trubka" to "$mainTxt mm",
        "Odbočka" to "${profText(pp.prof, pp.a, pp.b)} mm",
        "Úhel odbočky" to "${f1(pp.angle)}°",
        "Hloubka sedla" to "${f1(tmax - tmin)} mm",
        "Otvor v hlavní trubce" to "${f1(x1 - x0)} × ${f1(a1 - a0)} mm",
    )
    return CalcResult("T-spoj (odbočka)", draws, warn, stats, polys, steps, params)
}
