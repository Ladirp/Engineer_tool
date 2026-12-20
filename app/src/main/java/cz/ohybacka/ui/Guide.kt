package cz.ohybacka.ui

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import cz.ohybacka.geo.ElbowParams
import cz.ohybacka.geo.elbow
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/* Ilustrace se kreslí do virtuální plochy 300 × 180 jednotek. */
private const val VW = 300f
private const val VH = 180f

private val Ink = Color(0xFF10131A)
private val Red = Color(0xFFC1121F)
private val Blue = Color(0xFF0B4F8A)
private val Shade = Color(0xFFDCE6F2)
private val Green = Color(0xFF2E7D32)
private val Paper = Color.White

private class Step(val title: String, val text: String, val tip: String? = null, val art: DrawScope.(Float) -> Unit)

private fun DrawScope.label(text: String, x: Float, y: Float, size: Float = 11f, color: Color = Ink, center: Boolean = false, bold: Boolean = false) {
    val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        this.color = color.toArgb(); textSize = size
        textAlign = if (center) Paint.Align.CENTER else Paint.Align.LEFT
        typeface = if (bold) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
    }
    drawContext.canvas.nativeCanvas.drawText(text, x, y, p)
}

private fun dashed(on: Float = 6f, off: Float = 4f, phase: Float = 0f) = PathEffect.dashPathEffect(floatArrayOf(on, off), phase)

/** Trubka v bočním pohledu (vodorovně), konec vpravo otevřený. */
private fun DrawScope.pipe(x0: Float, x1: Float, cy: Float, r: Float, openEnd: Boolean = true) {
    val body = Brush.verticalGradient(listOf(Color(0xFF7F8A97), Color(0xFFE3E8EE), Color(0xFFB7C0CA), Color(0xFF6E7985)), startY = cy - r, endY = cy + r)
    drawRect(body, Offset(x0, cy - r), Size(x1 - x0, 2 * r))
    if (openEnd) {
        drawOval(Color(0xFFAEB7C1), Offset(x1 - r * 0.3f, cy - r), Size(r * 0.6f, 2 * r))
        drawOval(Color(0xFF3E4650), Offset(x1 - r * 0.22f, cy - r * 0.86f), Size(r * 0.44f, 1.72f * r))
    }
    drawLine(Color(0xFF4E5864), Offset(x0, cy - r), Offset(x1, cy - r), 1.2f)
    drawLine(Color(0xFF4E5864), Offset(x0, cy + r), Offset(x1, cy + r), 1.2f)
}

private fun DrawScope.scissors(x: Float, y: Float, ang: Float, open: Float) {
    rotate(ang, Offset(x, y)) {
        val o = 4f + 6f * open
        drawLine(Ink, Offset(x, y), Offset(x - 26f, y - o), 3f, StrokeCap.Round)
        drawLine(Ink, Offset(x, y), Offset(x - 26f, y + o), 3f, StrokeCap.Round)
        drawCircle(Red, 6f, Offset(x - 30f, y - o - 3f), style = Stroke(3f))
        drawCircle(Red, 6f, Offset(x - 30f, y + o + 3f), style = Stroke(3f))
    }
}

private fun DrawScope.cross(x: Float, y: Float, c: Color = Ink) {
    drawCircle(c, 5f, Offset(x, y), style = Stroke(1.3f))
    drawLine(c, Offset(x - 9f, y), Offset(x + 9f, y), 1.3f)
    drawLine(c, Offset(x, y - 9f), Offset(x, y + 9f), 1.3f)
}

/** Vlnitý tvar šablony (část koncového segmentu) v obdélníku. */
private fun templatePath(x0: Float, w: Float, base: Float, top: Float, amp: Float): Path {
    val p = Path()
    p.moveTo(x0, base)
    val n = 40
    for (i in 0..n) {
        val s = i / n.toFloat()
        p.lineTo(x0 + w * s, top - amp * (0.5f - 0.5f * cos(2 * PI.toFloat() * s)))
    }
    p.lineTo(x0 + w, base); p.close()
    return p
}

private fun DrawScope.check(x: Float, y: Float) {
    drawCircle(Green, 13f, Offset(x, y))
    drawLine(Color.White, Offset(x - 6f, y), Offset(x - 1f, y + 5f), 3f, StrokeCap.Round)
    drawLine(Color.White, Offset(x - 1f, y + 5f), Offset(x + 7f, y - 5f), 3f, StrokeCap.Round)
}

