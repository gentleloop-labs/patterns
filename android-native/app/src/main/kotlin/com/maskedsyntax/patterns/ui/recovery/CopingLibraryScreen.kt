package com.maskedsyntax.patterns.ui.recovery

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.collapse
import androidx.compose.ui.semantics.expand
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.maskedsyntax.patterns.AppContainer
import com.maskedsyntax.patterns.R
import com.maskedsyntax.patterns.ui.LocalStrings
import com.maskedsyntax.patterns.ui.components.SectionIntro
import com.maskedsyntax.patterns.ui.theme.reduceMotion

/** `_categories`: each category's key, then its strategies' key prefixes, in Flutter's order. */
private val copingCategories = listOf(
    "duringUrges" to listOf("breathing", "grounding", "urgeSurfing", "acceptance", "observation"),
    "duringAnxiety" to listOf("relaxation", "mindfulness", "compassion", "walk"),
)

/**
 * `CopingLibraryScreen`: gentle strategies for urges and anxiety, each opening to a short
 * how-to. Flutter shows this copy in English only; like iOS, the native app uses the
 * translated `copingLibraryText` that is already in the ARB files.
 */
@Composable
fun CopingLibraryScreen(container: AppContainer) {
    val strings = LocalStrings.current
    fun t(key: String) = strings.string("copingLibraryText", "key" to key)

    ToolScaffold(strings.string("recoveryToolTitle", "tool" to "copingLibrary")) {
        Text(t("intro"), style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(18.dp))
        SectionIntro("copingLibrary", container.preferences)
        for ((category, strategies) in copingCategories) {
            Text(
                t(category),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(top = 12.dp, bottom = 12.dp).semantics { heading() },
            )
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                for (strategy in strategies) StrategyCard(t("${strategy}Title"), t("${strategy}Body"), key = strategy)
            }
            Spacer(Modifier.height(12.dp))
        }
    }
}

/** `_StrategyCard`: the title, and the how-to below it once opened. */
@Composable
private fun StrategyCard(title: String, body: String, key: String) {
    var expanded by rememberSaveable(key) { mutableStateOf(false) }
    val motion = !reduceMotion()
    val turn by animateFloatAsState(if (expanded) 180f else 0f, label = "chevron")
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = MaterialTheme.shapes.large,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            Modifier
                .clickable { expanded = !expanded }
                .semantics(mergeDescendants = true) {
                    if (expanded) collapse { expanded = false; true } else expand { expanded = true; true }
                }
                .heightIn(min = 56.dp)
                .padding(16.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                Icon(
                    painterResource(R.drawable.ic_down), contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = 8.dp).size(20.dp).rotate(if (motion) turn else if (expanded) 180f else 0f),
                )
            }
            if (motion) {
                AnimatedVisibility(expanded) { Body(body) }
            } else if (expanded) {
                Body(body)
            }
        }
    }
}

@Composable
private fun Body(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.bodyLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(top = 10.dp),
    )
}
