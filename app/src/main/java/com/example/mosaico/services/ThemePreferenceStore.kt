package com.example.mosaico.services

import android.content.Context
import androidx.core.content.edit
import com.example.mosaico.config.AppMediaConfig
import com.example.mosaico.config.AppThemeMode

/**
 * Persists the user's selected appearance mode locally in SharedPreferences,
 * defaulting to [AppThemeMode.SYSTEM] so the app follows the phone's system theme.
 */
class ThemePreferenceStore(context: Context) {

    private val prefs = context.getSharedPreferences(
        AppMediaConfig.PREFS_NAME,
        Context.MODE_PRIVATE
    )

    fun readThemeMode(): AppThemeMode {
        val raw = prefs.getString(AppMediaConfig.KEY_THEME_MODE, AppThemeMode.SYSTEM.name)
        return AppThemeMode.entries.firstOrNull { it.name == raw } ?: AppThemeMode.SYSTEM
    }

    fun writeThemeMode(mode: AppThemeMode) {
        prefs.edit { putString(AppMediaConfig.KEY_THEME_MODE, mode.name) }
    }
}
