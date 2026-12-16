package com.maskedsyntax.patterns.ui.components

import com.maskedsyntax.patterns.AppContainer
import com.maskedsyntax.patterns.data.analytics.ProEntryPoint
import com.maskedsyntax.patterns.ui.nav.Navigator
import com.maskedsyntax.patterns.ui.nav.Route

/**
 * `PaywallSheet.show`: notes where the paywall was opened from, as Flutter does, then opens it
 * with that entry point's headline and benefits.
 */
fun showPaywall(container: AppContainer, navigator: Navigator, source: ProEntryPoint) {
    container.telemetry.log("paywall.shown", mapOf("source" to source.wireName))
    container.events.logProFeatureTapped(source)
    container.events.logSupporterScreenViewed(source)
    navigator.open(Route.Paywall(source.wireName))
}
