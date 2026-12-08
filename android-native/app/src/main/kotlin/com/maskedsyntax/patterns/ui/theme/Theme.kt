package com.maskedsyntax.patterns.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import com.maskedsyntax.patterns.data.prefs.AppAppearance

/*
 * The Material 3 concept for Patterns on Android (a design board kept offline, light and dark).
 * Every colour below is taken from the concept; error colours, which the concept doesn't
 * show, come from Flutter's palette.
 *   primary: buttons, accents        primaryContainer: next step card, active tab, FAB
 *   secondary: support/practice green secondaryContainer: green cards and icon chips
 *   tertiary: "Track an event" rose  surfaceContainer: navigation bar
 */
val LightColors: ColorScheme = lightColorScheme(
    primary = Color(0xFF765810), onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFF8E7AC), onPrimaryContainer = Color(0xFF24231E),
    secondary = Color(0xFF395845), onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFDDE8D7), onSecondaryContainer = Color(0xFF395845),
    tertiary = Color(0xFF784939), onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFF4DCD1), onTertiaryContainer = Color(0xFF784939),
    error = Color(0xFFA13F3F), onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFF4DCD1), onErrorContainer = Color(0xFF5C1F1F),
    background = Color(0xFFFFFBF5), onBackground = Color(0xFF24231E),
    surface = Color(0xFFFFFBF5), onSurface = Color(0xFF24231E),
    surfaceVariant = Color(0xFFE4DECF), onSurfaceVariant = Color(0xFF625F55),
    surfaceContainerLowest = Color(0xFFFFFFFF), surfaceContainerLow = Color(0xFFF3EFE6),
    surfaceContainer = Color(0xFFF0ECE2), surfaceContainerHigh = Color(0xFFEAE5DA),
    surfaceContainerHighest = Color(0xFFE4DECF),
    surfaceBright = Color(0xFFFFFBF5), surfaceDim = Color(0xFFE4DECF),
    outline = Color(0xFF807B70), outlineVariant = Color(0xFFD8D2C5),
    inverseSurface = Color(0xFF24231E), inverseOnSurface = Color(0xFFF0ECE1), inversePrimary = Color(0xFFE7C46F),
    surfaceTint = Color.Transparent,
)

val DarkColors: ColorScheme = darkColorScheme(
    primary = Color(0xFFE7C46F), onPrimary = Color(0xFF252217),
    primaryContainer = Color(0xFF483A1F), onPrimaryContainer = Color(0xFFF0ECE1),
    secondary = Color(0xFFB2D3B7), onSecondary = Color(0xFF252217),
    secondaryContainer = Color(0xFF2B3E32), onSecondaryContainer = Color(0xFFB2D3B7),
    tertiary = Color(0xFFF2BAA8), onTertiary = Color(0xFF252217),
    tertiaryContainer = Color(0xFF4A342F), onTertiaryContainer = Color(0xFFF2BAA8),
    error = Color(0xFFD26A6A), onError = Color(0xFF252217),
    errorContainer = Color(0xFF4A342F), onErrorContainer = Color(0xFFF2BAA8),
    background = Color(0xFF191915), onBackground = Color(0xFFF0ECE1),
    surface = Color(0xFF191915), onSurface = Color(0xFFF0ECE1),
    surfaceVariant = Color(0xFF595445), onSurfaceVariant = Color(0xFFC5C1B5),
    surfaceContainerLowest = Color(0xFF141410), surfaceContainerLow = Color(0xFF2C2C26),
    surfaceContainer = Color(0xFF24251F), surfaceContainerHigh = Color(0xFF2C2C26),
    surfaceContainerHighest = Color(0xFF595445),
    surfaceBright = Color(0xFF2C2C26), surfaceDim = Color(0xFF191915),
    outline = Color(0xFF969183), outlineVariant = Color(0xFF605E54),
    inverseSurface = Color(0xFFF0ECE1), inverseOnSurface = Color(0xFF24231E), inversePrimary = Color(0xFF765810),
    surfaceTint = Color.Transparent,
)

/** Concept radii: 24-28 for cards, 16 for tiles and the FAB; buttons are pills (M3 default). */
private val PatternsShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

/**
 * Roboto (the system font), M3's type scale, with the concept's weights: screen titles at
 * 36 medium, section headings at 20 semibold.
 */
private val PatternsTypography = Typography().let { base ->
    base.copy(
        displaySmall = base.displaySmall.copy(fontWeight = FontWeight.Medium),
        headlineMedium = base.headlineMedium.copy(fontWeight = FontWeight.Medium),
        headlineSmall = base.headlineSmall.copy(fontWeight = FontWeight.Medium),
        titleLarge = base.titleLarge.copy(fontSize = 20.sp, lineHeight = 26.sp, fontWeight = FontWeight.SemiBold),
    )
}

/**
 * Whether the resolved app theme is dark: the user's Appearance setting, or the system's
 * when that is System. Read this rather than resource qualifiers, which only see the system.
 */
val LocalDarkTheme = staticCompositionLocalOf { false }

@Composable
fun isDarkTheme(appearance: AppAppearance): Boolean = when (appearance) {
    AppAppearance.System -> isSystemInDarkTheme()
    AppAppearance.Light -> false
    AppAppearance.Dark -> true
}

@Composable
fun PatternsTheme(appearance: AppAppearance = AppAppearance.System, content: @Composable () -> Unit) {
    val dark = isDarkTheme(appearance)
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = !dark
                isAppearanceLightNavigationBars = !dark
            }
        }
    }
    CompositionLocalProvider(LocalDarkTheme provides dark) {
        MaterialTheme(
            colorScheme = if (dark) DarkColors else LightColors,
            typography = PatternsTypography,
            shapes = PatternsShapes,
            content = content,
        )
    }
}
