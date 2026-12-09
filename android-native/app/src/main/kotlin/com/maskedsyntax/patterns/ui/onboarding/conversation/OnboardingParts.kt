package com.maskedsyntax.patterns.ui.onboarding.conversation

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.maskedsyntax.patterns.R
import com.maskedsyntax.patterns.data.analytics.ProEntryPoint
import com.maskedsyntax.patterns.data.onboarding.OnboardingPose
import com.maskedsyntax.patterns.data.onboarding.PatternsTool
import com.maskedsyntax.patterns.ui.components.DoodlePose
import com.maskedsyntax.patterns.ui.l10n
import com.maskedsyntax.patterns.ui.nav.Route
import com.maskedsyntax.patterns.ui.onboarding.ContentMaxWidth
import com.maskedsyntax.patterns.ui.onboarding.FillOrScrollColumn
import com.maskedsyntax.patterns.ui.theme.reduceMotion
import java.time.LocalDate
import com.maskedsyntax.patterns.ui.theme.screenMargin
import androidx.compose.foundation.interaction.MutableInteractionSource
import com.maskedsyntax.patterns.ui.theme.pressScale
import androidx.compose.runtime.remember
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import com.maskedsyntax.patterns.ui.theme.Durations

/** Shorthands for the onboarding select messages. */
@Composable internal fun ot(key: String) = l10n("onboardingText", "key" to key)
@Composable internal fun oq(key: String) = l10n("onboardingQuestionText", "key" to key)
@Composable internal fun oo(key: String) = l10n("onboardingOptionText", "key" to key)
@Composable internal fun orr(key: String) = l10n("onboardingResponseText", "key" to key)
@Composable internal fun op(key: String) = l10n("onboardingPreviewText", "key" to key)

internal val OnboardingPose.doodle: DoodlePose
    get() = when (this) {
        OnboardingPose.Wave -> DoodlePose.Wave
        OnboardingPose.Neutral -> DoodlePose.Neutral
        OnboardingPose.Think -> DoodlePose.Think
        OnboardingPose.Rest -> DoodlePose.Rest
        OnboardingPose.Heart -> DoodlePose.Heart
        OnboardingPose.Journal -> DoodlePose.Journal
        OnboardingPose.Walk -> DoodlePose.Walk
    }

/** The icon each tool uses in the Practice tab and the tab bar. */
@get:DrawableRes
internal val PatternsTool.icon: Int
    get() = when (this) {
        PatternsTool.Journal -> R.drawable.ic_book
        PatternsTool.OcdTracker -> R.drawable.ic_track
        PatternsTool.CompulsionDelay -> R.drawable.ic_hourglass
        PatternsTool.GuidedErp -> R.drawable.ic_practice
        PatternsTool.YbocsSelfCheck -> R.drawable.ic_clipboard
        PatternsTool.CopingLibrary -> R.drawable.ic_leaf
        PatternsTool.EmergencyToolkit -> R.drawable.ic_heart
        PatternsTool.PracticeActivity -> R.drawable.ic_chart
        PatternsTool.ExposureHierarchy -> R.drawable.ic_flag
        PatternsTool.ExposureMaterials -> R.drawable.ic_folder
        PatternsTool.StructuredPrograms -> R.drawable.ic_calendar
        PatternsTool.ActionPlanner -> R.drawable.ic_list
        PatternsTool.ImplementationIntentions -> R.drawable.ic_bulb
        PatternsTool.UrgeSurfing -> R.drawable.ic_waves
        PatternsTool.ResponsePrevention -> R.drawable.ic_shield
        PatternsTool.UncertaintyTraining -> R.drawable.ic_help
        PatternsTool.BehavioralExperiments -> R.drawable.ic_flask
        PatternsTool.ReflectionJournal -> R.drawable.ic_book
    }

/** Where a tool opens. The Journal opens today's entry; the tracker a new event. */
fun PatternsTool.route(): Route = when (this) {
    PatternsTool.Journal -> Route.JournalEditor(LocalDate.now().toString())
    PatternsTool.OcdTracker -> Route.OcdEvent()
    PatternsTool.CompulsionDelay -> Route.CompulsionDelay
    PatternsTool.GuidedErp -> Route.ErpExercises
    PatternsTool.YbocsSelfCheck -> Route.SelfCheck
    PatternsTool.CopingLibrary -> Route.CopingLibrary
    PatternsTool.EmergencyToolkit -> Route.EmergencyToolkit
    PatternsTool.PracticeActivity -> Route.RecoveryMetrics
    PatternsTool.ExposureHierarchy -> Route.ExposureHierarchy
    PatternsTool.ExposureMaterials -> Route.ExposureMaterials()
    PatternsTool.StructuredPrograms -> Route.StructuredPrograms
    PatternsTool.ActionPlanner -> Route.ActionPlanner
    PatternsTool.ImplementationIntentions -> Route.ImplementationIntentions
    PatternsTool.UrgeSurfing -> Route.UrgeSurf
    PatternsTool.ResponsePrevention -> Route.ResponsePrevention
    PatternsTool.UncertaintyTraining -> Route.UncertaintyTraining
    PatternsTool.BehavioralExperiments -> Route.BehavioralExperiments
    PatternsTool.ReflectionJournal -> Route.ExposureReflection
}

