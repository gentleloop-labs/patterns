package com.maskedsyntax.patterns.ui.settings

import android.Manifest
import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.text.format.DateFormat
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricManager.Authenticators.BIOMETRIC_WEAK
import androidx.biometric.BiometricManager.Authenticators.DEVICE_CREDENTIAL
import androidx.biometric.BiometricPrompt
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.core.net.toUri
import androidx.fragment.app.FragmentActivity
import com.maskedsyntax.patterns.AppContainer
import com.maskedsyntax.patterns.BuildConfig
import com.maskedsyntax.patterns.R
import com.maskedsyntax.patterns.data.backup.BackupFormatException
import com.maskedsyntax.patterns.data.backup.BackupLimits
import com.maskedsyntax.patterns.data.backup.BackupSummary
import com.maskedsyntax.patterns.data.prefs.AnalyticsConsentDecision
import com.maskedsyntax.patterns.data.prefs.AppAppearance
import com.maskedsyntax.patterns.data.prefs.AppLanguage
import com.maskedsyntax.patterns.data.prefs.PreferenceKey
import com.maskedsyntax.patterns.data.prefs.ReminderSettings
import com.maskedsyntax.patterns.ui.LocalStrings
import com.maskedsyntax.patterns.ui.l10n
import com.maskedsyntax.patterns.ui.nav.LocalNavigator
import com.maskedsyntax.patterns.ui.nav.LocalRepository
import com.maskedsyntax.patterns.ui.nav.Route
import com.maskedsyntax.patterns.ui.onboarding.ContentMaxWidth
import com.maskedsyntax.patterns.ui.report.ExportReportSheet
import java.io.File
import java.io.IOException
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import com.maskedsyntax.patterns.data.analytics.ProEntryPoint
import com.maskedsyntax.patterns.platform.PurchaseOutcome
import com.maskedsyntax.patterns.ui.components.showPaywall
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.maskedsyntax.patterns.ui.theme.screenMargin

private const val PRIVACY_POLICY_URL = "https://patternsocd.com/privacy"
private const val SUPPORT_EMAIL = "aftaab@aftaab.dev"

/** The import file, copied in, with what it holds. */
private class PendingBackup(val file: File, val isZip: Boolean, val summary: BackupSummary)

private enum class Prompt { Export, Import, Wipe, Language, ReminderTime, Privacy, Report }

