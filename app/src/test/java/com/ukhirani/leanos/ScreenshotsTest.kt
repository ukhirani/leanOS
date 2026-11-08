package com.ukhirani.leanos

import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.unit.Density
import com.ukhirani.leanos.drawer.AppCatalog
import com.ukhirani.leanos.drawer.AppDrawer
import com.ukhirani.leanos.drawer.FavoritesRow
import com.ukhirani.leanos.home.GlanceFormat
import com.ukhirani.leanos.home.HomeClock
import com.ukhirani.leanos.home.HomeGestures
import com.ukhirani.leanos.home.HomeLayout
import com.ukhirani.leanos.home.HomeScreen
import com.ukhirani.leanos.platform.City
import com.ukhirani.leanos.platform.ClockAlignment
import com.ukhirani.leanos.platform.CurrentWeather
import com.ukhirani.leanos.platform.NextAlarm
import com.ukhirani.leanos.platform.Settings
import com.ukhirani.leanos.ui.LeanTheme
import com.ukhirani.leanos.usage.AppUsage
import com.ukhirani.leanos.usage.ScreenTimeToday
import java.io.File
import java.time.Duration
import java.time.ZonedDateTime
import java.util.Locale
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.ParameterizedRobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Renders home, the drawer and the Block screen to PNGs under app/build/screenshots, in light, dark and
 * 1.3x font scale, for design review. Nothing is asserted: look at the pictures.
 */
@RunWith(ParameterizedRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-xxhdpi")
class ScreenshotsTest(
    private val variant: String,
    private val dark: Boolean,
    private val fontScale: Float,
    private val look: (Settings) -> Settings,
) {
    companion object {
        @JvmStatic
        @ParameterizedRobolectricTestRunner.Parameters(name = "{0}")
        fun variants(): List<Array<Any>> = listOf(
            arrayOf("light", false, 1f, { s: Settings -> s }),
            arrayOf("dark", true, 1f, { s: Settings -> s }),
            arrayOf("icons-2col", false, 1f, { s: Settings -> s.copy(showAppIcons = true, appColumns = 2) }),
            arrayOf("centered-2col", false, 1f, { s: Settings -> s.copy(clockAlignment = ClockAlignment.CENTER, appColumns = 2) }),
            arrayOf("font1.3", false, 1.3f, { s: Settings -> s }),
        )
    }

    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    private val clock = FakeClockSource("2026-11-04T09:41:00+01:00[Europe/Paris]")
    private val apps = listOf("Phone", "Messages", "Camera", "Calendar", "Chat", "Clock", "Maps", "Music", "Notes", "Photos", "Settings").map { app(it) }
    private val favorites = apps.take(6)
    private val store = FakeSettingsStore(
        look(
            Settings(
                favorites = favorites.map { it.packageName },
                weatherCity = City("Paris, France", 48.85, 2.35),
                weather = CurrentWeather(11.4, 3, clock.now().toInstant()),
            ),
        ),
    )

    private fun shot(name: String, content: @Composable () -> Unit) {
        // Animations off keeps Compose able to go idle.
        android.provider.Settings.Global.putFloat(
            RuntimeEnvironment.getApplication().contentResolver, android.provider.Settings.Global.ANIMATOR_DURATION_SCALE, 0f,
        )
        compose.setContent {
            val config = Configuration(LocalConfiguration.current).apply {
                uiMode = (uiMode and Configuration.UI_MODE_NIGHT_MASK.inv()) or
                    if (dark) Configuration.UI_MODE_NIGHT_YES else Configuration.UI_MODE_NIGHT_NO
            }
            CompositionLocalProvider(
                LocalConfiguration provides config,
                LocalDensity provides Density(LocalDensity.current.density, fontScale),
            ) { LeanTheme(Settings()) { content() } }
        }
        compose.waitForIdle()
        // Drawing the window by hand: captureToImage waits on a real display frame, which Robolectric never delivers.
        val view = compose.activity.window.decorView
        val bitmap = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
        view.draw(Canvas(bitmap))
        val out = File("build/screenshots").apply { mkdirs() }
        File(out, "$name-$variant.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    @Test
    fun home() = shot("home") {
        val alarm = FakeAlarmSource(NextAlarm(ZonedDateTime.parse("2026-11-05T07:00:00+01:00[Europe/Paris]").toInstant()))
        val usage = ScreenTimeToday(
            Duration.ofMinutes(95),
            listOf(AppUsage("pkg.chat", Duration.ofMinutes(50)), AppUsage("pkg.maps", Duration.ofMinutes(30)), AppUsage("pkg.mail", Duration.ofMinutes(15))),
        )
        val format = GlanceFormat(clock, Locale.US)
        val settings = runBlocking { store.settings.first() }
        HomeScreen(
            HomeClock(clock), store, HomeGestures(FakeFocusService()), HomeLayout(format), alarm,
            screenTime = usage,
        ) { textColor ->
            FavoritesRow(
                favorites.take(if (settings.appColumns == 2) 6 else 5), { icon }, onLaunch = {}, onMenu = {},
                showIcons = settings.showAppIcons, columns = settings.appColumns,
                centered = settings.clockAlignment == ClockAlignment.CENTER, textColor = textColor,
            )
        }
    }

    // A flat stand-in for an app icon, so the screenshots show where icons go.
    private val icon = Bitmap.createBitmap(48, 48, Bitmap.Config.ARGB_8888).apply { eraseColor(0xFF9E9E9E.toInt()) }.asImageBitmap()

    @Test
    fun drawer() = shot("drawer") {
        AppDrawer(apps, AppCatalog(FakeInstalledAppsSource(*apps.toTypedArray()), store), { icon }, onMenu = {}, onLaunch = {})
    }

    @Test
    fun block() = shot("block") {
        BlockScreen("Chat", "1h 00m", canExtend = true, onGoHome = {}, onExtend = {})
    }
}
