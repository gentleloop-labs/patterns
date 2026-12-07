package com.maskedsyntax.patterns.ui.components

import com.maskedsyntax.patterns.AppContainer
import com.maskedsyntax.patterns.data.analytics.ProEntryPoint
import com.maskedsyntax.patterns.ui.nav.Navigator
import com.maskedsyntax.patterns.ui.nav.Route

/**
 * `PaywallSheet.show` for a Pro feature: notes which one was tapped, as Flutter does, then
 * opens the paywall (a stand-in until Play Billing in Phase 4).
 */
fun showPaywall(container: AppContainer, navigator: Navigator, source: ProEntryPoint) {
    container.events.logProFeatureTapped(source)
    navigator.open(Route.Paywall)
}
