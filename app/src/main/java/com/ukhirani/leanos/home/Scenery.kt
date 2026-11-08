package com.ukhirani.leanos.home

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import com.ukhirani.leanos.ui.SceneryPalette
import kotlin.math.PI
import kotlin.math.sin

/**
 * The drawn landscape. Every shape is a fraction of the canvas, so it scales to any screen.
 * [SceneryBack] (sky, sun, far hills) goes behind the clock and [SceneryFront] (the peak and near hills)
 * in front of it, so the summit covers the bottom of the digits.
 */
object Scenery {
    /** Where the summit of the peak sits, as a fraction of the screen height. */
    const val PEAK_TOP = 226f / 892f

    /** How much of the clock's line box (its size) sits above the summit: the summit then hides the lower part of the digits. */
    const val CLOCK_ABOVE_PEAK = 0.68f

    // base, amplitudes, frequencies, phase: fractions of a 412x892 canvas.
    private class Hill(val base: Float, val amp: List<Float>, val freq: List<Float>, val phase: Float)

    private val hills = listOf(
        Hill(360f, listOf(26f, 14f), listOf(1.3f, 3.1f), 0.4f),
        Hill(445f, listOf(30f, 12f), listOf(1.1f, 2.7f), 1.3f),
        Hill(530f, listOf(34f, 16f), listOf(0.9f, 2.3f), 2.1f), // under the peak, so only its sides show
        Hill(620f, listOf(28f, 10f), listOf(1.4f, 3.5f), 0.9f),
        Hill(720f, listOf(22f, 9f), listOf(1.2f, 2.9f), 2.6f),
    )

    private fun DrawScope.hillPath(h: Hill): Path = Path().apply {
        moveTo(0f, size.height)
        for (i in 0..100) {
            val x = i / 100f
            var y = h.base
            h.amp.forEachIndexed { n, a -> y -= a * sin(x * PI.toFloat() * h.freq[n] + h.phase * (n + 1)) }
            lineTo(x * size.width, y / 892f * size.height)
        }
        lineTo(size.width, size.height)
        close()
    }

    private fun DrawScope.peakPath(): Path {
        val sx = size.width / 412f
        val sy = size.height / 892f
        return Path().apply {
            moveTo(0f, size.height)
            lineTo(0f, 420f * sy)
            cubicTo(60f * sx, 400f * sy, 120f * sx, 380f * sy, 170f * sx, 330f * sy)
            cubicTo(215f * sx, 285f * sy, 240f * sx, 240f * sy, 268f * sx, 226f * sy)
            cubicTo(300f * sx, 212f * sy, 330f * sx, 250f * sy, 360f * sx, 262f * sy)
            cubicTo(385f * sx, 272f * sy, 400f * sx, 270f * sy, 412f * sx, 268f * sy)
            lineTo(size.width, size.height)
            close()
        }
    }

    internal fun DrawScope.drawBack(p: SceneryPalette) {
        drawRect(Brush.verticalGradient(listOf(p.skyTop, p.skyBottom)))
        // The sun rises behind the far hill, left of the clock, clear of the text.
        drawCircle(p.sun.copy(alpha = 0.9f), radius = size.width * 0.09f, center = Offset(size.width * 0.16f, size.height * 0.37f))
        for (i in 0..1) drawPath(hillPath(hills[i]), p.hills[i])
    }

    internal fun DrawScope.drawFront(p: SceneryPalette) {
        drawPath(peakPath(), p.hills[2])
        drawPath(hillPath(hills[3]), p.hills[3])
        drawPath(hillPath(hills[4]), p.hills[4])
    }
}

@Composable
fun SceneryBack(palette: SceneryPalette, modifier: Modifier = Modifier) =
    Canvas(modifier) { with(Scenery) { drawBack(palette) } }

@Composable
fun SceneryFront(palette: SceneryPalette, modifier: Modifier = Modifier) =
    Canvas(modifier) { with(Scenery) { drawFront(palette) } }
