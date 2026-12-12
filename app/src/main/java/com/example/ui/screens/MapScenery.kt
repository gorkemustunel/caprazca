package com.example.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import java.util.Calendar
import java.util.Random
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.sin

// ============================================================
// Gün / gece
// ============================================================

enum class DayPhase { MORNING, DAY, EVENING, NIGHT }

fun dayPhaseFor(hour: Int): DayPhase = when (hour) {
    in 6..9 -> DayPhase.MORNING
    in 10..16 -> DayPhase.DAY
    in 17..19 -> DayPhase.EVENING
    else -> DayPhase.NIGHT
}

/** Telefonun saatine göre gün evresi; dakikada bir güncellenir. */
@Composable
fun rememberDayPhase(): DayPhase {
    var hour by remember { mutableIntStateOf(Calendar.getInstance().get(Calendar.HOUR_OF_DAY)) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(60_000)
            hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        }
    }
    return dayPhaseFor(hour)
}

/** Manzaranın üstüne, düğümlerin altına serilen gün ışığı tonu. */
@Composable
fun DayTintOverlay(phase: DayPhase) {
    val target = when (phase) {
        DayPhase.MORNING -> Color(0xFFFFE9A8).copy(alpha = 0.10f)
        DayPhase.DAY -> Color.Transparent
        DayPhase.EVENING -> Color(0xFFFF8A50).copy(alpha = 0.14f)
        DayPhase.NIGHT -> Color(0xFF1A2350).copy(alpha = 0.24f)
    }
    val tint by animateColorAsState(target, tween(1500), label = "dayTint")
    Box(modifier = Modifier.fillMaxSize().background(tint))
}

// ============================================================
// Paralaks manzara (kenarlardan taşan 3 katmanlı silüet)
// ============================================================

enum class SceneStyle { ROUND, JAGGED, PEAK, CLOUD, SKYLINE }

fun WorldTheme.sceneStyle(): SceneStyle = when (id) {
    1 -> SceneStyle.ROUND
    2 -> SceneStyle.JAGGED
    3 -> SceneStyle.PEAK
    4 -> SceneStyle.CLOUD
    else -> SceneStyle.SKYLINE
}

@Composable
fun ParallaxLandscape(scrollPx: () -> Float, theme: WorldTheme) {
    val baseColor = if (theme.id == 4) Color.White else theme.hill
    val far by animateColorAsState(baseColor.copy(alpha = if (theme.id == 4) 0.45f else 0.14f), tween(700), label = "far")
    val mid by animateColorAsState(baseColor.copy(alpha = if (theme.id == 4) 0.60f else 0.20f), tween(700), label = "mid")
    val near by animateColorAsState(baseColor.copy(alpha = if (theme.id == 4) 0.75f else 0.28f), tween(700), label = "near")
    val style = theme.sceneStyle()

    Canvas(modifier = Modifier.fillMaxSize()) {
        val scroll = scrollPx()
        drawRidgeLayer(scroll * 0.15f, 520.dp.toPx(), size.width * 0.24f, far, style, seed = 1)
        drawRidgeLayer(scroll * 0.35f, 380.dp.toPx(), size.width * 0.16f, mid, style, seed = 2)
        drawRidgeLayer(scroll * 0.60f, 260.dp.toPx(), size.width * 0.10f, near, style, seed = 3)
    }
}

