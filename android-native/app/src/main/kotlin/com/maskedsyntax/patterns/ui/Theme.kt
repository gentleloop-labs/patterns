package com.maskedsyntax.patterns.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

// Placeholder scheme from the Flutter palette (lib/theme/app_colors.dart).
// The full Material 3 theme is Phase 2 of android-migration.md.
private val Light = lightColorScheme(
    primary = Color(0xFF8A6500),
    background = Color(0xFFF7F3EA),
    surface = Color(0xFFF7F3EA),
    onBackground = Color(0xFF201D18),
    onSurface = Color(0xFF201D18),
    onSurfaceVariant = Color(0xFF6F685F),
)

private val Dark = darkColorScheme(
    primary = Color(0xFFFFD700),
    background = Color(0xFF121212),
    surface = Color(0xFF121212),
)

@Composable
fun PatternsTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = if (isSystemInDarkTheme()) Dark else Light, content = content)
}
