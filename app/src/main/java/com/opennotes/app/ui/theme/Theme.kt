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

// Clean Pro semantic tokens
val ProBlue = Color(0xFF007AFF)
val ProBlueDark = Color(0xFF0091FF)
val ProObsidian = Color(0xFF0B141C)
val ProFrost = Color(0xFFF4F5F5)

val EditorBackdropLight = Color(0xFFF4F5F7)
val EditorBackdropDark = Color(0xFF141517)

// Soft tinted Quick Action tile colors (Library header)
val QuickNoteBgLight = Color(0xFFF2EFFF)
val QuickNoteFgLight = Color(0xFF4B3B9E)
val QuickNoteBgDark = Color(0xFF2B263F)
val QuickNoteFgDark = Color(0xFFC4B5FD)

val ImportPdfBgLight = Color(0xFFEFFFDC)
val ImportPdfFgLight = Color(0xFF3F6A20)
val ImportPdfBgDark = Color(0xFF23321C)
val ImportPdfFgDark = Color(0xFFB7E493)

val WhiteboardBgLight = Color(0xFFFFE9E6)
val WhiteboardFgLight = Color(0xFFA03B30)
val WhiteboardBgDark = Color(0xFF3B2522)
val WhiteboardFgDark = Color(0xFFFCA5A5)

val ImageNoteBgLight = Color(0xFFFCEBFD)
val ImageNoteFgLight = Color(0xFF7D358C)
val ImageNoteBgDark = Color(0xFF36213B)
val ImageNoteFgDark = Color(0xFFE9B5F2)

// Exported brand tokens (kept compatible with existing callers)
val BrandBlue = ProBlue
val BrandBlueLight = ProBlueDark
val BrandIndigo = Color(0xFF6366F1)
val BrandAmber = Color(0xFFEA580C)
val BrandTeal = Color(0xFF16A34A)
val BrandRose = Color(0xFFE5484D)
val BrandPlum = Color(0xFF6D5CAE)
val BrandSlate = Color(0xFF334155)

// Neutral Light & True Neutral Obsidian Dark tokens
private val LightBg = Color(0xFFFFFFFF)
private val LightSurface = Color(0xFFFFFFFF)
private val LightSurfaceContainer = Color(0xFFF4F5F5)
private val LightSurfaceContainerHigh = Color(0xFFECEEEF)
private val LightOutline = Color(0x14000000)       // rgba(0,0,0,0.08)
private val LightOutlineVariant = Color(0x0D000000) // rgba(0,0,0,0.05)
private val LightInk = ProObsidian
private val LightMutedInk = Color(0xFF6D747A)

private val DarkBg = Color(0xFF0E0F0F)
private val DarkSurface = Color(0xFF191A1A)
private val DarkSurfaceContainer = Color(0xFF242527)
private val DarkSurfaceContainerHigh = Color(0xFF2E3033)
private val DarkOutline = Color(0x1AFFFFFF)         // rgba(255,255,255,0.10)
private val DarkOutlineVariant = Color(0x0DFFFFFF)  // rgba(255,255,255,0.05)
private val DarkInk = ProFrost
private val DarkMutedInk = Color(0xFF989B9E)

val AccentPalette: List<Pair<String, String>> = listOf(
    "#007AFF" to "Blue",
    "#0B141C" to "Obsidian",
    "#16A34A" to "Green",
    "#E5484D" to "Red",
    "#EA580C" to "Amber",
    "#6366F1" to "Indigo"
)

fun parseHexColor(hex: String, fallback: Color = ProBlue): Color {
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
    onPrimary = if (accent.luminance() > 0.55f) LightInk else Color.White,
    primaryContainer = lerp(accent, LightSurface, 0.88f),
    onPrimaryContainer = lerp(accent, LightInk, 0.35f),
    secondary = Color(0xFF16A34A),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE8F5EC),
    onSecondaryContainer = Color(0xFF14532D),
    tertiary = Color(0xFFEA580C),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFFFF1E6),
    onTertiaryContainer = Color(0xFF7C2D12),
    background = LightBg,
    onBackground = LightInk,
    surface = LightSurface,
    onSurface = LightInk,
    surfaceVariant = LightSurfaceContainer,
    onSurfaceVariant = LightMutedInk,
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFFAFAFB),
    surfaceContainer = LightSurfaceContainer,
    surfaceContainerHigh = LightSurfaceContainerHigh,
    surfaceContainerHighest = Color(0xFFE3E6E8),
    outline = LightOutline,
    outlineVariant = LightOutlineVariant,
    error = Color(0xFFE5484D),
    onError = Color.White
)

private fun buildDarkScheme(accent: Color) = darkColorScheme(
    primary = accent,
    onPrimary = if (accent.luminance() > 0.55f) Color(0xFF0B141C) else Color.White,
    primaryContainer = lerp(accent, DarkBg, 0.72f),
    onPrimaryContainer = lerp(accent, DarkInk, 0.75f),
    secondary = Color(0xFF34D399),
    onSecondary = Color(0xFF052E16),
    secondaryContainer = Color(0xFF1A2B22),
    onSecondaryContainer = Color(0xFFA7F3D0),
    tertiary = Color(0xFFFB923C),
    onTertiary = Color(0xFF431407),
    tertiaryContainer = Color(0xFF2E2018),
    onTertiaryContainer = Color(0xFFFED7AA),
    background = DarkBg,
    onBackground = DarkInk,
    surface = DarkSurface,
    onSurface = DarkInk,
    surfaceVariant = DarkSurfaceContainer,
    onSurfaceVariant = DarkMutedInk,
    surfaceContainerLowest = Color(0xFF0A0B0B),
    surfaceContainerLow = Color(0xFF141517),
    surfaceContainer = DarkSurfaceContainer,
    surfaceContainerHigh = DarkSurfaceContainerHigh,
    surfaceContainerHighest = Color(0xFF393B3F),
    outline = DarkOutline,
    outlineVariant = DarkOutlineVariant,
    error = Color(0xFFF87171),
    onError = Color(0xFF450A0A)
)

@Composable
fun OpenNotesTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    accentHex: String = "#007AFF",
    content: @Composable () -> Unit
) {
    val resolvedAccent = when {
        darkTheme && accentHex.equals("#007AFF", ignoreCase = true) -> ProBlueDark
        darkTheme && accentHex.equals("#0B141C", ignoreCase = true) -> ProFrost
        else -> parseHexColor(accentHex, if (darkTheme) ProBlueDark else ProBlue)
    }
    val colorScheme = if (darkTheme) buildDarkScheme(resolvedAccent) else buildLightScheme(resolvedAccent)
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
