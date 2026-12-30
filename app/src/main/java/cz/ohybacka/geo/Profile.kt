package cz.ohybacka.geo

import kotlin.math.PI
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.sin

enum class ProfType(val label: String) { KRUH("Kruh"), CTVEREC("Čtverec"), OBDELNIK("Obdélník") }

enum class MarkKind { IN, OUT, SIDE }

data class Mark(val s: Double, val kind: MarkKind)

/**
 * Obvod profilu parametrizovaný délkou oblouku s.
 * s = 0 leží uprostřed "vnitřní" strany (x minimální), x míří k vnější straně ohybu.
 */
class Profile(type: ProfType, private val a: Double, bIn: Double) {
    private val b = if (type == ProfType.CTVEREC) a else bIn
    private val round = type == ProfType.KRUH
    val perimeter: Double
    val ex: Double
    val ey: Double
    val corners: List<Double>
    val marks: List<Mark>
    private val verts: List<Pt>
    private val lens: List<Double>

    init {
        if (round) {
            val r = a / 2
            perimeter = PI * a
            ex = r; ey = r
            corners = emptyList()
            marks = listOf(
                Mark(0.0, MarkKind.IN), Mark(perimeter / 4, MarkKind.SIDE), Mark(perimeter / 2, MarkKind.OUT),
                Mark(3 * perimeter / 4, MarkKind.SIDE), Mark(perimeter, MarkKind.IN)
            )
            verts = emptyList(); lens = emptyList()
        } else {
            perimeter = 2 * a + 2 * b
            ex = a / 2; ey = b / 2
            corners = listOf(b / 2, b / 2 + a, 1.5 * b + a, 1.5 * b + 2 * a)
            marks = listOf(
                Mark(0.0, MarkKind.IN), Mark(b / 2 + a / 2, MarkKind.SIDE), Mark(a + b, MarkKind.OUT),
                Mark(1.5 * b + 1.5 * a, MarkKind.SIDE), Mark(perimeter, MarkKind.IN)
            )
            verts = listOf(Pt(-a / 2, 0.0), Pt(-a / 2, b / 2), Pt(a / 2, b / 2), Pt(a / 2, -b / 2), Pt(-a / 2, -b / 2), Pt(-a / 2, 0.0))
            lens = listOf(b / 2, a, b, a, b / 2)
        }
    }

    /** Bod obvodu: x = směr k vnější straně (v rovině ohybu), y = napříč. */
    fun pt(sIn: Double): Pt {
        if (round) {
            val r = a / 2
            val f = sIn / r
            return Pt(-r * cos(f), r * sin(f))
        }
        var s = ((sIn % perimeter) + perimeter) % perimeter
        var i = 0
        while (i < 4 && s > lens[i]) { s -= lens[i]; i++ }
        val q = (s / lens[i]).coerceIn(0.0, 1.0)
        return Pt(verts[i].x + (verts[i + 1].x - verts[i].x) * q, verts[i].y + (verts[i + 1].y - verts[i].y) * q)
    }

    fun samples(s0: Double, s1: Double): List<Double> {
        val n = maxOf(2, ceil((s1 - s0) / 0.5).toInt())
        val out = ArrayList<Double>(n + 8)
        for (i in 0..n) out.add(s0 + (s1 - s0) * i / n)
        for (c in corners) for (k in 0..2) {
            val v = c + k * perimeter
            if (v > s0 && v < s1) out.add(v)
        }
        out.sort()
        return out
    }
}
