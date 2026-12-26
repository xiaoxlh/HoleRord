package com.xiaoxlh.holerord.ui.theme

import android.content.Context
import android.os.Build
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.core.content.ContextCompat
import androidx.wear.compose.material3.ColorScheme
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.Typography
import androidx.wear.compose.material3.dynamicColorScheme
import com.xiaoxlh.holerord.data.model.AccentMode

/**
 * HoleRord OLED dark palette defaults, aligned with WearM3 tonal surfaces.
 * Accent colors are supplied dynamically via MaterialTheme.colorScheme so presets,
 * custom hex colors, and Material You wallpaper palettes apply globally.
 */
object HoleRordColors {
    val Accent = Color(0xFFFF5757)
    val AccentDim = Color(0xFFB83A3A)
    val AccentContainer = Color(0xFF4D1417)
    val OnAccent = Color(0xFF210002)
    val OnAccentContainer = Color(0xFFFFDADA)

    val Background = Color(0xFF000000)
    val SurfaceLow = Color(0xFF141416)
    val Surface = Color(0xFF1E1E22)
    val SurfaceHigh = Color(0xFF2A2A30)

    val OnSurface = Color(0xFFF4F4F6)
    val OnSurfaceVariant = Color(0xFFAEB0B8)
    val Outline = Color(0xFF45464F)
    val OutlineVariant = Color(0xFF2B2C33)

    val StarGold = Color(0xFFFFC857)
    val Error = Color(0xFFFF6E6E)
    val ErrorContainer = Color(0xFF561517)
    val OnErrorContainer = Color(0xFFFFD9D9)
}

fun parseHexColorOrNull(raw: String): Color? {
    val clean = raw.trim().removePrefix("#").uppercase()
    val rgb = when (clean.length) {
        6 -> clean
        8 -> clean.substring(2) // strip alpha to keep accents opaque
        else -> return null
    }
    return runCatching { Color(0xFF000000L or rgb.toLong(16)) }.getOrNull()
}

fun formatHexColor(color: Color): String {
    val r = (color.red * 255f).toInt().coerceIn(0, 255)
    val g = (color.green * 255f).toInt().coerceIn(0, 255)
    val b = (color.blue * 255f).toInt().coerceIn(0, 255)
    return String.format("#%02X%02X%02X", r, g, b)
}

private fun contrastTextOn(bg: Color): Color =
    if (bg.luminance() > 0.42f) Color(0xFF141416) else Color(0xFFFFFFFF)

private fun buildOledSchemeForAccent(accent: Color): ColorScheme {
    val dim = lerp(accent, Color.Black, 0.28f)
    val container = lerp(accent, Color.Black, 0.72f)
    val onAccent = contrastTextOn(accent)
    val onContainer = lerp(accent, Color.White, 0.78f)
    val secondary = lerp(accent, Color.White, 0.35f)
    val secondaryDim = lerp(secondary, Color.Black, 0.35f)
    val secondaryContainer = lerp(accent, Color.Black, 0.80f)
    val onSecondary = contrastTextOn(secondary)
    val onSecondaryContainer = lerp(accent, Color.White, 0.82f)

    return ColorScheme(
        primary = accent,
        primaryDim = dim,
        primaryContainer = container,
        onPrimary = onAccent,
        onPrimaryContainer = onContainer,
        secondary = secondary,
        secondaryDim = secondaryDim,
        secondaryContainer = secondaryContainer,
        onSecondary = onSecondary,
        onSecondaryContainer = onSecondaryContainer,
        tertiary = HoleRordColors.StarGold,
        tertiaryDim = Color(0xFFB88F3C),
        tertiaryContainer = Color(0xFF3A2C10),
        onTertiary = Color(0xFF211600),
        onTertiaryContainer = Color(0xFFFFEAB8),
        surfaceContainerLow = HoleRordColors.SurfaceLow,
        surfaceContainer = HoleRordColors.Surface,
        surfaceContainerHigh = HoleRordColors.SurfaceHigh,
        onSurface = HoleRordColors.OnSurface,
        onSurfaceVariant = HoleRordColors.OnSurfaceVariant,
        outline = HoleRordColors.Outline,
        outlineVariant = HoleRordColors.OutlineVariant,
        background = HoleRordColors.Background,
        onBackground = HoleRordColors.OnSurface,
        error = HoleRordColors.Error,
        errorDim = Color(0xFFB33E3E),
        errorContainer = HoleRordColors.ErrorContainer,
        onError = Color(0xFF200001),
        onErrorContainer = HoleRordColors.OnErrorContainer
    )
}

/**
 * Resolves Material You wallpaper accent on both Wear OS and standard Android 12+ (API 31+) watches.
 * Falls back gracefully to null on older devices or ROMs without system_accent1 resources.
 */