private fun DrawScope.drawRidgeLayer(
    offset: Float,
    tile: Float,
    depth: Float,
    color: Color,
    style: SceneStyle,
    seed: Int
) {
    if (tile <= 0f) return
    val first = floor(offset / tile).toInt() - 1
    val last = first + (size.height / tile).toInt() + 3
    for (k in first..last) {
        val yBase = k * tile - offset
        for (side in 0..1) {
            val rnd = Random(seed * 92821L + k * 31L + side * 7L)
            val edge = if (side == 0) 0f else size.width
            val dir = if (side == 0) 1f else -1f
            fun xAt(d: Float) = edge + dir * d

            when (style) {
                SceneStyle.CLOUD -> {
                    repeat(3) { i ->
                        val r = depth * (0.35f + rnd.nextFloat() * 0.35f)
                        drawCircle(color, r, Offset(xAt(r * 0.45f), yBase + tile * (0.2f + 0.3f * i)))
                    }
                }
                SceneStyle.SKYLINE -> {
                    var y = yBase + tile * 0.08f
                    while (y < yBase + tile * 0.92f) {
                        val h = tile * (0.05f + rnd.nextFloat() * 0.12f)
                        val w = depth * (0.3f + rnd.nextFloat() * 0.7f)
                        drawRect(
                            color,
                            topLeft = Offset(if (side == 0) 0f else size.width - w, y),
                            size = Size(w, h)
                        )
                        y += h + tile * 0.025f
                    }
                }
                else -> {
                    val steps = when (style) {
                        SceneStyle.ROUND -> 3
                        SceneStyle.JAGGED -> 7
                        else -> 3
                    }
                    val stepH = tile / (steps + 1f)
                    val path = Path()
                    path.moveTo(edge, yBase)
                    for (i in 1..steps) {
                        val ty = yBase + stepH * i
                        val d = when (style) {
                            SceneStyle.ROUND -> depth * (0.4f + rnd.nextFloat() * 0.6f)
                            SceneStyle.JAGGED -> depth * (if (i % 2 == 0) 0.2f + rnd.nextFloat() * 0.2f else 0.6f + rnd.nextFloat() * 0.4f)
                            else -> if (i == 2) depth else depth * (0.15f + rnd.nextFloat() * 0.3f) // PEAK: ortada volkan
                        }
                        if (style == SceneStyle.ROUND) {
                            path.quadraticTo(xAt(d * 1.15f), ty - stepH / 2f, xAt(d), ty)
                        } else {
                            path.lineTo(xAt(d), ty)
                        }
                    }
                    if (style == SceneStyle.ROUND) {
                        path.quadraticTo(xAt(depth * 0.3f), yBase + tile * 0.95f, edge, yBase + tile)
                    } else {
                        path.lineTo(edge, yBase + tile)
                    }
                    path.close()
                    drawPath(path, color)

                    // Volkan ağzında lav parıltısı
                    if (style == SceneStyle.PEAK && seed == 3) {
                        drawCircle(Color(0xFFFF7043).copy(alpha = 0.35f), depth * 0.08f, Offset(xAt(depth * 0.96f), yBase + stepH * 2))
                    }
                }
            }
        }
    }
}

// ============================================================
// Ortam animasyonları (kelebek, kristal ışıltısı, kıvılcım, kuş, toz, yıldız)
// ============================================================

private fun frac(v: Float): Float = ((v % 1f) + 1f) % 1f

