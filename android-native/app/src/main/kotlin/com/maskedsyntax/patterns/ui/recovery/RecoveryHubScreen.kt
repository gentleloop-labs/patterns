package com.maskedsyntax.patterns.ui.recovery

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.Hyphens
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.maskedsyntax.patterns.AppContainer
import com.maskedsyntax.patterns.R
import com.maskedsyntax.patterns.data.analytics.ProEntryPoint
import com.maskedsyntax.patterns.ui.LocalStrings
import com.maskedsyntax.patterns.ui.components.ContourArt
import com.maskedsyntax.patterns.ui.components.showPaywall
import com.maskedsyntax.patterns.ui.l10n
import com.maskedsyntax.patterns.ui.nav.LocalNavigator
import com.maskedsyntax.patterns.ui.nav.Route
import com.maskedsyntax.patterns.ui.theme.Keylines
import com.maskedsyntax.patterns.ui.theme.screenMargin
import com.maskedsyntax.patterns.ui.components.TabTitle
import com.maskedsyntax.patterns.ui.components.CollapsedTabBar
import com.maskedsyntax.patterns.ui.components.titleScrolledAway
import dev.chrisbanes.haze.rememberHazeState
import dev.chrisbanes.haze.hazeSource
import com.maskedsyntax.patterns.ui.components.StaggerColumn
import com.maskedsyntax.patterns.ui.theme.rememberFirstShow
import androidx.compose.foundation.interaction.MutableInteractionSource
import com.maskedsyntax.patterns.ui.theme.pressScale
import androidx.compose.material3.ripple

/** `_Stage`: the ERP journey stages the tools are grouped into, in the order a user goes. */
private enum class Stage(val id: String) { Assess("assess"), Plan("plan"), Practice("practice"), Review("review") }

/**
 * `_RecoveryDestination` with `_RecoveryTool`: each tool, its stage, whether it needs Pro
 * (and the paywall source if so), and where it opens. [id] is the ARB select key.
 */
private enum class Tool(
    val id: String,
    @param:DrawableRes val icon: Int,
    val stage: Stage,
    val route: Route,
    val proSource: ProEntryPoint? = null,
) {
    // Assess: see where you are.
    YbocsSelfCheck("ybocsSelfCheck", R.drawable.ic_clipboard, Stage.Assess, Route.SelfCheck),
    RecoveryMetrics("recoveryMetrics", R.drawable.ic_chart, Stage.Assess, Route.RecoveryMetrics, ProEntryPoint.RecoveryMetrics),

    // Plan: set up your practice.
    ExposureHierarchy("exposureHierarchy", R.drawable.ic_flag, Stage.Plan, Route.ExposureHierarchy, ProEntryPoint.ExposureHierarchy),
    ExposureMaterials("exposureMaterials", R.drawable.ic_folder, Stage.Plan, Route.ExposureMaterials(), ProEntryPoint.ExposureMaterials),
    StructuredPrograms("structuredPrograms", R.drawable.ic_calendar, Stage.Plan, Route.StructuredPrograms, ProEntryPoint.StructuredPrograms),
    ActionPlanner("actionPlanner", R.drawable.ic_list, Stage.Plan, Route.ActionPlanner, ProEntryPoint.ActionPlanner),
    ImplementationIntentions(
        "implementationIntentions", R.drawable.ic_bulb, Stage.Plan, Route.ImplementationIntentions,
        ProEntryPoint.ImplementationIntentions,
    ),

    // Practise: do the reps.
    GuidedErp("guidedErp", R.drawable.ic_practice, Stage.Practice, Route.ErpExercises),
    CompulsionDelay("compulsionDelay", R.drawable.ic_hourglass, Stage.Practice, Route.CompulsionDelay),
    UrgeSurfing("urgeSurfing", R.drawable.ic_waves, Stage.Practice, Route.UrgeSurf, ProEntryPoint.UrgeSurfing),
    ResponsePrevention("responsePrevention", R.drawable.ic_shield, Stage.Practice, Route.ResponsePrevention, ProEntryPoint.ResponsePrevention),
    UncertaintyTraining("uncertaintyTraining", R.drawable.ic_help, Stage.Practice, Route.UncertaintyTraining, ProEntryPoint.UncertaintyTraining),

    // Review: reflect and learn.
    BehavioralExperiments(
        "behavioralExperiments", R.drawable.ic_flask, Stage.Review, Route.BehavioralExperiments,
        ProEntryPoint.BehavioralExperiments,
    ),
    ReflectionJournal("reflectionJournal", R.drawable.ic_book, Stage.Review, Route.ExposureReflection, ProEntryPoint.ReflectionJournal),

    // Only in the support card.
    EmergencyToolkit("emergencyToolkit", R.drawable.ic_heart, Stage.Practice, Route.EmergencyToolkit),
    CopingLibrary("copingLibrary", R.drawable.ic_leaf, Stage.Practice, Route.CopingLibrary),
}

