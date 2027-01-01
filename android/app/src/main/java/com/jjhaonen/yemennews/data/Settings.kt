package com.jjhaonen.yemennews.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class ThemeMode(val label: String) { SYSTEM("حسب الجهاز"), LIGHT("فاتح"), DARK("داكن") }

data class Settings(
    val theme: ThemeMode = ThemeMode.SYSTEM,
    val dataSaver: Boolean = false,
    val favoriteRegions: Set<String> = emptySet(),
    val favoriteSources: Set<String> = emptySet(),
)

class SettingsStore(context: Context) {
    private val prefs = context.getSharedPreferences("settings", Context.MODE_PRIVATE)
    private val _settings = MutableStateFlow(read())
    val settings = _settings.asStateFlow()

    private fun read() = Settings(
        theme = ThemeMode.entries.getOrElse(prefs.getInt("theme", 0)) { ThemeMode.SYSTEM },
        dataSaver = prefs.getBoolean("data_saver", false),
        favoriteRegions = prefs.getStringSet("regions", emptySet()).orEmpty().toSet(),
        favoriteSources = prefs.getStringSet("sources", emptySet()).orEmpty().toSet(),
    )

    fun update(change: (Settings) -> Settings) {
        val next = change(_settings.value)
        prefs.edit()
            .putInt("theme", next.theme.ordinal)
            .putBoolean("data_saver", next.dataSaver)
            .putStringSet("regions", next.favoriteRegions)
            .putStringSet("sources", next.favoriteSources)
            .apply()
        _settings.value = next
    }
}
