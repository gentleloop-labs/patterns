package com.maskedsyntax.patterns.ui.theme

import android.provider.Settings
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import androidx.compose.ui.platform.LocalContext
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.drawscope.clipRect

/**
 * Flutter's `motionDisabled(context)`: true when the user turned animations off ("Remove
 * animations" sets the animator duration scale to 0).
 */
@Composable
fun reduceMotion(): Boolean {
    val resolver = LocalContext.current.contentResolver
    return remember(resolver) {
        Settings.Global.getFloat(resolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
    }
}

/*
 * The app's motion system. Patterns is calm, so motion is short and soft: nothing over 400ms,
 * nothing that loops or bounces, nothing that makes anyone wait to tap. Motion marks a change,
 * an arrival or a response to touch; reading and scrolling stay still. Everything here is off
 * when animations are turned off.
 */
object Durations {
    /** Small state changes and touch feedback. */
    const val Short = 150
    /** Screens, tabs and components. */
    const val Medium = 300
    /** Arrivals: a card rising in, a ring filling. */
    const val Long = 400
    /** Gap between cards rising in one after another. */
    const val Stagger = 40
}

/** Material's emphasized easing for things arriving: quick start, long gentle settle. */
val EmphasizedDecelerate = CubicBezierEasing(0.05f, 0.7f, 0.1f, 1f)

/** Material's emphasized easing for things leaving. */
val EmphasizedAccelerate = CubicBezierEasing(0.3f, 0f, 0.8f, 0.15f)

/** One-off motion already played since the app started: it doesn't replay on every visit. */
private object SessionMotion {
    private val played = HashSet<String>()
    fun claim(key: String): Boolean = played.add(key)
}

/**
 * True the first time [key] is shown since the app started, and never with animations off.
 * For arrivals worth seeing once (cards rising in, a ring filling), not on every return.
 */
@Composable
fun rememberFirstShow(key: String): Boolean {
    val reduce = reduceMotion()
    return remember(key) { !reduce && SessionMotion.claim(key) }
}

/**
 * Rises 16dp and fades in when [play], [index] steps after the first (the first few only, so
 * a long list doesn't keep the eye waiting). Draws in place, so layout never shifts.
 */
fun Modifier.entrance(play: Boolean, index: Int = 0): Modifier = if (!play) this else composed {
    val progress = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        delay(index.coerceIn(0, 6) * Durations.Stagger.toLong())
        progress.animateTo(1f, tween(Durations.Long, easing = EmphasizedDecelerate))
    }
    val rise = with(LocalDensity.current) { 16.dp.toPx() }
    graphicsLayer {
        alpha = progress.value
        translationY = (1f - progress.value) * rise
    }
}

/** Shrinks slightly while pressed and eases back: for cards and tiles, not rows or icons. */
fun Modifier.pressScale(source: InteractionSource): Modifier = composed {
    val reduce = reduceMotion()
    val pressed by source.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && !reduce) 0.97f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMediumLow),
        label = "press",
    )
    graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}

/**
 * True for a moment after [key] is first shown since the app started (null: not ready, e.g.
 * still loading). Lists use it so their first rows rise in on arrival, while rows that scroll
 * into view later just appear.
 */
@Composable
fun rememberRevealWindow(key: String?): Boolean {
    if (key == null) return false
    val first = rememberFirstShow(key)
    var open by remember(key) { mutableStateOf(first) }
    LaunchedEffect(key, first) {
        if (first) {
            delay((6 * Durations.Stagger + Durations.Long + 200).toLong())
            open = false
        }
    }
    return open
}

/**
 * A haptic tick for a slider passing a step; call it with whether the value changed. The same
 * tick as the pickers: the "frequent" tick meant for scrubbing is too faint on many phones to
 * feel, and the sliders here have at most 20 steps.
 */
@Composable
fun rememberStepTick(): (changed: Boolean) -> Unit {
    val haptics = LocalHapticFeedback.current
    return remember(haptics) { { changed -> if (changed) haptics.performHapticFeedback(HapticFeedbackType.SegmentTick) } }
}

/** True while a screen's first arrival plays: charts inside it draw themselves in. */
val LocalReveal = compositionLocalOf { false }

/** Draws its content in from left to right when [play]: a chart tracing its line or bars. */
fun Modifier.drawIn(play: Boolean): Modifier = if (!play) this else composed {
    val progress = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        delay(Durations.Short.toLong())
        progress.animateTo(1f, tween(Durations.Long + 200, easing = EmphasizedDecelerate))
    }
    drawWithContent {
        clipRect(right = size.width * progress.value) { this@drawWithContent.drawContent() }
    }
}
