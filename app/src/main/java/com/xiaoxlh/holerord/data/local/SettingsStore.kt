package com.xiaoxlh.holerord.data.local

import android.content.Context
import com.xiaoxlh.holerord.data.model.AccentMode
import com.xiaoxlh.holerord.data.model.AppSettings
import com.xiaoxlh.holerord.ui.i18n.AppLanguage
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class SettingsStore(context: Context) {

    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val _settings = MutableStateFlow(readSettings())
    val settings: StateFlow<AppSettings> = _settings.asStateFlow()

    private fun readSettings(): AppSettings {
        val langCode = prefs.getString(KEY_LANGUAGE, null)
        return AppSettings(
            language = AppLanguage.fromCode(langCode),
            hasChosenLanguage = prefs.getBoolean(KEY_CHOSEN_LANG, false),
            hasAcceptedTerms = prefs.getBoolean(KEY_ACCEPTED_TERMS, false),
            syncIntervalMinutes = prefs.getInt(KEY_SYNC_INTERVAL, 30),
            notificationsEnabled = prefs.getBoolean(KEY_NOTIFICATIONS, true),
            fontScale = prefs.getFloat(KEY_FONT_SCALE, 1.0f),
            accentMode = AccentMode.fromId(prefs.getString(KEY_ACCENT_MODE, null)),
            customAccentHex = prefs.getString(KEY_CUSTOM_ACCENT_HEX, "#FF5757") ?: "#FF5757",
            maxCachedPerFolder = prefs.getInt(KEY_MAX_CACHED, 50)
        )
    }

    fun update(transform: (AppSettings) -> AppSettings) {
        val updated = transform(_settings.value)
        prefs.edit()
            .putString(KEY_LANGUAGE, updated.language.code)
            .putBoolean(KEY_CHOSEN_LANG, updated.hasChosenLanguage)
            .putBoolean(KEY_ACCEPTED_TERMS, updated.hasAcceptedTerms)
            .putInt(KEY_SYNC_INTERVAL, updated.syncIntervalMinutes)
            .putBoolean(KEY_NOTIFICATIONS, updated.notificationsEnabled)
            .putFloat(KEY_FONT_SCALE, updated.fontScale)
            .putString(KEY_ACCENT_MODE, updated.accentMode.id)
            .putString(KEY_CUSTOM_ACCENT_HEX, updated.customAccentHex)
            .putInt(KEY_MAX_CACHED, updated.maxCachedPerFolder)
            .apply()
        _settings.value = updated
    }

    private companion object {
        const val PREFS_NAME = "holerord_settings"
        const val KEY_LANGUAGE = "language"
        const val KEY_CHOSEN_LANG = "chosen_lang"
        const val KEY_ACCEPTED_TERMS = "accepted_terms"
        const val KEY_SYNC_INTERVAL = "sync_interval"
        const val KEY_NOTIFICATIONS = "notifications"
        const val KEY_FONT_SCALE = "font_scale"
        const val KEY_ACCENT_MODE = "accent_mode"
        const val KEY_CUSTOM_ACCENT_HEX = "custom_accent_hex"
        const val KEY_MAX_CACHED = "max_cached"
    }
}
