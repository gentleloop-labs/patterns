package com.maskedsyntax.patterns.ui.debug

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.maskedsyntax.patterns.AppContainer
import com.maskedsyntax.patterns.R
import com.maskedsyntax.patterns.ui.l10n

/**
 * `DebugFunnelScreen`: the on-device telemetry readout, debug builds only. Counters, the
 * recent event log (newest first), the demo seed switch and a reset. Developer text, so it
 * is not translated, as in Flutter.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DebugFunnelScreen(container: AppContainer, onBack: () -> Unit) {
    val telemetry = container.telemetry
    // Bumped after a reset so the lists below are read again.
    var generation by remember { mutableIntStateOf(0) }
    val counters = remember(generation) { telemetry.counters() }
    val events = remember(generation) { telemetry.recentEvents() }
    var seedEnabled by remember { mutableStateOf(container.preferences.debugSeedEnabled) }
    val mono = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace)

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Debug · Funnel", maxLines = 1) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(painterResource(R.drawable.ic_back), contentDescription = l10n("backAction"))
                    }
                },
                actions = {
                    IconButton(onClick = { telemetry.reset(); generation++ }) {
                        Icon(painterResource(R.drawable.ic_delete), contentDescription = "Reset telemetry")
                    }
                },
            )
        },
    ) { padding ->
        LazyColumn(
            Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 32.dp),
        ) {
            item {
                ListItem(
                    headlineContent = { Text("Seed demo data on next launch") },
                    supportingContent = { Text("Debug only. Off = honest clean-slate first run.") },
                    trailingContent = {
                        Switch(
                            checked = seedEnabled,
                            onCheckedChange = {
                                container.preferences.debugSeedEnabled = it
                                seedEnabled = it
                            },
                        )
                    },
                    colors = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.background),
                    modifier = Modifier.padding(bottom = 16.dp),
                )
            }

            item { SectionLabel("Counters (${counters.size})") }
            if (counters.isEmpty()) {
                item { Empty("No events recorded yet.") }
            } else {
                items(counters.entries.toList(), key = { "c:${it.key}" }) { (name, count) ->
                    Row(
                        Modifier.padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text(name, style = mono.copy(fontSize = 12.5.sp), modifier = Modifier.weight(1f))
                        Text("$count", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    }
                }
            }

            item { SectionLabel("Recent events (${events.size})", Modifier.padding(top = 24.dp)) }
            if (events.isEmpty()) {
                item { Empty("No events yet.") }
            } else {
                items(events) { event ->
                    Text(
                        if (event.props == null) event.event else "${event.event}  ${event.props}",
                        style = mono,
                        modifier = Modifier.padding(vertical = 3.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun SectionLabel(text: String, modifier: Modifier = Modifier) {
    Text(
        text.uppercase(),
        style = MaterialTheme.typography.labelSmall,
        fontWeight = FontWeight.Bold,
        letterSpacing = 1.sp,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier.padding(bottom = 8.dp).semantics { heading() },
    )
}

@Composable
private fun Empty(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(vertical = 8.dp),
    )
}
