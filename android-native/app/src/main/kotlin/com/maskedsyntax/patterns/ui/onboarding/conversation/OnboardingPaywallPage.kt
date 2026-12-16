package com.maskedsyntax.patterns.ui.onboarding.conversation

import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.maskedsyntax.patterns.R
import com.maskedsyntax.patterns.data.analytics.AppEvents
import com.maskedsyntax.patterns.data.analytics.ProEntryPoint
import com.maskedsyntax.patterns.data.onboarding.ToolPreview
import com.maskedsyntax.patterns.data.onboarding.paywall.OnboardingPaywallContent
import com.maskedsyntax.patterns.platform.PurchaseGateway
import com.maskedsyntax.patterns.platform.PurchaseOutcome
import com.maskedsyntax.patterns.ui.components.DoodleMascot
import com.maskedsyntax.patterns.ui.components.DoodlePose
import com.maskedsyntax.patterns.ui.l10n
import kotlinx.coroutines.launch

@Composable
private fun pw(key: String) = l10n("onboardingPaywallText", "key" to key)

/**
 * The onboarding-only Pro step. It is the same for everyone and never sees the onboarding
 * answers. The regular paywall elsewhere in the app is unchanged.
 * "Not now" is as easy to reach as the purchase, and there is no urgency of any kind.
 */
@Composable
internal fun OnboardingPaywallPage(
    gateway: PurchaseGateway,
    events: AppEvents,
    onDone: () -> Unit,
) {
    val content = OnboardingPaywallContent
    val scope = rememberCoroutineScope()
    val activity = LocalActivity.current
    var price by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }

    val pending = pw("pending")
    val failed = pw("failed")
    val unavailable = pw("unavailable")

    LaunchedEffect(Unit) {
        events.logSupporterScreenViewed(ProEntryPoint.Onboarding)
        price = gateway.price()
        // No price means no purchase is possible now; say so rather than loading forever.
        if (price == null) message = unavailable
    }

    fun handle(outcome: PurchaseOutcome, restoring: Boolean) {
        busy = false
        when (outcome) {
            PurchaseOutcome.Purchased, PurchaseOutcome.Restored -> {
                events.logSupporterPurchaseCompleted(restored = restoring, source = ProEntryPoint.Onboarding)
                onDone()
            }
            PurchaseOutcome.Pending -> message = pending
            PurchaseOutcome.Canceled -> events.logPurchaseCanceled(ProEntryPoint.Onboarding)
            PurchaseOutcome.NotFound -> {
                events.logRestoreNotFound(ProEntryPoint.Onboarding)
                message = unavailable
            }
            PurchaseOutcome.Failed -> {
                if (restoring) events.logRestoreFailed(ProEntryPoint.Onboarding) else events.logPurchaseFailed(ProEntryPoint.Onboarding)
                message = failed
            }
        }
    }

    val colors = MaterialTheme.colorScheme
    OnboardingPage(
        actions = {
            val label = price?.let { l10n("onboardingPaywallBuy", "price" to it) } ?: pw("loading")
            PrimaryAction(label, enabled = price != null && !busy) {
                busy = true
                message = null
                events.logSupporterPurchaseStarted(ProEntryPoint.Onboarding)
                activity?.let { host -> scope.launch { handle(gateway.purchase(host), restoring = false) } } ?: run { busy = false }
            }
            SecondaryAction(pw("notNow"), onClick = onDone)
            SecondaryAction(pw("restore")) {
                if (busy) return@SecondaryAction
                busy = true
                message = null
                events.logRestoreStarted(ProEntryPoint.Onboarding)
                scope.launch { handle(gateway.restore(), restoring = true) }
            }
        },
    ) {
        Spacer(Modifier.size(20.dp))
        DoodleMascot(DoodlePose.Neutral, 80.dp)
        Spacer(Modifier.size(16.dp))
        Text(
            pw(content.HEADLINE_KEY),
            style = MaterialTheme.typography.headlineMedium,
            color = colors.onSurface,
            modifier = Modifier.semantics { heading() },
        )
        Spacer(Modifier.size(10.dp))
        PageBody(pw(content.BODY_KEY))
        Spacer(Modifier.size(20.dp))
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            for (tool in content.highlighted) ToolRow(tool, showAccess = true)
        }
        content.highlighted.firstNotNullOfOrNull(ToolPreview::of)?.let {
            Spacer(Modifier.size(14.dp))
            ToolPreviewCard(it)
        }
        Spacer(Modifier.size(20.dp))
        Text(pw("everything"), style = MaterialTheme.typography.titleMedium, color = colors.onSurface)
        Spacer(Modifier.size(8.dp))
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            for (tool in content.allTools) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Icon(painterResource(R.drawable.ic_check), null, tint = colors.primary, modifier = Modifier.padding(top = 2.dp).size(16.dp))
                    Text(toolName(tool), style = MaterialTheme.typography.bodyMedium, color = colors.onSurface)
                }
            }
        }
        Spacer(Modifier.size(16.dp))
        Text(pw("oneTime"), style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
        message?.let {
            Spacer(Modifier.size(12.dp))
            Text(
                it,
                style = MaterialTheme.typography.bodyMedium,
                color = colors.onSurface,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            )
        }
    }
}
