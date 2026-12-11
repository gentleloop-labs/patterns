package com.maskedsyntax.patterns.ui.pro

import androidx.compose.ui.draw.clipToBounds
import androidx.compose.material3.ExperimentalMaterial3Api
import com.maskedsyntax.patterns.ui.components.ContourArt
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.background
import androidx.annotation.DrawableRes
import com.maskedsyntax.patterns.ui.onboarding.conversation.icon
import com.maskedsyntax.patterns.ui.onboarding.conversation.IconBadge
import androidx.compose.material3.HorizontalDivider
import com.maskedsyntax.patterns.ui.onboarding.conversation.toolLine
import com.maskedsyntax.patterns.ui.onboarding.conversation.toolName
import com.maskedsyntax.patterns.data.onboarding.PatternsTool
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.navigationBarsPadding
import com.maskedsyntax.patterns.ui.components.DoodleMascot
import com.maskedsyntax.patterns.ui.components.DoodlePose
import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.maskedsyntax.patterns.AppContainer
import com.maskedsyntax.patterns.R
import com.maskedsyntax.patterns.data.analytics.ProEntryPoint
import com.maskedsyntax.patterns.data.analytics.UsageContext
import com.maskedsyntax.patterns.platform.PriceLookup
import com.maskedsyntax.patterns.platform.PurchaseOutcome
import com.maskedsyntax.patterns.ui.l10n
import com.maskedsyntax.patterns.ui.onboarding.ContentMaxWidth
import kotlinx.coroutines.launch
import com.maskedsyntax.patterns.ui.theme.screenMargin

/** `ProEntryPoint.headline` and `benefits`: what the paywall says depends on where it opened. */
private fun ProEntryPoint.headlineKey(): String = when (this) {
    ProEntryPoint.TodayNextStep -> "proHeadlineTodayNextStep"
    ProEntryPoint.RecoveryMetrics -> "proHeadlineRecoveryMetrics"
    ProEntryPoint.ExposureHierarchy -> "proHeadlineExposureHierarchy"
    ProEntryPoint.ExposureMaterials -> "proHeadlineExposureMaterials"
    ProEntryPoint.StructuredPrograms -> "proHeadlineStructuredPrograms"
    ProEntryPoint.ActionPlanner -> "proHeadlineActionPlanner"
    ProEntryPoint.ImplementationIntentions -> "proHeadlineImplementationIntentions"
    ProEntryPoint.UrgeSurfing -> "proHeadlineUrgeSurfing"
    ProEntryPoint.ResponsePrevention -> "proHeadlineResponsePrevention"
    ProEntryPoint.UncertaintyTraining -> "proHeadlineUncertaintyTraining"
    ProEntryPoint.BehavioralExperiments -> "proHeadlineBehavioralExperiments"
    ProEntryPoint.ReflectionJournal -> "proHeadlineReflectionJournal"
    ProEntryPoint.Settings, ProEntryPoint.Onboarding -> "proHeadlineSettings"
}

private fun ProEntryPoint.benefitKeys(): List<String> = when (this) {
    ProEntryPoint.RecoveryMetrics -> listOf("proBenefitMetricsActivity", "proBenefitMetricsNonjudgmental", "proBenefitMetricsPatterns")
    ProEntryPoint.ExposureHierarchy, ProEntryPoint.ExposureMaterials ->
        listOf("proBenefitExposureLadder", "proBenefitExposureMaterials", "proBenefitExposureRepeatable")
    ProEntryPoint.StructuredPrograms -> listOf("proBenefitProgramsStructure", "proBenefitProgramsTasks", "proBenefitProgramsReview")
    ProEntryPoint.ActionPlanner, ProEntryPoint.ImplementationIntentions ->
        listOf("proBenefitPlanningAhead", "proBenefitPlanningIfThen", "proBenefitPlanningReturn")
    ProEntryPoint.UrgeSurfing, ProEntryPoint.ResponsePrevention, ProEntryPoint.UncertaintyTraining ->
        listOf("proBenefitInMomentTools", "proBenefitInMomentPrivacy", "proBenefitInMomentRepetition")
    ProEntryPoint.BehavioralExperiments, ProEntryPoint.ReflectionJournal ->
        listOf("proBenefitReflectionCompare", "proBenefitReflectionCapture", "proBenefitReflectionPatterns")
    ProEntryPoint.Settings, ProEntryPoint.TodayNextStep, ProEntryPoint.Onboarding ->
        listOf("proBenefitGeneralPlans", "proBenefitGeneralResponsePrevention", "proBenefitGeneralReview")
}

