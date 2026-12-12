package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val SpyXColorScheme = darkColorScheme(
    primary = SpyGreen,
    onPrimary = Color(0xFF0B0F19),
    primaryContainer = Color(0xFF064E3B),
    onPrimaryContainer = Color(0xFF34D399),
    secondary = SpyCyan,
    onSecondary = Color(0xFF0B0F19),
    secondaryContainer = Color(0xFF0C4A6E),
    onSecondaryContainer = Color(0xFF38BDF8),
    tertiary = SpyAmber,
    onTertiary = Color(0xFF0B0F19),
    tertiaryContainer = Color(0xFF78350F),
    onTertiaryContainer = Color(0xFFFBBF24),
    background = SpyDarkBg,
    onBackground = SpyTextPrimary,
    surface = SpyCardBg,
    onSurface = SpyTextPrimary,
    surfaceVariant = SpySurfaceVariant,
    onSurfaceVariant = SpyTextSecondary,
    error = SpyRed,
    onError = Color.White,
    errorContainer = Color(0xFF7F1D1D),
    onErrorContainer = Color(0xFFFCA5A5)
)

@Composable
fun MyApplicationTheme(
    darkTheme: Boolean = true,
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = SpyXColorScheme,
        typography = Typography,
        content = content
    )
}