/** The paywall source for a locked Pro tool, as in the Practice tab. */
val PatternsTool.proSource: ProEntryPoint?
    get() = when (this) {
        PatternsTool.PracticeActivity -> ProEntryPoint.RecoveryMetrics
        PatternsTool.ExposureHierarchy -> ProEntryPoint.ExposureHierarchy
        PatternsTool.ExposureMaterials -> ProEntryPoint.ExposureMaterials
        PatternsTool.StructuredPrograms -> ProEntryPoint.StructuredPrograms
        PatternsTool.ActionPlanner -> ProEntryPoint.ActionPlanner
        PatternsTool.ImplementationIntentions -> ProEntryPoint.ImplementationIntentions
        PatternsTool.UrgeSurfing -> ProEntryPoint.UrgeSurfing
        PatternsTool.ResponsePrevention -> ProEntryPoint.ResponsePrevention
        PatternsTool.UncertaintyTraining -> ProEntryPoint.UncertaintyTraining
        PatternsTool.BehavioralExperiments -> ProEntryPoint.BehavioralExperiments
        PatternsTool.ReflectionJournal -> ProEntryPoint.ReflectionJournal
        else -> null
    }

/** The tool's name as the app shows it. */
@Composable
internal fun toolName(tool: PatternsTool): String = when (tool) {
    PatternsTool.Journal, PatternsTool.OcdTracker -> l10n("onboardingToolName", "tool" to tool.id)
    else -> l10n("recoveryToolTitle", "tool" to tool.id)
}

/** A one-line description of the tool. */
@Composable
internal fun toolLine(tool: PatternsTool): String = when (tool) {
    PatternsTool.Journal -> ot("journalLine")
    PatternsTool.OcdTracker -> ot("trackerLine")
    else -> l10n("recoveryToolSubtitle", "tool" to tool.id)
}

/** "Free" or "Pro", a small label; Pro in gold. */
@Composable
internal fun AccessTag(pro: Boolean, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    Box(
        modifier
            .clip(RoundedCornerShape(50))
            .background(if (pro) colors.primaryContainer else colors.surfaceContainerHighest)
            .padding(horizontal = 8.dp, vertical = 2.dp),
    ) {
        Text(
            ot(if (pro) "proTag" else "freeTag"),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = if (pro) colors.onPrimaryContainer else colors.onSurfaceVariant,
        )
    }
}

/** A round icon in pale gold, as on the first-run choice cards. */
@Composable
internal fun IconBadge(@DrawableRes icon: Int, size: Int = 44) {
    val colors = MaterialTheme.colorScheme
    Box(Modifier.size(size.dp).clip(CircleShape).background(colors.primaryContainer), contentAlignment = Alignment.Center) {
        Icon(painterResource(icon), contentDescription = null, tint = colors.onPrimaryContainer, modifier = Modifier.size((size / 2).dp))
    }
}

/**
 * The bar at the top of every onboarding screen after the welcome: Back, the step progress, and
 * "Skip the questions" while there are questions to skip.
 */
@Composable
internal fun OnboardingTopBar(step: Int, total: Int, onBack: (() -> Unit)?, onSkipAll: (() -> Unit)?) {
    val colors = MaterialTheme.colorScheme
    val label = l10n("onboardingStepProgress", "current" to step, "total" to total)
    Column(Modifier.widthIn(max = ContentMaxWidth).fillMaxWidth().padding(top = 4.dp)) {
        Row(Modifier.fillMaxWidth().heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
            if (onBack != null) {
                IconButton(onClick = onBack) { Icon(painterResource(R.drawable.ic_back), contentDescription = l10n("backAction")) }
            } else {
                Spacer(Modifier.size(48.dp))
            }
            Spacer(Modifier.weight(1f))
            if (onSkipAll != null) {
                TextButton(onClick = onSkipAll) { Text(ot("skipQuestions"), fontWeight = FontWeight.SemiBold) }
            }
        }
        val motion = !reduceMotion()
        val fraction by animateFloatAsState(step.toFloat() / total, if (motion) tween(320) else tween(0), label = "progress")
        Box(
            Modifier
                .padding(horizontal = screenMargin())
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(50))
                .background(colors.surfaceContainerHighest)
                .clearAndSetSemantics {
                    contentDescription = label
                    progressBarRangeInfo = ProgressBarRangeInfo(step.toFloat(), 0f..total.toFloat(), total)
                },
        ) {
            Box(Modifier.fillMaxWidth(fraction).height(6.dp).clip(RoundedCornerShape(50)).background(colors.primary))
        }
    }
}

/**
 * The layout of onboarding pages, within the readable width used on tablets. With [actions],
 * the content scrolls above buttons pinned to the bottom, so Continue never scrolls out of
 * sight; on short screens (landscape, very large text) the buttons follow the content instead,
 * so they can't crowd it out. Without [actions] the page is one scrolling column.
 */
