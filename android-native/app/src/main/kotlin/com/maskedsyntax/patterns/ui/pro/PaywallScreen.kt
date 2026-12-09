package com.maskedsyntax.patterns.ui.pro

import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.platform.LocalDensity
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
    Scaffold(containerColor = colors.background) { padding ->
        Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.TopCenter) {
            Column(
                Modifier
                    .widthIn(max = ContentMaxWidth)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = screenMargin())
                    .padding(bottom = 24.dp),
            ) {
                IconButton(onClick = onClose, modifier = Modifier.padding(top = 4.dp).padding(start = 0.dp)) {
                    Icon(painterResource(R.drawable.ic_close), contentDescription = l10n("closeAction"))
                }
                Spacer(Modifier.size(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier.size(44.dp).background(colors.primary.copy(alpha = 0.14f), CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(painterResource(R.drawable.ic_sparkle), null, tint = colors.primary, modifier = Modifier.size(22.dp))
                    }
                    Spacer(Modifier.size(12.dp))
                    Text(
                        l10n("proPaywallTitle"),
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = colors.onSurface,
                        modifier = Modifier.semantics { heading() },
                    )
                }
                Spacer(Modifier.size(12.dp))
                Text(l10n(source.headlineKey()), style = MaterialTheme.typography.bodyLarge, color = colors.onSurfaceVariant)
                Spacer(Modifier.size(16.dp))
                AlreadyPurchased(enabled = !busy, onRestore = ::restore)
                Spacer(Modifier.size(20.dp))
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    for (key in source.benefitKeys()) {
                        Row {
                            Icon(painterResource(R.drawable.ic_check), null, tint = colors.primary, modifier = Modifier.padding(top = 2.dp).size(18.dp))
                            Spacer(Modifier.size(10.dp))
                            Text(l10n(key), style = MaterialTheme.typography.bodyMedium, color = colors.onSurface)
                        }
                    }
                }
                Spacer(Modifier.size(14.dp))
                Text(l10n("proPaywallIncludedTools"), style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
                Spacer(Modifier.size(20.dp))
                when (val state = product) {
                    Product.Loading -> {
                        val label = l10n("proPaywallLoadingLabel")
                        Box(Modifier.fillMaxWidth().padding(vertical = 16.dp).semantics { contentDescription = label; liveRegion = LiveRegionMode.Polite }, contentAlignment = Alignment.Center) {
                            CircularProgressIndicator()
                        }
                    }
                    is Product.Error -> {
                        Text(l10n(state.key), style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
                        Spacer(Modifier.size(14.dp))
                        OutlinedButton(onClick = { attempt++ }, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                            Text(l10n("proPaywallTryAgainAction"))
                        }
                    }
                    is Product.Ready -> Button(
                        onClick = ::buy,
                        enabled = !busy && activity != null,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                    ) {
                        if (busy) {
                            CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp, color = colors.onPrimary)
                        } else {
                            Text(l10n("proPaywallUnlockWithPrice", "price" to state.price))
                        }
                    }
                }
                message?.let {
                    Spacer(Modifier.size(14.dp))
                    Text(
                        it,
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.onSurface,
                        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                    )
                }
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

/**
 * Someone who bought Pro and reinstalled sees a price they've already paid; say so before the
 * price (`_AlreadyPurchasedRow`). Stacks at large text.
 */
@Composable
private fun AlreadyPurchased(enabled: Boolean, onRestore: () -> Unit) {
    val large = LocalDensity.current.fontScale > 1.3f
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        val text = @Composable { modifier: Modifier ->
            Text(
                l10n("proPaywallAlreadyPurchased"),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = modifier,
            )
        }
        val button = @Composable { TextButton(onClick = onRestore, enabled = enabled) { Text(l10n("proPaywallRestoreShortAction")) } }
        if (large) {
            Column(Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                text(Modifier)
                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterEnd) { button() }
            }
        } else {
            Row(Modifier.padding(start = 12.dp, end = 4.dp, top = 6.dp, bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                text(Modifier.weight(1f))
                Spacer(Modifier.size(8.dp))
                button()
            }
        }
    }
}
