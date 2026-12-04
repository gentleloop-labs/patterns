package com.maskedsyntax.patterns

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.maskedsyntax.patterns.data.DatabaseOpenResult
import com.maskedsyntax.patterns.data.PatternsDatabaseOpener
import com.maskedsyntax.patterns.ui.PatternsTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContent {
            PatternsTheme {
                Surface(Modifier.fillMaxSize()) { StartupScreen() }
            }
        }
    }
}

private sealed interface Startup {
    data object Loading : Startup
    data class Ready(val journalEntries: Long, val ocdEvents: Long) : Startup
    data object NewerData : Startup
    data object Unreadable : Startup
}

/** Phase 0 placeholder: proves the native app opens the Flutter database in place. */
@Composable
private fun StartupScreen() {
    val context = androidx.compose.ui.platform.LocalContext.current
    var state by remember { mutableStateOf<Startup>(Startup.Loading) }
    LaunchedEffect(Unit) {
        state = withContext(Dispatchers.IO) {
            when (val result = PatternsDatabaseOpener(context.applicationContext).open()) {
                is DatabaseOpenResult.Ready -> try {
                    Startup.Ready(
                        journalEntries = result.database.journalQueries.count().executeAsOne(),
                        ocdEvents = result.database.ocdQueries.count().executeAsOne(),
                    )
                } finally {
                    result.driver.close()
                }
                is DatabaseOpenResult.NewerThanSupported -> Startup.NewerData
                is DatabaseOpenResult.Unreadable -> Startup.Unreadable
            }
        }
    }
    Column(
        Modifier.fillMaxSize().safeDrawingPadding().padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        when (val s = state) {
            Startup.Loading -> Text("Patterns", style = MaterialTheme.typography.headlineMedium)
            is Startup.Ready -> {
                Text("Patterns", style = MaterialTheme.typography.headlineMedium)
                Text("Native preview. Your data opened: ${s.journalEntries} journal entries, ${s.ocdEvents} tracked moments.")
            }
            Startup.NewerData -> {
                Text(stringResource(R.string.newer_data_title), style = MaterialTheme.typography.headlineSmall)
                Text(stringResource(R.string.newer_data_body))
            }
            Startup.Unreadable -> {
                Text(stringResource(R.string.unreadable_data_title), style = MaterialTheme.typography.headlineSmall)
                Text(stringResource(R.string.unreadable_data_body))
            }
        }
    }
}