private val demoPolys by lazy { elbow(ElbowParams(angle = 90.0, welds = 3, radius = 130.0, straight = 40.0)).polys }

private val steps: List<Step> = listOf(
    Step(
        "Co je na šabloně",
        "Šablona je „rozbalený“ povrch trubky, jako by ses na trubku podíval po rozříznutí a rozložení do roviny. Když papír zase omotáš kolem trubky, ukáže ti přesně, kudy řezat.",
        "Modrošedá plocha = kus trubky, který zůstane. Silná černá čára = tady řežeš. Červená čárkovaná = vnitřní a vnější strana ohybu. Modrá čárkovaná = bok. Křížky = podle nich se díly lepí.",
    ) { _ ->
        drawRect(Paper, Offset(20f, 20f), Size(260f, 140f))
        drawPath(templatePath(30f, 220f, 140f, 110f, 60f), Shade)
        drawPath(templatePath(30f, 220f, 140f, 110f, 60f), Ink, style = Stroke(2.5f))
        drawRect(Color(0xFFEEEEEE), Offset(250f, 40f), Size(18f, 100f))
        drawRect(Color(0xFF999999), Offset(250f, 40f), Size(18f, 100f), style = Stroke(1f, pathEffect = dashed(3f, 2f)))
        for ((x, c) in listOf(30f to Red, 85f to Blue, 140f to Red, 195f to Blue, 250f to Red)) drawLine(c, Offset(x, 34f), Offset(x, 146f), 1.6f, pathEffect = dashed(8f, 4f))
        label("VNITŘNÍ", 32f, 32f, 9f, Red, bold = true)
        label("BOK", 85f, 32f, 9f, Blue, center = true, bold = true)
        label("VNĚJŠÍ", 140f, 32f, 9f, Red, center = true, bold = true)
        label("řez", 100f, 70f, 10f, Ink)
        label("zůstane", 140f, 120f, 11f, Blue, center = true, bold = true)
        label("přesah", 259f, 155f, 8f, Color(0xFF666666), center = true)
    },
    Step(
        "1. Vytiskni ve skutečné velikosti",
        "Klepni na Tisknout, nebo si ulož PDF a vytiskni ho z počítače. V nastavení tisku vyber papír A4 a měřítko 100 % (někde se to jmenuje „Skutečná velikost“).",
        "Nikdy nevybírej „Přizpůsobit stránce“. Dole na každém listu je úsečka, změř ji pravítkem. Musí mít přesně 50 mm, jinak šablona nebude sedět.",
    ) { t ->
        drawRect(Paper, Offset(70f, 10f), Size(120f, 165f))
        drawRect(Color(0xFFCCCCCC), Offset(70f, 10f), Size(120f, 165f), style = Stroke(1f))
        drawPath(templatePath(78f, 104f, 80f, 64f, 34f), Shade)
        drawPath(templatePath(78f, 104f, 80f, 64f, 34f), Ink, style = Stroke(1.5f))
        drawPath(templatePath(78f, 104f, 150f, 134f, 34f), Shade)
        drawPath(templatePath(78f, 104f, 150f, 134f, 34f), Ink, style = Stroke(1.5f))
        // úsečka 50 mm
        drawLine(Ink, Offset(130f, 165f), Offset(180f, 165f), 1.5f)
        for (i in 0..5) drawLine(Ink, Offset(130f + i * 10f, if (i % 5 == 0) 160f else 162f), Offset(130f + i * 10f, 165f), 1f)
        // pravítko
        val ry = 172f - 4f * (1f - t)
        drawRect(Color(0xFFF2C14E), Offset(120f, ry), Size(110f, 12f))
        for (i in 0..10) drawLine(Ink, Offset(130f + i * 5f, ry), Offset(130f + i * 5f, ry + if (i % 2 == 0) 6f else 3f), 0.8f)
        label("50 mm", 245f, 140f, 13f, Ink, center = true, bold = true)
        if (t > 0.5f) check(245f, 160f)
        label("100 %", 30f, 60f, 18f, Blue, center = true, bold = true)
        label("A4", 30f, 85f, 14f, Ink, center = true)
    },
    Step(
        "2. Vystřihni díly",
        "Velká šablona je rozdělená na díly A1, A2, B1… (popisek je modře nad každým dílem). Nůžkami vystřihni každý díl po jeho šedém rámečku.",
    ) { t ->
        drawRect(Paper, Offset(20f, 20f), Size(260f, 140f))
        drawRect(Color(0xFFCCCCCC), Offset(20f, 20f), Size(260f, 140f), style = Stroke(1f))
        for ((i, y) in listOf(30f, 95f).withIndex()) {
            label("A${i + 1} · díl ${i + 1}/2", 40f, y + 8f, 9f, Blue, bold = true)
            drawRect(Color(0xFFBBBBBB), Offset(40f, y + 12f), Size(200f, 50f), style = Stroke(1f, pathEffect = dashed(5f, 3f)))
            drawPath(templatePath(45f, 190f, y + 58f, y + 50f, 30f), Shade)
        }
        // nůžky jedou po horním okraji
        val x = 40f + 200f * t
        scissors(x, 42f, 0f, abs(sin(t * 20f)))
    },
    Step(
        "3. Slep díly k sobě",
        "Navazující díl (třeba A2) má na kraji čárkovanou čáru se symbolem ✂. Ten proužek po čáře ustřihni. Pak díl polož na předchozí díl (A1) tak, aby se křížky přesně kryly, a přelep izolepou.",
        "Křížky jsou na obou dílech na stejném místě. Když se kryjí, čáry šablony plynule navazují.",
    ) { t ->
        val slide = (1f - (t * 1.4f).coerceAtMost(1f)) * 60f
        drawRect(Paper, Offset(20f, 40f), Size(150f, 100f))
        drawRect(Color(0xFFBBBBBB), Offset(20f, 40f), Size(150f, 100f), style = Stroke(1f))
        drawPath(templatePath(20f, 150f, 140f, 120f, 40f), Shade)
        label("A1", 30f, 55f, 12f, Blue, bold = true)
        cross(164f, 60f); cross(164f, 110f)
        translate(slide, 0f) {
            drawRect(Paper.copy(alpha = 0.92f), Offset(158f, 40f), Size(130f, 100f))
            drawRect(Color(0xFFBBBBBB), Offset(158f, 40f), Size(130f, 100f), style = Stroke(1f))
            drawLine(Ink, Offset(164f, 40f), Offset(164f, 140f), 1.2f, pathEffect = dashed(4f, 3f))
            label("✂", 160f, 135f, 12f)
            label("A2", 200f, 55f, 12f, Blue, bold = true)
            cross(164f, 60f, Red); cross(164f, 110f, Red)
        }
        if (slide < 1f) { check(250f, 160f); label("křížky se kryjí", 200f, 175f, 10f, Green, center = true, bold = true) }
    },
    Step(
        "4. Vystřihni tvar",
        "Teď vystřihni samotný tvar: přesně po silných černých čarách. Modrošedá plocha zůstane, zbytek papíru vyhoď.",
        "Šedý proužek „přesah“ na konci šablony nech, ten se hodí na přilepení.",
    ) { t ->
        val path = templatePath(30f, 230f, 150f, 120f, 80f)
        drawRect(Paper, Offset(20f, 20f), Size(260f, 145f))
        drawPath(path, Shade)
        drawPath(path, Ink, style = Stroke(2.5f))
        val s = t
        val x = 30f + 230f * s
        val y = 120f - 80f * (0.5f - 0.5f * cos(2 * PI.toFloat() * s))
        val slope = 80f * PI.toFloat() * sin(2 * PI.toFloat() * s) / 230f
        scissors(x, y, -Math.toDegrees(kotlin.math.atan(slope.toDouble())).toFloat(), abs(sin(t * 24f)))
    },
    Step(
        "5. Omotej šablonu kolem trubky",
        "Omotej šablonu kolem trubky potištěnou stranou ven. Konec přelož přes šedý přesah tak, aby čáry navazovaly, a přilep páskou.",
        "Papír musí ležet na trubce hladce a rovně, bez vln a bez šikmého posunu. Rovný okraj šablony (u koncového dílu) přilož k rovnému konci trubky.",
    ) { t ->
        pipe(20f, 250f, 95f, 45f)
        val wrap = (t * 1.3f).coerceAtMost(1f)
        val top = 50f
        val bottom = 50f + 90f * wrap
        val p = Path()
        p.moveTo(130f, top)
        p.lineTo(200f, top)
        p.lineTo(200f - 40f * (bottom - top) / 90f, bottom)
        p.lineTo(130f, bottom); p.close()
        drawPath(p, Paper.copy(alpha = 0.95f))
        drawPath(p, Ink, style = Stroke(1.5f))
        drawLine(Red, Offset(130f, 95f), Offset(178f, 95f), 1.5f, pathEffect = dashed(6f, 3f))
        if (wrap >= 1f) {
            drawRect(Color(0xFFF2C14E).copy(alpha = 0.8f), Offset(150f, 88f), Size(26f, 12f))
            label("páska", 163f, 118f, 10f, Ink, center = true)
        }
        label("trubka", 60f, 170f, 11f, Ink, center = true)
        label("šablona", 165f, 42f, 11f, Blue, center = true, bold = true)
    },
    Step(
        "6. Obkresli fixou",
        "Lihovou fixou nebo rýsovací jehlou obtáhni okraj šablony dokola kolem celé trubky. Napiš si na trubku V (vnitřní) a Z (vnější) podle červených čar na šabloně.",
        "Čára na trubce má být tenká a souvislá. Až obkreslíš, šablonu sundej a schovej si ji na další segmenty.",
    ) { t ->
        pipe(20f, 250f, 95f, 45f)
        val x0 = 200f; val x1 = 160f
        val k = t
        drawLine(Ink, Offset(x0, 50f), Offset(x0 + (x1 - x0) * k, 50f + 90f * k), 3f, StrokeCap.Round)
        drawLine(Ink.copy(alpha = 0.35f), Offset(x0, 50f), Offset(x1, 140f), 1.5f, pathEffect = dashed(4f, 4f))
        val mx = x0 + (x1 - x0) * k; val my = 50f + 90f * k
        rotate(35f, Offset(mx, my)) {
            drawRect(Color(0xFF263238), Offset(mx - 4f, my - 46f), Size(8f, 40f))
            drawRect(Red, Offset(mx - 4f, my - 52f), Size(8f, 8f))
            drawLine(Color(0xFF263238), Offset(mx, my - 6f), Offset(mx, my), 3f)
        }
        label("V", 120f, 132f, 16f, Red, center = true, bold = true)
        label("Z", 120f, 66f, 16f, Red, center = true, bold = true)
    },
    Step(
        "7. Uřízni bruskou",
        "Trubku pevně upni do svěráku. Úhlovou bruskou s tenkým řezným kotoučem řež po čáře dokola. Raději řež kousek vedle čáry v odpadu a zbytek dobruš.",
        "Bezpečnost: ochranné brýle nebo štít, rukavice, chrániče sluchu. Brusku drž oběma rukama a nikdy ji nepokládej, dokud se kotouč točí.",
    ) { t ->
        val gap = if (t > 0.85f) (t - 0.85f) * 120f else 0f
        pipe(20f, 175f - 0f, 95f, 45f, openEnd = false)
        translate(gap, 0f) { pipe(175f, 260f, 95f, 45f) }
        val k = (t / 0.85f).coerceAtMost(1f)
        val cx = 200f - 40f * k; val cy = 50f + 90f * k
        drawLine(Ink, Offset(200f, 50f), Offset(160f, 140f), 1.5f, pathEffect = dashed(4f, 3f))
        // kotouč
        drawCircle(Color(0xFF455A64), 26f, Offset(cx + 8f, cy - 24f))
        rotate(t * 2000f, Offset(cx + 8f, cy - 24f)) {
            for (i in 0 until 4) drawLine(Color(0xFF90A4AE), Offset(cx + 8f, cy - 24f), Offset(cx + 8f + 22f * cos(i * PI.toFloat() / 2), cy - 24f + 22f * sin(i * PI.toFloat() / 2)), 2f)
        }
        drawRect(Color(0xFF1E88E5), Offset(cx + 20f, cy - 70f), Size(60f, 22f))
        if (t < 0.85f) for (i in 0 until 6) {
            val a = (200 + i * 14 + (t * 900) % 14).toFloat() * PI.toFloat() / 180f
            drawLine(Color(0xFFFFA000), Offset(cx, cy), Offset(cx + 22f * cos(a), cy - 22f * sin(a)), 1.5f)
        }
    },
    Step(
        "8. Opakuj pro všechny segmenty",
        "Stejně si nachystej všechny segmenty. Koncový segment uděláš 2×, střední tolikrát, kolik píše aplikace. Segmenty můžeš řezat z jedné trubky hned za sebou, řez jednoho je zároveň řezem dalšího.",
    ) { t ->
        val n = 4
        val cols = listOf(Color(0xFFDCE6F2), Color(0xFFC9D6E6))
        for (i in 0 until n) {
            val x0 = 20f + i * 66f
            val p = Path()
            val a = if (i == 0) 0f else 12f
            val b = if (i == n - 1) 0f else 12f
            val flip = i % 2 == 1
            p.moveTo(x0 + (if (flip) -a else a), 50f); p.lineTo(x0 + 66f + (if (flip) b else -b), 50f)
            p.lineTo(x0 + 66f + (if (flip) -b else b), 140f); p.lineTo(x0 - (if (flip) -a else a), 140f); p.close()
            val vis = ((t * (n + 1)) - i).coerceIn(0f, 1f)
            drawPath(p, cols[i % 2].copy(alpha = 0.3f + 0.7f * vis))
            drawPath(p, Ink.copy(alpha = 0.3f + 0.7f * vis), style = Stroke(1.5f))
            label(if (i == 0 || i == n - 1) "konec" else "střed", x0 + 33f, 98f, 11f, Ink.copy(alpha = 0.3f + 0.7f * vis), center = true)
        }
        label("jedna trubka – řezy hned za sebou", 150f, 170f, 11f, Blue, center = true, bold = true)
    },
    Step(
        "9. Otoč a slícuj",
        "Segmenty skládej za sebou. Každý druhý segment otoč o půl otáčky (180°) kolem jeho osy, aby se krátké strany (V) potkaly uvnitř oblouku a dlouhé (Z) venku. Řezy musí na sebe dosednout bez mezer.",
        "Když mezi řezy vidíš světlo, něco je otočené špatně nebo řez není rovný. Dobruš ho.",
    ) { t ->
        val flipT = (t * 1.5f).coerceAtMost(1f)
        drawElbow(demoPolys, highlight = 1, flip = cos(PI.toFloat() * (1f - flipT)))
        label("otoč o 180°", 230f, 30f, 12f, Red, center = true, bold = true)
        drawArc(Red, -60f, 300f, false, Offset(215f, 38f), Size(30f, 18f), style = Stroke(2f))
    },
    Step(
        "10. Nastehuj a svař",
        "Nejdřív segmenty bodově nastehuj na 3 až 4 místech. Úhelníkem zkontroluj úhel ohybu. Teprve když sedí, svař dokola.",
        "Stehy dělej naproti sobě (nahoře, dole, po stranách), aby se díly při svařování nekroutily.",
    ) { t ->
        drawElbow(demoPolys, highlight = -1, flip = 1f, weldGlow = t)
        label("90°", 70f, 40f, 16f, Green, center = true, bold = true)
    },
    Step(
        "T-spoj (odbočka)",
        "U T-spoje máš dvě šablony. Šablonou „Odbočka“ (sedlo) obkreslíš konec odbočky stejně jako u kolena. Šablonu „Otvor v hlavní trubce“ přiložíš na hlavní trubku: modrou vodorovnou čáru na horní přímku trubky a svislou čáru na místo, kde má odbočka být. Obkreslíš a vyřízneš otvor.",
        "Horní přímku na trubce najdeš tak, že trubku položíš na rovný stůl a přiložíš k ní z boku úhelník.",
    ) { t ->
        pipe(10f, 290f, 130f, 35f, openEnd = false)
        val up = (1f - (t * 1.4f).coerceAtMost(1f)) * 40f
        translate(0f, -up) {
            val p = Path()
            p.moveTo(115f, 0f); p.lineTo(115f, 100f)
            p.quadraticTo(150f, 118f, 185f, 100f)
            p.lineTo(185f, 0f); p.close()
            drawPath(p, Brush.horizontalGradient(listOf(Color(0xFF7F8A97), Color(0xFFE3E8EE), Color(0xFF6E7985)), 115f, 185f))
            drawPath(p, Color(0xFF4E5864), style = Stroke(1.2f))
        }
        drawOval(Color(0xFF3E4650).copy(alpha = 0.6f), Offset(118f, 93f), Size(64f, 16f))
        if (up < 1f) {
            for (x in listOf(118f, 150f, 182f)) drawCircle(Color(0xFFFFA000), 3f, Offset(x, if (x == 150f) 108f else 100f))
        }
        label("odbočka", 220f, 40f, 12f, Ink, center = true)
        label("hlavní trubka", 60f, 175f, 12f, Ink, center = true)
    },
)

