package com.ukhirani.leanos.home

import com.ukhirani.leanos.platform.NextAlarm
import com.ukhirani.leanos.platform.Settings
import com.ukhirani.leanos.usage.ScreenTimeToday

/** The glance cards a user can switch off in settings; each one is a part of the home info line. */
object GlanceCard {
    enum class Feature { ScreenTime, Weather, Media }
}

/** Decides what the home screen says: the date and one quiet info line under it. */
class HomeLayout(private val format: GlanceFormat) {

    fun dateLine(): String = format.dateText()

    /**
     * "Alarm 7:00 · 1h 35m today · 11°C Overcast": each part only while it has something to show
     * (an alarm is set, usage was read, a city has weather) and its glance card is not switched off.
     */
    fun infoLine(settings: Settings, alarm: NextAlarm?, screenTime: ScreenTimeToday?): String {
        val shown = GlanceCard.Feature.entries.filter { it !in settings.hiddenCards }
        return listOfNotNull(
            format.alarmText(alarm?.at, settings),
            screenTime?.takeIf { GlanceCard.Feature.ScreenTime in shown }?.let { "${format.durationText(it.total)} today" },
            settings.weather?.takeIf { GlanceCard.Feature.Weather in shown && settings.weatherCity != null }
                ?.let { "${format.temperatureText(it.celsius, settings)} ${format.conditionText(it.code)}" },
        ).joinToString(" · ")
    }
}
