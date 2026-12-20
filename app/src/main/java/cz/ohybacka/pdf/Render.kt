package cz.ohybacka.pdf

import android.graphics.Canvas
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Typeface
import cz.ohybacka.geo.Anchor
import cz.ohybacka.geo.Circle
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
                stroke.color = 0xFF000000.toInt(); stroke.strokeWidth = p.width.toFloat(); stroke.pathEffect = null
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
    @Synchronized fun side(c: Canvas, polys: List<List<Pt>>, left: Float, top: Float, w: Float, h: Float, lineW: Float, fillA: Int, fillB: Int, line: Int) {
        if (polys.isEmpty()) return
        var x0 = Double.MAX_VALUE; var x1 = -Double.MAX_VALUE; var y0 = Double.MAX_VALUE; var y1 = -Double.MAX_VALUE
        for (p in polys) for (q in p) { x0 = minOf(x0, q.x); x1 = maxOf(x1, q.x); y0 = minOf(y0, q.y); y1 = maxOf(y1, q.y) }
        val pad = 0.06 * maxOf(x1 - x0, y1 - y0)
        x0 -= pad; x1 += pad; y0 -= pad; y1 += pad
        val s = minOf(w / (x1 - x0), h / (y1 - y0))
        val ox = left + (w - (x1 - x0) * s) / 2
        val oy = top + (h - (y1 - y0) * s) / 2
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
