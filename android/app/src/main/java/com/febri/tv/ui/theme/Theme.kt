package com.febri.tv.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.febri.tv.data.model.AppThemeMode

private val DarkPalette = darkColorScheme(
    primary = FebriPurple,
    onPrimary = FebriWhite,
    primaryContainer = FebriPurpleContainer,
    onPrimaryContainer = Color(0xFFE9D5FF),
    secondary = FebriPurpleLight,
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
    surface = Color(0xFF0A0A0F),
    surfaceVariant = Color(0xFF14141E),
    outline = Color(0xFF232333)
)

private val LightFallbackPalette = lightColorScheme(
    primary = FebriPurpleDark,
    onPrimary = FebriWhite,
    primaryContainer = Color(0xFFEDE9FE),
    onPrimaryContainer = Color(0xFF2E1065),
    secondary = FebriPurple,
    onSecondary = FebriWhite,
    background = Color(0xFFF7F7FB),
    onBackground = Color(0xFF12121A),
    surface = FebriWhite,
    onSurface = Color(0xFF12121A),
    surfaceVariant = Color(0xFFEDEDF5),
    onSurfaceVariant = Color(0xFF4B4B63),
    outline = Color(0xFFD6D6E5),
    error = FebriError,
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