private sealed interface Product {
    data object Loading : Product
    data class Ready(val price: String) : Product
    data class Error(val key: String) : Product
}

/**
 * Flutter's `PaywallSheet` on mobile: the entry point's headline and benefits, "Already
 * bought Pro?" with Restore above the price, then the store's price. Closing is always one tap.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PaywallScreen(container: AppContainer, source: ProEntryPoint, onClose: () -> Unit) {
    val gateway = container.purchases
    val events = container.events
    val activity = LocalActivity.current
    val scope = rememberCoroutineScope()
    var product by remember { mutableStateOf<Product>(Product.Loading) }
    var attempt by remember { mutableIntStateOf(0) }
    var busy by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }
    // Kept across rotation so the confirmation isn't lost; null until a purchase lands.
    var unlocked by rememberSaveable { mutableStateOf<Boolean?>(null) }

    LaunchedEffect(attempt) {
        product = Product.Loading
        product = when (val found = gateway.lookUpPrice()) {
            is PriceLookup.Found -> Product.Ready(found.price).also { events.logProductLoadResult(UsageContext.Success) }
            PriceLookup.StoreUnavailable -> Product.Error("proPaywallPurchasesUnavailable").also { events.logProductLoadResult(UsageContext.Unavailable) }
            PriceLookup.ProductUnavailable -> Product.Error("proPaywallProductUnavailable").also { events.logProductLoadResult(UsageContext.Unavailable) }
            PriceLookup.Failed -> Product.Error("proPaywallProductLoadFailed").also { events.logProductLoadResult(UsageContext.Error) }
        }
    }

    val strings = com.maskedsyntax.patterns.ui.LocalStrings.current
    fun handle(outcome: PurchaseOutcome, restoring: Boolean) {
        busy = false
        when (outcome) {
            PurchaseOutcome.Purchased, PurchaseOutcome.Restored -> {
                val restored = restoring || outcome == PurchaseOutcome.Restored
                container.telemetry.log(if (restored) "paywall.restore" else "paywall.purchase")
                events.logSupporterPurchaseCompleted(restored = restored, source = source)
                unlocked = restored
            }
            PurchaseOutcome.Pending -> message = strings.string("onboardingPaywallText", "key" to "pending")
            // Dismissing Google Play's sheet leaves both buttons usable again, with no message.
            PurchaseOutcome.Canceled -> events.logPurchaseCanceled(source)
            PurchaseOutcome.NotFound -> {
                events.logRestoreNotFound(source)
                message = strings.string("proPaywallRestoreNotFound")
            }
            PurchaseOutcome.Failed -> {
                if (restoring) events.logRestoreFailed(source) else events.logPurchaseFailed(source)
                message = strings.string(if (restoring) "proPaywallRestoreFailed" else "proPaywallPurchaseFailed")
            }
        }
    }

    fun buy() {
        val host = activity ?: return
        busy = true
        message = null
        events.logSupporterPurchaseStarted(source)
        scope.launch { handle(gateway.purchase(host), restoring = false) }
    }

    fun restore() {
        busy = true
        message = null
        events.logRestoreStarted(source)
        scope.launch { handle(gateway.restore(), restoring = true) }
    }

    val colors = MaterialTheme.colorScheme
    var showAll by rememberSaveable { mutableStateOf(false) }
    Scaffold(
        containerColor = colors.background,
        // The gold band runs under the status bar; the bottom bar pads for the navigation bar.
        contentWindowInsets = WindowInsets(0),
        bottomBar = {
            Surface(color = colors.background, tonalElevation = 0.dp) {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = screenMargin(), vertical = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Column(Modifier.widthIn(max = ContentMaxWidth).fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                        message?.let {
                            Text(
                                it,
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.onSurface,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(bottom = 10.dp).semantics { liveRegion = LiveRegionMode.Polite },
                            )
                        }
                        when (val state = product) {
                            is Product.Error -> OutlinedButton(onClick = { attempt++ }, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)) {
                                Text(l10n("proPaywallTryAgainAction"))
                            }
                            else -> Button(
                                onClick = ::buy,
                                enabled = state is Product.Ready && !busy && activity != null,
                                modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                            ) {
                                when {
                                    busy -> CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp, color = colors.onPrimary)
                                    state is Product.Ready -> Text(l10n("proPaywallUnlockWithPrice", "price" to state.price))
                                    else -> Text(pw("loading"))
                                }
                            }
                        }
                        TextButton(onClick = ::restore, enabled = !busy, modifier = Modifier.heightIn(min = 48.dp)) {
                            Text(pw("restore"))
                        }
                    }
                }
            }
        },
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState())) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .background(colors.primaryContainer.copy(alpha = 0.6f))
                    .statusBarsPadding()
                    .height(188.dp)
                    .clipToBounds(),
            ) {
                ContourArt(
                    colors.primary.copy(alpha = 0.16f),
                    Modifier.align(Alignment.Center).offset(x = 96.dp, y = 8.dp).size(240.dp),
                )
                IconButton(onClick = onClose, modifier = Modifier.align(Alignment.TopStart).padding(start = 4.dp, top = 4.dp)) {
                    Icon(painterResource(R.drawable.ic_close), contentDescription = l10n("closeAction"))
                }
                DoodleMascot(DoodlePose.Heart, 96.dp, Modifier.align(Alignment.BottomCenter).padding(bottom = 18.dp))
            }
            Column(
                Modifier
                    .align(Alignment.CenterHorizontally)
                    .widthIn(max = ContentMaxWidth)
                    .fillMaxWidth()
                    .padding(horizontal = screenMargin())
                    .padding(top = 24.dp, bottom = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    tl("headline"),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = colors.onSurface,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.semantics { heading() },
                )
                Spacer(Modifier.size(6.dp))
                PriceLine(product)
                Spacer(Modifier.size(28.dp))
                TimelineStep(R.drawable.ic_sparkle, tl("todayTitle"), tl("todayBody"), last = false)
                TimelineStep(R.drawable.ic_calendar, tl("laterTitle"), tl("laterBody"), last = false)
                TimelineStep(R.drawable.ic_replay, tl("phoneTitle"), tl("phoneBody"), last = true)
                Spacer(Modifier.size(12.dp))
                TextButton(onClick = { showAll = true }, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text(tl("seeAll"))
                    Spacer(Modifier.size(4.dp))
                    Icon(painterResource(R.drawable.ic_chevron_right), null, modifier = Modifier.size(18.dp))
                }
            }
        }
    }

    if (showAll) {
        ModalBottomSheet(
            onDismissRequest = { showAll = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = colors.background,
        ) {
            Column(
                Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = screenMargin())
                    .padding(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp),
            ) {
                Text(
                    pw("everything"),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = colors.onSurface,
                    modifier = Modifier.semantics { heading() },
                )
                for ((stage, stageTools) in ProStages) ProStageCard(stage, stageTools)
                Text(pw("freeStaysFree"), style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
            }
        }
    }

    unlocked?.let { restored ->
        AlertDialog(
            onDismissRequest = onClose,
            icon = { Icon(painterResource(R.drawable.ic_sparkle), null, tint = colors.primary) },
            title = { Text(l10n(if (restored) "proPaywallWelcomeBack" else "proPaywallAllSet")) },
            text = { Text(l10n(if (restored) "proPaywallRestoredBody" else "proPaywallUnlockedBody")) },
            confirmButton = { TextButton(onClick = onClose) { Text(l10n("proPaywallContinueAction")) } },
        )
    }
}

/** Every Pro tool, grouped by the Practice tab's ERP stages, in the order a user goes. */
private val ProStages: List<Pair<String, List<PatternsTool>>> = listOf(
    "assess" to listOf(PatternsTool.PracticeActivity),
    "plan" to listOf(
        PatternsTool.ExposureHierarchy, PatternsTool.ExposureMaterials, PatternsTool.StructuredPrograms,
        PatternsTool.ActionPlanner, PatternsTool.ImplementationIntentions,
    ),
    "practice" to listOf(PatternsTool.UrgeSurfing, PatternsTool.ResponsePrevention, PatternsTool.UncertaintyTraining),
    "review" to listOf(PatternsTool.BehavioralExperiments, PatternsTool.ReflectionJournal),
)

