package com.maskedsyntax.patterns.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.maskedsyntax.patterns.BuildConfig
import com.maskedsyntax.patterns.R
import com.maskedsyntax.patterns.ui.l10n

/**
 * Development only: stands in for a Flutter screen that a later Phase 3 step ports. Debug
 * builds can finish a stand-in activity to test what follows it, and open debug screens.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotPortedScreen(
    title: String,
    onBack: () -> Unit,
    onFinishForTesting: (() -> Unit)? = null,
    debugLinks: List<Pair<String, () -> Unit>> = emptyList(),
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(title, maxLines = 1) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(painterResource(R.drawable.ic_back), contentDescription = l10n("backAction"))
                    }
                },
            )
        },
    ) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(
                "Ported later in Phase 3.",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (BuildConfig.DEBUG && onFinishForTesting != null) {
                OutlinedButton(onClick = onFinishForTesting) { Text("Finish (debug)") }
            }
            if (BuildConfig.DEBUG) {
                for ((label, open) in debugLinks) OutlinedButton(onClick = open) { Text("$label (debug)") }
            }
        }
    }
}
