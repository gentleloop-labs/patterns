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
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.LocalMinimumInteractiveComponentSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.unit.Dp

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
    // Material pads each segment out to a 48dp touch target around its drawn pill, so the
    // drawn height can't be read from the row. Here the row is laid out at its drawn height
    // (taps near it still count: Compose widens small touch targets to 48dp) and centred in
    // at least 48dp, as before. The highlight then fills the row exactly, whatever its height.
    Box(modifier.heightIn(min = 48.dp), contentAlignment = Alignment.Center) {
        CompositionLocalProvider(LocalMinimumInteractiveComponentSize provides Dp.Unspecified) {
            SingleChoiceSegmentedButtonRow(
                rowModifier.fillMaxWidth().drawBehind {
                    if (selected < 0) return@drawBehind
                    val pill = Path().apply {
                        addRoundRect(RoundRect(0f, 0f, size.width, size.height, CornerRadius(size.height / 2)))
                    }
                    val width = size.width / count
                    clipPath(pill) {
                        drawRect(fill, topLeft = Offset(position * width, 0f), size = Size(width, size.height))
                    }
                },
                content = content,
            )
        }
    }
}
