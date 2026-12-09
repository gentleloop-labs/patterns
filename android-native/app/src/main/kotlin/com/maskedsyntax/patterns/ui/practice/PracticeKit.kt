package com.maskedsyntax.patterns.ui.practice

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.view.HapticFeedbackConstants
import android.view.View
import androidx.activity.compose.ManagedActivityResultLauncher
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.maskedsyntax.patterns.AppContainer
import com.maskedsyntax.patterns.R
import com.maskedsyntax.patterns.ui.l10n
import com.maskedsyntax.patterns.ui.tracker.SegmentLabel
import com.maskedsyntax.patterns.ui.tracker.segmentColors
import kotlinx.coroutines.delay
import kotlin.math.roundToInt
import com.maskedsyntax.patterns.ui.theme.Keylines
import com.maskedsyntax.patterns.ui.components.SlidingSegments
import com.maskedsyntax.patterns.ui.theme.rememberStepTick

/** Above this text scale, side-by-side controls stack, as Flutter does at 1.3. */
@Composable
internal fun stacksControls() = LocalDensity.current.fontScale > 1.3f

/** A flow's header: back (when there is a way back) and the step's title. */
@Composable
internal fun PracticeHeader(
    title: String,
    onBack: (() -> Unit)?,
    subtitle: String? = null,
    actions: @Composable RowScope.() -> Unit = {},
) {
    Row(Modifier.fillMaxWidth().padding(start = 4.dp, top = 8.dp, end = 4.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        if (onBack != null) {
            IconButton(onClick = onBack) {
                Icon(painterResource(R.drawable.ic_back), contentDescription = l10n("backAction"))
            }
        } else {
            Box(Modifier.size(16.dp))
        }
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, modifier = Modifier.semantics { heading() })
            if (subtitle != null) {
                Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        actions()
    }
}

/** A question above a control: bold, as Flutter's `titleSmall` w700 labels. */
@Composable
internal fun QuestionLabel(text: String, modifier: Modifier = Modifier) {
    Text(text, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, modifier = modifier)
}

/**
 * `_UrgeCard` / `RatingSlider` in a card: a 0 to [max] slider in whole steps, its value
 * beside the label (below it at large text), and [spoken] read by TalkBack.
 */
@Composable
internal fun LevelCard(
    label: String,
    value: Int,
    onChange: (Int) -> Unit,
    valueText: String,
    spoken: String,
    valueColor: Color = MaterialTheme.colorScheme.onSurface,
    max: Int = 10,
) {
    Surface(color = MaterialTheme.colorScheme.surfaceContainerLow, shape = MaterialTheme.shapes.large, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(start = Keylines.Card, end = Keylines.Card, top = Keylines.Card, bottom = 8.dp)) {
            val valueStyle = MaterialTheme.typography.titleLarge
            if (stacksControls()) {
                Text(label, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(valueText, style = valueStyle, fontWeight = FontWeight.Bold, color = valueColor)
            } else {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(label, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                    Text(valueText, style = valueStyle, fontWeight = FontWeight.Bold, color = valueColor, modifier = Modifier.padding(start = 12.dp))
                }
            }
            val tick = rememberStepTick()
            Slider(
                value = value.toFloat(),
                onValueChange = { val next = it.roundToInt(); tick(next != value); onChange(next) },
                valueRange = 0f..max.toFloat(),
                steps = max - 1,
                colors = SliderDefaults.colors(
                    inactiveTrackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                    activeTickColor = Color.Transparent,
                    inactiveTickColor = Color.Transparent,
                ),
                modifier = Modifier.semantics {
                    contentDescription = label
                    stateDescription = spoken
                },
            )
        }
    }
}

/**
 * `_OutcomePicker`: one choice of several as chips that wrap onto more lines (Flutter's
 * `Wrap`), or full-width chips one above the other at large text. For four or more choices,
 * where a segmented row would break words.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun <T> ChipChoices(groupLabel: String, options: List<Pair<T, String>>, selected: T?, onSelect: (T) -> Unit) {
    val colors = FilterChipDefaults.filterChipColors(
        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
        selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
    )
    val stacked = stacksControls()
    FlowRow(
        Modifier.fillMaxWidth().semantics { contentDescription = groupLabel }.selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        for ((value, label) in options) {
            val isSelected = selected == value
            FilterChip(
                selected = isSelected,
                onClick = { onSelect(value) },
                label = { Text(label, modifier = Modifier.padding(vertical = 6.dp)) },
                leadingIcon = if (isSelected) {
                    { Icon(painterResource(R.drawable.ic_check), contentDescription = null, modifier = Modifier.size(18.dp)) }
                } else {
                    null
                },
                colors = colors,
                modifier = if (stacked) Modifier.fillMaxWidth() else Modifier,
            )
        }
    }
}

/**
 * `_SegmentChip` rows: one choice of several. Segmented buttons, or full-width chips one
 * above the other at large text.
 */
@Composable
internal fun <T> ChoiceGroup(groupLabel: String, options: List<Pair<T, String>>, selected: T?, onSelect: (T) -> Unit) {
    if (stacksControls()) {
        Column(Modifier.fillMaxWidth().semantics { contentDescription = groupLabel }.selectableGroup()) {
            for ((value, label) in options) {
                FilterChip(
                    selected = selected == value,
                    onClick = { onSelect(value) },
                    label = { Text(label) },
                    // Gold like the segmented row it replaces at large text.
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    } else {
        // Every segment takes the tallest one's height, so a label that wraps
        // ("Eigene Dauer") doesn't leave one taller segment breaking the outline.
        SlidingSegments(
            options.size,
            options.indexOfFirst { it.first == selected },
            Modifier.fillMaxWidth().semantics { contentDescription = groupLabel },
            rowModifier = Modifier.height(IntrinsicSize.Min),
        ) {
            options.forEachIndexed { index, (value, label) ->
                SegmentedButton(
                    selected = selected == value,
                    onClick = { onSelect(value) },
                    shape = SegmentedButtonDefaults.itemShape(index, options.size),
                    icon = {},
                    colors = segmentColors(),
                    modifier = Modifier.fillMaxHeight(),
                ) {
                    // Long translations ("Reaktion nicht ausgeführt") take a second line.
                    SegmentLabel(label, bold = selected == value, maxLines = 2)
                }
            }
        }
    }
}

/** `_RingPainter`: the remaining time as an arc that shrinks clockwise from the top. */
@Composable
internal fun TimerRing(remainingFraction: Float, size: Dp, stroke: Dp = 12.dp, content: @Composable () -> Unit) {
    val track = MaterialTheme.colorScheme.surfaceContainerHighest
    val progress = MaterialTheme.colorScheme.primary
    Box(Modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val width = stroke.toPx()
            val inset = width / 2
            val arcSize = Size(this.size.width - width, this.size.height - width)
            drawArc(track, 0f, 360f, false, Offset(inset, inset), arcSize, style = Stroke(width))
            drawArc(
                progress, -90f, 360f * remainingFraction.coerceIn(0f, 1f), false, Offset(inset, inset), arcSize,
                style = Stroke(width, cap = StrokeCap.Round),
            )
        }
        content()
    }
}

/** `_formatRemaining`: mm:ss. */
internal fun formatRemaining(millis: Long): String {
    val seconds = ((millis + 999) / 1000).coerceAtLeast(0)
    return "%02d:%02d".format(seconds / 60, seconds % 60)
}

/**
 * Time elapsed on a practice timer started at [startedAt] (wall clock, so it survives the
 * app going away, rotation and process death). It only ticks while the screen is visible;
 * on return it catches up. [onFinished] gets whether the end passed while the app was away.
 */
@Composable
internal fun rememberPracticeElapsed(startedAt: Long, totalMillis: Long, onFinished: (whileAway: Boolean) -> Unit): State<Long> {
    val elapsed = remember(startedAt) { mutableLongStateOf((System.currentTimeMillis() - startedAt).coerceIn(0, totalMillis)) }
    val finished by rememberUpdatedState(onFinished)
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    LaunchedEffect(startedAt, totalMillis) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            var first = true
            while (true) {
                val now = System.currentTimeMillis()
                val e = now - startedAt
                elapsed.longValue = e.coerceIn(0, totalMillis)
                if (e >= totalMillis) {
                    // More than a second late on the first tick back: it ended while away.
                    finished(first && e - totalMillis > 1_000)
                    return@repeatOnLifecycle
                }
                first = false
                delay((totalMillis - e).coerceAtMost(200))
            }
        }
    }
    return elapsed
}

/**
 * Flutter's lifecycle handling for a running timer: while the app is away, a notification
 * is set for when the timer ends; back in the app, or when the timer screen goes, it is
 * cancelled.
 */
@Composable
internal fun PracticeTimerNotification(
    container: AppContainer,
    id: Int,
    endsAt: Long,
    titleKey: String = "practiceWindowCompleteTitle",
    bodyKey: String = "practiceWindowCompleteBody",
) {
    val title = l10n(titleKey)
    val body = l10n(bodyKey)
    val owner = LocalLifecycleOwner.current
    DisposableEffect(owner, id, endsAt) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_STOP -> container.reminders.schedulePracticeTimer(id, endsAt, title, body)
                Lifecycle.Event.ON_START -> container.reminders.cancelPracticeTimer(id)
                else -> Unit
            }
        }
        owner.lifecycle.addObserver(observer)
        onDispose {
            owner.lifecycle.removeObserver(observer)
            container.reminders.cancelPracticeTimer(id)
        }
    }
}

/** `NotificationService.requestPermission`: asks on Android 13+ unless already granted. */
@Composable
internal fun rememberNotificationPermissionRequest(): () -> Unit {
    val context = LocalContext.current
    val launcher: ManagedActivityResultLauncher<String, Boolean> =
        rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {}
    return remember(context, launcher) {
        {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
            ) {
                launcher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }
}

/** `HapticFeedback.mediumImpact` when a timer completes. */
internal fun View.completionHaptic() {
    performHapticFeedback(
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) HapticFeedbackConstants.CONFIRM else HapticFeedbackConstants.LONG_PRESS,
    )
}

/** Vertical rhythm of the setup and reflection forms. */
internal val FormSpacing = Arrangement.spacedBy(24.dp)
