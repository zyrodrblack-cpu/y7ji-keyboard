package com.y7ji.keyboard

import android.content.Context

object KeyboardPrefs {
    private const val FILE_NAME = "y7ji_keyboard_settings"
    private const val KEY_THEME = "theme"
    private const val KEY_VIBRATION = "vibration"
    private const val KEY_FAVORITES = "favorites"
    private const val KEY_RECENT_EMOJI = "recent_emoji"
    private const val KEY_FAVORITE_EMOJI = "favorite_emoji"
    private const val KEY_KEY_HEIGHT = "key_height"
    private const val KEY_ONE_HANDED = "one_handed"

    private val themes = listOf(
        Theme("نيون ليلي", 0xFF14182A.toInt(), 0xFF56E6FF.toInt(), 0xFF242B43.toInt(), 0xFFF4F6FF.toInt()),
        Theme("لافندر", 0xFFEDE7F6.toInt(), 0xFF6750A4.toInt(), 0xFFFFFFFF.toInt(), 0xFF202124.toInt()),
        Theme("نعناعي", 0xFFE2F2EA.toInt(), 0xFF26745B.toInt(), 0xFFFFFFFF.toInt(), 0xFF202124.toInt()),
        Theme("ليلي", 0xFF252331.toInt(), 0xFFB7A5FF.toInt(), 0xFF373444.toInt(), 0xFFF8F7FF.toInt()),
        Theme("وردي", 0xFFF9E5EC.toInt(), 0xFFAA4268.toInt(), 0xFFFFFFFF.toInt(), 0xFF202124.toInt()),
    )

    data class Theme(
        val label: String,
        val background: Int,
        val accent: Int,
        val key: Int,
        val text: Int,
    )

    fun theme(context: Context): Theme {
        val index = context.getSharedPreferences(FILE_NAME, Context.MODE_PRIVATE)
            .getInt(KEY_THEME, 0)
            .coerceIn(themes.indices)
        return themes[index]
    }

    fun cycleTheme(context: Context): Theme {
        val preferences = context.getSharedPreferences(FILE_NAME, Context.MODE_PRIVATE)
        val next = (preferences.getInt(KEY_THEME, 0) + 1) % themes.size
        preferences.edit().putInt(KEY_THEME, next).apply()
        return themes[next]
    }

    fun vibrationEnabled(context: Context): Boolean =
        context.getSharedPreferences(FILE_NAME, Context.MODE_PRIVATE)
            .getBoolean(KEY_VIBRATION, false)

    fun setVibrationEnabled(context: Context, enabled: Boolean) {
        context.getSharedPreferences(FILE_NAME, Context.MODE_PRIVATE)
            .edit().putBoolean(KEY_VIBRATION, enabled).apply()
    }

    fun favorites(context: Context): List<String> =
        context.getSharedPreferences(FILE_NAME, Context.MODE_PRIVATE)
            .getStringSet(KEY_FAVORITES, emptySet())
            .orEmpty()
            .toList()

    fun addFavorite(context: Context, phrase: String) {
        val preferences = context.getSharedPreferences(FILE_NAME, Context.MODE_PRIVATE)
        val updated = preferences.getStringSet(KEY_FAVORITES, emptySet())
            .orEmpty()
            .toMutableSet()
        updated.add(phrase.trim())
        preferences.edit().putStringSet(KEY_FAVORITES, updated).apply()
    }

    fun removeFavorite(context: Context, phrase: String) {
        val preferences = context.getSharedPreferences(FILE_NAME, Context.MODE_PRIVATE)
        val updated = preferences.getStringSet(KEY_FAVORITES, emptySet())
            .orEmpty()
            .toMutableSet()
        updated.remove(phrase)
        preferences.edit().putStringSet(KEY_FAVORITES, updated).apply()
    }

    fun recentEmoji(context: Context): List<String> =
        context.getSharedPreferences(FILE_NAME, Context.MODE_PRIVATE)
            .getString(KEY_RECENT_EMOJI, "")
            .orEmpty()
            .split('\n')
            .filter(String::isNotBlank)

    fun rememberEmoji(context: Context, emoji: String) {
        val preferences = context.getSharedPreferences(FILE_NAME, Context.MODE_PRIVATE)
        val updated = (listOf(emoji) + recentEmoji(context).filterNot { it == emoji })
            .take(24)
        preferences.edit().putString(KEY_RECENT_EMOJI, updated.joinToString("\n")).apply()
    }

    fun favoriteEmoji(context: Context): List<String> =
        context.getSharedPreferences(FILE_NAME, Context.MODE_PRIVATE)
            .getStringSet(KEY_FAVORITE_EMOJI, emptySet())
            .orEmpty()
            .toList()

    fun toggleFavoriteEmoji(context: Context, emoji: String): Boolean {
        val preferences = context.getSharedPreferences(FILE_NAME, Context.MODE_PRIVATE)
        val updated = preferences.getStringSet(KEY_FAVORITE_EMOJI, emptySet())
            .orEmpty()
            .toMutableSet()
        val isFavorite = if (emoji in updated) {
            updated.remove(emoji)
            false
        } else {
            updated.add(emoji)
            true
        }
        preferences.edit().putStringSet(KEY_FAVORITE_EMOJI, updated).apply()
        return isFavorite
    }

    fun keyHeightDp(context: Context): Int =
        context.getSharedPreferences(FILE_NAME, Context.MODE_PRIVATE)
            .getInt(KEY_KEY_HEIGHT, 42)
            .coerceIn(36, 50)

    fun setKeyHeightDp(context: Context, height: Int) {
        context.getSharedPreferences(FILE_NAME, Context.MODE_PRIVATE)
            .edit().putInt(KEY_KEY_HEIGHT, height.coerceIn(36, 50)).apply()
    }

    fun oneHandedEnabled(context: Context): Boolean =
        context.getSharedPreferences(FILE_NAME, Context.MODE_PRIVATE)
            .getBoolean(KEY_ONE_HANDED, false)

    fun setOneHandedEnabled(context: Context, enabled: Boolean) {
        context.getSharedPreferences(FILE_NAME, Context.MODE_PRIVATE)
            .edit().putBoolean(KEY_ONE_HANDED, enabled).apply()
    }
}
