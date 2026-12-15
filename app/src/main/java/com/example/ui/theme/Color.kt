package com.example.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/**
 * Monochrome Generative UI palette:
 * - Light mode: pure white backgrounds & surfaces, crisp black text, icons, & monochrome accents.
 * - Dark mode: pure black backgrounds & surfaces, crisp white text, icons, & monochrome accents.
 * - Purple accents are strictly reserved for the Robot-Head avatar only (defined in JarvisRobotAvatar.kt).
 * - Red is reserved strictly for errors & security alerts.
 */
@Immutable
data class JarvisColorPalette(
    val isDark: Boolean,
    val background: Color,
    val surface: Color,
    val surfaceElevated: Color,
    val border: Color,
    val primaryInk: Color,
    val secondaryInk: Color,
    val mutedInk: Color,
    val onAccent: Color,
    val textPrimary: Color,
    val textMuted: Color,
    val glassBg: Color,
    val glassBorder: Color,
    val alertRed: Color
)

val JarvisLightPalette = JarvisColorPalette(
    isDark = false,
    background = Color(0xFFFFFFFF),
    surface = Color(0xFFF6F6F8),
    surfaceElevated = Color(0xFFECECEF),
    border = Color(0xFFDFDFE4),
    primaryInk = Color(0xFF09090B),
    secondaryInk = Color(0xFF27272A),
    mutedInk = Color(0xFF52525B),
    onAccent = Color(0xFFFFFFFF),
    textPrimary = Color(0xFF09090B),
    textMuted = Color(0xFF5A5A64),
    glassBg = Color(0xF2FFFFFF),
    glassBorder = Color(0x22000000),
    alertRed = Color(0xFFDC2626)
)

val JarvisDarkPalette = JarvisColorPalette(
    isDark = true,
    background = Color(0xFF000000),
    surface = Color(0xFF0E0E11),
    surfaceElevated = Color(0xFF1A1A1F),
    border = Color(0xFF27272E),
    primaryInk = Color(0xFFFFFFFF),
    secondaryInk = Color(0xFFE4E4E7),
    mutedInk = Color(0xFFA1A1AA),
    onAccent = Color(0xFF000000),
    textPrimary = Color(0xFFFFFFFF),
    textMuted = Color(0xFF9CA3AF),
    glassBg = Color(0xEB0A0A0D),
    glassBorder = Color(0x2AFFFFFF),
    alertRed = Color(0xFFEF4444)
)

val LocalJarvisPalette = staticCompositionLocalOf { JarvisDarkPalette }

// Theme-adaptive monochrome UI tokens used across every screen
val JarvisIsDarkTheme: Boolean
    @Composable
    @ReadOnlyComposable
    get() = LocalJarvisPalette.current.isDark

val JarvisOnAccent: Color
    @Composable
    @ReadOnlyComposable
    get() = LocalJarvisPalette.current.onAccent

val JarvisNavy: Color
    @Composable
    @ReadOnlyComposable
    get() = LocalJarvisPalette.current.background

val JarvisSurface: Color
    @Composable
    @ReadOnlyComposable
    get() = LocalJarvisPalette.current.surface

val JarvisSurfaceElevated: Color
    @Composable
    @ReadOnlyComposable
    get() = LocalJarvisPalette.current.surfaceElevated

val JarvisBorder: Color
    @Composable
    @ReadOnlyComposable
    get() = LocalJarvisPalette.current.border

val JarvisMuseBlue: Color
    @Composable
    @ReadOnlyComposable
    get() = LocalJarvisPalette.current.primaryInk

val JarvisCyan: Color
    @Composable
    @ReadOnlyComposable
    get() = LocalJarvisPalette.current.primaryInk

val JarvisCyanDim: Color
    @Composable
    @ReadOnlyComposable
    get() = LocalJarvisPalette.current.mutedInk

val JarvisGold: Color
    @Composable
    @ReadOnlyComposable
    get() = LocalJarvisPalette.current.primaryInk

val JarvisGoldDim: Color
    @Composable
    @ReadOnlyComposable
    get() = LocalJarvisPalette.current.secondaryInk

val JarvisEmerald: Color
    @Composable
    @ReadOnlyComposable
    get() = LocalJarvisPalette.current.secondaryInk

val JarvisAlertRed: Color
    @Composable
    @ReadOnlyComposable
    get() = LocalJarvisPalette.current.alertRed

val JarvisTextPrimary: Color
    @Composable
    @ReadOnlyComposable
    get() = LocalJarvisPalette.current.textPrimary

val JarvisTextMuted: Color
    @Composable
    @ReadOnlyComposable
    get() = LocalJarvisPalette.current.textMuted

val JarvisAdminDeepNavy: Color
    @Composable
    @ReadOnlyComposable
    get() = LocalJarvisPalette.current.background

val JarvisAdminSurface: Color
    @Composable
    @ReadOnlyComposable
    get() = LocalJarvisPalette.current.surface

val JarvisBrightCyan: Color
    @Composable
    @ReadOnlyComposable
    get() = LocalJarvisPalette.current.primaryInk

val JarvisLiquidGold: Color
    @Composable
    @ReadOnlyComposable
    get() = LocalJarvisPalette.current.primaryInk

val JarvisCrimsonAlarm: Color
    @Composable
    @ReadOnlyComposable
    get() = LocalJarvisPalette.current.alertRed

val JarvisGlassBg: Color
    @Composable
    @ReadOnlyComposable
    get() = LocalJarvisPalette.current.glassBg

val JarvisGlassBorder: Color
    @Composable
    @ReadOnlyComposable
    get() = LocalJarvisPalette.current.glassBorder

// Compat tokens for pre-sync screens (light palette + orb accent).
val JarvisLightBackground = Color(0xFFF2F7FB)
val JarvisLightSurface = Color(0xFFFFFFFF)
val JarvisLightSurfaceElevated = Color(0xFFE8F0F7)
val JarvisLightBorder = Color(0xFFD2DEE8)
val JarvisLightTextPrimary = Color(0xFF0B1F33)
val JarvisLightTextMuted = Color(0xFF54708A)
val JarvisPurple = Color(0xFFB388FF)
