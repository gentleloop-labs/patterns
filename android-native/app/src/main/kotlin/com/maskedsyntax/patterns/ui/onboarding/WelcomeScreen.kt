package com.maskedsyntax.patterns.ui.onboarding

import androidx.activity.compose.BackHandler
import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.maskedsyntax.patterns.AppContainer
import com.maskedsyntax.patterns.R
import com.maskedsyntax.patterns.data.prefs.FirstRunPath
import com.maskedsyntax.patterns.ui.l10n
import com.maskedsyntax.patterns.ui.theme.reduceMotion
import androidx.compose.foundation.interaction.MutableInteractionSource
import com.maskedsyntax.patterns.ui.theme.pressScale
import androidx.compose.runtime.remember

/**
 * "Need immediate access to tools?": the activity-first start, "What would help right now?",
 * unchanged from the first first-run design. Each choice opens one small activity; there is no
 * paywall on this path. Back returns to the welcome.
 */
@Composable
fun ImmediateAccessScreen(onBack: () -> Unit, onChoose: (FirstRunPath) -> Unit) {
    BackHandler(onBack = onBack)
    Column(Modifier.fillMaxSize().safeDrawingPadding()) {
        ChoicesPage(onBack = onBack, onChoose = onChoose)
    }
}

/** The safety line under both pages. Inside the scroll, so large text can't crowd it. */
@Composable
private fun Footnote() {
    Text(
        l10n("onboardingSafetyFootnote"),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
    )
}

/**
 * A column that fills the screen when its content fits (so `weight` spacers push the
 * buttons down) and scrolls when it doesn't (large text, landscape).
 */
@Composable
internal fun FillOrScrollColumn(
    modifier: Modifier = Modifier,
    horizontalPadding: Dp = 0.dp,
    horizontalAlignment: Alignment.Horizontal = Alignment.Start,
    content: @Composable ColumnScope.() -> Unit,
) {
    BoxWithConstraints(modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        val viewport = maxHeight
        Column(
            Modifier
                .widthIn(max = ContentMaxWidth)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                // With a minimum height, Column gives `weight` children the space left over
                // when the content fits, and nothing when it scrolls.
                .heightIn(min = viewport)
                .padding(horizontal = horizontalPadding),
            horizontalAlignment = horizontalAlignment,
            content = content,
        )
    }
}

/** Onboarding and similar single-column screens stay readable on tablets. */
internal val ContentMaxWidth = 560.dp

private data class Choice(val path: FirstRunPath, @DrawableRes val icon: Int, val title: String, val subtitle: String)

@Composable
private fun choices() = listOf(
    Choice(FirstRunPath.Urge, R.drawable.ic_hourglass, l10n("onboardingUrgeTitle"), l10n("onboardingUrgeSubtitle")),
    Choice(FirstRunPath.Journal, R.drawable.ic_edit, l10n("onboardingJournalTitle"), l10n("onboardingJournalSubtitle")),
    Choice(FirstRunPath.Erp, R.drawable.ic_leaf, l10n("onboardingErpTitle"), l10n("onboardingErpSubtitle")),
    Choice(FirstRunPath.SelfCheck, R.drawable.ic_clipboard, l10n("onboardingSelfCheckTitle"), l10n("onboardingSelfCheckSubtitle")),
    Choice(FirstRunPath.Explore, R.drawable.ic_compass, l10n("onboardingExploreTitle"), l10n("onboardingExploreSubtitle")),
)

@Composable
private fun ChoicesPage(onBack: () -> Unit, onChoose: (FirstRunPath) -> Unit) {
    val colors = MaterialTheme.colorScheme
    FillOrScrollColumn(horizontalPadding = 16.dp) {
        IconButton(onClick = onBack, modifier = Modifier.padding(top = 8.dp)) {
            Icon(painterResource(R.drawable.ic_back), contentDescription = l10n("backAction"))
        }
        Column(Modifier.padding(horizontal = 8.dp)) {
            Text(
                l10n("onboardingQuestion"),
                style = MaterialTheme.typography.headlineLarge,
                color = colors.onSurface,
                modifier = Modifier.padding(top = 12.dp).semantics { heading() },
            )
            Text(
                l10n("onboardingPickOne"),
                style = MaterialTheme.typography.bodyLarge,
                color = colors.onSurfaceVariant,
                modifier = Modifier.padding(top = 8.dp, bottom = 20.dp),
            )
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                for (choice in choices()) ChoiceCard(choice) { onChoose(choice.path) }
            }
        }
        Spacer(Modifier.weight(1f).heightIn(min = 16.dp))
        Box(Modifier.padding(horizontal = 8.dp)) { Footnote() }
    }
}

@Composable
private fun ChoiceCard(choice: Choice, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val press = remember { MutableInteractionSource() }
    Card(
        onClick = onClick,
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = colors.surfaceContainerLow),
        interactionSource = press,
        modifier = Modifier.fillMaxWidth().pressScale(press),
    ) {
        Row(
            Modifier.padding(horizontal = 16.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Box(
                Modifier.size(44.dp).clip(CircleShape).background(colors.primaryContainer),
                contentAlignment = Alignment.Center,
            ) {
                Icon(painterResource(choice.icon), contentDescription = null, tint = colors.onPrimaryContainer, modifier = Modifier.size(22.dp))
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(choice.title, style = MaterialTheme.typography.titleMedium, color = colors.onSurface)
                Text(choice.subtitle, style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
            }
            Icon(
                painterResource(R.drawable.ic_chevron_right),
                contentDescription = null,
                tint = colors.onSurfaceVariant,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}