/** `_sosTools`: one tap from the top of the tab in a hard moment. All free. */
private val supportTools = listOf(Tool.EmergencyToolkit, Tool.CopingLibrary, Tool.CompulsionDelay)

private fun Tool.inLibrary() = this != Tool.EmergencyToolkit && this != Tool.CopingLibrary

/**
 * `RecoveryHubScreen` (`lib/mobile/screens/recovery_hub_screen.dart`): the Practice tab.
 * The support tools for a hard moment come first, then every tool grouped by ERP stage,
 * with Pro tools marked. The layout is the concept's; the content and order are Flutter's.
 */
@Composable
fun RecoveryHubScreen(container: AppContainer, modifier: Modifier = Modifier) {
    val navigator = LocalNavigator.current
    // Read on each pass: the Pro purchase changes it elsewhere.
    val pro = container.proUnlocked

    fun open(tool: Tool) {
        val source = tool.proSource
        if (source != null && !pro) {
            showPaywall(container, navigator, source)
            return
        }
        if (tool == Tool.GuidedErp) container.events.logErpOpened()
        navigator.open(tool.route)
    }

    val scroll = rememberScrollState()
    val haze = rememberHazeState()
    BoxWithConstraints(modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        val twoColumns = maxWidth >= 840.dp
        StaggerColumn(
            play = rememberFirstShow("practice"),
            modifier = Modifier.widthIn(max = if (twoColumns) 1040.dp else 640.dp).fillMaxWidth()
                .hazeSource(haze)
                .verticalScroll(scroll)
                .padding(start = screenMargin(), end = screenMargin(), bottom = 32.dp),
        ) {
            TabTitle(l10n("recoveryTitle"))
            Spacer(Modifier.height(8.dp))
            Text(l10n("recoverySubtitle"), style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(24.dp))
            SupportCard(onOpen = ::open)
            val stages = Stage.entries
            if (twoColumns) {
                Row(horizontalArrangement = Arrangement.spacedBy(32.dp)) {
                    Column(Modifier.weight(1f)) { for (stage in stages.take(2)) StageSection(stage, pro, ::open) }
                    Column(Modifier.weight(1f)) { for (stage in stages.drop(2)) StageSection(stage, pro, ::open) }
                }
            } else {
                for (stage in stages) StageSection(stage, pro, ::open)
            }
        }
        CollapsedTabBar(visible = scroll.titleScrolledAway(), title = l10n("recoveryTitle"), haze = haze)
    }
}

/**
 * `_SosStrip` in the concept's support card, laid out like the iOS app: the first tool as a
 * full-width row, the other two side by side. Every tile puts its icon before its title, so a
 * title gets nearly half the card's width and whole words fit. With larger text all three
 * stack as full-width rows.
 */
@Composable
private fun SupportCard(onOpen: (Tool) -> Unit) {
    val stack = LocalDensity.current.fontScale > 1.15f
    Surface(
        color = MaterialTheme.colorScheme.secondaryContainer,
        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
        shape = MaterialTheme.shapes.extraLarge,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Box {
            if (!stack) {
                ContourArt(
                    color = MaterialTheme.colorScheme.secondary.copy(alpha = 0.6f),
                    modifier = Modifier.align(Alignment.TopEnd).padding(top = Keylines.Card, end = Keylines.Card).size(width = 80.dp, height = 56.dp),
                )
            }
            Column(Modifier.padding(Keylines.Card), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    l10n("recoveryImmediateHelpTitle"),
                    style = MaterialTheme.typography.headlineSmall,
                    // As tall as the contour art, so the tiles start below it.
                    modifier = Modifier.heightIn(min = if (stack) 0.dp else 56.dp).padding(end = if (stack) 0.dp else 96.dp, bottom = 8.dp).semantics { heading() },
                )
                SupportTile(supportTools.first(), Modifier.fillMaxWidth()) { onOpen(supportTools.first()) }
                val rest = supportTools.drop(1)
                if (stack) {
                    for (tool in rest) SupportTile(tool, Modifier.fillMaxWidth()) { onOpen(tool) }
                } else {
                    Row(Modifier.height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        for (tool in rest) SupportTile(tool, Modifier.weight(1f).fillMaxHeight()) { onOpen(tool) }
                    }
                }
            }
        }
    }
}