/**
 * `SettingsScreen` (`lib/mobile/screens/settings_screen.dart`): the same sections, rows and
 * messages, in the concept's layout (`design/android-material/screens/10-settings.svg`).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(container: AppContainer, onBack: () -> Unit, onOpenDebugFunnel: () -> Unit) {
    val navigator = LocalNavigator.current
    val repository = LocalRepository.current
    val strings = LocalStrings.current
    val context = LocalContext.current
    val activity = LocalActivity.current
    val scope = rememberCoroutineScope()
    val settings = container.settings
    val preferences = container.preferences

    fun st(key: String) = strings.string("settingsText", "key" to key)
    fun show(text: String) = navigator.showMessage(text)

    // Values Settings changes that SettingsState doesn't hold; bumped to read them again.
    var generation by remember { mutableIntStateOf(0) }
    val calm = remember(generation) { mutableStateOf(preferences.calmInsightsEnabled) }
    var reminder by remember(generation) { mutableStateOf(preferences.reminder) }
    var analytics by remember(generation) { mutableStateOf(preferences.usageAnalyticsEnabled) }
    val pro = container.proUnlocked

    var prompt by remember { mutableStateOf<Prompt?>(null) }
    var pending by remember { mutableStateOf<PendingBackup?>(null) }

    // Data ---------------------------------------------------------------------------------

    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/zip")) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val ok = withContext(Dispatchers.IO) {
                runCatching {
                    val codec = container.backup.await() ?: error("No database")
                    context.contentResolver.openOutputStream(uri, "wt")!!.use { codec.exportBundle(it) }
                }.isSuccess
            }
            show(st(if (ok) "exportSucceeded" else "exportFailed"))
        }
    }

    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val result = withContext(Dispatchers.IO) {
                try {
                    val codec = container.backup.await() ?: error("No database")
                    val file = File(context.cacheDir, "import_backup.bin")
                    val bytes = context.contentResolver.openInputStream(uri)!!.use { input ->
                        file.outputStream().use { input.copyTo(it) }
                    }
                    BackupLimits.checkFileLength(bytes)
                    // A zip starts "PK"; anything else is read as the JSON form.
                    val isZip = file.inputStream().use { val head = ByteArray(2); it.read(head) == 2 && head[0] == 'P'.code.toByte() && head[1] == 'K'.code.toByte() }
                    val summary = if (isZip) codec.previewBundle(file) else codec.preview(file.readText())
                    Result.success(PendingBackup(file, isZip, summary))
                } catch (e: BackupFormatException) {
                    Result.failure(e)
                } catch (e: IOException) {
                    Result.failure(e)
                } catch (e: Exception) {
                    Result.failure(BackupFormatException(e.message ?: "Invalid backup"))
                }
            }
            result.onSuccess { pending = it }.onFailure { e ->
                show(st(if (e is BackupFormatException) "backupInvalid" else "backupUnreadable"))
            }
        }
    }

    fun replaceData(backup: PendingBackup) {
        pending = null
        scope.launch {
            val error = withContext(Dispatchers.IO) {
                runCatching {
                    val codec = container.backup.await() ?: error("No database")
                    if (backup.isZip) codec.importBundle(backup.file) else codec.restoreJson(backup.file.readText())
                }.exceptionOrNull().also { backup.file.delete() }
            }
            show(st(if (error == null) "importSucceeded" else if (error is BackupFormatException) "backupInvalid" else "importFailed"))
        }
    }

    /** Flutter's `_restorePurchases`: says what the store actually found. */
    fun restorePurchases() {
        container.events.logRestoreStarted(ProEntryPoint.Settings)
        show(strings.string("proRestoreChecking"))
        scope.launch {
            when (container.purchases.restore()) {
                PurchaseOutcome.Purchased, PurchaseOutcome.Restored -> {
                    container.events.logSupporterPurchaseCompleted(restored = true, source = ProEntryPoint.Settings)
                    show(strings.string("proRestoreSucceeded"))
                }
                PurchaseOutcome.NotFound -> {
                    container.events.logRestoreNotFound(ProEntryPoint.Settings)
                    show(strings.string("proPaywallRestoreNotFound"))
                }
                PurchaseOutcome.Pending -> show(strings.string("onboardingPaywallText", "key" to "pending"))
                PurchaseOutcome.Canceled, PurchaseOutcome.Failed -> {
                    container.events.logRestoreFailed(ProEntryPoint.Settings)
                    show(strings.string("proPaywallRestoreFailed"))
                }
            }
        }
    }

    fun wipe() {
        scope.launch {
            val ok = withContext(Dispatchers.IO) {
                runCatching {
                    repository.clearAll()
                    container.materials.deleteAll()
                    container.materials.sweepRecordingScratch(olderThanMillis = 0)
                    preferences.raw.clearAll()
                }.isSuccess
            }
            if (ok) {
                // Nothing is left to remind about or to lock.
                runCatching { container.reminders.cancelDaily() }
                container.locked = false
                // The flag went with the rest; a real purchase comes back from the store.
                container.refreshPro()
                container.scope.launch { container.purchases.reconcile(force = true) }
                settings.reload()
                generation++
                show(st("wipeSucceeded"))
            } else {
                show(st("wipeFailed"))
            }
        }
    }

    // Reminders ----------------------------------------------------------------------------

    fun enableReminder() {
        try {
            container.reminders.scheduleDaily(reminder.hour, reminder.minute)
            reminder = reminder.copy(enabled = true)
            preferences.reminder = reminder
            show(st("reminderOn"))
        } catch (_: Exception) {
            runCatching { container.reminders.cancelDaily() }
            show(st("reminderChangeFailed"))
        }
    }

    val notificationPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) enableReminder() else show(st("notificationsUnavailable"))
    }

    fun setReminder(enabled: Boolean) {
        if (!enabled) {
            try {
                container.reminders.cancelDaily()
                reminder = reminder.copy(enabled = false)
                preferences.reminder = reminder
                show(st("reminderOff"))
            } catch (_: Exception) {
                show(st("reminderChangeFailed"))
            }
            return
        }
        when {
            Build.VERSION.SDK_INT >= 33 -> notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
            !NotificationManagerCompat.from(context).areNotificationsEnabled() -> show(st("notificationsUnavailable"))
            else -> enableReminder()
        }
    }

    fun setReminderTime(hour: Int, minute: Int) {
        val previous = reminder
        try {
            if (previous.enabled) container.reminders.scheduleDaily(hour, minute)
            reminder = ReminderSettings(previous.enabled, hour, minute)
            preferences.reminder = reminder
            show(strings.string("settingsReminderSetFor", "time" to timeText(context, strings.locale, hour, minute)))
        } catch (_: Exception) {
            if (previous.enabled) runCatching { container.reminders.scheduleDaily(previous.hour, previous.minute) }
            show(st("reminderChangeFailed"))
        }
    }

    // Privacy ------------------------------------------------------------------------------

    fun setAnalytics(enabled: Boolean) {
        val previous = analytics
        val previousDecision = preferences.analyticsConsent
        analytics = enabled
        scope.launch {
            try {
                preferences.analyticsConsent = if (enabled) AnalyticsConsentDecision.Granted else AnalyticsConsentDecision.Declined
                preferences.usageAnalyticsEnabled = enabled
                container.usageAnalytics?.setCollectionEnabled(enabled)
                if (enabled) {
                    container.events.logAnalyticsConsentGranted()
                    container.flushAnalytics()
                }
            } catch (_: Exception) {
                analytics = previous
                preferences.usageAnalyticsEnabled = previous
                preferences.analyticsConsent = previousDecision
                runCatching { container.usageAnalytics?.setCollectionEnabled(previous) }
                show(st("analyticsChangeFailed"))
            }
        }
    }

    fun setAppLock(enabled: Boolean) {
        if (!enabled) {
            settings.updateAppLock(false)
            show(st("appLockDisabled"))
            return
        }
        val host = activity as? FragmentActivity ?: return show(st("appLockEnableFailed"))
        val canAuthenticate = BiometricManager.from(host).canAuthenticate(BIOMETRIC_WEAK or DEVICE_CREDENTIAL) ==
            BiometricManager.BIOMETRIC_SUCCESS ||
            host.getSystemService(android.app.KeyguardManager::class.java).isDeviceSecure
        if (!canAuthenticate) return show(st("deviceLockUnavailable"))
        val prompt = BiometricPrompt(host, ContextCompat.getMainExecutor(host), object : BiometricPrompt.AuthenticationCallback() {
            override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                settings.updateAppLock(true)
                show(st("appLockEnabled"))
            }

            override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                when (errorCode) {
                    BiometricPrompt.ERROR_USER_CANCELED, BiometricPrompt.ERROR_CANCELED,
                    BiometricPrompt.ERROR_NEGATIVE_BUTTON, BiometricPrompt.ERROR_TIMEOUT -> Unit
                    BiometricPrompt.ERROR_LOCKOUT -> show(st("appLockTemporaryLockout"))
                    BiometricPrompt.ERROR_LOCKOUT_PERMANENT -> show(st("appLockBiometricLockout"))
                    BiometricPrompt.ERROR_NO_BIOMETRICS, BiometricPrompt.ERROR_HW_NOT_PRESENT,
                    BiometricPrompt.ERROR_NO_DEVICE_CREDENTIAL -> show(st("deviceLockUnavailable"))
                    else -> show(st("appLockEnableFailed"))
                }
            }
        })
        try {
            prompt.authenticate(
                BiometricPrompt.PromptInfo.Builder()
                    .setTitle(strings.string("appTitle"))
                    .setSubtitle(st("appLockReason"))
                    .setAllowedAuthenticators(BIOMETRIC_WEAK or DEVICE_CREDENTIAL)
                    .build(),
            )
        } catch (_: Exception) {
            show(st("appLockEnableFailed"))
        }
    }

    fun openUrl(url: String, failure: String) {
        try {
            context.startActivity(Intent(Intent.ACTION_VIEW, url.toUri()))
        } catch (_: ActivityNotFoundException) {
            show(failure)
        }
    }

    // Feedback -----------------------------------------------------------------------------

    fun rate() {
        val id = context.packageName
        val opened = listOf("market://details?id=$id", "https://play.google.com/store/apps/details?id=$id").any { url ->
            runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, url.toUri())) }.isSuccess
        }
        if (opened) container.events.logReviewManualStoreOpened() else show(strings.string("settingsStoreOpenFailed"))
    }

    fun sendFeedback() {
        val uri = (
            "mailto:$SUPPORT_EMAIL?subject=${Uri.encode("Patterns feedback")}&body=${Uri.encode("Hi,\n\nMy feedback about Patterns:\n\n")}"
        ).toUri()
        try {
            context.startActivity(Intent(Intent.ACTION_SENDTO, uri))
            container.events.logFeedbackStarted()
        } catch (_: ActivityNotFoundException) {
            show(strings.string("settingsEmailOpenFailed", "email" to SUPPORT_EMAIL))
        }
    }

    // Layout -------------------------------------------------------------------------------

    Scaffold(
        snackbarHost = { SnackbarHost(navigator.messages) },
        containerColor = MaterialTheme.colorScheme.background,
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.TopCenter) {
            Column(
                Modifier.widthIn(max = ContentMaxWidth).fillMaxWidth().verticalScroll(rememberScrollState())
                    .padding(horizontal = screenMargin()).padding(bottom = 40.dp),
            ) {
                IconButton(onClick = onBack, modifier = Modifier.padding(top = 8.dp).offset(x = (-12).dp)) {
                    Icon(painterResource(R.drawable.ic_back), contentDescription = l10n("backAction"))
                }
                Spacer(Modifier.height(12.dp))
                Text(l10n("settingsTitle"), style = MaterialTheme.typography.displaySmall, modifier = Modifier.semantics { heading() })

                SectionHeading(l10n("appearanceTitle"))
                AppearancePicker(settings.appearance) { settings.updateAppearance(it) }
                Spacer(Modifier.height(8.dp))
                NavRow(R.drawable.ic_language, l10n("languageTitle"), languageName(settings.language, strings.string("systemDefault"))) {
                    prompt = Prompt.Language
                }
                RowDivider()
                NavRow(
                    R.drawable.ic_sparkle,
                    l10n("onboardingText", "key" to "preferencesTitle"),
                    l10n("onboardingText", "key" to "preferencesSubtitle"),
                ) { navigator.open(Route.YourPreferences) }
                RowDivider()
                SwitchRow(R.drawable.ic_leaf, l10n("calmInsightsTitle"), l10n("calmInsightsSubtitle"), calm.value) {
                    preferences.calmInsightsEnabled = it
                    calm.value = it
                }

                SectionHeading(l10n("settingsDataSection"))
                NavRow(R.drawable.ic_download, l10n("settingsExportDataTitle"), l10n("settingsExportDataSubtitle")) { prompt = Prompt.Export }
                RowDivider()
                NavRow(R.drawable.ic_report, l10n("exportReportTitle"), l10n("exportReportDescription")) { prompt = Prompt.Report }
                RowDivider()
                NavRow(R.drawable.ic_upload, l10n("settingsImportDataTitle"), l10n("settingsImportDataSubtitle")) { prompt = Prompt.Import }

                SectionHeading(l10n("settingsRemindersSection"))
                val time = timeText(context, strings.locale, reminder.hour, reminder.minute)
                SwitchRow(
                    R.drawable.ic_bell,
                    l10n("settingsDailyReminderTitle"),
                    if (reminder.enabled) l10n("settingsDailyReminderAt", "time" to time) else l10n("settingsDailyReminderOff"),
                    reminder.enabled,
                    ::setReminder,
                )
                if (reminder.enabled) {
                    RowDivider()
                    NavRow(R.drawable.ic_clock, l10n("settingsReminderTimeTitle"), time) { prompt = Prompt.ReminderTime }
                }

                SectionHeading(l10n("settingsPrivacySection"))
                NavRow(R.drawable.ic_shield, l10n("privacySafetyTitle"), l10n("settingsPrivacySafetySubtitle")) { prompt = Prompt.Privacy }
                RowDivider()
                SwitchRow(R.drawable.ic_chart, l10n("settingsAnalyticsTitle"), l10n("settingsAnalyticsSubtitle"), analytics, ::setAnalytics)
                RowDivider()
                SwitchRow(R.drawable.ic_lock, l10n("settingsAppLockTitle"), l10n("settingsAppLockSubtitle"), settings.appLockEnabled, ::setAppLock)
                RowDivider()
                NavRow(R.drawable.ic_wipe, l10n("settingsWipeTitle"), l10n("settingsWipeSubtitle"), destructive = true) { prompt = Prompt.Wipe }

                SectionHeading(l10n("settingsProSection"))
                if (pro) {
                    NavRow(R.drawable.ic_sparkle, l10n("settingsProActiveTitle"), l10n("settingsProActiveSubtitle"), chevron = false) {
                        show(st("proActiveMessage"))
                    }
                } else {
                    NavRow(R.drawable.ic_sparkle, l10n("settingsUnlockProTitle"), l10n("settingsUnlockProSubtitle")) {
                        showPaywall(container, navigator, ProEntryPoint.Settings)
                    }
                    RowDivider()
                    // Google Play's own redeem page, as in Flutter; the unlock arrives with the next purchase check.
                    NavRow(R.drawable.ic_gift, l10n("settingsRedeemCodeTitle"), l10n("settingsRedeemCodeSubtitle")) {
                        openUrl("https://play.google.com/redeem", strings.string("settingsRedeemCodeFailed"))
                    }
                }
                RowDivider()
                NavRow(R.drawable.ic_replay, l10n("settingsRestorePurchasesTitle"), l10n("settingsRestorePurchasesSubtitle")) {
                    restorePurchases()
                }

                SectionHeading(l10n("settingsHelpSection"))
                NavRow(R.drawable.ic_compass, l10n("settingsReplayTourTitle"), l10n("settingsReplayTourSubtitle")) {
                    preferences.raw.edit { putBoolean(PreferenceKey.TAB_TOUR_SEEN, false) }
                    onBack()
                }
                RowDivider()
                NavRow(R.drawable.ic_eye, l10n("settingsShowWelcomeTitle"), l10n("settingsShowWelcomeSubtitle")) {
                    preferences.hasStarted = false
                    // The conversation starts again from its welcome; answers are kept.
                    container.onboarding.restart()
                    show(st("welcomeScheduled"))
                }

                SectionHeading(l10n("settingsFeedbackSection"))
                NavRow(R.drawable.ic_star, l10n("settingsRateTitle"), l10n("settingsRateSubtitle"), onClick = ::rate)
                RowDivider()
                NavRow(R.drawable.ic_mail, l10n("settingsSendFeedbackTitle"), l10n("settingsSendFeedbackSubtitle"), onClick = ::sendFeedback)

                if (BuildConfig.DEBUG) {
                    SectionHeading("Debug")
                    NavRow(R.drawable.ic_chart, "Funnel", "On-device telemetry counters & recent events", onClick = onOpenDebugFunnel)
                }

                Spacer(Modifier.height(32.dp))
                Text(
                    "${l10n("settingsVersionLabel")} ${BuildConfig.VERSION_NAME}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.align(Alignment.CenterHorizontally),
                )
            }
        }
    }

    // Prompts ------------------------------------------------------------------------------

    when (prompt) {
        Prompt.Export -> ConfirmDialog(
            title = st("exportPromptTitle"), body = st("exportPromptBody"), confirm = st("exportBackupAction"),
            onDismiss = { prompt = null },
        ) {
            prompt = null
            exportLauncher.launch("patterns_backup.zip")
        }
        Prompt.Import -> ConfirmDialog(
            title = st("importPromptTitle"), body = st("importPromptBody"), confirm = st("chooseBackupAction"),
            onDismiss = { prompt = null },
        ) {
            prompt = null
            importLauncher.launch(arrayOf("application/zip", "application/x-zip-compressed", "application/json", "application/octet-stream"))
        }
        Prompt.Wipe -> ConfirmDialog(
            title = st("wipePromptTitle"), body = st("wipePromptBody"), confirm = st("wipeAction"), destructive = true,
            onDismiss = { prompt = null },
        ) {
            prompt = null
            wipe()
        }
        Prompt.Language -> LanguageDialog(settings.language, onDismiss = { prompt = null }) { language ->
            prompt = null
            if (language != settings.language) {
                settings.updateLanguage(language)
                // Every resource and format follows the new language.
                (activity as? Activity)?.recreate()
            }
        }
        Prompt.ReminderTime -> ReminderTimeDialog(reminder, onDismiss = { prompt = null }) { hour, minute ->
            prompt = null
            setReminderTime(hour, minute)
        }
        Prompt.Privacy -> PrivacySheet(onDismiss = { prompt = null }) {
            openUrl(PRIVACY_POLICY_URL, st("privacyPolicyFailed"))
        }
        Prompt.Report -> ExportReportSheet(onDismiss = { prompt = null })
        null -> Unit
    }

    pending?.let { backup ->
        ConfirmDialog(
            title = st("importPreviewTitle"),
            body = st("importPreviewIntro") + "\n\n" + previewLines(backup.summary).joinToString("\n") { "•  $it" },
            confirm = st("replaceAction"),
            destructive = true,
            onDismiss = {
                pending = null
                backup.file.delete()
            },
        ) { replaceData(backup) }
    }
}

