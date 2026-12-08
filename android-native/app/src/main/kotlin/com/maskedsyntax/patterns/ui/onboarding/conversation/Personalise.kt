package com.maskedsyntax.patterns.ui.onboarding.conversation

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.maskedsyntax.patterns.data.analytics.activitySnapshot
import kotlinx.coroutines.flow.first
import com.maskedsyntax.patterns.AppContainer
import com.maskedsyntax.patterns.R
import com.maskedsyntax.patterns.data.onboarding.OnboardingPath
import com.maskedsyntax.patterns.data.onboarding.OnboardingQuestions
import com.maskedsyntax.patterns.data.onboarding.OnboardingScreen
import com.maskedsyntax.patterns.data.onboarding.QuestionId
import com.maskedsyntax.patterns.ui.l10n
import com.maskedsyntax.patterns.ui.nav.LocalNavigator
import com.maskedsyntax.patterns.ui.nav.Route
import com.maskedsyntax.patterns.ui.onboarding.ContentMaxWidth

private fun save(container: AppContainer, id: QuestionId, values: List<String>) {
    if (id.health) container.healthProfile.set(id, values) else container.productInterests.answers = values
}

/**
 * "Make Patterns yours": the six questions and their responses, without the welcome, the Pro
 * step or the toolkit, for people who started with immediate access or before this
 * onboarding existed. Answers save as they are given; the last response returns to Today.
 */
@Composable
fun PersonaliseScreen(container: AppContainer, onDone: () -> Unit) {
    var answers by remember { mutableStateOf(storedAnswers(container)) }
    val screens = OnboardingPath(answers, skippedPersonalisation = false, paywallAvailable = false).screens
        .filter { it is OnboardingScreen.Question || it is OnboardingScreen.Response }
    var stored by rememberSaveable { mutableStateOf(OnboardingScreen.Question(QuestionId.BringsYou).stored) }
    val screen = OnboardingScreen.fromStored(stored)?.takeIf { it in screens } ?: screens.first()
    val total = OnboardingQuestions.all.size
    val step = OnboardingQuestions.all.indexOfFirst {
        it.id == (screen as? OnboardingScreen.Question)?.id || it.id == (screen as? OnboardingScreen.Response)?.id
    } + 1

    fun go(to: OnboardingScreen?) {
        if (to == null) onDone() else stored = to.stored
    }

    fun back() {
        val i = screens.indexOf(screen)
        if (i <= 0) onDone() else go(screens[i - 1])
    }

    BackHandler(onBack = ::back)
    Column(Modifier.fillMaxSize().safeDrawingPadding(), horizontalAlignment = Alignment.CenterHorizontally) {
        OnboardingTopBar(step = step, total = total, onBack = ::back, onSkipAll = onDone)
        Column(Modifier.weight(1f).fillMaxWidth()) {
            when (screen) {
                is OnboardingScreen.Question -> {
                    val question = OnboardingQuestions.of(screen.id)
                    fun answer(values: List<String>) {
                        save(container, screen.id, values)
                        answers = answers + (screen.id to values)
                        val updated = OnboardingPath(answers, false, false).screens
                            .filter { it is OnboardingScreen.Question || it is OnboardingScreen.Response }
                        go(updated.getOrNull(updated.indexOf(screen) + 1))
                    }
                    QuestionPage(
                        question = question,
                        initial = answers[screen.id].orEmpty(),
                        onContinue = ::answer,
                        onSkip = if (question.optional) {
                            { answer(emptyList()) }
                        } else {
                            null
                        },
                    )
                }
                is OnboardingScreen.Response -> {
                    val response = OnboardingQuestions.responseFor(screen.id, answers[screen.id])
                    if (response != null) {
                        ResponsePage(response, onContinue = { go(screens.getOrNull(screens.indexOf(screen) + 1)) })
                    }
                }
                else -> Unit
            }
        }
    }
}

/**
 * Settings › Your preferences: every onboarding answer, each editable, the values reminder
 * switch, and a reset that deletes the answers and tool interests. Nothing here changes what
 * anyone can use or what any purchase screen shows.
 */
