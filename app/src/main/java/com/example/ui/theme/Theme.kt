package com.example.ui.theme

import android.os.Build
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext

private val JarvisDarkColorScheme = darkColorScheme(
    primary = JarvisCyan,
    onPrimary = JarvisNavy,
    primaryContainer = JarvisSurfaceElevated,
    onPrimaryContainer = JarvisCyan,
    secondary = JarvisGold,
    onSecondary = JarvisNavy,
    secondaryContainer = JarvisSurfaceElevated,
    onSecondaryContainer = JarvisGold,
    tertiary = JarvisEmerald,
    onTertiary = JarvisNavy,
    background = JarvisNavy,
    onBackground = JarvisTextPrimary,
    surface = JarvisSurface,
    onSurface = JarvisTextPrimary,
    surfaceVariant = JarvisSurfaceElevated,
    onSurfaceVariant = JarvisTextMuted,
    outline = JarvisBorder,
    error = JarvisAlertRed,
    onError = JarvisTextPrimary
)

private val JarvisLightColorScheme = lightColorScheme(
    primary = JarvisCyan,
    onPrimary = JarvisNavy,
    primaryContainer = JarvisLightSurfaceElevated,
    onPrimaryContainer = JarvisLightTextPrimary,
    secondary = JarvisGold,
    onSecondary = JarvisNavy,
    secondaryContainer = JarvisLightSurfaceElevated,
    onSecondaryContainer = JarvisLightTextPrimary,
    tertiary = JarvisEmerald,
    onTertiary = JarvisNavy,
    background = JarvisLightBackground,
    onBackground = JarvisLightTextPrimary,
    surface = JarvisLightSurface,
    onSurface = JarvisLightTextPrimary,
    surfaceVariant = JarvisLightSurfaceElevated,
    onSurfaceVariant = JarvisLightTextMuted,
    outline = JarvisLightBorder,
    error = JarvisAlertRed,
    onError = JarvisLightTextPrimary
)

@Composable
fun JarvisTheme(
    darkTheme: Boolean = true,
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            if (darkTheme) dynamicDarkColorScheme(LocalContext.current)
            else dynamicLightColorScheme(LocalContext.current)
        }
        darkTheme -> JarvisDarkColorScheme
        else -> JarvisLightColorScheme
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
