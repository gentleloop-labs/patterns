package com.maskedsyntax.patterns.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.staggeredgrid.LazyStaggeredGridState
import androidx.compose.material3.MaterialTheme
import androidx.compose.foundation.layout.Box
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeEffect
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.maskedsyntax.patterns.ui.theme.Keylines
import com.maskedsyntax.patterns.ui.theme.reduceMotion
import com.maskedsyntax.patterns.ui.theme.screenMargin

/** Space between the status bar and a tab's large title. */
private val TitleTop = 16.dp

/** How far a tab scrolls before its pinned bar appears: about when the large title has gone. */
private val CollapseAfter = 56.dp

/**
 * A top-level tab's large title with its actions on the same line, directly under the status
 * bar. Place it inside the screen's horizontal margin; the actions' glyphs end on the margin.
 */
@Composable
fun TabTitle(title: String, modifier: Modifier = Modifier, actions: @Composable RowScope.() -> Unit = {}) {
    Row(
        modifier.fillMaxWidth().padding(top = TitleTop).heightIn(min = 48.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            title,
            style = MaterialTheme.typography.displaySmall,
            modifier = Modifier.weight(1f).semantics { heading() },
        )
        Row(Modifier.offset(x = Keylines.IconButtonInset), verticalAlignment = Alignment.CenterVertically, content = actions)
    }
}

/**
 * The slim bar pinned to the top of a tab once its large title has scrolled away: the title
 * in small type and the same actions, so they stay one tap away on long screens. It is frosted
 * glass over the content scrolling under it ([haze] marks that content with `hazeSource`); where
 * Android can't blur (before 12) it is a translucent tint instead. It fades in and out, or just
 * appears with animations turned off. The title here is hidden from TalkBack, which already has
 * the large one as the screen's heading.
 */
@Composable
fun BoxScope.CollapsedTabBar(
    visible: Boolean,
    title: String?,
    haze: HazeState,
    actions: @Composable RowScope.() -> Unit = {},
) {
    val motion = !reduceMotion()
    AnimatedVisibility(
        visible = visible,
        modifier = Modifier.align(Alignment.TopCenter),
        enter = if (motion) fadeIn() else EnterTransition.None,
        exit = if (motion) fadeOut() else ExitTransition.None,
    ) {
        val glass = MaterialTheme.colorScheme.surfaceContainer
        val style = HazeStyle(
            backgroundColor = MaterialTheme.colorScheme.background,
            tint = HazeTint(glass.copy(alpha = 0.6f)),
            blurRadius = 24.dp,
            noiseFactor = 0f,
            fallbackTint = HazeTint(glass.copy(alpha = 0.92f)),
        )
        Box(Modifier.fillMaxWidth().hazeEffect(haze, style)) {
            Row(
                Modifier.height(64.dp).padding(start = screenMargin(), end = screenMargin() - Keylines.IconButtonInset),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (title != null) {
                    Text(
                        title,
                        style = MaterialTheme.typography.titleLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f).clearAndSetSemantics {},
                    )
                } else {
                    Spacer(Modifier.weight(1f))
                }
                actions()
            }
        }
    }
}

@Composable
private fun Dp.px(): Float = with(LocalDensity.current) { toPx() }

/** Whether a list has scrolled its large title away. */
@Composable
fun LazyListState.titleScrolledAway(): Boolean {
    val limit = CollapseAfter.px()
    val away by remember(this, limit) { derivedStateOf { firstVisibleItemIndex > 0 || firstVisibleItemScrollOffset > limit } }
    return away
}

/** Whether a grid has scrolled its large title away. */
@Composable
fun LazyStaggeredGridState.titleScrolledAway(): Boolean {
    val limit = CollapseAfter.px()
    val away by remember(this, limit) { derivedStateOf { firstVisibleItemIndex > 0 || firstVisibleItemScrollOffset > limit } }
    return away
}

/** Whether a scrolling column has scrolled its large title away. */
@Composable
fun ScrollState.titleScrolledAway(): Boolean {
    val limit = CollapseAfter.px()
    val away by remember(this, limit) { derivedStateOf { value > limit } }
    return away
}
