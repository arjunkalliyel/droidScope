package com.example.droidscope.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val DroidScopeColors = darkColorScheme(
    primary = DsPurple,
    onPrimary = DsTextPrimary,
    secondary = DsCyan,
    onSecondary = DsBackground,
    tertiary = DsGreen,
    background = DsBackground,
    onBackground = DsTextPrimary,
    surface = DsCard,
    onSurface = DsTextPrimary,
    surfaceVariant = DsCardElevated,
    onSurfaceVariant = DsTextSecondary,
    surfaceContainer = DsCard,
    outline = DsStroke,
    error = DsRed,
)

/** DroidScope is dark-mode only by design. */
@Composable
fun DroidScopeTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = DroidScopeColors, typography = Typography, content = content)
}
