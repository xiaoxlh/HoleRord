package com.xiaoxlh.holerord.data.model

import com.xiaoxlh.holerord.ui.i18n.AppLanguage

enum class AccentMode(val id: String, val previewArgb: Long) {
    CORAL("coral", 0xFFFF5757L),
    MATERIAL_YOU("material_you", 0xFF8AB4F8L),
    BLUE("blue", 0xFF5FA8FFL),
    TEAL("teal", 0xFF4DD0C4L),
    GREEN("green", 0xFF66CF7AL),
    AMBER("amber", 0xFFFFC857L),
    PURPLE("purple", 0xFFB88CFFL),
    CUSTOM("custom", 0xFFFF5757L);

    companion object {
        fun fromId(id: String?): AccentMode =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: CORAL
    }
}

data class AppSettings(
    val language: AppLanguage = AppLanguage.fromCode(null),
    val hasChosenLanguage: Boolean = false,
    val hasAcceptedTerms: Boolean = false,
    val syncIntervalMinutes: Int = 30, // 0 = manual only
    val notificationsEnabled: Boolean = true,
    val fontScale: Float = 1.0f,
    val accentMode: AccentMode = AccentMode.CORAL,
    val customAccentHex: String = "#FF5757",
    val maxCachedPerFolder: Int = 50
)
