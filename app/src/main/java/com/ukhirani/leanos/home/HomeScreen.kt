package com.ukhirani.leanos.home

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.ukhirani.leanos.R
import com.ukhirani.leanos.platform.AlarmSource
import com.ukhirani.leanos.platform.BackgroundMode
import com.ukhirani.leanos.platform.ClockAlignment
import com.ukhirani.leanos.platform.ClockStyle
import com.ukhirani.leanos.platform.Settings
import com.ukhirani.leanos.platform.SettingsStore
import com.ukhirani.leanos.ui.rememberClockFontFamily
import com.ukhirani.leanos.ui.sceneryPalette
import com.ukhirani.leanos.usage.ScreenTimeToday
import kotlinx.coroutines.delay

@Composable
fun HomeScreen(
    homeClock: HomeClock,
    settingsStore: SettingsStore,
    gestures: HomeGestures,
    homeLayout: HomeLayout,
    alarmSource: AlarmSource,
    onSwipeUp: () -> Unit = {},
    onOpenSettings: (() -> Unit)? = null,
    screenTime: ScreenTimeToday? = null,
    favorites: @Composable (textColor: Color) -> Unit = {},
) {
    val settings by settingsStore.settings.collectAsState(initial = Settings())
    val alarm by alarmSource.nextAlarm.collectAsState(initial = null)
    val context = LocalContext.current
    var showFocusPrompt by remember { mutableStateOf(false) }
    val onSwipeDown = remember(gestures) {
        { showFocusPrompt = gestures.onSwipeDown() == GestureOutcome.EnableServicePrompt }
    }
    val onDoubleTap = remember(gestures) {
        { showFocusPrompt = gestures.onDoubleTap() == GestureOutcome.EnableServicePrompt }
    }
    if (showFocusPrompt) FocusServicePrompt(onDismiss = { showFocusPrompt = false })
    var time by remember(settings) { mutableStateOf(homeClock.text(settings)) }
    LaunchedEffect(settings) {
        while (true) {
            time = homeClock.text(settings)
            delay(homeClock.millisUntilNextMinute())
        }
    }

    val scenery = settings.background == BackgroundMode.SCENERY
    val colors = MaterialTheme.colorScheme
    val palette = sceneryPalette(colors, isSystemInDarkTheme())
    val centered = settings.clockAlignment == ClockAlignment.CENTER
    Box(
        Modifier
            .fillMaxSize()
            // Light scrim over the wallpaper so text keeps its contrast, or a solid Material You fill; scenery draws its own sky.
            .background(
                when (settings.background) {
                    BackgroundMode.SCENERY -> palette.skyBottom
                    BackgroundMode.WALLPAPER -> colors.surface.copy(alpha = if (isSystemInDarkTheme()) 0.65f else 0.35f)
                    BackgroundMode.SOLID -> colors.surface
                },
            )
            // Swipe up (drawer) and long-press (settings) plug into this same modifier.
            .homeGestures(onSwipeDown = onSwipeDown, onDoubleTap = onDoubleTap, onSwipeUp = onSwipeUp, onLongPress = onOpenSettings),
    ) {
        // The whole screen, edge to edge: the clock sits between the far hills and the peak, positioned from the peak's height.
        BoxWithConstraints(Modifier.fillMaxSize()) {
            if (scenery) SceneryBack(palette, Modifier.fillMaxSize())
            Clock(
                time, settings.clockStyle, centered,
                color = if (scenery) palette.clock else colors.primary,
                peakTop = maxHeight * Scenery.PEAK_TOP,
                onClick = { context.openAlarmApp(alarm) },
            )
            if (scenery) SceneryFront(palette, Modifier.fillMaxSize())
        }
        Column(
            Modifier.fillMaxSize().safeDrawingPadding().padding(horizontal = 28.dp),
            horizontalAlignment = if (centered) Alignment.CenterHorizontally else Alignment.Start,
        ) {
            val align = if (centered) TextAlign.Center else TextAlign.Start
            Text(homeLayout.dateLine(), Modifier.padding(top = 24.dp), color = colors.onSurface, style = MaterialTheme.typography.titleMedium, textAlign = align)
            // Recomputed each minute with the clock, so the date stays current.
            val info = remember(time, settings, alarm, screenTime) { homeLayout.infoLine(settings, alarm, screenTime) }
            if (info.isNotEmpty()) {
                Text(info, color = colors.onSurface.copy(alpha = 0.7f), style = MaterialTheme.typography.bodyMedium, textAlign = align)
            }
            Spacer(Modifier.weight(1f))
            Box(Modifier.padding(bottom = 20.dp)) { favorites(if (scenery) palette.onHill else colors.onSurface) }
        }
    }
}

/** The big clock. Its box is placed so the lower part of the digits sits just behind the peak's summit at [peakTop]. */
@Composable
private fun Clock(time: String, style: ClockStyle, centered: Boolean, color: Color, peakTop: Dp, onClick: () -> Unit) {
    BoxWithConstraints(Modifier.fillMaxWidth().padding(horizontal = 20.dp)) {
        // shortcut: sized from the screen width in dp, so it ignores the system font scale; scale it by a clamped fontScale if users want that.
        val base = with(LocalDensity.current) { (maxWidth * 0.36f).toSp() }
        // The wide styles overflow at that size: shrink step by step until the whole time fits on one line.
        var shrink by remember(time, style, maxWidth) { mutableStateOf(1f) }
        val size = base * shrink
        val top = peakTop - with(LocalDensity.current) { size.toDp() } * Scenery.CLOCK_ABOVE_PEAK
        Text(
            text = time,
            modifier = Modifier.fillMaxWidth().offset(y = top).clickable(onClickLabel = stringResource(R.string.open_alarms), onClick = onClick),
            style = TextStyle(
                fontFamily = rememberClockFontFamily(style),
                fontSize = size,
                lineHeight = size,
                color = color,
                textAlign = if (centered) TextAlign.Center else TextAlign.Start,
            ),
            maxLines = 1,
            softWrap = false,
            onTextLayout = { if (it.didOverflowWidth && shrink > 0.3f) shrink *= 0.92f },
        )
    }
}