@Composable
fun AmbientLayer(theme: WorldTheme, dayPhase: DayPhase) {
    val transition = rememberInfiniteTransition(label = "ambient")
    val t by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(24000, easing = LinearEasing)),
        label = "slow"
    )
    val fast by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1400, easing = LinearEasing)),
        label = "fast"
    )
    val twoPi = (2 * PI).toFloat()

    Canvas(modifier = Modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val u = 1.dp.toPx()

        // Gece yıldızları
        if (dayPhase == DayPhase.NIGHT) {
            repeat(30) { i ->
                val r = Random(i * 131L + 7)
                val twinkle = 0.35f + 0.65f * abs(sin((t * 30f + i * 0.7f) * 1.3f))
                drawCircle(
                    Color.White.copy(alpha = 0.6f * twinkle),
                    (1.1f + r.nextFloat() * 1.5f) * u,
                    Offset(r.nextFloat() * w, r.nextFloat() * h)
                )
            }
        }

        when (theme.id) {
            1 -> {
                drawClouds(t, w, h, u, count = 2, alpha = 0.55f)
                // Kelebekler
                repeat(5) { i ->
                    val r = Random(i * 977L + 3)
                    val baseX = r.nextFloat() * w
                    val speed = 0.5f + r.nextFloat() * 0.5f
                    val x = baseX + sin(t * twoPi * 3 + i) * 30 * u
                    val y = frac(r.nextFloat() - t * speed) * h
                    val flap = abs(sin(fast * twoPi + i))
                    val wingColor = if (i % 2 == 0) Color(0xFFF48FB1) else Color(0xFFFFD54F)
                    val wingW = (2f + 5f * flap) * u
                    drawOval(wingColor.copy(alpha = 0.75f), Offset(x - wingW, y - 3 * u), Size(wingW, 6 * u))
                    drawOval(wingColor.copy(alpha = 0.75f), Offset(x, y - 3 * u), Size(wingW, 6 * u))
                    drawCircle(Color(0xFF5D4037).copy(alpha = 0.7f), 1.2f * u, Offset(x, y))
                }
            }
            2 -> {
                // Kristal ışıltıları
                repeat(16) { i ->
                    val r = Random(i * 613L + 11)
                    val pulse = sin((t * 8f + r.nextFloat()) * twoPi).coerceAtLeast(0f)
                    if (pulse > 0.05f) {
                        val c = Offset(r.nextFloat() * w, r.nextFloat() * h)
                        val len = 7f * u * pulse
                        val col = (if (i % 3 == 0) Color(0xFF80DEEA) else Color(0xFFE1BEE7)).copy(alpha = 0.85f * pulse)
                        drawLine(col, Offset(c.x - len, c.y), Offset(c.x + len, c.y), strokeWidth = 1.6f * u, cap = StrokeCap.Round)
                        drawLine(col, Offset(c.x, c.y - len), Offset(c.x, c.y + len), strokeWidth = 1.6f * u, cap = StrokeCap.Round)
                        drawCircle(col.copy(alpha = 0.3f * pulse), 4f * u, c)
                    }
                }
            }
            3 -> {
                // Yükselen kıvılcımlar
                repeat(18) { i ->
                    val r = Random(i * 389L + 5)
                    val p = frac(t * (2f + r.nextFloat() * 2f) + r.nextFloat())
                    val x = r.nextFloat() * w + sin(t * twoPi * 4 + i) * 10 * u
                    val y = h - p * h
                    val alpha = 0.75f * (1f - p)
                    drawCircle(Color(0xFFFF8A50).copy(alpha = alpha), (1.5f + r.nextFloat() * 1.5f) * u, Offset(x, y))
                    drawCircle(Color(0xFFFFCC80).copy(alpha = alpha * 0.4f), 4f * u, Offset(x, y))
                }
            }
            4 -> {
                drawClouds(t, w, h, u, count = 4, alpha = 0.7f)
                // Kuşlar
                repeat(4) { i ->
                    val r = Random(i * 271L + 9)
                    val x = frac(r.nextFloat() + t * (0.8f + r.nextFloat()) * 2f) * (w + 60 * u) - 30 * u
                    val y = r.nextFloat() * h * 0.7f
                    val flap = sin(fast * twoPi + i * 1.7f)
                    val bird = Path().apply {
                        moveTo(x - 7 * u, y - 4 * u * flap)
                        quadraticTo(x - 3 * u, y - 2 * u, x, y)
                        quadraticTo(x + 3 * u, y - 2 * u, x + 7 * u, y - 4 * u * flap)
                    }
                    drawPath(bird, Color(0xFF455A64).copy(alpha = 0.55f), style = Stroke(width = 1.8f * u, cap = StrokeCap.Round))
                }
            }
            else -> {
                // Uçuşan toz zerreleri
                repeat(18) { i ->
                    val r = Random(i * 457L + 13)
                    val x = frac(r.nextFloat() + t * 0.3f * (0.5f + r.nextFloat())) * w
                    val y = r.nextFloat() * h + sin(t * twoPi * 2 + i) * 12 * u
                    drawCircle(Color(0xFFC2A46B).copy(alpha = 0.35f), (1.2f + r.nextFloat() * 1.3f) * u, Offset(x, y))
                }
            }
        }
    }
}

private fun DrawScope.drawClouds(t: Float, w: Float, h: Float, u: Float, count: Int, alpha: Float) {
    repeat(count) { i ->
        val r = Random(i * 53L + 101)
        val speed = 0.5f + r.nextFloat() * 0.5f
        val x = frac(r.nextFloat() + t * speed) * (w + 160 * u) - 80 * u
        val y = r.nextFloat() * h
        val s = (0.8f + r.nextFloat() * 0.6f) * u
        val c = Color.White.copy(alpha = alpha)
        drawCircle(c, 16 * s, Offset(x, y))
        drawCircle(c, 12 * s, Offset(x - 18 * s, y + 4 * s))
        drawCircle(c, 13 * s, Offset(x + 18 * s, y + 3 * s))
    }
}

