package cz.ohybacka.geo

/** Bod v milimetrech (x doprava, y dolů). */
data class Pt(val x: Double, val y: Double)

enum class Anchor { START, MIDDLE, END }

sealed class Prim

/** Lomená čára / mnohoúhelník v mm. */
data class Poly(
    val pts: List<Pt>,
    val stroke: Int? = 0xFF000000.toInt(),
    val width: Double = 0.3,
    val dash: FloatArray? = null,
    val fill: Int? = null,
    val closed: Boolean = false,
) : Prim()

data class Label(
    val x: Double,
    val y: Double,
    val text: String,
    val size: Double = 3.2,
    val color: Int = 0xFF000000.toInt(),
    val bold: Boolean = false,
    val anchor: Anchor = Anchor.START,
    val rot: Double = 0.0,
) : Prim()

data class Circle(val cx: Double, val cy: Double, val r: Double, val width: Double = 0.2) : Prim()

/** Jedna šablona k tisku (rozměry v mm). */
data class Drawing(val w: Double, val h: Double, val prims: List<Prim>, val title: String)

/** Obdélník opsaný množině mnohoúhelníků. */
class Bounds(polys: List<List<Pt>>) {
    val x0 = polys.minOf { p -> p.minOf { it.x } }
    val x1 = polys.maxOf { p -> p.maxOf { it.x } }
    val y0 = polys.minOf { p -> p.minOf { it.y } }
    val y1 = polys.maxOf { p -> p.maxOf { it.y } }
}

/** Výsledek výpočtu (koleno nebo T-spoj). */
data class CalcResult(
    val title: String,
    val draws: List<Drawing>,
    val warnings: List<String>,
    val stats: List<Pair<String, String>>,
    val polys: List<List<Pt>>,
    val steps: List<String>,
)

object Col {
    const val BLACK = 0xFF000000.toInt()
    const val RED = 0xFFC1121F.toInt()
    const val BLUE = 0xFF0B4F8A.toInt()
    const val NOTE = 0xFF555555.toInt()
    const val EDGE = 0xFF888888.toInt()
    const val GREY = 0xFF777777.toInt()
    const val DARK = 0xFF333333.toInt()
    const val FILL = 0xFFE6EDF5.toInt()
    const val HOLE = 0xFFF6D5D8.toInt()
    const val TAB = 0xFFF6F6F6.toInt()
}
