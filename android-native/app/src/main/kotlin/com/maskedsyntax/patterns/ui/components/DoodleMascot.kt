package com.maskedsyntax.patterns.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.unit.Dp
import com.maskedsyntax.patterns.R
import com.maskedsyntax.patterns.ui.theme.LocalDarkTheme
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import kotlinx.coroutines.delay
import com.maskedsyntax.patterns.ui.theme.Durations
import com.maskedsyntax.patterns.ui.theme.EmphasizedDecelerate
import com.maskedsyntax.patterns.ui.theme.rememberFirstShow

/**
 * The nine poses of Doodle, the Patterns mascot, in the order of the approved pose sheets.
 * Each has a charcoal version for light surfaces (`doodle-pose-sheet-v1.png`) and a cream
 * one for dark surfaces (`doodle-pose-sheet-dark-v1.png`). All 18 images share one canvas,
 * size and baseline, so switching theme or pose moves nothing.
 */
enum class DoodlePose(
    @DrawableRes val light: Int,
    @DrawableRes val dark: Int,
    /** Empty space before the figure, as a share of the image width (the smaller of both versions). */
    private val leadingSpace: Float,
    /** Empty space after the figure, likewise. */
    private val trailingSpace: Float,
) {
    Neutral(R.drawable.doodle_neutral_light, R.drawable.doodle_neutral_dark, 0.171f, 0.032f),
    Wave(R.drawable.doodle_wave_light, R.drawable.doodle_wave_dark, 0.065f, 0.035f),
    Walk(R.drawable.doodle_walk_light, R.drawable.doodle_walk_dark, 0.047f, 0.118f),
    Journal(R.drawable.doodle_journal_light, R.drawable.doodle_journal_dark, 0.145f, 0.018f),
    Wait(R.drawable.doodle_wait_light, R.drawable.doodle_wait_dark, 0.088f, 0.080f),
    Think(R.drawable.doodle_think_light, R.drawable.doodle_think_dark, 0.065f, 0.118f),
    Heart(R.drawable.doodle_heart_light, R.drawable.doodle_heart_dark, 0.156f, 0.027f),
    Celebrate(R.drawable.doodle_celebrate_light, R.drawable.doodle_celebrate_dark, 0.018f, 0.027f),
    Rest(R.drawable.doodle_rest_light, R.drawable.doodle_rest_dark, 0.050f, 0.118f),
    ;

    /**
     * How far the visible figure sits inside the image's trailing edge at [height]. Offset an
     * end-aligned Doodle by this, so the figure, not its transparent canvas, meets the keyline.
     */
    fun trailingInset(height: Dp): Dp = height * DOODLE_ASPECT * trailingSpace

    /** The same for the leading edge. */
    fun leadingInset(height: Dp): Dp = height * DOODLE_ASPECT * leadingSpace
}

/** The surface Doodle is drawn on. [Auto] follows the resolved app theme. */
enum class DoodleSurface { Auto, Light, Dark }

/** Width over height of every pose image. */
private const val DOODLE_ASPECT = 339f / 390f

/**
 * `DoodleMascot`: Doodle in [pose], [height] tall, its width fixed by the shared aspect ratio
 * so layout space is reserved before the image loads.
 *
 * The charcoal Doodle goes on light surfaces and the cream one on dark. [surface] defaults to
 * the app's resolved theme (its Appearance setting, or the system's); pass [DoodleSurface.Light]
 * or [DoodleSurface.Dark] for a card or sheet whose background differs from the page.
 *
 * Decorative by default, so TalkBack skips it. Give a localized [contentDescription] when the
 * illustration carries meaning.
 */
@Composable
fun DoodleMascot(
    pose: DoodlePose,
    height: Dp,
    modifier: Modifier = Modifier,
    surface: DoodleSurface = DoodleSurface.Auto,
    contentDescription: String? = null,
) {
    val dark = when (surface) {
        DoodleSurface.Auto -> LocalDarkTheme.current
        DoodleSurface.Light -> false
        DoodleSurface.Dark -> true
    }
    // Doodle eases in the first time each pose is shown this session: a fade and a settle
    // from 94%. Its lines never change; only the whole figure arrives.
    val play = rememberFirstShow("doodle-${pose.name}")
    val arrive = remember { Animatable(if (play) 0f else 1f) }
    LaunchedEffect(Unit) {
        if (play) {
            delay(Durations.Short.toLong())
            arrive.animateTo(1f, tween(Durations.Long, easing = EmphasizedDecelerate))
        }
    }
    Image(
        painter = painterResource(if (dark) pose.dark else pose.light),
        contentDescription = null,
        contentScale = ContentScale.Fit,
        modifier = modifier
            .height(height)
            .aspectRatio(DOODLE_ASPECT)
            .graphicsLayer {
                alpha = arrive.value
                val scale = 0.94f + 0.06f * arrive.value
                scaleX = scale
                scaleY = scale
                transformOrigin = TransformOrigin(0.5f, 1f)
            }
            .clearAndSetSemantics {
                if (contentDescription != null) {
                    this.contentDescription = contentDescription
                    role = Role.Image
                }
            },
    )
}