/** `_showImportPreview`'s lines, with the Pro tool tables summed into one count. */
@Composable
private fun previewLines(summary: BackupSummary): List<String> {
    val recovery = listOf(
        "exposure_hierarchies", "exposure_steps", "response_prevention_logs", "urge_surf_sessions",
        "program_enrollments", "program_task_progress", "behavioral_experiments", "exposure_reflections",
        "action_plans", "implementation_intentions", "uncertainty_log", "exposure_materials",
    ).sumOf(summary::count)
    return listOf(
        l10n("settingsBackupJournalCount", "count" to summary.count("journal")),
        l10n("settingsBackupOcdCount", "count" to summary.count("ocd")),
        l10n("settingsBackupDelayCount", "count" to summary.count("delay_sessions")),
        l10n("settingsBackupErpPlanCount", "count" to summary.count("erp_exercise_plans")),
        l10n("settingsBackupErpPracticeCount", "count" to summary.count("erp_exercise_sessions")),
        l10n("settingsBackupRecoveryCount", "count" to recovery),
        l10n("settingsBackupSelfCheckCount", "count" to summary.count("ybocs_assessments")),
    )
}

/** `TimeOfDay.format`: the device's 12- or 24-hour choice, in the app's language. */
private fun timeText(context: Context, languageTag: String, hour: Int, minute: Int): String {
    val locale = Locale.forLanguageTag(languageTag)
    val skeleton = if (DateFormat.is24HourFormat(context)) "Hm" else "hm"
    return DateTimeFormatter.ofPattern(DateFormat.getBestDateTimePattern(locale, skeleton), locale).format(LocalTime.of(hour, minute))
}

