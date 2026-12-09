package com.maskedsyntax.patterns.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.ModalBottomSheetProperties
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.maskedsyntax.patterns.R
import com.maskedsyntax.patterns.ui.l10n
import com.maskedsyntax.patterns.ui.theme.screenMargin

/** `ActivityCompletionKind`: what was just finished. */
enum class CompletionKind { Journal, TrackedMoment, TrackedMomentUpdated, CompulsionDelay, Erp }

/**
 * `showQuietCompletion`: a calm "Saved" sheet after an activity. It can't be swiped or
 * tapped away; "Done for now" closes it, and the caller then returns to Today.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuietCompletionSheet(kind: CompletionKind, onDone: () -> Unit) {
    val title = when (kind) {
        CompletionKind.Journal, CompletionKind.TrackedMoment, CompletionKind.TrackedMomentUpdated -> l10n("completionSavedTitle")
        CompletionKind.CompulsionDelay, CompletionKind.Erp -> l10n("completionPracticeTitle")
    }
    val body = when (kind) {
        CompletionKind.Journal -> l10n("completionJournalBody")
        CompletionKind.TrackedMoment -> l10n("completionTrackedBody")
        CompletionKind.TrackedMomentUpdated -> l10n("completionTrackedUpdatedBody")
        CompletionKind.CompulsionDelay -> l10n("completionDelayBody")
        CompletionKind.Erp -> l10n("completionErpBody")
    }
    val sheetState = rememberModalBottomSheetState(
        skipPartiallyExpanded = true,
        confirmValueChange = { it != SheetValue.Hidden },
    )
    ModalBottomSheet(
        onDismissRequest = {},
        sheetState = sheetState,
        dragHandle = null,
        sheetGesturesEnabled = false,
        properties = ModalBottomSheetProperties(shouldDismissOnBackPress = false),
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(start = screenMargin(), end = screenMargin(), top = 28.dp, bottom = 24.dp)
                .semantics {
                    paneTitle = title
                    liveRegion = LiveRegionMode.Polite
                },
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(
                painterResource(R.drawable.ic_check_circle),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(36.dp),
            )
            Text(
                title,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 8.dp),
            )
            Text(body, style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center)
            Button(onClick = onDone, modifier = Modifier.fillMaxWidth().padding(top = 16.dp)) {
                Text(l10n("doneForNowAction"))
            }
        }
    }
}
