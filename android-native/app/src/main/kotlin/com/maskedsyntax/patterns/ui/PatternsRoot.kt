package com.maskedsyntax.patterns.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.maskedsyntax.patterns.AppContainer
import com.maskedsyntax.patterns.CURRENT_RELEASE_ID
import com.maskedsyntax.patterns.R
import com.maskedsyntax.patterns.data.DatabaseOpenResult
import com.maskedsyntax.patterns.data.prefs.MobileTab
import com.maskedsyntax.patterns.ui.shell.AppLockGate
import com.maskedsyntax.patterns.ui.shell.MainShell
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
                        is DatabaseOpenResult.Ready -> AppFlow(container)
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
    var hasStarted by remember { mutableStateOf(preferences.hasStarted) }
    var releaseSeen by remember { mutableStateOf(!hasStarted || preferences.lastSeenReleaseId == CURRENT_RELEASE_ID) }
    when {
        !hasStarted -> Phase3Placeholder(l10n("appTitle"), "Welcome and first run are ported in Phase 3.") {
            // Flutter's onImport/explore path: start without a guided activity.
            preferences.hasStarted = true
            preferences.lastSeenReleaseId = CURRENT_RELEASE_ID
            hasStarted = true
            releaseSeen = true
        }
        !releaseSeen -> Phase3Placeholder(l10n("appTitle"), "What's New is ported in Phase 3.") {
            preferences.lastSeenReleaseId = CURRENT_RELEASE_ID
            container.reminders.cancelUpdateAnnouncement()
            releaseSeen = true
        }
        else -> MainShell(container, initialTab = preferences.selectedTab ?: MobileTab.Home)
    }
}

@Composable
private fun Message(title: Int, body: Int) {
    Column(Modifier.fillMaxSize().safeDrawingPadding().padding(24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(stringResource(title), style = MaterialTheme.typography.headlineSmall)
        Text(stringResource(body), style = MaterialTheme.typography.bodyLarge)
    }
}

/** Development only: stands in for a Flutter screen until Phase 3 ports it. */
@Composable
private fun Phase3Placeholder(title: String, note: String, onContinue: () -> Unit) {
    Column(Modifier.fillMaxSize().safeDrawingPadding().padding(24.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Text(title, style = MaterialTheme.typography.displaySmall)
        Text(note, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Button(onClick = onContinue) { Text(l10n("continueToPatternsAction")) }
    }
}