// ============================================================
// Yol kenarı sahne objeleri (bölümle birlikte kayar)
// ============================================================

@Composable
fun SceneryProps(levelId: Int, theme: WorldTheme, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val rnd = Random(levelId * 7919L + theme.id)
        val u = 1.dp.toPx()
        // Düğümler ortada ±110dp aralığında; objeler kenar şeritlerine
        val band = (size.width / 2f - 125 * u).coerceAtLeast(34 * u)
        val count = 3 + rnd.nextInt(3)
        repeat(count) { i ->
            val left = if (i < 2) i == 0 else rnd.nextBoolean()
            val inset = 14 * u + rnd.nextFloat() * (band - 24 * u).coerceAtLeast(1f)
            val x = if (left) inset else size.width - inset
            val y = size.height * (0.18f + rnd.nextFloat() * 0.72f)
            val scale = 0.8f + rnd.nextFloat() * 0.5f
            val kind = rnd.nextInt(5)
            drawProp(theme.id, kind, Offset(x, y), u * scale, rnd)
        }
    }
}

private fun DrawScope.drawGroundShadow(base: Offset, u: Float, width: Float) {
    drawOval(Color.Black.copy(alpha = 0.08f), Offset(base.x - width / 2, base.y - 2 * u), Size(width, 5 * u))
}

