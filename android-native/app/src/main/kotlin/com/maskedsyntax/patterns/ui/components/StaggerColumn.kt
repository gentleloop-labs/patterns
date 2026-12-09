package com.maskedsyntax.patterns.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.maskedsyntax.patterns.ui.theme.Durations
import com.maskedsyntax.patterns.ui.theme.EmphasizedDecelerate

/** Children after this many all start together, so a long screen doesn't keep the eye waiting. */
private const val MaxSteps = 6

/**
 * A column whose children rise 16dp and fade in one after another when [play], each
 * [Durations.Stagger] after the one before. Layout is final from the first frame (only the
 * drawing moves), so nothing shifts and taps land where they look. Without [play] it is a
 * plain column: use [com.maskedsyntax.patterns.ui.theme.rememberFirstShow] so it plays once.
 */
@Composable
fun StaggerColumn(
    play: Boolean,
    modifier: Modifier = Modifier,
    spacing: Dp = 0.dp,
    content: @Composable () -> Unit,
) {
    val total = (MaxSteps * Durations.Stagger + Durations.Long).toFloat()
    val clock = remember { Animatable(if (play) 0f else total) }
    LaunchedEffect(play) {
        if (play) clock.animateTo(total, tween(total.toInt(), easing = LinearEasing))
    }
    Layout(content, modifier) { measurables, constraints ->
        val gap = spacing.roundToPx()
        val loose = constraints.copy(minHeight = 0)
        val placeables = measurables.map { it.measure(loose) }
        val visible = placeables.filter { it.height > 0 }
        val height = visible.sumOf { it.height } + gap * (visible.size - 1).coerceAtLeast(0)
        val width = placeables.maxOfOrNull { it.width }?.coerceIn(constraints.minWidth, constraints.maxWidth) ?: constraints.minWidth
        val rise = 16.dp.toPx()
        layout(width, height.coerceIn(constraints.minHeight, constraints.maxHeight)) {
            var y = 0
            var step = 0
            for (placeable in placeables) {
                if (placeable.height == 0) {
                    placeable.place(0, y)
                    continue
                }
                val start = (step.coerceAtMost(MaxSteps) * Durations.Stagger).toFloat()
                placeable.placeWithLayer(0, y) {
                    val t = ((clock.value - start) / Durations.Long).coerceIn(0f, 1f)
                    val eased = EmphasizedDecelerate.transform(t)
                    alpha = eased
                    translationY = (1f - eased) * rise
                }
                y += placeable.height + gap
                step++
            }
        }
    }
}
