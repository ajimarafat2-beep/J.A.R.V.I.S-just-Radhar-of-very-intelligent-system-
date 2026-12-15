package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import com.example.settings.AppThemeMode

private val JarvisDarkColorScheme = darkColorScheme(
    primary = JarvisDarkPalette.primaryInk,
    onPrimary = JarvisDarkPalette.onAccent,
    primaryContainer = JarvisDarkPalette.surfaceElevated,
    onPrimaryContainer = JarvisDarkPalette.textPrimary,
    secondary = JarvisDarkPalette.secondaryInk,
    onSecondary = JarvisDarkPalette.onAccent,
    secondaryContainer = JarvisDarkPalette.surfaceElevated,
    onSecondaryContainer = JarvisDarkPalette.textPrimary,
    tertiary = JarvisDarkPalette.mutedInk,
    onTertiary = JarvisDarkPalette.onAccent,
    background = JarvisDarkPalette.background,
    onBackground = JarvisDarkPalette.textPrimary,
    surface = JarvisDarkPalette.surface,
    onSurface = JarvisDarkPalette.textPrimary,
    surfaceVariant = JarvisDarkPalette.surfaceElevated,
    onSurfaceVariant = JarvisDarkPalette.textMuted,
    outline = JarvisDarkPalette.border,
    error = JarvisDarkPalette.alertRed,
    onError = Color.White
)

private val JarvisLightColorScheme = lightColorScheme(
    primary = JarvisLightPalette.primaryInk,
    onPrimary = JarvisLightPalette.onAccent,
    primaryContainer = JarvisLightPalette.surfaceElevated,
    onPrimaryContainer = JarvisLightPalette.textPrimary,
    secondary = JarvisLightPalette.secondaryInk,
    onSecondary = JarvisLightPalette.onAccent,
    secondaryContainer = JarvisLightPalette.surfaceElevated,
    onSecondaryContainer = JarvisLightPalette.textPrimary,
    tertiary = JarvisLightPalette.mutedInk,
    onTertiary = JarvisLightPalette.onAccent,
    background = JarvisLightPalette.background,
    onBackground = JarvisLightPalette.textPrimary,
    surface = JarvisLightPalette.surface,
    onSurface = JarvisLightPalette.textPrimary,
    surfaceVariant = JarvisLightPalette.surfaceElevated,
    onSurfaceVariant = JarvisLightPalette.textMuted,
    outline = JarvisLightPalette.border,
    error = JarvisLightPalette.alertRed,
    onError = Color.White
)

@Composable
fun JarvisTheme(
    themeMode: AppThemeMode = AppThemeMode.SYSTEM,
    content: @Composable () -> Unit
) {
    val darkTheme = when (themeMode) {
        AppThemeMode.SYSTEM -> isSystemInDarkTheme()
        AppThemeMode.LIGHT -> false
        AppThemeMode.DARK -> true
    }
    JarvisTheme(darkTheme = darkTheme, content = content)
}

@Composable
fun JarvisTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val palette = if (darkTheme) JarvisDarkPalette else JarvisLightPalette
    val colorScheme = if (darkTheme) JarvisDarkColorScheme else JarvisLightColorScheme

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                WindowCompat.getInsetsController(window, view).apply {
                    isAppearanceLightStatusBars = !darkTheme
                    isAppearanceLightNavigationBars = !darkTheme
                }
            }
        }
    }

    CompositionLocalProvider(LocalJarvisPalette provides palette) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            content = content
        )
    }
}
