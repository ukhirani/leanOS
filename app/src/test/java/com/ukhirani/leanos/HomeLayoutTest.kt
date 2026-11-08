package com.ukhirani.leanos

import com.ukhirani.leanos.home.GlanceCard.Feature
import com.ukhirani.leanos.home.GlanceFormat
import com.ukhirani.leanos.home.HomeLayout
import com.ukhirani.leanos.platform.City
import com.ukhirani.leanos.platform.CurrentWeather
import com.ukhirani.leanos.platform.NextAlarm
import com.ukhirani.leanos.platform.Settings
import com.ukhirani.leanos.usage.ScreenTimeToday
import java.time.Duration
import java.time.ZonedDateTime
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Test

class HomeLayoutTest {
    private val clock = FakeClockSource("2026-11-04T22:47:30+01:00[Europe/Paris]")
    private val layout = HomeLayout(GlanceFormat(clock, Locale.US))
    private fun at(iso: String) = ZonedDateTime.parse(iso).toInstant()

    private val alarm = NextAlarm(at("2026-11-05T07:00:00+01:00[Europe/Paris]"))
    private val screenTime = ScreenTimeToday(Duration.ofMinutes(95), emptyList())
    private val paris = City("Paris, Île-de-France, France", 48.85, 2.35)
    private val reading = CurrentWeather(11.4, 3, at("2026-11-04T22:40:00+01:00"))
    private val weather = Settings(weatherCity = paris, weather = reading)

    @Test
    fun `the date is the full weekday, day and month`() {
        assertEquals("Wednesday, 4 November", layout.dateLine())
    }

    @Test
    fun `the info line joins alarm, screen time and weather with dots`() {
        assertEquals("Alarm 7:00 · 1h 35m today · 11°C Overcast", layout.infoLine(weather, alarm, screenTime))
    }

    @Test
    fun `the info line is empty when there is nothing to say`() {
        assertEquals("", layout.infoLine(Settings(), null, null))
    }

    @Test
    fun `alarm shows only while one is set`() {
        assertEquals("Alarm 7:00", layout.infoLine(Settings(), alarm, null))
    }

    @Test
    fun `screen time shows only once usage has been read`() {
        assertEquals("1h 35m today", layout.infoLine(Settings(), null, screenTime))
    }

    @Test
    fun `weather needs a city and a fetched reading`() {
        assertEquals("", layout.infoLine(Settings(weatherCity = paris), null, null))
        assertEquals("", layout.infoLine(Settings(weather = reading), null, null))
        assertEquals("11°C Overcast", layout.infoLine(weather, null, null))
    }

    @Test
    fun `weather follows the Fahrenheit switch`() {
        assertEquals("53°F Overcast", layout.infoLine(weather.copy(useFahrenheit = true), null, null))
    }

    @Test
    fun `a switched off glance card leaves its part off the line`() {
        val settings = weather.copy(hiddenCards = setOf(Feature.Weather, Feature.ScreenTime))
        assertEquals("Alarm 7:00", layout.infoLine(settings, alarm, screenTime))
    }
}
