package com.maskedsyntax.patterns.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Material 3 layout measurements, so every screen lines up on the same keylines.
 *
 * - Screen content starts and ends at the window margin ([screenMargin]).
 * - Card content starts and ends [Card] inside the card's edge.
 * - A 24dp icon in a 48dp [androidx.compose.material3.IconButton] sits [IconButtonInset] inside
 *   the button. An icon button at the end of a row is offset by that amount, so the glyph, not
 *   the invisible touch target, lines up with the text and cards around it.
 */
object Keylines {
    /** Padding between a card's edge and its content (M3 cards). */
    val Card: Dp = 16.dp

    /** Space between a 48dp icon button's edge and its 24dp glyph. */
    val IconButtonInset: Dp = 12.dp

    /** A 44dp leading icon chip plus the 16dp gap after it: where a list row's text starts. */
    val ListTextStart: Dp = 60.dp
}

/** M3 window margin: 16dp on compact widths, 24dp from medium (600dp) up. */
@Composable
fun screenMargin(): Dp {
    val width = with(LocalDensity.current) { LocalWindowInfo.current.containerSize.width.toDp() }
    return if (width >= 600.dp) 24.dp else 16.dp
}
