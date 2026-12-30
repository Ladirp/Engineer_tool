package cz.ohybacka.pdf

import android.graphics.Canvas
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Typeface
import cz.ohybacka.geo.Anchor
import cz.ohybacka.geo.Bounds
import cz.ohybacka.geo.Circle
import cz.ohybacka.geo.Col
import cz.ohybacka.geo.Drawing
import cz.ohybacka.geo.Label
import cz.ohybacka.geo.Poly
import cz.ohybacka.geo.Prim
import cz.ohybacka.geo.Pt

/** Kreslí primitiva v milimetrech na android.graphics.Canvas (obrazovka i PDF). */
object Render {
    private val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeJoin = Paint.Join.ROUND }
    private val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val text = Paint(Paint.ANTI_ALIAS_FLAG).apply { isLinearText = true; isSubpixelText = true }

    @Synchronized fun drawing(c: Canvas, d: Drawing) = prims(c, d.prims)

    @Synchronized fun prims(c: Canvas, list: List<Prim>) {
        for (p in list) when (p) {
            is Poly -> poly(c, p)
            is Label -> label(c, p)
            is Circle -> {
                stroke.color = Col.BLACK; stroke.strokeWidth = p.width.toFloat(); stroke.pathEffect = null
                c.drawCircle(p.cx.toFloat(), p.cy.toFloat(), p.r.toFloat(), stroke)
            }
        }
    }

    private fun path(pts: List<Pt>, closed: Boolean): Path {
        val path = Path()
        pts.forEachIndexed { i, pt -> if (i == 0) path.moveTo(pt.x.toFloat(), pt.y.toFloat()) else path.lineTo(pt.x.toFloat(), pt.y.toFloat()) }
        if (closed) path.close()
        return path
    }

    private fun poly(c: Canvas, p: Poly) {
        if (p.pts.size < 2) return
        val path = path(p.pts, p.closed)
        p.fill?.let { fill.color = it; c.drawPath(path, fill) }
        p.stroke?.let {
            stroke.color = it
            stroke.strokeWidth = p.width.toFloat()
            stroke.pathEffect = p.dash?.let { d -> DashPathEffect(d, 0f) }
            c.drawPath(path, stroke)
        }
    }

    private fun label(c: Canvas, l: Label) {
        text.color = l.color
        text.textSize = l.size.toFloat()
        text.typeface = if (l.bold) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
        text.textAlign = when (l.anchor) { Anchor.START -> Paint.Align.LEFT; Anchor.MIDDLE -> Paint.Align.CENTER; Anchor.END -> Paint.Align.RIGHT }
        if (l.rot != 0.0) {
            c.save(); c.rotate(l.rot.toFloat(), l.x.toFloat(), l.y.toFloat())
            c.drawText(l.text, l.x.toFloat(), l.y.toFloat(), text)
            c.restore()
        } else c.drawText(l.text, l.x.toFloat(), l.y.toFloat(), text)
    }

    /** Boční pohled: polygony v libovolných jednotkách (y nahoru) vepsané do obdélníku. */
    @Synchronized fun side(c: Canvas, polys: List<List<Pt>>, w: Float, h: Float, lineW: Float, fillA: Int, fillB: Int, line: Int) {
        if (polys.isEmpty()) return
        val b = Bounds(polys)
        val pad = 0.06 * maxOf(b.x1 - b.x0, b.y1 - b.y0)
        val x0 = b.x0 - pad; val x1 = b.x1 + pad; val y0 = b.y0 - pad; val y1 = b.y1 + pad
        val s = minOf(w / (x1 - x0), h / (y1 - y0))
        val ox = (w - (x1 - x0) * s) / 2
        val oy = (h - (y1 - y0) * s) / 2
        polys.forEachIndexed { i, poly ->
            val pts = poly.map { Pt(ox + (it.x - x0) * s, oy + (y1 - it.y) * s) }
            val path = path(pts, true)
            fill.color = if (i % 2 == 0) fillA else fillB
            c.drawPath(path, fill)
            stroke.color = line; stroke.strokeWidth = lineW; stroke.pathEffect = null
            c.drawPath(path, stroke)
        }
    }
}
