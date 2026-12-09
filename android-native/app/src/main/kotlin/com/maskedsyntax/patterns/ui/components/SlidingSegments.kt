package com.maskedsyntax.patterns.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SingleChoiceSegmentedButtonRowScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import com.maskedsyntax.patterns.ui.theme.reduceMotion
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp

/**
 * Material's single-choice segmented row with one highlight behind it that slides to the
 * chosen segment, instead of each segment filling on its own. Segments share the width
 * equally, so the highlight is a strip clipped to the row's pill. Changing the choice gives
 * a light haptic tick. Use [com.maskedsyntax.patterns.ui.tracker.segmentColors], whose
 * active fill is transparent so the highlight shows through.
 */
@Composable
fun SlidingSegments(
    count: Int,
    selected: Int,
    modifier: Modifier = Modifier,
    rowModifier: Modifier = Modifier,
    content: @Composable SingleChoiceSegmentedButtonRowScope.() -> Unit,
) {
    val animate = !reduceMotion()
    val position by animateFloatAsState(
        targetValue = selected.toFloat(),
        animationSpec = if (animate) {
            spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMediumLow)
        } else {
            spring(stiffness = Spring.StiffnessHigh * 100)
        },
        label = "segment",
    )
    val haptics = LocalHapticFeedback.current
    val last = remember { mutableIntStateOf(selected) }
    LaunchedEffect(selected) {
        if (last.intValue != selected) haptics.performHapticFeedback(HapticFeedbackType.SegmentTick)
        last.intValue = selected
    }
    val fill = MaterialTheme.colorScheme.primaryContainer
    // Segments are drawn at least 40dp tall but take 48dp, Android's minimum touch target,
    // centred in it. The highlight covers only the drawn part: the row's height when that is
    // over 48dp, otherwise the label's line plus Material's padding (at least 40dp).
    val label = with(LocalDensity.current) { MaterialTheme.typography.labelLarge.lineHeight.toDp() } + 16.dp
    Box(modifier) {
        if (selected >= 0) {
            Box(
                Modifier.matchParentSize().drawBehind {
                    val touch = 48.dp.toPx()
                    val drawn = if (size.height > touch + 0.5f) size.height else maxOf(40.dp.toPx(), label.toPx()).coerceAtMost(size.height)
                    val top = (size.height - drawn) / 2
                    val pill = Path().apply {
                        addRoundRect(RoundRect(0f, top, size.width, top + drawn, CornerRadius(drawn / 2)))
                    }
                    val width = size.width / count
                    clipPath(pill) {
                        drawRect(fill, topLeft = Offset(position * width, top), size = Size(width, drawn))
                    }
                },
            )
        }
        SingleChoiceSegmentedButtonRow(rowModifier.fillMaxWidth(), content = content)
    }
}
