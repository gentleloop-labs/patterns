package com.maskedsyntax.patterns.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.maskedsyntax.patterns.AppContainer
import com.maskedsyntax.patterns.CURRENT_RELEASE_ID
import com.maskedsyntax.patterns.R
import com.maskedsyntax.patterns.data.DatabaseOpenResult
import com.maskedsyntax.patterns.data.PatternsRepository
import com.maskedsyntax.patterns.data.prefs.FirstRunPath
import com.maskedsyntax.patterns.data.prefs.MobileTab
import com.maskedsyntax.patterns.ui.nav.AppNavigation
import com.maskedsyntax.patterns.ui.nav.LocalRepository
import com.maskedsyntax.patterns.ui.nav.StartAction
import com.maskedsyntax.patterns.ui.onboarding.WelcomeScreen
import com.maskedsyntax.patterns.ui.onboarding.WhatsNewScreen
import com.maskedsyntax.patterns.ui.shell.AppLockGate
import com.maskedsyntax.patterns.ui.theme.PatternsTheme

@Composable
fun PatternsRoot(container: AppContainer) {
    val settings = container.settings
    val configuration = LocalConfiguration.current
    val strings = remember(settings.language, configuration) { container.strings(container.effectiveLocale(configuration)) }
    PatternsTheme(settings.appearance) {
        CompositionLocalProvider(LocalStrings provides strings) {
            Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                AppLockGate(container) {
                    val database by produceState<DatabaseOpenResult?>(null) { value = container.database.await() }
                    when (database) {
                        null -> Box(Modifier.fillMaxSize())
                        is DatabaseOpenResult.Ready -> {
                            val repository by produceState<PatternsRepository?>(null) { value = container.repository.await() }
                            repository?.let { CompositionLocalProvider(LocalRepository provides it) { AppFlow(container) } }
                        }
                        is DatabaseOpenResult.NewerThanSupported -> Message(R.string.newer_data_title, R.string.newer_data_body)
                        is DatabaseOpenResult.Unreadable -> Message(R.string.unreadable_data_title, R.string.unreadable_data_body)
                    }
                }
            }
        }
    }
}

/** `MobileShell`: first run, then What's New after an update, then the tabs. */
@Composable
private fun AppFlow(container: AppContainer) {
    val preferences = container.preferences
    var hasStarted by rememberSaveable { mutableStateOf(preferences.hasStarted) }
    var releaseSeen by rememberSaveable { mutableStateOf(!hasStarted || preferences.lastSeenReleaseId == CURRENT_RELEASE_ID) }
    // The path a new user just picked, consumed once by the shell (`_pendingFirstRun`).
    var pendingPath by rememberSaveable { mutableStateOf<FirstRunPath?>(null) }
    var start by rememberSaveable { mutableStateOf(StartAction.None) }

    fun begin(path: FirstRunPath, action: StartAction) {
        preferences.hasStarted = true
        preferences.firstRunPath = path
        preferences.lastSeenReleaseId = CURRENT_RELEASE_ID
        pendingPath = path
        start = action
        hasStarted = true
        releaseSeen = true
    }

    fun markReleaseSeen(showHome: Boolean) {
        preferences.lastSeenReleaseId = CURRENT_RELEASE_ID
        if (showHome) preferences.selectedTab = MobileTab.Home
        container.reminders.cancelUpdateAnnouncement()
        releaseSeen = true
    }

    when {
        !hasStarted -> WelcomeScreen(
            container,
            onChoosePath = { path ->
                container.telemetry.log("onboarding.path_chosen", mapOf("path" to path.stored))
                // Choosing a path is the last step of onboarding.
                container.events.logOnboardingCompleted(path.stored)
                begin(path, StartAction.FirstRunActivity)
            },
            // Returning users with a backup skip the activity and land on Settings to import.
            onImport = { begin(FirstRunPath.Explore, StartAction.Import) },
        )
        !releaseSeen -> WhatsNewScreen(
            onShowHome = { markReleaseSeen(showHome = true) },
            onContinue = { markReleaseSeen(showHome = false) },
        )
        else -> AppNavigation(
            container,
            initialTab = preferences.selectedTab ?: MobileTab.Home,
            firstRunPath = pendingPath,
            start = start,
        )
    }
}

@Composable
private fun Message(title: Int, body: Int) {
    Column(Modifier.fillMaxSize().safeDrawingPadding().padding(24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(stringResource(title), style = MaterialTheme.typography.headlineSmall)
        Text(stringResource(body), style = MaterialTheme.typography.bodyLarge)
    }
}
