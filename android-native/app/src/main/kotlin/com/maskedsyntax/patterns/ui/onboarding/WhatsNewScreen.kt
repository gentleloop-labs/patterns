package com.maskedsyntax.patterns.ui.onboarding

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.maskedsyntax.patterns.R
import com.maskedsyntax.patterns.ui.l10n
import com.maskedsyntax.patterns.ui.theme.Keylines

/** `WhatsNewScreen`: shown once after an update, before the tabs. */
@Composable
fun WhatsNewScreen(onShowHome: () -> Unit, onContinue: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Box(Modifier.fillMaxSize().safeDrawingPadding(), contentAlignment = Alignment.TopCenter) {
        Column(
            Modifier
                .widthIn(max = ContentMaxWidth)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 24.dp),
        ) {
            Card(
                shape = RoundedCornerShape(28.dp),
                colors = CardDefaults.cardColors(containerColor = colors.primaryContainer),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(Modifier.padding(Keylines.Card)) {
                    Box(
                        Modifier.size(54.dp).background(colors.surface.copy(alpha = 0.6f), CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(painterResource(R.drawable.ic_sparkle), contentDescription = null, tint = colors.primary)
                    }
                    Spacer(Modifier.size(24.dp))
                    Text(
                        l10n("whatsNew20AndroidTitle"),
                        style = MaterialTheme.typography.headlineLarge,
                        color = colors.onPrimaryContainer,
                        modifier = Modifier.semantics { heading() },
                    )
                    Spacer(Modifier.size(12.dp))
                    Text(l10n("whatsNew20AndroidBody"), style = MaterialTheme.typography.bodyLarge, color = colors.onPrimaryContainer)
                }
            }
            Spacer(Modifier.size(16.dp))
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Feature(R.drawable.ic_check_circle, l10n("whatsNew20AndroidNativeTitle"), l10n("whatsNew20AndroidNativeBody"))
                Feature(R.drawable.ic_layers, l10n("whatsNew20AndroidSettingsTitle"), l10n("whatsNew20AndroidSettingsBody"))
                Feature(R.drawable.ic_heart, l10n("whatsNew20AndroidPersonaliseTitle"), l10n("whatsNew20AndroidPersonaliseBody"))
            }
            Spacer(Modifier.size(22.dp))
            Button(onClick = onShowHome, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                Text(l10n("whatsNew20ExploreAction"), fontWeight = FontWeight.SemiBold)
            }
            TextButton(onClick = onContinue, modifier = Modifier.fillMaxWidth().padding(top = 4.dp)) {
                Text(l10n("continueToPatternsAction"), fontWeight = FontWeight.SemiBold)
            }
            Spacer(Modifier.size(14.dp))
            Text(
                l10n("whatsNew20AndroidNote"),
                style = MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun Feature(@DrawableRes icon: Int, title: String, body: String) {
    val colors = MaterialTheme.colorScheme
    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = colors.surfaceContainerLow),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(Modifier.padding(16.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            Box(
                Modifier.size(40.dp).background(colors.secondaryContainer, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(painterResource(icon), contentDescription = null, tint = colors.onSecondaryContainer, modifier = Modifier.size(20.dp))
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(title, style = MaterialTheme.typography.titleMedium, color = colors.onSurface)
                Text(body, style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
            }
        }
    }
}
