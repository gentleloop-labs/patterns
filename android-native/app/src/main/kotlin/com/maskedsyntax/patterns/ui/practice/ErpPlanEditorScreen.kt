package com.maskedsyntax.patterns.ui.practice

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.maskedsyntax.patterns.R
import com.maskedsyntax.patterns.data.codec.DartTimestamp
import com.maskedsyntax.patterns.data.records.ErpExercisePlan
import com.maskedsyntax.patterns.ui.LocalStrings
import com.maskedsyntax.patterns.ui.l10n
import com.maskedsyntax.patterns.ui.nav.LocalNavigator
import com.maskedsyntax.patterns.ui.nav.LocalRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.maskedsyntax.patterns.ui.theme.Keylines

/**
 * `ErpPlanEditorScreen`: create a plan from one of the five exercises, or edit one. The
 * situation and the response to resist are required; the prediction is optional.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ErpPlanEditorScreen(planId: Long?) {
    val navigator = LocalNavigator.current
    val repository = LocalRepository.current
    val strings = LocalStrings.current
    val scope = rememberCoroutineScope()
    fun t(key: String) = strings.string("erpPlanText", "key" to key)
    val editing = planId != null

    var template by rememberSaveable { mutableStateOf(ErpTemplate.Checking) }
    var seconds by rememberSaveable { mutableIntStateOf(ErpTemplate.Checking.defaultSeconds) }
    var custom by rememberSaveable { mutableStateOf(seconds !in erpDurationPresets) }
    var customMinutes by rememberSaveable { mutableIntStateOf((seconds / 60).coerceIn(1, 60)) }
    var exposure by rememberSaveable { mutableStateOf("") }
    var prediction by rememberSaveable { mutableStateOf("") }
    var commitment by rememberSaveable { mutableStateOf("") }
    var loaded by rememberSaveable { mutableStateOf(!editing) }
    var existing by remember { mutableStateOf<ErpExercisePlan?>(null) }
    var saving by remember { mutableStateOf(false) }

    LaunchedEffect(planId) {
        if (planId == null) return@LaunchedEffect
        val plan = runCatching {
            withContext(Dispatchers.IO) { repository.activeErpPlans().first().firstOrNull { it.id == planId } }
        }.getOrNull()
        existing = plan
        if (plan != null && !loaded) {
            template = ErpTemplate.of(plan.exerciseId)
            seconds = (plan.defaultSeconds ?: template.defaultSeconds.toLong()).toInt()
            custom = seconds !in erpDurationPresets
            customMinutes = (seconds / 60).coerceIn(1, 60)
            exposure = plan.triggerOrExposure.orEmpty()
            prediction = plan.fearPrediction.orEmpty()
            commitment = plan.preventionCommitment.orEmpty()
        }
        loaded = true
    }
    val ready = loaded && (!editing || existing != null)

    fun select(next: ErpTemplate) {
        template = next
        if (!custom) seconds = next.defaultSeconds
        customMinutes = (seconds / 60).coerceIn(1, 60)
    }

    fun save() {
        if (!ready) return
        if (exposure.isBlank()) return navigator.showMessage(t("exposureValidation"))
        if (commitment.isBlank()) return navigator.showMessage(t("commitmentValidation"))
        saving = true
        scope.launch {
            val now = DartTimestamp.now()
            val plan = ErpExercisePlan(
                id = existing?.id,
                exerciseId = template.id,
                exerciseTitle = template.canonicalTitle,
                triggerOrExposure = exposure.trim(),
                fearPrediction = prediction.trim(),
                preventionCommitment = commitment.trim(),
                defaultSeconds = (if (custom) customMinutes * 60 else seconds).toLong(),
                archived = existing?.archived ?: 0,
                createdAt = existing?.createdAt ?: now,
                updatedAt = now,
            )
            val stored = runCatching {
                withContext(Dispatchers.IO) { if (editing) repository.updateErpPlan(plan) else repository.insertErpPlan(plan) }
            }.isSuccess
            saving = false
            if (!stored) return@launch navigator.showMessage(t("saveError"))
            navigator.back()
            navigator.showMessage(t(if (editing) "updated" else "created"))
        }
    }

    BackHandler(onBack = navigator::back)
    Scaffold(snackbarHost = { SnackbarHost(navigator.messages) }, containerColor = MaterialTheme.colorScheme.background) { padding ->
        Box(Modifier.fillMaxSize().padding(padding).consumeWindowInsets(padding).imePadding()) {
            FormPage(t(if (editing) "editTitle" else "createTitle"), onBack = navigator::back) {
                if (!ready) {
                    Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
                    return@FormPage
                }
                Column {
                    QuestionLabel(t("exerciseType"))
                    Spacer(Modifier.height(10.dp))
                    // `_TemplateSelector`: one row that scrolls sideways.
                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        for (option in ErpTemplate.entries) {
                            FilterChip(
                                selected = option == template,
                                onClick = { select(option) },
                                label = { Text(option.title(strings)) },
                                leadingIcon = { Icon(painterResource(option.icon), contentDescription = null, Modifier.size(18.dp)) },
                                modifier = Modifier.heightIn(min = 44.dp),
                            )
                        }
                    }
                }
                TemplatePanel(template)
                Column(Modifier.fillMaxWidth()) {
                    Surface(color = MaterialTheme.colorScheme.surfaceContainerLow, shape = MaterialTheme.shapes.large, modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(Keylines.Card), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(painterResource(R.drawable.ic_bulb), contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(t("practiceGuide"), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            }
                            Text(template.why(strings), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                for (cue in template.cues(strings)) {
                                    Text(
                                        cue,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier
                                            .background(MaterialTheme.colorScheme.primaryContainer, RoundedCornerShape(50))
                                            .padding(horizontal = 12.dp, vertical = 6.dp),
                                    )
                                }
                            }
                        }
                    }
                }
                LabeledField(t("exposureTarget"), template.prompt(strings, "Exposure"), exposure) { exposure = it }
                LabeledField(t("ocdPrediction"), template.prompt(strings, "Prediction"), prediction) { prediction = it }
                LabeledField(t("preventionCommitment"), template.prompt(strings, "Commitment"), commitment) { commitment = it }
                Column {
                    QuestionLabel(t("defaultDuration"))
                    Spacer(Modifier.height(12.dp))
                    DurationChoice(
                        seconds = seconds,
                        custom = custom,
                        onPreset = { custom = false; seconds = it },
                        onCustom = { custom = true },
                    )
                    if (custom) {
                        Spacer(Modifier.height(16.dp))
                        LevelCard(
                            label = t("customDuration"),
                            value = customMinutes - 1,
                            onChange = { customMinutes = it + 1; seconds = customMinutes * 60 },
                            valueText = l10n("delayMinutes", "count" to customMinutes),
                            spoken = l10n("delayCustomMinutesValue", "count" to customMinutes),
                            valueColor = MaterialTheme.colorScheme.primary,
                            max = 59,
                        )
                    }
                }
                Button(onClick = ::save, enabled = !saving, modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)) {
                    Text(t(if (saving) "saving" else if (editing) "saveAction" else "createAction"), fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

/** `_SelectedTemplatePanel`: the exercise, what it is for, and its usual length. */
@Composable
private fun TemplatePanel(template: ErpTemplate) {
    val strings = LocalStrings.current
    Surface(color = MaterialTheme.colorScheme.surfaceContainerLow, shape = MaterialTheme.shapes.large, modifier = Modifier.fillMaxWidth()) {
        val badge = @Composable {
            Text(
                strings.string("delayMinutes", "count" to (template.defaultSeconds + 59) / 60),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.background(MaterialTheme.colorScheme.primaryContainer, RoundedCornerShape(50)).padding(horizontal = 10.dp, vertical = 5.dp),
            )
        }
        val icon = @Composable { ErpIconBadge(template, compact = true) }
        val details = @Composable { modifier: Modifier ->
            Column(modifier) {
                Text(template.title(strings), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(template.subtitle(strings), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        if (stacksControls()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) { icon(); details(Modifier); badge() }
        } else {
            Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                icon()
                Spacer(Modifier.width(14.dp))
                details(Modifier.weight(1f))
                Spacer(Modifier.width(10.dp))
                badge()
            }
        }
    }
}

/** `_IconBadge`. */
@Composable
internal fun ErpIconBadge(template: ErpTemplate, compact: Boolean = false) {
    val size = if (compact) 46.dp else 64.dp
    Box(
        Modifier.size(size).background(MaterialTheme.colorScheme.primaryContainer, RoundedCornerShape(if (compact) 14.dp else 20.dp)),
        contentAlignment = Alignment.Center,
    ) {
        Icon(painterResource(template.icon), contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(if (compact) 23.dp else 32.dp))
    }
}

/** `_LabeledTextField`. */
@Composable
internal fun LabeledField(label: String, hint: String, value: String, minLines: Int = 2, onChange: (String) -> Unit) {
    Column {
        QuestionLabel(label)
        Spacer(Modifier.height(10.dp))
        OutlinedTextField(
            value = value,
            onValueChange = onChange,
            placeholder = { Text(hint, maxLines = 4, overflow = TextOverflow.Ellipsis) },
            minLines = minLines,
            maxLines = minLines + 2,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

/** `_DurationPicker`: 1, 5 and 15 minutes, or custom. */
@Composable
internal fun DurationChoice(seconds: Int, custom: Boolean, onPreset: (Int) -> Unit, onCustom: () -> Unit) {
    val strings = LocalStrings.current
    val options: List<Pair<Int, String>> =
        erpDurationPresets.map { it to strings.string("delayMinutes", "count" to it / 60) } + (-1 to strings.string("delayCustomAction"))
    ChoiceGroup(
        l10n("delayDurationGroupLabel"),
        options,
        selected = if (custom) -1 else seconds.takeIf { it in erpDurationPresets },
    ) { if (it == -1) onCustom() else onPreset(it) }
}