private fun DrawScope.drawProp(worldId: Int, kind: Int, base: Offset, u: Float, rnd: Random) {
    val x = base.x
    val y = base.y
    when (worldId) {
        1 -> when (kind) {
            0 -> { // ağaç
                drawGroundShadow(base, u, 22 * u)
                drawRect(Color(0xFF8D6E63), Offset(x - 3 * u, y - 16 * u), Size(6 * u, 16 * u))
                drawCircle(Color(0xFF4CAF50), 9 * u, Offset(x - 8 * u, y - 19 * u))
                drawCircle(Color(0xFF4CAF50), 9 * u, Offset(x + 8 * u, y - 19 * u))
                drawCircle(Color(0xFF66BB6A), 12 * u, Offset(x, y - 26 * u))
                drawCircle(Color.White.copy(alpha = 0.18f), 4 * u, Offset(x - 4 * u, y - 30 * u))
            }
            1 -> { // çalı
                drawGroundShadow(base, u, 24 * u)
                drawCircle(Color(0xFF81C784), 7 * u, Offset(x - 7 * u, y - 5 * u))
                drawCircle(Color(0xFF66BB6A), 8.5f * u, Offset(x, y - 8 * u))
                drawCircle(Color(0xFF81C784), 7 * u, Offset(x + 7 * u, y - 5 * u))
            }
            2 -> { // çiçek
                drawLine(Color(0xFF66BB6A), Offset(x, y), Offset(x, y - 12 * u), strokeWidth = 1.6f * u)
                val petal = listOf(Color(0xFFF48FB1), Color(0xFFFFF59D), Color.White, Color(0xFFCE93D8))[rnd.nextInt(4)]
                val c = Offset(x, y - 14 * u)
                for (a in 0 until 5) {
                    val ang = a * (2 * PI / 5).toFloat()
                    drawCircle(petal, 2.6f * u, Offset(c.x + kotlin.math.cos(ang) * 3.4f * u, c.y + sin(ang) * 3.4f * u))
                }
                drawCircle(Color(0xFFFFB300), 1.8f * u, c)
            }
            3 -> { // mantar
                drawGroundShadow(base, u, 16 * u)
                drawRect(Color(0xFFFFF3E0), Offset(x - 2.5f * u, y - 9 * u), Size(5 * u, 9 * u))
                drawArc(Color(0xFFE57373), 180f, 180f, true, Offset(x - 9 * u, y - 17 * u), Size(18 * u, 16 * u))
                drawCircle(Color.White, 1.6f * u, Offset(x - 3 * u, y - 12 * u))
                drawCircle(Color.White, 1.3f * u, Offset(x + 3.5f * u, y - 13 * u))
            }
            else -> drawRock(base, u, Color(0xFFB0BEC5))
        }
        2 -> when (kind) {
            0, 1 -> { // kristal kümesi
                drawGroundShadow(base, u, 22 * u)
                drawCrystal(Offset(x - 6 * u, y), 5 * u, 18 * u, Color(0xFF9575CD))
                drawCrystal(Offset(x + 6 * u, y), 4 * u, 13 * u, Color(0xFF80DEEA))
                drawCrystal(Offset(x, y), 6 * u, 25 * u, Color(0xFFB39DDB))
            }
            2 -> { // sarkıt/dikit
                val p = Path().apply {
                    moveTo(x - 7 * u, y); lineTo(x, y - 24 * u); lineTo(x + 7 * u, y); close()
                }
                drawGroundShadow(base, u, 16 * u)
                drawPath(p, Color(0xFF9E9AB8))
                drawLine(Color.White.copy(alpha = 0.25f), Offset(x - 1 * u, y - 20 * u), Offset(x - 3 * u, y - 4 * u), strokeWidth = 1.5f * u)
            }
            3 -> { // parlayan taş
                drawCircle(Color(0xFFE1BEE7).copy(alpha = 0.35f), 10 * u, Offset(x, y - 6 * u))
                drawCrystal(Offset(x, y), 5 * u, 12 * u, Color(0xFFE1BEE7))
            }
            else -> drawRock(base, u, Color(0xFF8E87A8))
        }
        3 -> when (kind) {
            0 -> { // volkan taşı ve lav çatlağı
                drawRock(base, u, Color(0xFF5D4037))
                drawLine(Color(0xFFFF7043), Offset(x - 4 * u, y - 6 * u), Offset(x + 1 * u, y - 2 * u), strokeWidth = 1.6f * u, cap = StrokeCap.Round)
                drawLine(Color(0xFFFF7043), Offset(x + 1 * u, y - 2 * u), Offset(x + 5 * u, y - 7 * u), strokeWidth = 1.6f * u, cap = StrokeCap.Round)
            }
            1 -> { // duman bacası
                drawGroundShadow(base, u, 20 * u)
                val cone = Path().apply {
                    moveTo(x - 10 * u, y); lineTo(x - 3 * u, y - 12 * u); lineTo(x + 3 * u, y - 12 * u); lineTo(x + 10 * u, y); close()
                }
                drawPath(cone, Color(0xFF6D4C41))
                drawCircle(Color(0xFFFF7043).copy(alpha = 0.7f), 2.5f * u, Offset(x, y - 12 * u))
                drawCircle(Color.Gray.copy(alpha = 0.22f), 5 * u, Offset(x + 2 * u, y - 20 * u))
                drawCircle(Color.Gray.copy(alpha = 0.16f), 7 * u, Offset(x - 2 * u, y - 30 * u))
            }
            2 -> { // kurumuş ağaç
                val c = Color(0xFF4E342E)
                drawLine(c, Offset(x, y), Offset(x, y - 20 * u), strokeWidth = 3 * u, cap = StrokeCap.Round)
                drawLine(c, Offset(x, y - 12 * u), Offset(x - 7 * u, y - 19 * u), strokeWidth = 2 * u, cap = StrokeCap.Round)
                drawLine(c, Offset(x, y - 16 * u), Offset(x + 6 * u, y - 23 * u), strokeWidth = 2 * u, cap = StrokeCap.Round)
            }
            3 -> { // lav gölcüğü
                drawOval(Color(0xFFBF360C), Offset(x - 12 * u, y - 5 * u), Size(24 * u, 9 * u))
                drawOval(Color(0xFFFF7043), Offset(x - 9 * u, y - 3.5f * u), Size(18 * u, 6 * u))
                drawOval(Color(0xFFFFCC80).copy(alpha = 0.7f), Offset(x - 4 * u, y - 2 * u), Size(7 * u, 2.5f * u))
            }
            else -> drawRock(base, u, Color(0xFF795548))
        }
        4 -> when (kind) {
            0, 1 -> { // küçük bulut
                val c = Color.White.copy(alpha = 0.9f)
                drawCircle(c, 8 * u, Offset(x, y - 8 * u))
                drawCircle(c, 6 * u, Offset(x - 9 * u, y - 5 * u))
                drawCircle(c, 6.5f * u, Offset(x + 9 * u, y - 5 * u))
            }
            2 -> { // uçan ada
                drawOval(Color(0xFF8D6E63), Offset(x - 13 * u, y - 6 * u), Size(26 * u, 10 * u))
                drawOval(Color(0xFF81C784), Offset(x - 14 * u, y - 9 * u), Size(28 * u, 7 * u))
                drawRect(Color(0xFF8D6E63), Offset(x - 1 * u, y - 17 * u), Size(2.5f * u, 9 * u))
                drawCircle(Color(0xFF66BB6A), 5 * u, Offset(x, y - 19 * u))
            }
            3 -> { // gökkuşağı
                val colors = listOf(Color(0xFFEF9A9A), Color(0xFFFFE082), Color(0xFFA5D6A7), Color(0xFF90CAF9))
                colors.forEachIndexed { i, col ->
                    val r = (14 - i * 2.5f) * u
                    drawArc(col.copy(alpha = 0.8f), 180f, 180f, false, Offset(x - r, y - r), Size(r * 2, r * 2), style = Stroke(width = 2.2f * u))
                }
            }
            else -> { // balon
                drawLine(Color(0xFF90A4AE), Offset(x, y), Offset(x, y - 12 * u), strokeWidth = 1 * u)
                drawOval(Color(0xFFEF5350).copy(alpha = 0.85f), Offset(x - 5 * u, y - 24 * u), Size(10 * u, 13 * u))
                drawCircle(Color.White.copy(alpha = 0.4f), 1.6f * u, Offset(x - 2 * u, y - 20 * u))
            }
        }
        else -> when (kind) {
            0 -> { // sütun
                drawGroundShadow(base, u, 18 * u)
                val c = Color(0xFFD7C08A)
                drawRect(c, Offset(x - 4 * u, y - 24 * u), Size(8 * u, 24 * u))
                drawRect(Color(0xFFC2A46B), Offset(x - 6.5f * u, y - 27 * u), Size(13 * u, 3.5f * u))
                drawRect(Color(0xFFC2A46B), Offset(x - 6.5f * u, y - 3 * u), Size(13 * u, 3 * u))
                drawLine(Color.White.copy(alpha = 0.25f), Offset(x - 1.5f * u, y - 22 * u), Offset(x - 1.5f * u, y - 4 * u), strokeWidth = 1 * u)
            }
            1 -> { // kırık sütun
                drawGroundShadow(base, u, 18 * u)
                val p = Path().apply {
                    moveTo(x - 4 * u, y); lineTo(x - 4 * u, y - 12 * u); lineTo(x - 1 * u, y - 15 * u)
                    lineTo(x + 2 * u, y - 11 * u); lineTo(x + 4 * u, y - 14 * u); lineTo(x + 4 * u, y); close()
                }
                drawPath(p, Color(0xFFD7C08A))
                drawRect(Color(0xFFC2A46B), Offset(x - 6.5f * u, y - 3 * u), Size(13 * u, 3 * u))
            }
            2 -> { // kemer
                val c = Color(0xFFC2A46B)
                drawRect(c, Offset(x - 11 * u, y - 16 * u), Size(4 * u, 16 * u))
                drawRect(c, Offset(x + 7 * u, y - 16 * u), Size(4 * u, 16 * u))
                drawArc(c, 180f, 180f, false, Offset(x - 9 * u, y - 25 * u), Size(18 * u, 18 * u), style = Stroke(width = 4 * u))
            }
            3 -> { // vazo
                drawGroundShadow(base, u, 12 * u)
                val p = Path().apply {
                    moveTo(x - 3 * u, y - 14 * u)
                    quadraticTo(x - 8 * u, y - 8 * u, x - 4 * u, y)
                    lineTo(x + 4 * u, y)
                    quadraticTo(x + 8 * u, y - 8 * u, x + 3 * u, y - 14 * u)
                    close()
                }
                drawPath(p, Color(0xFFBF8B5E))
                drawLine(Color(0xFF8D5A3B), Offset(x - 5 * u, y - 7 * u), Offset(x + 5 * u, y - 7 * u), strokeWidth = 1.2f * u)
            }
            else -> drawRock(base, u, Color(0xFFCBB892))
        }
    }
}

