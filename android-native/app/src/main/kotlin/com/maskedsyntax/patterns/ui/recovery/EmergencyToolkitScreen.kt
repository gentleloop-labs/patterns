package com.maskedsyntax.patterns.ui.recovery

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.maskedsyntax.patterns.AppContainer
import com.maskedsyntax.patterns.R
import com.maskedsyntax.patterns.ui.LocalStrings
import com.maskedsyntax.patterns.ui.components.SectionIntro
import com.maskedsyntax.patterns.ui.nav.LocalNavigator
import com.maskedsyntax.patterns.ui.nav.Route
import com.maskedsyntax.patterns.ui.theme.reduceMotion
import kotlinx.coroutines.delay
import com.maskedsyntax.patterns.ui.theme.Keylines

/**
 * `EmergencyToolkitScreen`: calming actions for a high-distress moment. Free, never behind
 * Pro.
 */
@Composable
fun EmergencyToolkitScreen(container: AppContainer) {
    val strings = LocalStrings.current
    val navigator = LocalNavigator.current
    fun t(key: String) = strings.string("emergencyToolkitText", "key" to key)

    ToolScaffold(t("title")) {
        SectionIntro("emergencyToolkit", container.preferences)
        Surface(
            color = MaterialTheme.colorScheme.secondaryContainer,
            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
            shape = MaterialTheme.shapes.extraLarge,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(Modifier.padding(Keylines.Card), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    t("pauseTitle"),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.semantics { heading() },
                )
                Text(t("pauseBody"), style = MaterialTheme.typography.bodyLarge)
            }
        }
        Spacer(Modifier.height(18.dp))
        Text(t("boundary"), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(18.dp))
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            ActionTile(R.drawable.ic_wind, t("breathe"), t("breatheSubtitle")) { navigator.open(Route.Breathing) }
            ActionTile(R.drawable.ic_hourglass, t("delay"), t("delaySubtitle")) { navigator.open(Route.CompulsionDelay) }
            ActionTile(R.drawable.ic_waves, t("surf"), t("surfSubtitle")) { navigator.open(Route.UrgeSurfFlow(record = false)) }
            ActionTile(R.drawable.ic_leaf, t("coping"), t("copingSubtitle")) { navigator.open(Route.CopingLibrary) }
        }
        Text(
            t("remindersTitle"),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(top = 32.dp, bottom = 12.dp).semantics { heading() },
        )
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            for (key in listOf("reminderThought", "reminderUrge", "reminderUncertainty")) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    shape = MaterialTheme.shapes.large,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(t(key), style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(18.dp))
                }
            }
        }
    }
}

/** `_ActionTile`. */
@Composable
private fun ActionTile(@DrawableRes icon: Int, title: String, subtitle: String, onClick: () -> Unit) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = MaterialTheme.shapes.large,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            Modifier.clickable(role = Role.Button, onClick = onClick).heightIn(min = 72.dp).padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                Modifier.size(48.dp).background(MaterialTheme.colorScheme.secondaryContainer, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(painterResource(icon), contentDescription = null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(24.dp))
            }
            Spacer(Modifier.width(16.dp))
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Icon(
                painterResource(R.drawable.ic_chevron_right), contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(start = 8.dp).size(20.dp),
            )
        }
    }
}

/** `_BreathingScreenState._phases`: in, hold, out, hold; four seconds each. */
private val breathingPhases = listOf("breatheIn" to true, "hold" to true, "breatheOut" to false, "hold" to false)
private const val PHASE_MILLIS = 4_000

/**
 * `BreathingScreen`: a circle that grows while you breathe in and shrinks while you breathe
 * out. TalkBack announces each phase. With animations off the circle changes size at once.
 */
@Composable
fun BreathingScreen() {
    val strings = LocalStrings.current
    val navigator = LocalNavigator.current
    fun t(key: String) = strings.string("emergencyToolkitText", "key" to key)
    var index by rememberSaveable { mutableIntStateOf(0) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(PHASE_MILLIS.toLong())
            index = (index + 1) % breathingPhases.size
        }
    }
    val (key, big) = breathingPhases[index]
    val label = t(key)
    val motion = !reduceMotion()

    androidx.compose.material3.Scaffold(containerColor = MaterialTheme.colorScheme.background) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            Row(Modifier.padding(start = 8.dp, top = 8.dp, end = 20.dp), verticalAlignment = Alignment.CenterVertically) {
                androidx.compose.material3.IconButton(onClick = navigator::back) {
                    Icon(painterResource(R.drawable.ic_back), contentDescription = strings.string("backAction"))
                }
                Text(
                    t("breathe"),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.semantics { heading() },
                )
            }
            BoxWithConstraints(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                val limit = minOf(maxWidth, maxHeight) * 0.65f
                fun fit(requested: androidx.compose.ui.unit.Dp) = requested.coerceIn(96.dp, maxOf(96.dp, limit))
                val target = fit(if (big) 240.dp else 130.dp)
                val size by animateDpAsState(
                    target,
                    animationSpec = if (motion) tween(PHASE_MILLIS, easing = FastOutSlowInEasing) else snap(),
                    label = "breath",
                )
                Column(
                    Modifier.verticalScroll(rememberScrollState()).padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    // The space of the largest circle, so the hint below stays put.
                    Box(Modifier.size(fit(240.dp)), contentAlignment = Alignment.Center) {
                        Box(
                            Modifier.size(size)
                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.16f), CircleShape)
                                .border(2.dp, MaterialTheme.colorScheme.primary, CircleShape)
                                .semantics {
                                    contentDescription = label
                                    liveRegion = LiveRegionMode.Polite
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                label,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(8.dp).clearAndSetSemantics {},
                            )
                        }
                    }
                    Spacer(Modifier.height(40.dp))
                    Text(
                        t("breathingHint"),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }
    }
}
