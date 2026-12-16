package com.maskedsyntax.patterns.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.maskedsyntax.patterns.ui.theme.Durations
import com.maskedsyntax.patterns.ui.theme.EmphasizedDecelerate
import com.maskedsyntax.patterns.ui.theme.reduceMotion

/**
 * A check in a circle that draws itself: the circle traces round, then the tick. With a soft
 * "confirm" haptic as it completes. Drawn whole at once with animations off. Decorative: the
 * sheet's title says what happened.
 */
@Composable
fun AnimatedCheck(color: Color, modifier: Modifier = Modifier, size: Dp = 40.dp) {
    val animate = !reduceMotion()
    val circle = remember { Animatable(if (animate) 0f else 1f) }
    val tick = remember { Animatable(if (animate) 0f else 1f) }
    val haptics = LocalHapticFeedback.current
    LaunchedEffect(Unit) {
        if (animate) {
            circle.animateTo(1f, tween(Durations.Medium, easing = EmphasizedDecelerate))
            tick.animateTo(1f, tween(Durations.Short + 100, easing = EmphasizedDecelerate))
        }
        haptics.performHapticFeedback(HapticFeedbackType.Confirm)
    }
    Canvas(modifier.size(size)) {
        val stroke = size.toPx() * 0.075f
        val inset = stroke / 2
        drawArc(
            color = color,
            startAngle = -90f,
            sweepAngle = 360f * circle.value,
            useCenter = false,
            topLeft = androidx.compose.ui.geometry.Offset(inset, inset),
            size = androidx.compose.ui.geometry.Size(this.size.width - stroke, this.size.height - stroke),
            style = Stroke(stroke, cap = StrokeCap.Round),
        )
        if (tick.value > 0f) {
            val w = this.size.width
            val path = Path().apply {
                moveTo(w * 0.30f, w * 0.52f)
                lineTo(w * 0.44f, w * 0.66f)
                lineTo(w * 0.71f, w * 0.38f)
            }
            val measure = PathMeasure().apply { setPath(path, false) }
            val partial = Path()
            measure.getSegment(0f, measure.length * tick.value, partial, true)
            drawPath(partial, color, style = Stroke(stroke, cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
    }
}