private fun DrawScope.drawRock(base: Offset, u: Float, color: Color) {
    val x = base.x
    val y = base.y
    drawGroundShadow(base, u, 18 * u)
    val p = Path().apply {
        moveTo(x - 9 * u, y)
        lineTo(x - 7 * u, y - 7 * u)
        lineTo(x - 1 * u, y - 10 * u)
        lineTo(x + 6 * u, y - 7 * u)
        lineTo(x + 9 * u, y)
        close()
    }
    drawPath(p, color)
    drawLine(Color.White.copy(alpha = 0.25f), Offset(x - 5 * u, y - 7 * u), Offset(x - 1 * u, y - 9 * u), strokeWidth = 1.2f * u)
}

private fun DrawScope.drawCrystal(base: Offset, halfWidth: Float, height: Float, color: Color) {
    val p = Path().apply {
        moveTo(base.x - halfWidth, base.y)
        lineTo(base.x - halfWidth, base.y - height * 0.7f)
        lineTo(base.x, base.y - height)
        lineTo(base.x + halfWidth, base.y - height * 0.7f)
        lineTo(base.x + halfWidth, base.y)
        close()
    }
    drawPath(p, color)
    drawLine(
        Color.White.copy(alpha = 0.45f),
        Offset(base.x - halfWidth * 0.3f, base.y - height * 0.15f),
        Offset(base.x - halfWidth * 0.3f, base.y - height * 0.8f),
        strokeWidth = halfWidth * 0.35f
    )
}

