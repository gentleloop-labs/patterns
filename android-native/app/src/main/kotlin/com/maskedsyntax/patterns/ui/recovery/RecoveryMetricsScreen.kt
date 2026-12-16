package com.maskedsyntax.patterns.ui.recovery

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.maskedsyntax.patterns.AppContainer
import com.maskedsyntax.patterns.data.analytics.ActivitySnapshot
import com.maskedsyntax.patterns.data.analytics.activitySnapshot
import com.maskedsyntax.patterns.ui.components.SectionIntro
import com.maskedsyntax.patterns.ui.insights.RecoveryMetricsPanel
import com.maskedsyntax.patterns.ui.l10n
import com.maskedsyntax.patterns.ui.nav.LocalRepository
import com.maskedsyntax.patterns.ui.rememberNumbers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map

private sealed interface Loaded {
    data object Loading : Loaded
    data object Failed : Loaded
    data class Data(val snapshot: ActivitySnapshot) : Loaded
}

/**
 * `RecoveryMetricsScreen`: the practice activity card from Insights on its own page, opened
 * from the Practice tab with Pro.
 */
@Composable
fun RecoveryMetricsScreen(container: AppContainer) {
    val repository = LocalRepository.current
    val state by remember(repository) {
        val snapshots: Flow<ActivitySnapshot> = repository.activitySnapshot()
        snapshots.map<ActivitySnapshot, Loaded> { Loaded.Data(it) }.catch { emit(Loaded.Failed) }
    }.collectAsStateWithLifecycle(Loaded.Loading)
    val numbers = rememberNumbers()
    val calm = container.preferences.calmInsightsEnabled

    ToolScaffold(l10n("recoveryMetricsTitle")) {
        SectionIntro("recoveryMetrics", container.preferences)
        when (val current = state) {
            Loaded.Loading -> Box(Modifier.fillMaxWidth().padding(top = 48.dp), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
            Loaded.Failed -> Text(l10n("insightsLoadError"), modifier = Modifier.padding(vertical = 24.dp))
            is Loaded.Data -> RecoveryMetricsPanel(current.snapshot, calm, numbers, title = null)
        }
    }
}
