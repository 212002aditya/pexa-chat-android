
package com.pexa.chat

import android.content.Context
import androidx.appcompat.app.AppCompatDelegate

object ThemeManager {

    private const val PREFS_NAME = "pexa_preferences"
    private const val THEME_KEY = "app_theme"

    const val DARK = "dark"
    const val LIGHT = "light"
    const val SYSTEM = "system"

    fun getTheme(context: Context): String {
        val prefs = context.getSharedPreferences(
            PREFS_NAME,
            Context.MODE_PRIVATE
        )

        return prefs.getString(THEME_KEY, DARK) ?: DARK
    }

    fun setTheme(context: Context, theme: String) {

        val selectedTheme = when (theme) {
            DARK -> DARK
            LIGHT -> LIGHT
            SYSTEM -> SYSTEM
            else -> DARK
        }

        context.getSharedPreferences(
            PREFS_NAME,
            Context.MODE_PRIVATE
        ).edit()
            .putString(THEME_KEY, selectedTheme)
            .apply()

        applyTheme(selectedTheme)
    }

    fun applySavedTheme(context: Context) {
        applyTheme(getTheme(context))
    }

    private fun applyTheme(theme: String) {

        val mode = when (theme) {
            DARK -> AppCompatDelegate.MODE_NIGHT_YES
            LIGHT -> AppCompatDelegate.MODE_NIGHT_NO
            SYSTEM -> AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM
            else -> AppCompatDelegate.MODE_NIGHT_YES
        }

        AppCompatDelegate.setDefaultNightMode(mode)
    }
}