@Composable
private fun SupportTile(tool: Tool, modifier: Modifier, onClick: () -> Unit) {
    val strings = LocalStrings.current
    val title = strings.string("recoveryToolTitle", "tool" to tool.id)
    val press = remember { MutableInteractionSource() }
    Surface(
        color = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface,
        shape = MaterialTheme.shapes.large,
        modifier = modifier.heightIn(min = 56.dp).pressScale(press),
    ) {
        Row(
            Modifier.clickable(
                interactionSource = press,
                indication = ripple(),
                role = Role.Button,
                onClickLabel = strings.string("recoveryOpenToolHint", "title" to title),
                onClick = onClick,
            ).padding(horizontal = Keylines.Card, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(painterResource(tool.icon), contentDescription = null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(22.dp))
            Spacer(Modifier.width(12.dp))
            // Whole words wrap to the next line; only a word longer than the whole line
            // (a long German compound) breaks, and then at a syllable with a hyphen.
            Text(
                title,
                style = MaterialTheme.typography.titleSmall.copy(hyphens = Hyphens.Auto, lineBreak = LineBreak.Paragraph),
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

/** `_ToolSection` with `_ToolList`: a stage's heading, what it is for, and its tools. */
@Composable
private fun StageSection(stage: Stage, pro: Boolean, onOpen: (Tool) -> Unit) {
    val strings = LocalStrings.current
    Text(
        strings.string("recoveryStageTitle", "stage" to stage.id),
        style = MaterialTheme.typography.titleLarge,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(top = 32.dp).semantics { heading() },
    )
    Spacer(Modifier.height(2.dp))
    Text(
        strings.string("recoveryStageSubtitle", "stage" to stage.id),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Spacer(Modifier.height(8.dp))
    val tools = remember(stage) { Tool.entries.filter { it.stage == stage && it.inLibrary() } }
    tools.forEachIndexed { index, tool ->
        if (index != 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        ToolRow(tool, locked = tool.proSource != null && !pro) { onOpen(tool) }
    }
}

/** `_ToolRow`: the concept's list row, with Flutter's lock line for Pro tools. */
@Composable
private fun ToolRow(tool: Tool, locked: Boolean, onClick: () -> Unit) {
    val strings = LocalStrings.current
    val title = strings.string("recoveryToolTitle", "tool" to tool.id)
    val lockedHint = strings.string("recoveryLockedToolHint", "title" to title)
    // Assessing and reviewing in gold, planning and practising in green, as in the concept.
    val gold = tool.stage == Stage.Assess || tool.stage == Stage.Review
    val (tileColor, tint) = if (gold) {
        MaterialTheme.colorScheme.primaryContainer to MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.secondaryContainer to MaterialTheme.colorScheme.secondary
    }
    Row(
        Modifier.fillMaxWidth().heightIn(min = 72.dp)
            .clickable(
                role = Role.Button,
                onClickLabel = strings.string("recoveryOpenToolHint", "title" to title),
                onClick = onClick,
            )
            .semantics(mergeDescendants = true) { if (locked) stateDescription = lockedHint }
            .padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconTile(tool.icon, tileColor, tint)
        Spacer(Modifier.width(16.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            Text(
                strings.string("recoveryToolSubtitle", "tool" to tool.id),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (locked) {
                Row(Modifier.padding(top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        painterResource(R.drawable.ic_lock), contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(14.dp),
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        l10n("recoveryProBadge"),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
        Icon(
            painterResource(R.drawable.ic_chevron_right), contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(start = 8.dp).size(20.dp),
        )
    }
}

@Composable
private fun IconTile(@DrawableRes icon: Int, background: Color, tint: Color) {
    Box(Modifier.size(52.dp).background(background, RoundedCornerShape(16.dp)), contentAlignment = Alignment.Center) {
        Icon(painterResource(icon), contentDescription = null, tint = tint, modifier = Modifier.size(24.dp))
    }
}
