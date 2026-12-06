package com.maskedsyntax.patterns.ui.nav

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import com.maskedsyntax.patterns.data.PatternsRepository
import com.maskedsyntax.patterns.data.prefs.MobileTab
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/**
 * What screens use to move around: push and pop screens above the tabs, switch tabs, and
 * show a short message that outlives the screen that sent it (one host per screen's
 * Scaffold, one shared state).
 */
class Navigator internal constructor(
    private val backStack: NavBackStack<NavKey>,
    val messages: SnackbarHostState,
    private val scope: CoroutineScope,
    private val selectTab: (MobileTab) -> Unit,
) {
    fun open(route: Route) { backStack.add(route) }

    fun back() { if (backStack.size > 1) backStack.removeAt(backStack.lastIndex) }

    /** `returnToNeutralHome`: closes every screen above the tabs and shows Today. */
    fun returnToToday() {
        while (backStack.size > 1) backStack.removeAt(backStack.lastIndex)
        selectTab(MobileTab.Home)
    }

    /** Switches tab, leaving any screen above the tabs where it is. */
    fun showTab(tab: MobileTab) = selectTab(tab)

    fun showMessage(text: String) {
        scope.launch {
            messages.currentSnackbarData?.dismiss()
            messages.showSnackbar(text)
        }
    }
}

val LocalNavigator = staticCompositionLocalOf<Navigator> { error("No navigator") }

/** The app's data, once the database is open. */
val LocalRepository = staticCompositionLocalOf<PatternsRepository> { error("No repository") }
