package com.maskedsyntax.patterns.ui.nav

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.navigation3.scene.Scene
import androidx.navigationevent.NavigationEvent

/*
 * Screen-to-screen motion, replacing Navigation 3's defaults (a slow crossfade, and a predictive
 * back that only shrinks the screen in place). Material's shared horizontal axis: forward slides
 * a little in from the end and fades, back reverses it. Predictive back follows the finger: the
 * screen moves toward the side the swipe started from and shrinks slightly, the previous screen
 * waits behind it, and letting go slides it away. With animations off, screens just change.
 */

private const val Duration = 300
private fun <T> motion() = tween<T>(Duration, easing = FastOutSlowInEasing)

private val None = ContentTransform(EnterTransition.None, ExitTransition.None)

fun <T : Any> forwardMotion(animate: Boolean): AnimatedContentTransitionScope<Scene<T>>.() -> ContentTransform = {
    if (!animate) None else ContentTransform(
        slideInHorizontally(motion()) { it / 5 } + fadeIn(motion()),
        slideOutHorizontally(motion()) { -it / 10 } + fadeOut(tween(Duration / 2)),
    )
}

fun <T : Any> backMotion(animate: Boolean): AnimatedContentTransitionScope<Scene<T>>.() -> ContentTransform = {
    if (!animate) None else ContentTransform(
        slideInHorizontally(motion()) { -it / 10 } + fadeIn(motion()),
        slideOutHorizontally(motion()) { it / 5 } + fadeOut(tween(Duration / 2)),
        // The screen being left stays on top while it goes.
        targetContentZIndex = -1f,
    )
}

fun <T : Any> predictiveBackMotion(animate: Boolean): AnimatedContentTransitionScope<Scene<T>>.(Int) -> ContentTransform = { edge ->
    // A swipe from the right edge carries the screen left; from the left edge (or a button), right.
    val toward = if (edge == NavigationEvent.EDGE_RIGHT) -1 else 1
    if (!animate) None else ContentTransform(
        slideInHorizontally { -toward * it / 10 },
        slideOutHorizontally { toward * it } + scaleOut(targetScale = 0.9f),
        targetContentZIndex = -1f,
    )
}
