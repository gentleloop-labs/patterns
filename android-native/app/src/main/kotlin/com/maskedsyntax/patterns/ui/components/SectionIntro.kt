package com.maskedsyntax.patterns.ui.components

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp
import com.maskedsyntax.patterns.data.l10n.StringTable
import com.maskedsyntax.patterns.data.prefs.AppPreferences
import com.maskedsyntax.patterns.ui.LocalStrings
import com.maskedsyntax.patterns.ui.theme.reduceMotion
import com.maskedsyntax.patterns.ui.theme.Keylines

/** `_recoveryToolForSection`: section ids whose copy is a tool's title and subtitle. */
private val recoveryToolForSection = mapOf(
    "guidedErp" to "guidedErp",
    "compulsionDelay" to "compulsionDelay",
    "emergencyToolkit" to "emergencyToolkit",
    "copingLibrary" to "copingLibrary",
    "exposureHierarchy" to "exposureHierarchy",
    "recoveryMetrics" to "recoveryMetrics",
    "urgeSurf" to "urgeSurfing",
    "responsePrevention" to "responsePrevention",
    "structuredPrograms" to "structuredPrograms",
    "behavioralExperiments" to "behavioralExperiments",
    "exposureReflection" to "reflectionJournal",
    "actionPlanner" to "actionPlanner",
    "implementationIntentions" to "implementationIntentions",
    "uncertaintyTraining" to "uncertaintyTraining",
    "exposureMaterials" to "exposureMaterials",
)

/** `localizedSectionIntro`: the points a section's intro card shows, or null for an unknown id. */
private fun introPoints(strings: StringTable, id: String): List<String>? {
    val shell = mapOf(
        "today" to "sectionTodayBody",
        "journal" to "sectionJournalBody",
        "track" to "sectionTrackBody",
        "recoveryHub" to "sectionRecoveryBody",
        "insights" to "sectionInsightsBody",
    )[id]
    if (shell != null) return listOf(strings.string("shellText", "key" to shell))
    val tool = recoveryToolForSection[id] ?: return null
    return listOf(strings.string("recoveryToolSubtitle", "tool" to tool))
}

/**
 * `SectionIntro`: a one-time introduction card. It shows the first time a screen opens and
 * collapses for good on "Got it", stored as Flutter's `sectionSeen_<id>`.
 */
@Composable
fun SectionIntro(id: String, preferences: AppPreferences, modifier: Modifier = Modifier) {
    val strings = LocalStrings.current
    var seen by remember(id) { mutableStateOf(preferences.sectionSeen(id)) }
    val points = remember(strings, id) { introPoints(strings, id) }
    val motion = !reduceMotion()
    Box(if (motion) modifier.animateContentSize() else modifier) {
        if (seen || points == null) return@Box
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            shape = MaterialTheme.shapes.large,
            modifier = Modifier.fillMaxWidth().padding(bottom = 18.dp),
        ) {
            Column(Modifier.padding(start = Keylines.Card, end = Keylines.Card, top = Keylines.Card, bottom = 4.dp)) {
                for (point in points) {
                    Row(Modifier.padding(end = 8.dp, bottom = 4.dp), horizontalArrangement = Arrangement.Start) {
                        Box(
                            Modifier.padding(top = 9.dp).size(4.dp).clearAndSetSemantics {}
                                .background(MaterialTheme.colorScheme.onSurfaceVariant, CircleShape),
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(point, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                TextButton(
                    onClick = {
                        preferences.markSectionSeen(id)
                        seen = true
                    },
                    modifier = Modifier.align(Alignment.End),
                ) { Text(strings.string("shellText", "key" to "gotIt")) }
            }
        }
    }
}