/** `AppLanguage.nativeName`: each language in its own name. */
private fun languageName(language: AppLanguage, systemDefault: String): String = when (language) {
    AppLanguage.System -> systemDefault
    AppLanguage.English -> "English"
    AppLanguage.PortugueseBrazil -> "Português (Brasil)"
    AppLanguage.German -> "Deutsch"
    AppLanguage.Japanese -> "日本語"
    AppLanguage.Spanish -> "Español"
    AppLanguage.French -> "Français"
}

// region Rows

@Composable
private fun SectionHeading(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.titleLarge,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(top = 32.dp, bottom = 12.dp).semantics { heading() },
    )
}

@Composable
private fun RowDivider() = HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

@Composable
private fun IconTile(icon: Int, tint: Color) {
    Box(
        Modifier.size(44.dp).background(MaterialTheme.colorScheme.surfaceContainerHigh, RoundedCornerShape(12.dp)),
        contentAlignment = Alignment.Center,
    ) {
        Icon(painterResource(icon), contentDescription = null, tint = tint, modifier = Modifier.size(22.dp))
    }
}

@Composable
private fun RowText(title: String, subtitle: String?, modifier: Modifier, titleColor: Color = MaterialTheme.colorScheme.onSurface) {
    Column(modifier) {
        Text(title, style = MaterialTheme.typography.bodyLarge, color = titleColor)
        if (!subtitle.isNullOrEmpty()) {
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun NavRow(
    icon: Int,
    title: String,
    subtitle: String?,
    destructive: Boolean = false,
    chevron: Boolean = true,
    onClick: () -> Unit,
) {
    val tint = if (destructive) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
    Row(
        Modifier.fillMaxWidth().heightIn(min = 72.dp).clickable(role = Role.Button, onClick = onClick).padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconTile(icon, tint)
        Spacer(Modifier.width(16.dp))
        RowText(
            title, subtitle, Modifier.weight(1f),
            titleColor = if (destructive) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
        )
        if (chevron) {
            Icon(
                painterResource(R.drawable.ic_chevron_right), contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(start = 8.dp).size(20.dp),
            )
        }
    }
}

@Composable
private fun SwitchRow(icon: Int, title: String, subtitle: String?, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 72.dp)
            .toggleable(value = checked, role = Role.Switch, onValueChange = onChange).padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconTile(icon, MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.width(16.dp))
        RowText(title, subtitle, Modifier.weight(1f).padding(end = 12.dp))
        Switch(checked = checked, onCheckedChange = null)
    }
}

@Composable
private fun AppearancePicker(selected: AppAppearance, onSelect: (AppAppearance) -> Unit) {
    val options = listOf(
        Triple(AppAppearance.System, "appearanceSystem", R.drawable.ic_contrast),
        Triple(AppAppearance.Light, "appearanceLight", R.drawable.ic_sun),
        Triple(AppAppearance.Dark, "appearanceDark", R.drawable.ic_moon),
    )
    val largeText = LocalDensity.current.fontScale > 1.3f
    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
        options.forEachIndexed { index, (value, key, icon) ->
            SegmentedButton(
                selected = selected == value,
                onClick = { onSelect(value) },
                shape = SegmentedButtonDefaults.itemShape(index, options.size),
                colors = SegmentedButtonDefaults.colors(
                    activeContainerColor = MaterialTheme.colorScheme.primaryContainer,
                    activeContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                ),
                // At large text sizes the label needs the whole segment.
                icon = {
                    if (!largeText) SegmentedButtonDefaults.Icon(selected == value) { Icon(painterResource(icon), null, Modifier.size(18.dp)) }
                },
                modifier = Modifier.heightIn(min = 48.dp),
            ) { Text(l10n(key), maxLines = 1) }
        }
    }
}

