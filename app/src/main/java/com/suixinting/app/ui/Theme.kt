package com.suixinting.app.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val LightColors = lightColorScheme(
    primary = Color(0xFFE8436F),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFFFDCE4),
    onPrimaryContainer = Color(0xFF4A0A1B),
    secondary = Color(0xFF6C5CE7),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE8E4FF),
    onSecondaryContainer = Color(0xFF1E1147),
    tertiary = Color(0xFF0E9F8A),
    background = Color(0xFFFFF8F6),
    onBackground = Color(0xFF231A1D),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF231A1D),
    surfaceVariant = Color(0xFFF5EAED),
    onSurfaceVariant = Color(0xFF6F5B62),
    outline = Color(0xFFD9C8CE),
    outlineVariant = Color(0xFFEFE2E6),
    error = Color(0xFFB3261E)
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFFFF7093),
    onPrimary = Color(0xFF4A0A1B),
    primaryContainer = Color(0xFF6D1B31),
    onPrimaryContainer = Color(0xFFFFDCE4),
    secondary = Color(0xFFB7A9FF),
    onSecondary = Color(0xFF1E1147),
    secondaryContainer = Color(0xFF3A2E6E),
    onSecondaryContainer = Color(0xFFE8E4FF),
    tertiary = Color(0xFF5ED3BE),
    background = Color(0xFF151011),
    onBackground = Color(0xFFF2E4E7),
    surface = Color(0xFF1F171A),
    onSurface = Color(0xFFF2E4E7),
    surfaceVariant = Color(0xFF2C2226),
    onSurfaceVariant = Color(0xFFD6C2C8),
    outline = Color(0xFF524247),
    outlineVariant = Color(0xFF3A2E33),
    error = Color(0xFFFFB4AB)
)

@Composable
fun SuixiTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (isSystemInDarkTheme()) DarkColors else LightColors,
        content = content
    )
}