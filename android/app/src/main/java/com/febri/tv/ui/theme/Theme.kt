package com.febri.tv.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.febri.tv.data.model.AppThemeMode

private val DarkPalette = darkColorScheme(
    primary = YanaRed,
    onPrimary = FebriWhite,
    primaryContainer = YanaRedContainer,
    onPrimaryContainer = Color(0xFFFEE2E2),
    secondary = YanaRedLight,
    onSecondary = FebriWhite,
    background = FebriBlack,
    onBackground = FebriWhite,
    surface = FebriSurface,
    onSurface = FebriWhite,
    surfaceVariant = FebriSurfaceHigh,
    onSurfaceVariant = FebriTextSecondary,
    outline = FebriOutline,
    error = FebriError,
    onError = FebriWhite,
    errorContainer = FebriErrorContainer,
    onErrorContainer = Color(0xFFFECACA)
)

private val AmoledPalette = DarkPalette.copy(
    background = FebriPureBlack,
    surface = Color(0xFF0B0809),
    surfaceVariant = Color(0xFF161012),
    outline = Color(0xFF2A1E21)
)

private val LightFallbackPalette = lightColorScheme(
    primary = YanaRedDark,
    onPrimary = FebriWhite,
    primaryContainer = Color(0xFFFEE2E2),
    onPrimaryContainer = Color(0xFF7F1D1D),
    secondary = YanaRed,
    onSecondary = FebriWhite,
    background = Color(0xFFFAFAFA),
    onBackground = Color(0xFF141012),
    surface = FebriWhite,
    onSurface = Color(0xFF141012),
    surfaceVariant = Color(0xFFF4EFEF),
    onSurfaceVariant = Color(0xFF57484B),
    outline = Color(0xFFE2D5D7),
    error = Color(0xFFB91C1C),
    onError = FebriWhite
)

@Composable
fun FebriTvTheme(
    themeMode: AppThemeMode = AppThemeMode.DARK,
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val colorScheme = when (themeMode) {
        AppThemeMode.DARK -> DarkPalette
        AppThemeMode.AMOLED -> AmoledPalette
        AppThemeMode.SYSTEM -> if (systemDark) DarkPalette else LightFallbackPalette
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = FebriTypography,
        content = content
    )
}
