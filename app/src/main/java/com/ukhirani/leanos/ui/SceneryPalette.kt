package com.ukhirani.leanos.ui

import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp

/**
 * Colors of the drawn landscape, all derived from the Material You [ColorScheme] so they follow the wallpaper.
 * [hills] run far to near; the last three are dark enough in both themes for [onHill] text (app names).
 * The sky is light in light theme and dark in dark theme, so the scheme's onSurface reads on it.
 */
data class SceneryPalette(
    val skyTop: Color,
    val skyBottom: Color,
    val sun: Color,
    val hills: List<Color>,
    val onHill: Color,
    val clock: Color,
)

fun sceneryPalette(scheme: ColorScheme, dark: Boolean): SceneryPalette = with(scheme) {
    if (dark) {
        SceneryPalette(
            skyTop = lerp(surface, primaryContainer, 0.35f),
            skyBottom = lerp(surface, primaryContainer, 0.1f),
            sun = lerp(primary, surface, 0.35f),
            hills = listOf(
                lerp(surface, primaryContainer, 0.7f),
                lerp(surface, primaryContainer, 0.55f),
                lerp(surface, primaryContainer, 0.42f),
                lerp(surface, primaryContainer, 0.2f),
                lerp(surface, Color.Black, 0.4f),
            ),
            onHill = lerp(Color.White, primaryContainer, 0.08f),
            clock = primary,
        )
    } else {
        SceneryPalette(
            skyTop = lerp(surface, primaryContainer, 0.25f),
            skyBottom = lerp(surface, primaryContainer, 0.55f),
            sun = lerp(surface, tertiaryContainer, 0.5f),
            hills = listOf(
                lerp(primaryContainer, primary, 0.3f),
                lerp(primaryContainer, primary, 0.55f),
                lerp(primary, Color.Black, 0.25f),
                lerp(primary, Color.Black, 0.5f),
                lerp(primary, Color.Black, 0.7f),
            ),
            onHill = lerp(Color.White, primaryContainer, 0.08f),
            clock = lerp(primary, Color.Black, 0.55f),
        )
    }
}
