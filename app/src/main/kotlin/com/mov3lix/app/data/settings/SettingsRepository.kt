package com.mov3lix.app.data.settings

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

enum class AppThemeStyle(val displayName: String, val subtitle: String) {
    LIQUID_GLASS("Apple Liquid Glass", "Frosted translucent layers & specular borders"),
    MATERIAL_YOU("Material You", "Dynamic wallpaper colors (Android 12+)"),
    OLED_MIDNIGHT("OLED Midnight", "True pitch-black AMOLED canvas"),
    CRIMSON_CINEMA("Crimson Cinema", "Obsidian dark with cinema red accents"),
    OCEANIC_FROST("Oceanic Frost", "Deep abyssal navy with cyan highlights"),
    SUNSET_AMBER("Sunset Amber", "Warm espresso dark with golden amber")
}

enum class ThemeMode(val displayName: String) {
    SYSTEM("System"),
    DARK("Dark"),
    LIGHT("Light")
}

data class UserSettings(
    val themeStyle: AppThemeStyle = AppThemeStyle.LIQUID_GLASS,
    val themeMode: ThemeMode = ThemeMode.DARK,
    val glassEffectsEnabled: Boolean = true,
    val defaultPlaybackSpeed: Float = 1.0f,
    val seekIncrementSeconds: Int = 10,
    val autoPlayNextEpisode: Boolean = true,
    val defaultResizeMode: Int = 0
)

class SettingsRepository(context: Context) {
    private val prefs = context.getSharedPreferences("mov3lix_settings", Context.MODE_PRIVATE)

    private val _settings = MutableStateFlow(loadFromPrefs())
    val settings: StateFlow<UserSettings> = _settings.asStateFlow()

    private fun loadFromPrefs(): UserSettings {
        val styleName = prefs.getString("theme_style", AppThemeStyle.LIQUID_GLASS.name)
        val modeName = prefs.getString("theme_mode", ThemeMode.DARK.name)
        return UserSettings(
            themeStyle = runCatching { AppThemeStyle.valueOf(styleName!!) }
                .getOrDefault(AppThemeStyle.LIQUID_GLASS),
            themeMode = runCatching { ThemeMode.valueOf(modeName!!) }
                .getOrDefault(ThemeMode.DARK),
            glassEffectsEnabled = prefs.getBoolean("glass_effects", true),
            defaultPlaybackSpeed = prefs.getFloat("default_speed", 1.0f),
            seekIncrementSeconds = prefs.getInt("seek_seconds", 10),
            autoPlayNextEpisode = prefs.getBoolean("auto_play_next", true),
            defaultResizeMode = prefs.getInt("default_resize_mode", 0)
        )
    }

    fun setThemeStyle(style: AppThemeStyle) {
        prefs.edit().putString("theme_style", style.name).apply()
        _settings.update { it.copy(themeStyle = style) }
    }

    fun setThemeMode(mode: ThemeMode) {
        prefs.edit().putString("theme_mode", mode.name).apply()
        _settings.update { it.copy(themeMode = mode) }
    }

    fun setGlassEffectsEnabled(enabled: Boolean) {
        prefs.edit().putBoolean("glass_effects", enabled).apply()
        _settings.update { it.copy(glassEffectsEnabled = enabled) }
    }

    fun setDefaultPlaybackSpeed(speed: Float) {
        prefs.edit().putFloat("default_speed", speed).apply()
        _settings.update { it.copy(defaultPlaybackSpeed = speed) }
    }

    fun setSeekIncrementSeconds(seconds: Int) {
        prefs.edit().putInt("seek_seconds", seconds).apply()
        _settings.update { it.copy(seekIncrementSeconds = seconds) }
    }

    fun setAutoPlayNextEpisode(enabled: Boolean) {
        prefs.edit().putBoolean("auto_play_next", enabled).apply()
        _settings.update { it.copy(autoPlayNextEpisode = enabled) }
    }

    fun setDefaultResizeMode(mode: Int) {
        prefs.edit().putInt("default_resize_mode", mode).apply()
        _settings.update { it.copy(defaultResizeMode = mode) }
    }
}
