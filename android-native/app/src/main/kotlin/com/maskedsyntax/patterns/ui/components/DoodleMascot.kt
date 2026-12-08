package com.maskedsyntax.patterns.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import com.maskedsyntax.patterns.R

/** Poses of Doodle, the Patterns mascot, cropped from the approved pose sheet. */
enum class DoodlePose(@DrawableRes val drawable: Int) {
    Wave(R.drawable.doodle_wave),
    Journal(R.drawable.doodle_journal),
    Heart(R.drawable.doodle_heart),
}

/**
 * `DoodleMascot`: Doodle in one pose. Decorative, so TalkBack skips it. On a dark page
 * the charcoal scribble would disappear, so there it sits on a soft cream disc.
 */
@Composable
fun DoodleMascot(pose: DoodlePose, height: Dp, modifier: Modifier = Modifier) {
    val dark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    if (!dark) {
        Image(painterResource(pose.drawable), contentDescription = null, contentScale = ContentScale.Fit, modifier = modifier.height(height))
        return
    }
    Box(modifier.size(height * 1.18f).background(Color(0xFFF1E9D8), CircleShape), contentAlignment = Alignment.Center) {
        Image(painterResource(pose.drawable), contentDescription = null, contentScale = ContentScale.Fit, modifier = Modifier.height(height * 0.8f))
    }
}

