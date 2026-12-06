package com.maskedsyntax.patterns.ui.shell

import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteDefaults
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteScaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.maskedsyntax.patterns.AppContainer
import com.maskedsyntax.patterns.BuildConfig
import com.maskedsyntax.patterns.R
import com.maskedsyntax.patterns.data.prefs.AnalyticsConsentDecision
import com.maskedsyntax.patterns.data.prefs.MobileTab
import com.maskedsyntax.patterns.ui.LocalStrings
import com.maskedsyntax.patterns.ui.journal.JournalScreen
import com.maskedsyntax.patterns.ui.journal.today
import com.maskedsyntax.patterns.ui.insights.InsightsScreen
import com.maskedsyntax.patterns.ui.today.TodayScreen
import com.maskedsyntax.patterns.ui.tracker.OcdTrackerScreen
import com.maskedsyntax.patterns.ui.nav.LocalNavigator
import com.maskedsyntax.patterns.ui.nav.Route
import com.maskedsyntax.patterns.ui.l10n
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private data class TabSpec(val tab: MobileTab, @DrawableRes val icon: Int, val label: String)

private val tabs = listOf(
    TabSpec(MobileTab.Home, R.drawable.ic_home, "navToday"),
    TabSpec(MobileTab.Journal, R.drawable.ic_book, "navJournal"),
    TabSpec(MobileTab.Track, R.drawable.ic_track, "navTrack"),
    TabSpec(MobileTab.Erp, R.drawable.ic_practice, "navRecovery"),
    TabSpec(MobileTab.Insights, R.drawable.ic_insights, "navInsights"),
)

/**
 * `MobileHome`: the five tabs, remembered across launches in `mobileSelectedTab`. A bottom
 * bar on phones, a rail on medium widths and a drawer on expanded ones
 * (NavigationSuiteScaffold), styled as in the Material 3 concept.
 */
@Composable
fun MainShell(
    container: AppContainer,
    selected: MobileTab,
    onSelect: (MobileTab) -> Unit,
    offerAnalyticsConsent: Boolean = true,
    onOpenDebugFunnel: () -> Unit = {},
) {
    val navigator = LocalNavigator.current
    val snackbar = navigator.messages

    fun select(tab: MobileTab) {
        if (tab != selected) onSelect(tab)
    }
    // Once per launch of the shell, not when returning from a screen above it.
    var openLogged by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        if (!openLogged) { openLogged = true; logTabOpened(container, selected) }
    }

    val colors = MaterialTheme.colorScheme
    val itemColors = NavigationSuiteDefaults.itemColors(
        navigationBarItemColors = NavigationBarItemDefaults.colors(
            selectedIconColor = colors.primary, selectedTextColor = colors.onSurface,
            indicatorColor = colors.primaryContainer,
            unselectedIconColor = colors.onSurfaceVariant, unselectedTextColor = colors.onSurfaceVariant,
        ),
        navigationRailItemColors = NavigationRailItemDefaults.colors(
            selectedIconColor = colors.primary, selectedTextColor = colors.onSurface,
            indicatorColor = colors.primaryContainer,
            unselectedIconColor = colors.onSurfaceVariant, unselectedTextColor = colors.onSurfaceVariant,
        ),
        navigationDrawerItemColors = NavigationDrawerItemDefaults.colors(
            selectedContainerColor = colors.primaryContainer, selectedIconColor = colors.primary,
            selectedTextColor = colors.onSurface,
            unselectedIconColor = colors.onSurfaceVariant, unselectedTextColor = colors.onSurfaceVariant,
        ),
    )

    NavigationSuiteScaffold(
        navigationSuiteItems = {
            for (spec in tabs) {
                val isSelected = spec.tab == selected
                item(
                    selected = isSelected,
                    onClick = { select(spec.tab) },
                    icon = { Icon(painterResource(spec.icon), contentDescription = null) },
                    label = {
                        // Flutter caps tab labels (10.5sp at up to 150%) so five fit side by
                        // side; the full label stays in the item's semantics.
                        val fontScale = LocalDensity.current.fontScale
                        val base = MaterialTheme.typography.labelMedium.fontSize
                        val capped = 15.75f / fontScale
                        Text(
                            l10n(spec.label),
                            fontSize = if (base.value > capped) capped.sp else base,
                            letterSpacing = if (fontScale > 1f) 0.sp else TextUnit.Unspecified,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    },
                    colors = itemColors,
                )
            }
        },
        navigationSuiteColors = NavigationSuiteDefaults.colors(
            navigationBarContainerColor = colors.surfaceContainer,
            navigationRailContainerColor = colors.surfaceContainer,
            navigationDrawerContainerColor = colors.surfaceContainer,
        ),
        containerColor = colors.background,
    ) {
        // Flutter hides the FAB at the largest text sizes, where it would cover the content.
        val showFab = (selected == MobileTab.Journal || selected == MobileTab.Track) && LocalDensity.current.fontScale < 2f
        Scaffold(
            snackbarHost = { SnackbarHost(snackbar) },
            floatingActionButton = {
                if (showFab && selected == MobileTab.Track) {
                    FloatingActionButton(onClick = { navigator.open(Route.OcdEvent()) }) {
                        Icon(painterResource(R.drawable.ic_plus), contentDescription = l10n("trackerEmptyAction"))
                    }
                } else if (showFab) {
                    FloatingActionButton(onClick = { navigator.open(Route.JournalEditor(today().toString())) }) {
                        Icon(painterResource(R.drawable.ic_edit), contentDescription = l10n("journalNewEntryAction"))
                    }
                }
            },
            containerColor = colors.background,
        ) { padding ->
            when (selected) {
                MobileTab.Home -> TodayScreen(container, Modifier.padding(padding))
                MobileTab.Journal -> JournalScreen(Modifier.padding(padding))
                MobileTab.Track -> OcdTrackerScreen(Modifier.padding(padding))
                MobileTab.Insights -> InsightsScreen(container, Modifier.padding(padding))
                else -> TabPlaceholder(selected, onOpenDebugFunnel, Modifier.padding(padding))
            }
        }
    }

    // Not in the session where a new user picks a path: the choice must not race the
    // first activity and its result screen.
    if (offerAnalyticsConsent) AnalyticsConsentPrompt(container, onFailed = { snackbar.showSnackbar(it) })
}

