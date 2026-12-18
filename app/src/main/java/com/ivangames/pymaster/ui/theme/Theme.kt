package com.ivangames.pymaster.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

// ---- Фирменные цвета PyMaster (Premium Dark Neon) ----

val PmBackground = Color(0xFF080B18)
val PmSurface = Color(0xFF11172A)
val PmSurfaceVariant = Color(0xFF191F35)
val PmPrimary = Color(0xFF762BFF)
val PmElectricBlue = Color(0xFF168BFF)
val PmCyan = Color(0xFF20D5E8)
val PmSuccess = Color(0xFF13D47A)
val PmGold = Color(0xFFFFC928)
val PmError = Color(0xFFFF5470)
val PmTextPrimary = Color(0xFFFFFFFF)
val PmTextSecondary = Color(0xFFA7AEC5)
val PmCodeBackground = Color(0xFF0B0F1F)
val PmLavender = Color(0xFFB99CFF)

val PrimaryGradient: Brush = Brush.horizontalGradient(listOf(PmPrimary, PmElectricBlue))
val CyanGradient: Brush = Brush.horizontalGradient(listOf(PmPrimary, PmCyan))
val GoldGradient: Brush = Brush.horizontalGradient(listOf(Color(0xFFFFC928), Color(0xFFFF9F1C)))

/** Цвета, которые зависят от светлой или тёмной темы. */
data class PyPalette(
    val background: Color,
    val surface: Color,
    val surfaceVariant: Color,
    val border: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val isDark: Boolean,
)

val DarkPalette = PyPalette(
    background = PmBackground,
    surface = PmSurface,
    surfaceVariant = PmSurfaceVariant,
    border = Color(0x33762BFF),
    textPrimary = PmTextPrimary,
    textSecondary = PmTextSecondary,
    isDark = true,
)

val LightPalette = PyPalette(
    background = Color(0xFFF3F5FB),
    surface = Color(0xFFFFFFFF),
    surfaceVariant = Color(0xFFE9EDF8),
    border = Color(0x33762BFF),
    textPrimary = Color(0xFF12152A),
    textSecondary = Color(0xFF5A6175),
    isDark = false,
)

val LocalPyPalette = staticCompositionLocalOf { DarkPalette }

private val DarkScheme = darkColorScheme(
    primary = PmPrimary,
    onPrimary = Color.White,
    secondary = PmElectricBlue,
    tertiary = PmCyan,
    background = PmBackground,
    onBackground = PmTextPrimary,
    surface = PmSurface,
    onSurface = PmTextPrimary,
    surfaceVariant = PmSurfaceVariant,
    onSurfaceVariant = PmTextSecondary,
    error = PmError,
    outline = Color(0xFF2A3350),
)

private val LightScheme = lightColorScheme(
    primary = PmPrimary,
    onPrimary = Color.White,
    secondary = PmElectricBlue,
    tertiary = PmCyan,
    background = LightPalette.background,
    onBackground = LightPalette.textPrimary,
    surface = LightPalette.surface,
    onSurface = LightPalette.textPrimary,
    surfaceVariant = LightPalette.surfaceVariant,
    onSurfaceVariant = LightPalette.textSecondary,
    error = PmError,
)

@Composable
fun PyMasterTheme(darkTheme: Boolean, content: @Composable () -> Unit) {
    CompositionLocalProvider(
        LocalPyPalette provides if (darkTheme) DarkPalette else LightPalette,
    ) {
        MaterialTheme(
            colorScheme = if (darkTheme) DarkScheme else LightScheme,
            typography = Typography(),
            content = content,
        )
    }
}
