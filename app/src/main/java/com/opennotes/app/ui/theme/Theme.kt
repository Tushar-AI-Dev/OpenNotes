package com.opennotes.app.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

// Exported brand & stationery accents (kept compatible with v1 callers)
val BrandBlue = Color(0xFF3B5BDB)
val BrandBlueLight = Color(0xFF748FFC)
val BrandIndigo = Color(0xFF3B5BDB)
val BrandAmber = Color(0xFFB45309)
val BrandTeal = Color(0xFF4D7C6B)
val BrandRose = Color(0xFFBE4B49)
val BrandPlum = Color(0xFF6D5CAE)
val BrandSlate = Color(0xFF334155)

// Calm paper-stationery neutral tokens
val WarmStoneBg = Color(0xFFF6F5F1)
val CrispPaperSurface = Color(0xFFFFFFFF)
val SoftStoneContainer = Color(0xFFEFECE6)
val HairlineStone = Color(0xFFE3DFD7)
val CharcoalInk = Color(0xFF1C1C1F)
val MutedSlateInk = Color(0xFF6B6A67)

val ObsidianBg = Color(0xFF111215)
val ElevatedDarkCard = Color(0xFF191B20)
val DarkSurfaceContainer = Color(0xFF20232A)
val DarkHairline = Color(0xFF2C303A)
val WarmOffWhiteInk = Color(0xFFECEAE4)
val DarkMutedInk = Color(0xFF9C9A93)

val AccentPalette: List<Pair<String, String>> = listOf(
    "#3B5BDB" to "Indigo",
    "#4D7C6B" to "Sage",
    "#B45309" to "Amber",
    "#6D5CAE" to "Plum",
    "#334155" to "Slate",
    "#BE4B49" to "Terracotta"
)

fun parseHexColor(hex: String, fallback: Color = BrandBlue): Color {
    return try {
        val cleaned = hex.trim().removePrefix("#")
        val value = cleaned.toLong(16)
        when (cleaned.length) {
            6 -> Color(value or 0xFF000000L)
            8 -> Color(value)
            else -> fallback
        }
    } catch (_: IllegalArgumentException) {
        fallback
    }
}

private fun buildLightScheme(accent: Color) = lightColorScheme(
    primary = accent,
    onPrimary = if (accent.luminance() > 0.55f) CharcoalInk else Color.White,
    primaryContainer = lerp(accent, CrispPaperSurface, 0.86f),
    onPrimaryContainer = lerp(accent, CharcoalInk, 0.45f),
    secondary = BrandTeal,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE5EEE9),
    onSecondaryContainer = Color(0xFF223D33),
    tertiary = BrandAmber,
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFF6EBDD),
    onTertiaryContainer = Color(0xFF5A2E07),
    background = WarmStoneBg,
    onBackground = CharcoalInk,
    surface = CrispPaperSurface,
    onSurface = CharcoalInk,
    surfaceVariant = SoftStoneContainer,
    onSurfaceVariant = MutedSlateInk,
    surfaceContainerLowest = CrispPaperSurface,
    surfaceContainerLow = Color(0xFFF9F8F5),
    surfaceContainer = SoftStoneContainer,
    surfaceContainerHigh = Color(0xFFE9E5DD),
    surfaceContainerHighest = Color(0xFFE1DDD3),
    outline = HairlineStone,
    outlineVariant = Color(0xFFEBE7DF),
    error = Color(0xFFBE4B49),
    onError = Color.White
)

private fun buildDarkScheme(accent: Color) = darkColorScheme(
    primary = lerp(accent, Color.White, 0.34f),
    onPrimary = Color(0xFF101216),
    primaryContainer = lerp(accent, ObsidianBg, 0.62f),
    onPrimaryContainer = lerp(accent, WarmOffWhiteInk, 0.72f),
    secondary = Color(0xFF7FB39E),
    onSecondary = Color(0xFF0D2119),
    secondaryContainer = Color(0xFF22342C),
    onSecondaryContainer = Color(0xFFD5E9E0),
    tertiary = Color(0xFFD99A52),
    onTertiary = Color(0xFF2C1903),
    tertiaryContainer = Color(0xFF3E2A15),
    onTertiaryContainer = Color(0xFFF3DEC2),
    background = ObsidianBg,
    onBackground = WarmOffWhiteInk,
    surface = ElevatedDarkCard,
    onSurface = WarmOffWhiteInk,
    surfaceVariant = DarkSurfaceContainer,
    onSurfaceVariant = DarkMutedInk,
    surfaceContainerLowest = Color(0xFF0D0E11),
    surfaceContainerLow = ElevatedDarkCard,
    surfaceContainer = DarkSurfaceContainer,
    surfaceContainerHigh = Color(0xFF262A33),
    surfaceContainerHighest = Color(0xFF2E333E),
    outline = DarkHairline,
    outlineVariant = Color(0xFF23262E),
    error = Color(0xFFE07A78),
    onError = Color(0xFF381110)
)

@Composable
fun OpenNotesTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    accentHex: String = "#3B5BDB",
    content: @Composable () -> Unit
) {
    val accent = parseHexColor(accentHex, BrandBlue)
    val colorScheme = if (darkTheme) buildDarkScheme(accent) else buildLightScheme(accent)
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = !darkTheme
            WindowCompat.getInsetsController(window, view).isAppearanceLightNavigationBars = !darkTheme
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = OpenNotesTypography,
        content = content
    )
}