internal fun logTabOpened(container: AppContainer, tab: MobileTab) {
    when (tab) {
        MobileTab.Journal -> container.events.logJournalOpened()
        MobileTab.Insights -> container.events.logInsightsOpened()
        else -> Unit
    }
}

/** Development only: each tab's screen is ported in Phase 3. */
@Composable
private fun TabPlaceholder(tab: MobileTab, onOpenDebugFunnel: () -> Unit, modifier: Modifier) {
    val spec = tabs.first { it.tab == tab }
    Column(
        modifier.fillMaxSize().padding(horizontal = 20.dp, vertical = 24.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(l10n(spec.label), style = MaterialTheme.typography.displaySmall)
        Text("Ported in Phase 3.", style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
        // Until Settings (and its Debug section) is ported, the funnel opens from here.
        if (BuildConfig.DEBUG) OutlinedButton(onClick = onOpenDebugFunnel) { Text("Funnel (debug)") }
    }
}

/**
 * `_maybeAskAnalyticsConsent`: once someone has done something meaningful, Home asks once
 * whether to share anonymous usage. Eligibility is fixed when Home opens, so an action in
 * this session only makes the question eligible next launch.
 */
@Composable
private fun AnalyticsConsentPrompt(container: AppContainer, onFailed: suspend (String) -> Unit) {
    val preferences = container.preferences
    // Home leaves composition while a screen covers it, so the answer is kept per launch.
    val eligible = container.consentPromptEligible
    var showing by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val strings = LocalStrings.current
    LaunchedEffect(eligible) {
        if (!eligible) return@LaunchedEffect
        delay(450)
        showing = preferences.analyticsConsent == AnalyticsConsentDecision.Undecided
    }
    if (!showing) return

    fun decide(share: Boolean) {
        showing = false
        val action = preferences.lastMeaningfulAction ?: com.maskedsyntax.patterns.data.prefs.MeaningfulAction.Journal
        scope.launch {
            try {
                preferences.analyticsConsent = if (share) AnalyticsConsentDecision.Granted else AnalyticsConsentDecision.Declined
                preferences.usageAnalyticsEnabled = share
                container.usageAnalytics?.setCollectionEnabled(share)
                if (share) {
                    container.events.logAnalyticsConsentGranted(action)
                    container.flushAnalytics()
                }
            } catch (_: Exception) {
                preferences.analyticsConsent = AnalyticsConsentDecision.Undecided
                preferences.usageAnalyticsEnabled = false
                runCatching { container.usageAnalytics?.setCollectionEnabled(false) }
                onFailed(strings.string("settingsText", "key" to "analyticsChangeFailed"))
            }
        }
    }

    AlertDialog(
        onDismissRequest = { decide(false) },
        title = { Text(l10n("analyticsPromptTitle")) },
        text = { Text(l10n("analyticsPromptBody")) },
        dismissButton = { TextButton(onClick = { decide(false) }) { Text(l10n("notNowAction")) } },
        confirmButton = { Button(onClick = { decide(true) }) { Text(l10n("shareAnonymousUsageAction")) } },
    )
}
