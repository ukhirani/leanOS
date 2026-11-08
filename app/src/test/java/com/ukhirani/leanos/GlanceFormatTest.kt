package com.ukhirani.leanos

import com.ukhirani.leanos.home.GlanceFormat
import com.ukhirani.leanos.platform.Settings
import java.time.Duration
import java.time.ZonedDateTime
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class GlanceFormatTest {
    // Wed 4 Nov 2026, 22:47:30
    private val clock = FakeClockSource("2026-11-04T22:47:30+01:00[Europe/Paris]")
    private val format = GlanceFormat(clock, Locale.US)

    private fun at(iso: String) = ZonedDateTime.parse(iso).toInstant()

    @Test
    fun `alarm today or tomorrow shows its time`() {
        assertEquals("Alarm 7:00", format.alarmText(at("2026-11-05T07:00:00+01:00[Europe/Paris]"), Settings()))
        assertEquals("Alarm 23:00", format.alarmText(at("2026-11-04T23:00:00+01:00[Europe/Paris]"), Settings()))
    }

    @Test
    fun `alarm in 12-hour time shows am or pm`() {
        assertEquals("Alarm 7:05 AM", format.alarmText(at("2026-11-05T07:05:00+01:00[Europe/Paris]"), Settings(use24Hour = false)))
    }

    @Test
    fun `alarm after tomorrow shows its weekday`() {
        assertEquals("Alarm Fri 7:00", format.alarmText(at("2026-11-06T07:00:00+01:00[Europe/Paris]"), Settings()))
    }

    @Test
    fun `no alarm, or one already past, shows nothing`() {
        assertNull(format.alarmText(null, Settings()))
        assertNull(format.alarmText(at("2026-11-04T22:00:00+01:00[Europe/Paris]"), Settings()))
    }

    @Test
    fun `date is the full weekday, day and month`() {
        assertEquals("Wednesday, 4 November", format.dateText())
    }

    @Test
    fun `durations read as hours and padded minutes, or minutes alone under an hour`() {
        assertEquals("1h 05m", format.durationText(Duration.ofMinutes(65)))
        assertEquals("12m", format.durationText(Duration.ofMinutes(12)))
        assertEquals("0m", format.durationText(Duration.ZERO))
    }
}
