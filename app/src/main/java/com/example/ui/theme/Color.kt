package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// Settled Jarvis brand: Tony Stark cyan #00E5FF on navy #04101F.
// (B29: the Gemini drift #8AB4F8 / #131314 is removed.)
val JarvisNavy = Color(0xFF04101F)          // Brand navy canvas
val JarvisSurface = Color(0xFF0E2237)       // Navy-tinted card / composer surface
val JarvisSurfaceElevated = Color(0xFF16324D) // Navy-tinted elevated chip / sheet surface
val JarvisBorder = Color(0xFF23405C)

val JarvisCyan = Color(0xFF00E5FF)          // Settled brand cyan (idle orb, accents)
val JarvisCyanDim = Color(0xFF66E0FF)       // Soft cyan highlight
val JarvisGold = Color(0xFFFFD54F)          // Age of Ultron Liquid Gold core
val JarvisGoldDim = Color(0xFFFFA000)       // Deep molten gold amber

val JarvisEmerald = Color(0xFF81C995)       // Success
val JarvisAlertRed = Color(0xFFF28B82)      // Soft alert red
val JarvisPurple = Color(0xFFB388FF)        // Orb accent option (M23)

val JarvisTextPrimary = Color(0xFFE3E3E3)
val JarvisTextMuted = Color(0xFF9AA0A6)

// Light mode palette (B29, best effort). The app shell (MainActivity) and
// MaterialTheme switch to these when themeMode is "light" (or "auto" on a
// light system). Screens that read the hardcoded dark vals directly stay
// dark until the full theme-aware refactor lands — see Theme.kt.
val JarvisLightBackground = Color(0xFFF2F7FB)
val JarvisLightSurface = Color(0xFFFFFFFF)
val JarvisLightSurfaceElevated = Color(0xFFE8F0F7)
val JarvisLightBorder = Color(0xFFD2DEE8)
val JarvisLightTextPrimary = Color(0xFF0B1F33)
val JarvisLightTextMuted = Color(0xFF54708A)