/** A stage's name and purpose, then its tools in one card, each with its Practice-tab icon. */
@Composable
private fun ProStageCard(stage: String, tools: List<PatternsTool>) {
    val colors = MaterialTheme.colorScheme
    Column(Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.Bottom, modifier = Modifier.padding(start = 4.dp, bottom = 8.dp)) {
            Text(
                l10n("recoveryStageTitle", "stage" to stage),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = colors.primary,
                modifier = Modifier.semantics { heading() },
            )
            Spacer(Modifier.size(8.dp))
            Text(l10n("recoveryStageSubtitle", "stage" to stage), style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
        }
        Surface(shape = RoundedCornerShape(18.dp), color = colors.surfaceContainerLow, modifier = Modifier.fillMaxWidth()) {
            Column {
                tools.forEachIndexed { index, tool ->
                    if (index > 0) HorizontalDivider(Modifier.padding(start = 68.dp), color = colors.outlineVariant.copy(alpha = 0.5f))
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp).semantics(mergeDescendants = true) {},
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        IconBadge(tool.icon, size = 40)
                        Spacer(Modifier.size(12.dp))
                        Column {
                            Text(toolName(tool), style = MaterialTheme.typography.titleSmall, color = colors.onSurface)
                            Text(toolLine(tool), style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun pw(key: String) = l10n("onboardingPaywallText", "key" to key)

@Composable
private fun tl(key: String) = l10n("proPaywallTimelineText", "key" to key)

/** "₹500.00 · one time", or the loading or error text in its place. */
@Composable
private fun PriceLine(product: Product) {
    val colors = MaterialTheme.colorScheme
    val (text, color) = when (product) {
        Product.Loading -> pw("loading") to colors.onSurfaceVariant
        is Product.Ready -> l10n("proPaywallOneTimePrice", "price" to product.price) to colors.primary
        is Product.Error -> l10n(product.key) to colors.onSurfaceVariant
    }
    Text(
        text,
        style = if (product is Product.Ready) MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodyMedium,
        fontWeight = if (product is Product.Ready) FontWeight.SemiBold else FontWeight.Normal,
        color = color,
        textAlign = TextAlign.Center,
        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
    )
}

/** One step of "what paying once means": a gold dot with an icon, joined to the next by a line. */
@Composable
private fun TimelineStep(@DrawableRes icon: Int, title: String, body: String, last: Boolean) {
    val colors = MaterialTheme.colorScheme
    Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min).semantics(mergeDescendants = true) {}) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(Modifier.size(36.dp).clip(CircleShape).background(colors.primary), contentAlignment = Alignment.Center) {
                Icon(painterResource(icon), null, tint = colors.onPrimary, modifier = Modifier.size(18.dp))
            }
            if (!last) Box(Modifier.width(2.dp).weight(1f).background(colors.primary.copy(alpha = 0.3f)))
        }
        Spacer(Modifier.size(14.dp))
        Column(Modifier.padding(top = 6.dp, bottom = if (last) 0.dp else 22.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = colors.onSurface)
            Spacer(Modifier.size(2.dp))
            Text(body, style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
        }
    }
}