private fun DrawScope.drawElbow(polys: List<List<cz.ohybacka.geo.Pt>>, highlight: Int, flip: Float, weldGlow: Float = 0f) {
    var x0 = Double.MAX_VALUE; var x1 = -Double.MAX_VALUE; var y0 = Double.MAX_VALUE; var y1 = -Double.MAX_VALUE
    for (p in polys) for (q in p) { x0 = minOf(x0, q.x); x1 = maxOf(x1, q.x); y0 = minOf(y0, q.y); y1 = maxOf(y1, q.y) }
    val s = (minOf(260.0 / (x1 - x0), 160.0 / (y1 - y0))).toFloat()
    val ox = 150f - ((x1 - x0) * s / 2).toFloat()
    val oy = 10f
    fun tx(x: Double) = ox + ((x - x0) * s).toFloat()
    fun ty(y: Double) = oy + ((y1 - y) * s).toFloat()
    polys.forEachIndexed { i, poly ->
        val path = Path()
        val cxs = poly.map { tx(it.x) }.average().toFloat(); val cys = poly.map { ty(it.y) }.average().toFloat()
        poly.forEachIndexed { j, q ->
            var x = tx(q.x); val y = ty(q.y)
            if (i == highlight) x = cxs + (x - cxs) * flip
            if (j == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        path.close()
        drawPath(path, if (i == highlight) Color(0xFFFFE0B2) else if (i % 2 == 0) Shade else Color(0xFFC9D6E6))
        drawPath(path, Ink, style = Stroke(1.5f))
    }
    if (weldGlow > 0f) for (i in 1 until polys.size) {
        val a = polys[i][0]; val b = polys[i][3]
        val n = 7
        for (k in 0..n) {
            val f = k / n.toFloat()
            if (f > weldGlow * 1.2f) continue
            val x = tx(a.x + (b.x - a.x) * f); val y = ty(a.y + (b.y - a.y) * f)
            drawCircle(Color(0xFFFFA000), 3.2f, Offset(x, y))
        }
    }
}

@Composable
fun GuideScreen() {
    val pager = rememberPagerState { steps.size }
    val scope = rememberCoroutineScope()
    val inf = rememberInfiniteTransition(label = "guide")
    val t by inf.animateFloat(0f, 1f, infiniteRepeatable(tween(3600, easing = LinearEasing), RepeatMode.Restart), label = "t")
    Column(Modifier.fillMaxSize()) {
        HorizontalPager(pager, Modifier.weight(1f)) { page ->
            val st = steps[page]
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color(0xFFF4F6F9)),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Canvas(Modifier.fillMaxWidth().aspectRatio(VW / VH).padding(8.dp)) {
                        val sc = minOf(size.width / VW, size.height / VH)
                        translate((size.width - VW * sc) / 2, (size.height - VH * sc) / 2) {
                            scale(sc, sc, Offset.Zero) { st.art(this, if (pager.currentPage == page) t else 1f) }
                        }
                    }
                }
                Text(st.title, style = MaterialTheme.typography.titleLarge)
                Text(st.text, style = MaterialTheme.typography.bodyLarge)
                st.tip?.let {
                    Surface(color = MaterialTheme.colorScheme.tertiaryContainer, shape = RoundedCornerShape(12.dp)) {
                        Row(Modifier.padding(12.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("!", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onTertiaryContainer, style = MaterialTheme.typography.titleLarge)
                            Text(it, color = MaterialTheme.colorScheme.onTertiaryContainer, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }
        }
        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedButton(
                onClick = { scope.launch { pager.animateScrollToPage((pager.currentPage - 1).coerceAtLeast(0)) } },
                enabled = pager.currentPage > 0,
            ) { Text("Zpět") }
            Row(Modifier.weight(1f), horizontalArrangement = Arrangement.Center) {
                repeat(steps.size) { i ->
                    Box(
                        Modifier.padding(2.dp).size(if (i == pager.currentPage) 9.dp else 6.dp).clip(CircleShape)
                            .background(if (i == pager.currentPage) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant)
                    )
                }
            }
            Button(
                onClick = { scope.launch { pager.animateScrollToPage((pager.currentPage + 1).coerceAtMost(steps.size - 1)) } },
                enabled = pager.currentPage < steps.size - 1,
            ) { Text("Další") }
        }
        Spacer(Modifier.height(4.dp))
    }
}
