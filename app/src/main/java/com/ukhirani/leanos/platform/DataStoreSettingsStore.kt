package com.ukhirani.leanos.platform

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.ukhirani.leanos.home.GlanceCard
import java.time.Instant
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "settings")

class DataStoreSettingsStore internal constructor(private val store: DataStore<Preferences>) : SettingsStore {
    constructor(context: Context) : this(context.applicationContext.dataStore)

    override val settings: Flow<Settings> = store.data.map { prefs ->
        val defaults = Settings()
        Settings(
            use24Hour = prefs[USE_24_HOUR] ?: defaults.use24Hour,
            clockStyle = prefs.enum(CLOCK_STYLE, defaults.clockStyle),
            colorSource = prefs.enum(COLOR_SOURCE, defaults.colorSource),
            accent = prefs.enum(ACCENT, defaults.accent),
            background = prefs.enum(BACKGROUND, defaults.background),
            iconSize = prefs.enum(ICON_SIZE, defaults.iconSize),
            showAppIcons = prefs[SHOW_APP_ICONS] ?: defaults.showAppIcons,
            appColumns = (prefs[APP_COLUMNS] ?: defaults.appColumns).coerceIn(1, 2),
            clockAlignment = prefs.enum(CLOCK_ALIGNMENT, defaults.clockAlignment),
            // Package names can't contain newlines, so one string keeps the order.
            favorites = prefs[FAVORITES]?.split('\n')?.filter { it.isNotEmpty() }.orEmpty(),
            useFahrenheit = prefs[USE_FAHRENHEIT] ?: defaults.useFahrenheit,
            weatherCity = prefs.weatherCity(),
            weather = prefs.weather(),
            dailyLimits = prefs.dailyLimits(),
            grayscaleIcons = prefs[GRAYSCALE_ICONS] ?: defaults.grayscaleIcons,
            hidden = prefs[HIDDEN].orEmpty(),
            limitExtensions = prefs.limitExtensions(),
            cardOrder = prefs[CARD_ORDER]?.let { saved -> cardsIn(saved) }?.let { it + (defaults.cardOrder - it.toSet()) } ?: defaults.cardOrder,
            hiddenCards = cardsIn(prefs[HIDDEN_CARDS].orEmpty()).toSet(),
            onboardingCompleted = prefs[ONBOARDING_COMPLETED] ?: defaults.onboardingCompleted,
        )
    }

    // Card names, comma-separated; a name this version doesn't know is skipped.
    private fun cardsIn(saved: String) = saved.split(',').mapNotNull { n -> GlanceCard.Feature.entries.firstOrNull { it.name == n } }

    override suspend fun setGlanceCards(order: List<GlanceCard.Feature>, hidden: Set<GlanceCard.Feature>) {
        store.edit {
            it[CARD_ORDER] = order.joinToString(",") { f -> f.name }
            it[HIDDEN_CARDS] = hidden.joinToString(",") { f -> f.name }
        }
    }

    // One "package=minutes" line per limit.
    private fun Preferences.dailyLimits(): Map<String, Int> =
        this[DAILY_LIMITS].orEmpty().lines().mapNotNull { line ->
            val (pkg, minutes) = line.split('=').takeIf { it.size == 2 } ?: return@mapNotNull null
            minutes.toIntOrNull()?.let { pkg to it }
        }.toMap()

    override suspend fun setDailyLimit(packageName: String, minutes: Int?) {
        store.edit { prefs ->
            val limits = prefs.dailyLimits().toMutableMap()
            if (minutes == null) limits.remove(packageName) else limits[packageName] = minutes
            prefs[DAILY_LIMITS] = limits.entries.joinToString("\n") { "${it.key}=${it.value}" }
        }
    }

    // One "package=epochMillis" line per extension; only the last one per package matters.
    private fun Preferences.limitExtensions(): Map<String, Instant> =
        this[LIMIT_EXTENSIONS].orEmpty().lines().mapNotNull { line ->
            val (pkg, millis) = line.split('=').takeIf { it.size == 2 } ?: return@mapNotNull null
            millis.toLongOrNull()?.let { pkg to Instant.ofEpochMilli(it) }
        }.toMap()

    override suspend fun setLimitExtension(packageName: String, at: Instant) {
        store.edit { prefs ->
            val extensions = prefs.limitExtensions() + (packageName to at)
            prefs[LIMIT_EXTENSIONS] = extensions.entries.joinToString("\n") { "${it.key}=${it.value.toEpochMilli()}" }
        }
    }

    override suspend fun setOnboardingCompleted(completed: Boolean) {
        store.edit { it[ONBOARDING_COMPLETED] = completed }
    }

    override suspend fun setUse24Hour(enabled: Boolean) {
        store.edit { it[USE_24_HOUR] = enabled }
    }