@Composable
internal fun OnboardingPage(
    modifier: Modifier = Modifier,
    actions: (@Composable ColumnScope.() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    if (actions == null) {
        FillOrScrollColumn(modifier, horizontalPadding = 24.dp, content = content)
        return
    }
    BoxWithConstraints(modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        if (maxHeight >= 520.dp) {
            Column(Modifier.widthIn(max = ContentMaxWidth).fillMaxWidth().fillMaxHeight()) {
                Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = screenMargin())) {
                    content()
                    Spacer(Modifier.size(16.dp))
                }
                Column(Modifier.fillMaxWidth().padding(start = screenMargin(), end = screenMargin(), top = 8.dp, bottom = 12.dp), content = actions)
            }
        } else {
            FillOrScrollColumn(horizontalPadding = 24.dp) {
                content()
                Spacer(Modifier.weight(1f).heightIn(min = 24.dp))
                actions()
                Spacer(Modifier.size(12.dp))
            }
        }
    }
}

@Composable
internal fun PageTitle(text: String, modifier: Modifier = Modifier) {
    Text(
        text,
        style = MaterialTheme.typography.headlineMedium,
        color = MaterialTheme.colorScheme.onSurface,
        modifier = modifier.semantics { heading() },
    )
}

@Composable
internal fun PageBody(text: String, modifier: Modifier = Modifier) {
    Text(
        text,
        style = MaterialTheme.typography.bodyLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier,
    )
}

@Composable
internal fun PrimaryAction(text: String, enabled: Boolean = true, onClick: () -> Unit) {
    Button(onClick = onClick, enabled = enabled, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
        Text(text, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
internal fun SecondaryAction(text: String, onClick: () -> Unit) {
    TextButton(onClick = onClick, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
        Text(text, fontWeight = FontWeight.SemiBold)
    }
}

/**
 * One answer. Single-choice answers read as radio buttons and multi-choice ones as checkboxes
 * to TalkBack; the selected card gets a gold outline and a check.
 */
@Composable
internal fun OptionCard(
    title: String,
    selected: Boolean,
    multi: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    detail: String? = null,
    @DrawableRes icon: Int? = null,
    trailing: (@Composable () -> Unit)? = null,
) {
    val colors = MaterialTheme.colorScheme
    val press = remember { MutableInteractionSource() }
    val haptics = LocalHapticFeedback.current
    // Choosing an option eases its fill and outline in, with a light tick.
    val fill by animateColorAsState(
        if (selected) colors.primaryContainer.copy(alpha = 0.55f) else colors.surfaceContainerLow,
        tween(Durations.Short),
        label = "optionFill",
    )
    val outline by animateColorAsState(if (selected) colors.primary else Color.Transparent, tween(Durations.Short), label = "optionOutline")
    val outlineWidth by animateDpAsState(if (selected) 2.dp else 1.dp, tween(Durations.Short), label = "optionWidth")
    Card(
        onClick = {
            haptics.performHapticFeedback(
                when {
                    !multi -> HapticFeedbackType.SegmentTick
                    selected -> HapticFeedbackType.ToggleOff
                    else -> HapticFeedbackType.ToggleOn
                },
            )
            onClick()
        },
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = fill),
        border = BorderStroke(outlineWidth, outline),
        interactionSource = press,
        modifier = modifier.fillMaxWidth().pressScale(press).semantics {
            role = if (multi) Role.Checkbox else Role.RadioButton
            this.selected = selected
        },
    ) {
        val texts: @Composable (Modifier) -> Unit = { m ->
            Column(m, verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(title, style = MaterialTheme.typography.titleMedium, color = colors.onSurface)
                if (detail != null) Text(detail, style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
            }
        }
        // At large text sizes the icon, labels and mark take a row of their own above the
        // words, so the words keep the card's full width.
        if (LocalDensity.current.fontScale > 1.3f && (icon != null || trailing != null)) {
            Column(Modifier.padding(horizontal = 16.dp, vertical = 14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (icon != null) IconBadge(icon, size = 40)
                    Spacer(Modifier.weight(1f))
                    trailing?.invoke()
                    SelectionMark(selected, multi)
                }
                texts(Modifier.fillMaxWidth())
            }
        } else {
            Row(
                Modifier.padding(horizontal = 16.dp, vertical = 14.dp).heightIn(min = 28.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                if (icon != null) IconBadge(icon, size = 40)
                texts(Modifier.weight(1f))
                trailing?.invoke()
                SelectionMark(selected, multi)
            }
        }
    }
}

@Composable
private fun SelectionMark(selected: Boolean, multi: Boolean) {
    val colors = MaterialTheme.colorScheme
    val shape = if (multi) RoundedCornerShape(6.dp) else CircleShape
    Box(
        Modifier
            .size(22.dp)
            .clip(shape)
            .then(if (selected) Modifier.background(colors.primary) else Modifier.border(1.5.dp, colors.outline, shape)),
        contentAlignment = Alignment.Center,
    ) {
        if (selected) {
            Icon(painterResource(R.drawable.ic_check), contentDescription = null, tint = colors.onPrimary, modifier = Modifier.size(16.dp))
        }
    }
}