fun resolveMaterialYouColorScheme(context: Context): ColorScheme? {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return null

    // 1. Try native WearM3 dynamicColorScheme when enabled on Wear OS
    val wearDynamic = runCatching { dynamicColorScheme(context) }.getOrNull()
    if (wearDynamic != null) {
        return wearDynamic.copy(
            background = HoleRordColors.Background,
            onBackground = HoleRordColors.OnSurface,
            surfaceContainerLow = HoleRordColors.SurfaceLow,
            surfaceContainer = HoleRordColors.Surface,
            surfaceContainerHigh = HoleRordColors.SurfaceHigh,
            onSurface = HoleRordColors.OnSurface,
            onSurfaceVariant = HoleRordColors.OnSurfaceVariant,
            outline = HoleRordColors.Outline,
            outlineVariant = HoleRordColors.OutlineVariant
        )
    }

    // 2. Standard Android 12+ Material You system palette (works on non-Wear OS watches & WSA)
    return runCatching {
        val primary = Color(ContextCompat.getColor(context, android.R.color.system_accent1_200))
        val primaryDim = Color(ContextCompat.getColor(context, android.R.color.system_accent1_300))
        val primaryContainer = Color(ContextCompat.getColor(context, android.R.color.system_accent1_800))
        val onPrimary = Color(ContextCompat.getColor(context, android.R.color.system_accent1_900))
        val onPrimaryContainer = Color(ContextCompat.getColor(context, android.R.color.system_accent1_100))
        val secondary = Color(ContextCompat.getColor(context, android.R.color.system_accent2_200))
        val secondaryDim = Color(ContextCompat.getColor(context, android.R.color.system_accent2_300))
        val secondaryContainer = Color(ContextCompat.getColor(context, android.R.color.system_accent2_800))
        val onSecondary = Color(ContextCompat.getColor(context, android.R.color.system_accent2_900))
        val onSecondaryContainer = Color(ContextCompat.getColor(context, android.R.color.system_accent2_100))

        ColorScheme(
            primary = primary,
            primaryDim = primaryDim,
            primaryContainer = primaryContainer,
            onPrimary = onPrimary,
            onPrimaryContainer = onPrimaryContainer,
            secondary = secondary,
            secondaryDim = secondaryDim,
            secondaryContainer = secondaryContainer,
            onSecondary = onSecondary,
            onSecondaryContainer = onSecondaryContainer,
            tertiary = HoleRordColors.StarGold,
            tertiaryDim = Color(0xFFB88F3C),
            tertiaryContainer = Color(0xFF3A2C10),
            onTertiary = Color(0xFF211600),
            onTertiaryContainer = Color(0xFFFFEAB8),
            surfaceContainerLow = HoleRordColors.SurfaceLow,
            surfaceContainer = HoleRordColors.Surface,
            surfaceContainerHigh = HoleRordColors.SurfaceHigh,
            onSurface = HoleRordColors.OnSurface,
            onSurfaceVariant = HoleRordColors.OnSurfaceVariant,
            outline = HoleRordColors.Outline,
            outlineVariant = HoleRordColors.OutlineVariant,
            background = HoleRordColors.Background,
            onBackground = HoleRordColors.OnSurface,
            error = HoleRordColors.Error,
            errorDim = Color(0xFFB33E3E),
            errorContainer = HoleRordColors.ErrorContainer,
            onError = Color(0xFF200001),
            onErrorContainer = HoleRordColors.OnErrorContainer
        )
    }.getOrNull()
}

fun isMaterialYouSupported(context: Context): Boolean =
    resolveMaterialYouColorScheme(context) != null

fun resolveColorScheme(
    context: Context,
    accentMode: AccentMode,
    customAccentHex: String
): ColorScheme {
    if (accentMode == AccentMode.MATERIAL_YOU) {
        resolveMaterialYouColorScheme(context)?.let { return it }
        return buildOledSchemeForAccent(HoleRordColors.Accent)
    }
    val accent = when (accentMode) {
        AccentMode.CUSTOM -> parseHexColorOrNull(customAccentHex) ?: HoleRordColors.Accent
        else -> Color(accentMode.previewArgb)
    }
    return buildOledSchemeForAccent(accent)
}

val LocalFontScaleFactor = staticCompositionLocalOf { 1.0f }

private fun buildHoleRordTypography(): Typography {
    val base = Typography()
    return base.copy(
        displayMedium = base.displayMedium.copy(fontWeight = FontWeight.Bold),
        displaySmall = base.displaySmall.copy(fontWeight = FontWeight.Bold),
        titleLarge = base.titleLarge.copy(fontWeight = FontWeight.Bold),
        titleMedium = base.titleMedium.copy(fontWeight = FontWeight.Bold),
        titleSmall = base.titleSmall.copy(fontWeight = FontWeight.SemiBold),
        labelLarge = base.labelLarge.copy(fontWeight = FontWeight.SemiBold),
        labelMedium = base.labelMedium.copy(fontWeight = FontWeight.SemiBold),
        labelSmall = base.labelSmall.copy(fontWeight = FontWeight.Medium),
        bodyLarge = base.bodyLarge.copy(fontWeight = FontWeight.Normal),
        bodyMedium = base.bodyMedium.copy(fontWeight = FontWeight.Normal),
        bodySmall = base.bodySmall.copy(fontWeight = FontWeight.Normal),
        bodyExtraSmall = base.bodyExtraSmall.copy(fontWeight = FontWeight.Normal)
    )
}

/**
 * Preserves official WearM3 Expressive Roboto Flex Typography defaults and applies
 * the user's font-scale multiplier via LocalDensity so optical tracking & line heights stay accurate.
 */
@Composable
fun HoleRordTheme(
    fontScaleFactor: Float = 1.0f,
    accentMode: AccentMode = AccentMode.CORAL,
    customAccentHex: String = "#FF5757",
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val clampedScale = fontScaleFactor.coerceIn(0.88f, 1.25f)
    val baseDensity = LocalDensity.current
    val scaledDensity = remember(baseDensity, clampedScale) {
        Density(density = baseDensity.density, fontScale = baseDensity.fontScale * clampedScale)
    }
    val colorScheme = remember(context, accentMode, customAccentHex) {
        resolveColorScheme(context, accentMode, customAccentHex)
    }
    val typography = remember { buildHoleRordTypography() }
    CompositionLocalProvider(
        LocalFontScaleFactor provides clampedScale,
        LocalDensity provides scaledDensity
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = typography,
            content = content
        )
    }
}