@Composable
fun YourPreferencesScreen(container: AppContainer, onBack: () -> Unit) {
    val navigator = LocalNavigator.current
    val colors = MaterialTheme.colorScheme
    // Bumped after a reset; coming back from an edit recreates the screen anyway.
    var revision by remember { mutableIntStateOf(0) }
    val answers = remember(revision) { storedAnswers(container) }
    var reminders by remember(revision) { mutableStateOf(container.healthProfile.valuesRemindersEnabled) }
    var confirmReset by remember { mutableStateOf(false) }
    val done = ot("resetDone")

    // A Scaffold of its own, so the "reset" message has somewhere to show.
    Scaffold(snackbarHost = { SnackbarHost(navigator.messages) }, containerColor = colors.background) { padding ->
    Column(Modifier.fillMaxSize().padding(padding), horizontalAlignment = Alignment.CenterHorizontally) {
        Column(
            Modifier.widthIn(max = ContentMaxWidth).fillMaxWidth().verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp).padding(bottom = 40.dp),
        ) {
            IconButton(onClick = onBack, modifier = Modifier.padding(top = 8.dp).offset(x = (-12).dp)) {
                Icon(painterResource(R.drawable.ic_back), contentDescription = l10n("backAction"))
            }
            Text(ot("preferencesTitle"), style = MaterialTheme.typography.displaySmall, modifier = Modifier.semantics { heading() })
            Spacer(Modifier.size(8.dp))
            Text(ot("preferencesIntro"), style = MaterialTheme.typography.bodyLarge, color = colors.onSurfaceVariant)
            Spacer(Modifier.size(16.dp))
            for (question in OnboardingQuestions.all) {
                val picked = answers[question.id].orEmpty().filter { it in question.options }
                val summary = if (picked.isEmpty()) ot("notAnswered") else picked.map { oo(question.optionKey(it)) }.joinToString(", ")
                Row(
                    Modifier.fillMaxWidth().heightIn(min = 72.dp)
                        .clickable(role = Role.Button) { navigator.open(Route.EditPreference(question.id.stored)) }
                        .padding(vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(oq(question.titleKey), style = MaterialTheme.typography.bodyLarge, color = colors.onSurface)
                        Text(summary, style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
                    }
                    Icon(
                        painterResource(R.drawable.ic_chevron_right), contentDescription = null,
                        tint = colors.onSurfaceVariant, modifier = Modifier.padding(start = 8.dp).size(20.dp),
                    )
                }
                HorizontalDivider(color = colors.outlineVariant)
            }
            Row(
                Modifier.fillMaxWidth().heightIn(min = 72.dp)
                    .toggleable(value = reminders, role = Role.Switch) {
                        reminders = it
                        container.healthProfile.valuesRemindersEnabled = it
                    }
                    .padding(vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f).padding(end = 12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(ot("valuesRemindersTitle"), style = MaterialTheme.typography.bodyLarge, color = colors.onSurface)
                    Text(ot("valuesRemindersBody"), style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
                }
                Switch(checked = reminders, onCheckedChange = null)
            }
            HorizontalDivider(color = colors.outlineVariant)
            Column(
                Modifier.fillMaxWidth().heightIn(min = 72.dp).clickable(role = Role.Button) { confirmReset = true }.padding(vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(ot("resetTitle"), style = MaterialTheme.typography.bodyLarge, color = colors.error)
                Text(ot("resetBody"), style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
            }
        }
    }
    }
    if (confirmReset) {
        AlertDialog(
            onDismissRequest = { confirmReset = false },
            title = { Text(ot("resetTitle")) },
            text = { Text(ot("resetBody")) },
            confirmButton = {
                TextButton(onClick = {
                    container.healthProfile.clear()
                    container.productInterests.clear()
                    confirmReset = false
                    revision++
                    navigator.showMessage(done)
                }) { Text(ot("resetConfirm"), color = colors.error) }
            },
            dismissButton = { TextButton(onClick = { confirmReset = false }) { Text(l10n("cancelAction")) } },
        )
    }
}

/** One answer from Your preferences, edited with the same question screen as onboarding. */
@Composable
fun EditPreferenceScreen(container: AppContainer, questionId: String, onDone: () -> Unit) {
    val id = QuestionId.entries.firstOrNull { it.stored == questionId } ?: return onDone()
    val question = OnboardingQuestions.of(id)
    val initial = remember { storedAnswers(container)[id].orEmpty() }
    Column(Modifier.fillMaxSize().safeDrawingPadding(), horizontalAlignment = Alignment.CenterHorizontally) {
        Row(Modifier.widthIn(max = ContentMaxWidth).fillMaxWidth().padding(top = 4.dp)) {
            IconButton(onClick = onDone) { Icon(painterResource(R.drawable.ic_back), contentDescription = l10n("backAction")) }
        }
        Column(Modifier.weight(1f).fillMaxWidth()) {
            QuestionPage(
                question = question,
                initial = initial,
                continueLabel = l10n("doneAction"),
                onContinue = { save(container, id, it); onDone() },
                onSkip = if (question.optional) {
                    { save(container, id, emptyList()); onDone() }
                } else {
                    null
                },
            )
        }
    }
}

/**
 * The optional line before an exercise starts ("You’re making room for …"). Shown only on the
 * setup step, never while a timer runs, never on a day with a high-distress entry, and not
 * when values reminders are off.
 */
@Composable
fun ValuesBeforeExercise(container: AppContainer, modifier: Modifier = Modifier) {
    val repository = com.maskedsyntax.patterns.ui.nav.LocalRepository.current
    val snapshot by androidx.compose.runtime.produceState<com.maskedsyntax.patterns.data.analytics.ActivitySnapshot?>(null, repository) {
        value = runCatching { repository.activitySnapshot().first() }.getOrNull()
    }
    val data = snapshot ?: return
    val profile = container.healthProfile
    val today = java.time.LocalDate.now()
    val value = com.maskedsyntax.patterns.data.onboarding.ValuesReminder.beforeExercise(
        profile.shownValues(),
        profile.valuesRemindersEnabled,
        today,
        com.maskedsyntax.patterns.data.onboarding.ValuesReminder.highDistressOn(data, today),
    ) ?: return
    Text(
        l10n("onboardingValuesLine", "value" to l10n("onboardingValueShort", "value" to value)),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier.fillMaxWidth(),
    )
}
