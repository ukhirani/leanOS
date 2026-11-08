package com.ukhirani.leanos

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import com.ukhirani.leanos.ui.sceneryPalette
import org.junit.Assert.assertTrue
import org.junit.Test

class SceneryPaletteTest {
    private fun contrast(a: Color, b: Color) =
        (maxOf(a.luminance(), b.luminance()) + 0.05f) / (minOf(a.luminance(), b.luminance()) + 0.05f)

    // Baseline purple plus a few wallpaper-like seeds, light and dark.
    private val light: List<ColorScheme> = listOf(
        lightColorScheme(),
        lightColorScheme(primary = Color(0xFF3B6939), primaryContainer = Color(0xFFBCF0B4), onPrimaryContainer = Color(0xFF002204)),
        lightColorScheme(primary = Color(0xFF8B5000), primaryContainer = Color(0xFFFFDCBE), onPrimaryContainer = Color(0xFF2C1600)),
    )
    private val dark: List<ColorScheme> = listOf(
        darkColorScheme(),
        darkColorScheme(primary = Color(0xFFA1D39A), primaryContainer = Color(0xFF235024), onPrimaryContainer = Color(0xFFBCF0B4)),
        darkColorScheme(primary = Color(0xFFFFB870), primaryContainer = Color(0xFF693C00), onPrimaryContainer = Color(0xFFFFDCBE)),
    )

    private fun palettes() = light.map { sceneryPalette(it, dark = false) to it } + dark.map { sceneryPalette(it, dark = true) to it }

    @Test
    fun `app names stay readable on the near hills in both themes`() {
        for ((p, _) in palettes()) {
            for (hill in p.hills.drop(3)) assertTrue(contrast(p.onHill, hill) >= 4.5f)
        }
    }

    @Test
    fun `date and info line stay readable on the sky`() {
        for ((p, scheme) in palettes()) {
            assertTrue(contrast(scheme.onSurface, p.skyTop) >= 4.5f)
            assertTrue(contrast(scheme.onSurface.copy(alpha = 1f), p.skyBottom) >= 4.5f)
        }
    }

    @Test
    fun `the clock stands out against the sky it sits on`() {
        for ((p, _) in palettes()) assertTrue(contrast(p.clock, p.skyBottom) >= 4.5f)
    }

    @Test
    fun `the sky is light in light theme and dark in dark theme`() {
        for (s in light) assertTrue(sceneryPalette(s, dark = false).skyTop.luminance() > 0.5f)
        for (s in dark) assertTrue(sceneryPalette(s, dark = true).skyTop.luminance() < 0.1f)
    }
}