// endregion

// region Dialogs

@Composable
private fun ConfirmDialog(
    title: String,
    body: String,
    confirm: String,
    destructive: Boolean = false,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { Text(body, modifier = Modifier.verticalScroll(rememberScrollState())) },
        confirmButton = {
            TextButton(
                onClick = onConfirm,
                colors = if (destructive) ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                else ButtonDefaults.textButtonColors(),
            ) { Text(confirm) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(l10n("cancelAction")) } },
    )
}

@Composable
private fun LanguageDialog(current: AppLanguage, onDismiss: () -> Unit, onPick: (AppLanguage) -> Unit) {
    val systemDefault = l10n("systemDefault")
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(l10n("languageTitle")) },
        text = {
            Column(Modifier.selectableGroup().verticalScroll(rememberScrollState())) {
                for (language in AppLanguage.entries) {
                    Row(
                        Modifier.fillMaxWidth().heightIn(min = 48.dp)
                            .selectable(selected = language == current, role = Role.RadioButton, onClick = { onPick(language) }),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(selected = language == current, onClick = null)
                        Spacer(Modifier.width(12.dp))
                        Text(languageName(language, systemDefault), style = MaterialTheme.typography.bodyLarge)
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(l10n("cancelAction")) } },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ReminderTimeDialog(current: ReminderSettings, onDismiss: () -> Unit, onPick: (Int, Int) -> Unit) {
    val context = LocalContext.current
    val state = rememberTimePickerState(current.hour, current.minute, DateFormat.is24HourFormat(context))
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(l10n("settingsReminderTimeTitle")) },
        text = { TimePicker(state) },
        confirmButton = { TextButton(onClick = { onPick(state.hour, state.minute) }) { Text(l10n("doneAction")) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(l10n("cancelAction")) } },
    )
}

/** `_showPrivacySheet`: what stays on the device, and the policy link. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PrivacySheet(onDismiss: () -> Unit, onOpenPolicy: () -> Unit) {
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = screenMargin()).padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                l10n("privacySafetyTitle"),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.semantics { heading() },
            )
            for (key in listOf("privacyLocalContent", "privacyPurchases", "privacyExports", "privacyAnalytics", "privacyClinicalBoundary")) {
                Text(l10n(key), color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Spacer(Modifier.height(4.dp))
            OutlinedButton(onClick = onOpenPolicy, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                Text(l10n("viewPrivacyPolicyAction"))
            }
        }
    }
}

// endregion
