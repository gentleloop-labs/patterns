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
import androidx.compose.ui.text.TextStyle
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

/*
 * Dark: the iOS app's palette (`AppColors.swift`), which reads calmer than the concept's olive
 * surfaces. Neutral near-black and greys carry the layout; gold is the only strong colour.
 * Containers keep just a hint of their hue, so cards never turn into large brown or green fills.
 */
val DarkColors: ColorScheme = darkColorScheme(
    primary = Color(0xFFF4C95D), onPrimary = Color(0xFF17130A),
    primaryContainer = Color(0xFF2B261C), onPrimaryContainer = Color(0xFFF4F0E8),
    secondary = Color(0xFF7BBF91), onSecondary = Color(0xFF0F1A13),
    secondaryContainer = Color(0xFF1F2621), onSecondaryContainer = Color(0xFFA9D6B6),
    tertiary = Color(0xFFF2BAA8), onTertiary = Color(0xFF1E1411),
    tertiaryContainer = Color(0xFF2A2220), onTertiaryContainer = Color(0xFFF2BAA8),
    error = Color(0xFFD26A6A), onError = Color(0xFF1E1111),
    errorContainer = Color(0xFF3A2222), onErrorContainer = Color(0xFFF2BAA8),
    background = Color(0xFF141414), onBackground = Color(0xFFF4F0E8),
    surface = Color(0xFF141414), onSurface = Color(0xFFF4F0E8),
    surfaceVariant = Color(0xFF2C2C2C), onSurfaceVariant = Color(0xFFA9A39A),
    surfaceContainerLowest = Color(0xFF0F0F0F), surfaceContainerLow = Color(0xFF1E1E1E),
    surfaceContainer = Color(0xFF212121), surfaceContainerHigh = Color(0xFF252525),
    surfaceContainerHighest = Color(0xFF2C2C2C),
    surfaceBright = Color(0xFF2C2C2C), surfaceDim = Color(0xFF141414),
    outline = Color(0xFF6E6A63), outlineVariant = Color(0xFF343434),
    inverseSurface = Color(0xFFF4F0E8), inverseOnSurface = Color(0xFF201D18), inversePrimary = Color(0xFF765810),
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
 * Roboto (the system font) with the Flutter app's heading sizes, so the native app keeps the
 * proportions people know: M3's default headings run 7 to 33% larger. Body and label sizes
 * already match M3. Weights follow the concept: screen titles medium, section headings semibold.
 */
private val PatternsTypography = Typography().let { base ->
    fun TextStyle.sized(size: Float, height: Float) = copy(fontSize = size.sp, lineHeight = (size * height).sp)
    base.copy(
        displayLarge = base.displayLarge.sized(56f, 1.05f),
        displayMedium = base.displayMedium.sized(44f, 1.08f),
        displaySmall = base.displaySmall.sized(34f, 1.12f).copy(fontWeight = FontWeight.Medium),
        headlineLarge = base.headlineLarge.sized(28f, 1.18f),
        headlineMedium = base.headlineMedium.sized(22f, 1.22f).copy(fontWeight = FontWeight.Medium),
        headlineSmall = base.headlineSmall.sized(18f, 1.25f).copy(fontWeight = FontWeight.Medium),
        titleLarge = base.titleLarge.sized(17f, 1.3f).copy(fontWeight = FontWeight.SemiBold),
        titleMedium = base.titleMedium.sized(15f, 1.35f),
        titleSmall = base.titleSmall.sized(13f, 1.4f),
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