// ============================================================
// Dünyalar arası kapı
// ============================================================

@Composable
fun WorldGateArt(theme: WorldTheme, locked: Boolean) {
    val transition = rememberInfiniteTransition(label = "gate")
    val glow by transition.animateFloat(
        initialValue = 0.25f,
        targetValue = 0.55f,
        animationSpec = infiniteRepeatable(tween(1600), androidx.compose.animation.core.RepeatMode.Reverse),
        label = "glow"
    )
    Canvas(
        modifier = Modifier
            .width(170.dp)
            .height(78.dp)
    ) {
        val u = 1.dp.toPx()
        val w = size.width
        val h = size.height
        val pillar = theme.accent.copy(alpha = if (locked) 0.45f else 0.9f)
        val dark = Color.Black.copy(alpha = 0.12f)

        // Kapının ardındaki parıltı (açıksa)
        if (!locked) {
            drawOval(theme.accent.copy(alpha = glow * 0.5f), Offset(w * 0.2f, h * 0.15f), Size(w * 0.6f, h * 0.9f))
        }
        // Sütunlar
        drawRect(pillar, Offset(w * 0.12f, h * 0.3f), Size(14 * u, h * 0.7f))
        drawRect(pillar, Offset(w * 0.88f - 14 * u, h * 0.3f), Size(14 * u, h * 0.7f))
        drawRect(dark, Offset(w * 0.12f + 10 * u, h * 0.3f), Size(4 * u, h * 0.7f))
        drawRect(dark, Offset(w * 0.88f - 4 * u, h * 0.3f), Size(4 * u, h * 0.7f))
        // Kemer
        drawArc(
            pillar, 180f, 180f, false,
            Offset(w * 0.12f + 7 * u, h * 0.05f), Size(w * 0.76f - 14 * u, h * 0.5f),
            style = Stroke(width = 12 * u)
        )
        // Kilitliyse parmaklıklar ve kilit
        if (locked) {
            val barColor = Color(0xFF78909C).copy(alpha = 0.7f)
            val left = w * 0.12f + 16 * u
            val right = w * 0.88f - 16 * u
            val bars = 5
            for (i in 0..bars) {
                val bx = left + (right - left) * i / bars
                drawLine(barColor, Offset(bx, h * 0.32f), Offset(bx, h), strokeWidth = 2.5f * u)
            }
            drawCircle(Color(0xFF607D8B), 9 * u, Offset(w / 2, h * 0.66f))
            drawArc(Color(0xFF607D8B), 180f, 180f, false, Offset(w / 2 - 5 * u, h * 0.66f - 13 * u), Size(10 * u, 10 * u), style = Stroke(width = 2.5f * u))
            drawCircle(Color.White, 2 * u, Offset(w / 2, h * 0.66f))
        }
    }
}
