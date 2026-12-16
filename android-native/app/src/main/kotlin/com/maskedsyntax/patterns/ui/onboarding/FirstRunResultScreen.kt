package com.maskedsyntax.patterns.ui.onboarding

import android.Manifest
import android.os.Build
import android.text.format.DateFormat
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.app.NotificationManagerCompat
import com.maskedsyntax.patterns.AppContainer
import com.maskedsyntax.patterns.R
import com.maskedsyntax.patterns.data.prefs.FirstRunPath
import com.maskedsyntax.patterns.data.prefs.ReminderSettings
import com.maskedsyntax.patterns.platform.Reminders
import com.maskedsyntax.patterns.ui.LocalStrings
import com.maskedsyntax.patterns.ui.l10n
import kotlinx.coroutines.launch
import com.maskedsyntax.patterns.ui.theme.screenMargin

private data class ResultCopy(val headline: String, val body: String, @DrawableRes val icon: Int)

@Composable
private fun resultCopy(path: FirstRunPath): ResultCopy = when (path) {
    FirstRunPath.Urge -> ResultCopy(l10n("completionPracticeTitle"), l10n("completionDelayBody"), R.drawable.ic_hourglass)
    FirstRunPath.Journal -> ResultCopy(l10n("completionSavedTitle"), l10n("completionTrackedBody"), R.drawable.ic_edit)
    FirstRunPath.Erp -> ResultCopy(l10n("completionPracticeTitle"), l10n("completionErpBody"), R.drawable.ic_leaf)
    FirstRunPath.SelfCheck -> ResultCopy(
        l10n("completionSavedTitle"),
        l10n("shellText", "key" to "firstSelfCheckBody"),
        R.drawable.ic_clipboard,
    )
    FirstRunPath.Explore -> ResultCopy(
        l10n("shellText", "key" to "firstExploreTitle"),
        l10n("shellText", "key" to "firstExploreBody"),
        R.drawable.ic_compass,
    )
}

/**
 * `FirstRunResultScreen`: the honest, effort-framed close of a new user's first activity. It
 * credits effort (never clinical improvement), offers a gentle daily reminder (the moment to
 * ask for notification permission), and leads into the app.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FirstRunResultScreen(container: AppContainer, path: FirstRunPath, onDone: () -> Unit) {
    val telemetry = container.telemetry
    val kind = mapOf("kind" to path.stored)
    val copy = resultCopy(path)
    val colors = MaterialTheme.colorScheme
    val strings = LocalStrings.current
    val context = LocalContext.current
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    var reminderSet by rememberSaveable { mutableStateOf(false) }
    var pickingTime by rememberSaveable { mutableStateOf(false) }
    // The time chosen in the picker, kept while the permission dialog is up.
    var pendingTime by rememberSaveable { mutableStateOf<Pair<Int, Int>?>(null) }

    LaunchedEffect(Unit) { telemetry.log("result.shown", kind) }

    fun show(key: String) = scope.launch { snackbar.showSnackbar(strings.string("shellText", "key" to key)) }

    fun enable(hour: Int, minute: Int) {
        try {
            container.reminders.scheduleDaily(hour, minute)
            container.preferences.reminder = ReminderSettings(enabled = true, hour = hour, minute = minute)
            telemetry.log("reminder.enabled")
            reminderSet = true
            show("reminderSet")
        } catch (_: Exception) {
            runCatching { container.reminders.cancelDaily() }
            show("reminderFailed")
        }
    }

    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        val time = pendingTime
        pendingTime = null
        if (!granted || time == null) {
            telemetry.log("reminder.declined", mapOf("reason" to "permission"))
            show("notificationsOff")
        } else {
            enable(time.first, time.second)
        }
    }

    fun onTimePicked(hour: Int, minute: Int) {
        pickingTime = false
        if (Build.VERSION.SDK_INT >= 33) {
            pendingTime = hour to minute
            permission.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else if (!NotificationManagerCompat.from(context).areNotificationsEnabled()) {
            telemetry.log("reminder.declined", mapOf("reason" to "permission"))
            show("notificationsOff")
        } else {
            enable(hour, minute)
        }
    }

    Scaffold(snackbarHost = { SnackbarHost(snackbar) }, containerColor = colors.background) { padding ->
        Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.TopCenter) {
            Column(
                Modifier.widthIn(max = ContentMaxWidth).fillMaxSize().padding(horizontal = screenMargin(), vertical = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Column(
                    Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Spacer(Modifier.weight(1f))
                    Box(
                        Modifier.size(76.dp).background(colors.primaryContainer, CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(painterResource(copy.icon), contentDescription = null, tint = colors.onPrimaryContainer, modifier = Modifier.size(34.dp))
                    }
                    Spacer(Modifier.size(26.dp))
                    Text(
                        copy.headline,
                        style = MaterialTheme.typography.headlineMedium,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.semantics { heading() },
                    )
                    Spacer(Modifier.size(14.dp))
                    Text(
                        copy.body,
                        style = MaterialTheme.typography.bodyLarge,
                        color = colors.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(Modifier.weight(1f))
                }
                if (!reminderSet) {
                    OutlinedButton(
                        onClick = {
                            telemetry.log("result.cta_reminder", kind)
                            telemetry.log("reminder.ask_shown")
                            pickingTime = true
                        },
                        modifier = Modifier.heightIn(min = 48.dp),
                    ) {
                        Icon(painterResource(R.drawable.ic_bell), contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.size(8.dp))
                        Text(l10n("shellText", "key" to "setReminder"))
                    }
                }
                Spacer(Modifier.size(10.dp))
                Button(
                    onClick = {
                        telemetry.log("result.cta_today", kind)
                        onDone()
                    },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                ) {
                    Text(l10n("shellText", "key" to "goToSpace"), fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }

    if (pickingTime) {
        val state = rememberTimePickerState(
            initialHour = Reminders.DEFAULT_HOUR,
            initialMinute = Reminders.DEFAULT_MINUTE,
            is24Hour = DateFormat.is24HourFormat(context),
        )
        AlertDialog(
            onDismissRequest = {
                pickingTime = false
                telemetry.log("reminder.declined", mapOf("reason" to "no_time"))
            },
            title = { Text(l10n("shellText", "key" to "reminderPrompt")) },
            text = { TimePicker(state) },
            confirmButton = {
                TextButton(onClick = { onTimePicked(state.hour, state.minute) }) { Text(stringResource(android.R.string.ok)) }
            },
            dismissButton = {
                TextButton(onClick = {
                    pickingTime = false
                    telemetry.log("reminder.declined", mapOf("reason" to "no_time"))
                }) { Text(l10n("cancelAction")) }
            },
        )
    }
}