    override suspend fun setClockStyle(style: ClockStyle) = put(CLOCK_STYLE, style)
    override suspend fun setColorSource(source: ColorSource) = put(COLOR_SOURCE, source)
    override suspend fun setAccent(accent: Accent) = put(ACCENT, accent)
    override suspend fun setBackground(mode: BackgroundMode) = put(BACKGROUND, mode)
    override suspend fun setIconSize(size: IconSize) = put(ICON_SIZE, size)
    override suspend fun setClockAlignment(alignment: ClockAlignment) = put(CLOCK_ALIGNMENT, alignment)

    override suspend fun setShowAppIcons(enabled: Boolean) {
        store.edit { it[SHOW_APP_ICONS] = enabled }
    }

    override suspend fun setAppColumns(columns: Int) {
        store.edit { it[APP_COLUMNS] = columns.coerceIn(1, 2) }
    }

    override suspend fun setFavorites(packages: List<String>) {
        store.edit { it[FAVORITES] = packages.joinToString("\n") }
    }

    override suspend fun setUseFahrenheit(enabled: Boolean) {
        store.edit { it[USE_FAHRENHEIT] = enabled }
    }

    // City and weather are stored as newline-joined fields; a city name never contains a newline.
    override suspend fun setWeatherCity(city: City?) {
        store.edit {
            if (city == null) it.remove(WEATHER_CITY) else it[WEATHER_CITY] = "${city.name}\n${city.latitude}\n${city.longitude}"
            it.remove(WEATHER)
        }
    }

    override suspend fun setWeather(weather: CurrentWeather) {
        store.edit { it[WEATHER] = "${weather.celsius}\n${weather.code}\n${weather.at.toEpochMilli()}" }
    }

    private fun Preferences.weatherCity(): City? = this[WEATHER_CITY]?.split('\n')?.let { f ->
        val lat = f.getOrNull(1)?.toDoubleOrNull()
        val lon = f.getOrNull(2)?.toDoubleOrNull()
        if (lat == null || lon == null) null else City(f[0], lat, lon)
    }

    private fun Preferences.weather(): CurrentWeather? = this[WEATHER]?.split('\n')?.let { f ->
        val celsius = f.getOrNull(0)?.toDoubleOrNull()
        val code = f.getOrNull(1)?.toIntOrNull()
        val at = f.getOrNull(2)?.toLongOrNull()
        if (celsius == null || code == null || at == null) null else CurrentWeather(celsius, code, Instant.ofEpochMilli(at))
    }

    override suspend fun setGrayscaleIcons(enabled: Boolean) {
        store.edit { it[GRAYSCALE_ICONS] = enabled }
    }

    override suspend fun setAppHidden(packageName: String, hidden: Boolean) {
        store.edit { prefs ->
            val current = prefs[HIDDEN].orEmpty()
            prefs[HIDDEN] = if (hidden) current + packageName else current - packageName
            if (hidden) prefs[FAVORITES] = prefs[FAVORITES].orEmpty().split('\n').filter { it.isNotEmpty() && it != packageName }.joinToString("\n")
        }
    }

    // Enums are stored by name; a name this version doesn't know reads as the default.
    private suspend fun put(key: Preferences.Key<String>, value: Enum<*>) {
        store.edit { it[key] = value.name }
    }

    private inline fun <reified E : Enum<E>> Preferences.enum(key: Preferences.Key<String>, default: E): E =
        this[key]?.let { name -> enumValues<E>().firstOrNull { it.name == name } } ?: default

    private companion object {
        val USE_24_HOUR = booleanPreferencesKey("use_24_hour")
        val CLOCK_STYLE = stringPreferencesKey("clock_style")
        val COLOR_SOURCE = stringPreferencesKey("color_source")
        val ACCENT = stringPreferencesKey("accent")
        val BACKGROUND = stringPreferencesKey("background")
        val ICON_SIZE = stringPreferencesKey("icon_size")
        val SHOW_APP_ICONS = booleanPreferencesKey("show_app_icons")
        val APP_COLUMNS = intPreferencesKey("app_columns")
        val CLOCK_ALIGNMENT = stringPreferencesKey("clock_alignment")
        val FAVORITES = stringPreferencesKey("favorites")
        val USE_FAHRENHEIT = booleanPreferencesKey("use_fahrenheit")
        val WEATHER_CITY = stringPreferencesKey("weather_city")
        val WEATHER = stringPreferencesKey("weather")
        val DAILY_LIMITS = stringPreferencesKey("daily_limits")
        val GRAYSCALE_ICONS = booleanPreferencesKey("grayscale_icons")
        val HIDDEN = stringSetPreferencesKey("hidden")
        val CARD_ORDER = stringPreferencesKey("card_order")
        val HIDDEN_CARDS = stringPreferencesKey("hidden_cards")
        val LIMIT_EXTENSIONS = stringPreferencesKey("limit_extensions")
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
    }
}
