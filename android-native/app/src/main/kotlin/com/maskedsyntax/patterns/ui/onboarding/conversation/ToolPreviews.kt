package com.maskedsyntax.patterns.ui.onboarding.conversation

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.maskedsyntax.patterns.R
import com.maskedsyntax.patterns.data.onboarding.ToolPreview
import com.maskedsyntax.patterns.ui.l10n

/**
 * A miniature of a real tool with made-up content, marked "Example" and, for Pro tools, "Pro".
 * Built from the same colours and shapes as the tool itself. TalkBack reads one summary line
 * instead of the fictional details.
 */
@Composable
internal fun ToolPreviewCard(preview: ToolPreview, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    val name = toolName(preview.tool)
    val summary = l10n("onboardingPreviewLabel", "tool" to name) +
        if (preview.tool.pro) ". " + ot("proTag") else ""
    Column(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(colors.surfaceContainerLow)
            .border(1.dp, colors.outlineVariant, RoundedCornerShape(20.dp))
            .padding(14.dp)
            .clearAndSetSemantics { contentDescription = summary },
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // At large text sizes the labels go under the name, so long names keep whole words.
        val stacked = LocalDensity.current.fontScale > 1.3f
        val labels: @Composable () -> Unit = {
            Text(ot("exampleTag"), style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
            if (preview.tool.pro) AccessTag(pro = true)
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(painterResource(preview.tool.icon), contentDescription = null, tint = colors.primary, modifier = Modifier.size(18.dp))
            Text(name, style = MaterialTheme.typography.titleSmall, color = colors.onSurface, modifier = Modifier.weight(1f))
            if (!stacked) labels()
        }
        if (stacked) Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) { labels() }
        when (preview) {
            ToolPreview.CompulsionDelay -> DelayPreview()
            ToolPreview.GuidedErp -> Steps(op("erpPlan"), listOf(op("erpStep1"), op("erpStep2"), op("erpStep3")), done = 1)
            ToolPreview.ExposureHierarchy -> HierarchyPreview()
            ToolPreview.ResponsePrevention -> PreventionPreview()
            ToolPreview.UncertaintyTraining -> UncertaintyPreview()
            ToolPreview.ReflectionJournal -> ReflectionPreview()
            ToolPreview.StructuredPrograms ->
                Steps("${op("programWeek")} · ${op("programTitle")}", listOf(op("programItem1"), op("programItem2"), op("programItem3")), done = 1)
            ToolPreview.PracticeActivity -> ActivityPreview()
        }
    }
}

@Composable
private fun Inner(content: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(MaterialTheme.colorScheme.surface).padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        content = content,
    )
}

@Composable
private fun Small(text: String, strong: Boolean = false) {
    Text(
        text,
        style = if (strong) MaterialTheme.typography.titleSmall else MaterialTheme.typography.bodySmall,
        color = if (strong) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@Composable
private fun DelayPreview() = Inner {
    val colors = MaterialTheme.colorScheme
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Box(Modifier.size(52.dp).clip(CircleShape).border(4.dp, colors.primary, CircleShape), contentAlignment = Alignment.Center) {
            Text("5:00", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, color = colors.onSurface)
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Small(op("delayTask"), strong = true)
            Small(op("delayTimer"))
        }
    }
    Small(op("delayNote"))
}

@Composable
private fun Steps(title: String, steps: List<String>, done: Int) = Inner {
    val colors = MaterialTheme.colorScheme
    Small(title, strong = true)
    steps.forEachIndexed { i, step ->
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Box(
                Modifier.size(18.dp).clip(CircleShape)
                    .then(if (i < done) Modifier.background(colors.primary) else Modifier.border(1.5.dp, colors.outline, CircleShape)),
                contentAlignment = Alignment.Center,
            ) {
                if (i < done) Icon(painterResource(R.drawable.ic_check), null, tint = colors.onPrimary, modifier = Modifier.size(12.dp))
            }
            Small(step)
        }
    }
}

@Composable
private fun HierarchyPreview() = Inner {
    val colors = MaterialTheme.colorScheme
    Small(op("hierarchyTitle"), strong = true)
    // Easier at the bottom, as on a ladder; the numbers are expected distress out of 100.
    listOf(op("hierarchyStep3") to 75, op("hierarchyStep2") to 55, op("hierarchyStep1") to 30).forEach { (step, level) ->
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Box(
                Modifier.width(34.dp).clip(RoundedCornerShape(8.dp)).background(colors.primaryContainer).padding(vertical = 3.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text("$level", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold, color = colors.onPrimaryContainer)
            }
            Small(step)
        }
    }
}

@Composable
private fun PreventionPreview() = Inner {
    val colors = MaterialTheme.colorScheme
    Small(op("preventionUrge"), strong = true)
    Small(op("preventionInstead"))
    Box(Modifier.clip(RoundedCornerShape(50)).background(colors.secondaryContainer).padding(horizontal = 10.dp, vertical = 3.dp)) {
        Text(op("preventionChip"), style = MaterialTheme.typography.labelSmall, color = colors.onSecondaryContainer)
    }
}

@Composable
private fun UncertaintyPreview() = Inner {
    val colors = MaterialTheme.colorScheme
    Text(op("uncertaintyPrompt"), style = MaterialTheme.typography.bodyMedium, color = colors.onSurface)
    Box(Modifier.clip(RoundedCornerShape(50)).background(colors.primary).padding(horizontal = 12.dp, vertical = 5.dp)) {
        Text(op("uncertaintyAction"), style = MaterialTheme.typography.labelMedium, color = colors.onPrimary)
    }
}

@Composable
private fun ReflectionPreview() = Inner {
    Small(op("reflectionExpected"), strong = true)
    Small(op("reflectionExpectedText"))
    Small(op("reflectionHappened"), strong = true)
    Small(op("reflectionHappenedText"))
}

@Composable
private fun ActivityPreview() = Inner {
    val colors = MaterialTheme.colorScheme
    Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        Column { Text("4", style = MaterialTheme.typography.titleLarge, color = colors.onSurface); Small(op("activityDays")) }
        Column { Text("6", style = MaterialTheme.typography.titleLarge, color = colors.onSurface); Small(op("activitySessions")) }
    }
    Small(op("activityWeek"))
    Row(Modifier.height(36.dp), verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        listOf(0.3f, 0.0f, 0.6f, 0.45f, 0.0f, 0.8f, 0.5f).forEach { h ->
            Box(
                Modifier.width(14.dp).height((4 + 32 * h).dp).clip(RoundedCornerShape(4.dp))
                    .background(if (h == 0f) colors.surfaceContainerHighest else colors.primary),
            )
        }
    }
}
