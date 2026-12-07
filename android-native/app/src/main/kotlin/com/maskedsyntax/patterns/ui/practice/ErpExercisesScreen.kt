package com.maskedsyntax.patterns.ui.practice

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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.maskedsyntax.patterns.AppContainer
import com.maskedsyntax.patterns.R
import com.maskedsyntax.patterns.data.analytics.local
import com.maskedsyntax.patterns.data.records.ErpExercisePlan
import com.maskedsyntax.patterns.data.records.ErpExerciseSession
import com.maskedsyntax.patterns.ui.LocalStrings
import com.maskedsyntax.patterns.ui.components.SectionIntro
import com.maskedsyntax.patterns.ui.l10n
import com.maskedsyntax.patterns.ui.nav.LocalNavigator
import com.maskedsyntax.patterns.ui.nav.LocalRepository
import com.maskedsyntax.patterns.ui.nav.Route
import com.maskedsyntax.patterns.ui.rememberDates
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.ZoneId

/** A list that is loading, failed, or loaded. */
internal sealed interface Loadable<out T> {
    data object Loading : Loadable<Nothing>
    data object Failed : Loadable<Nothing>
    data class Ready<T>(val items: List<T>) : Loadable<T>
}

internal fun <T> Flow<List<T>>.loadable(): Flow<Loadable<T>> =
    map<List<T>, Loadable<T>> { Loadable.Ready(it) }.catch { emit(Loadable.Failed) }

/**
 * `ErpExercisesScreen`: reusable ERP plans and recent practice. The concept's layout: the
 * most recent plan up top with one button to practise it, then every plan, then the last
 * four sessions, and a button to create a plan. Content and messages are Flutter's.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ErpExercisesScreen(container: AppContainer) {
    val navigator = LocalNavigator.current
    val repository = LocalRepository.current
    val strings = LocalStrings.current
    val scope = rememberCoroutineScope()
    fun t(key: String) = strings.string("erpPlanText", "key" to key)

    val plans by remember(repository) { repository.activeErpPlans().loadable() }.collectAsStateWithLifecycle(Loadable.Loading)
    val sessions by remember(repository) { repository.erpSessions().loadable() }.collectAsStateWithLifecycle(Loadable.Loading)
    var archiving by rememberSaveable { mutableStateOf<Long?>(null) }

    fun create() = navigator.open(Route.ErpPlanEditor())
    fun practise(plan: ErpExercisePlan) { plan.id?.let { navigator.open(Route.ErpPractice(it)) } }

    Scaffold(
        snackbarHost = { SnackbarHost(navigator.messages) },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = ::create,
                icon = { Icon(painterResource(R.drawable.ic_plus), contentDescription = null) },
                text = { Text(t("createAction"), fontWeight = FontWeight.Bold) },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
            )
        },
        containerColor = MaterialTheme.colorScheme.background,
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.TopCenter) {
            Column(
                Modifier.widthIn(max = 640.dp).fillMaxWidth().verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp).padding(bottom = 112.dp),
            ) {
                IconButton(onClick = navigator::back, modifier = Modifier.padding(top = 8.dp).offset(x = (-12).dp)) {
                    Icon(painterResource(R.drawable.ic_back), contentDescription = l10n("backAction"))
                }
                Spacer(Modifier.height(12.dp))
                Text(t("title"), style = MaterialTheme.typography.displaySmall, modifier = Modifier.semantics { heading() })
                Spacer(Modifier.height(8.dp))
                Text(t("subtitle"), style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(20.dp))
                SectionIntro("guidedErp", container.preferences)

                when (val current = plans) {
                    Loadable.Loading -> Spinner()
                    Loadable.Failed -> Muted(t("plansError"))
                    is Loadable.Ready -> {
                        val items = current.items
                        if (items.isEmpty()) {
                            EmptyPlans(onCreate = ::create)
                        } else {
                            FeaturedPlan(items.first(), onPractise = { practise(items.first()) })
                            SectionTitle(t("myPlans"))
                            items.forEachIndexed { index, plan ->
                                if (index != 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                PlanRow(
                                    plan,
                                    onPractise = { practise(plan) },
                                    onEdit = { plan.id?.let { navigator.open(Route.ErpPlanEditor(it)) } },
                                    onArchive = { archiving = plan.id },
                                )
                            }
                        }
                    }
                }

                SectionTitle(t("recentPractice"))
                when (val current = sessions) {
                    Loadable.Loading -> Spinner()
                    Loadable.Failed -> Muted(t("historyError"))
                    is Loadable.Ready -> if (current.items.isEmpty()) {
                        Muted(t("historyEmpty"))
                    } else {
                        current.items.take(4).forEachIndexed { index, session ->
                            if (index != 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            RecentPractice(session)
                        }
                    }
                }
            }
        }
    }

    val archiveId = archiving
    if (archiveId != null) {
        ModalBottomSheet(onDismissRequest = { archiving = null }) {
            Column(Modifier.fillMaxWidth().navigationBarsPadding().padding(start = 24.dp, end = 24.dp, bottom = 24.dp)) {
                Text(t("archiveTitle"), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(10.dp))
                Text(t("archiveBody"), style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(20.dp))
                StackOrRow(
                    first = { m -> OutlinedButton(onClick = { archiving = null }, modifier = m.heightIn(min = 52.dp)) { Text(t("keepAction")) } },
                    second = { m ->
                        Button(onClick = {
                            archiving = null
                            scope.launch { runCatching { withContext(Dispatchers.IO) { repository.archiveErpPlan(archiveId) } } }
                        }, modifier = m.heightIn(min = 52.dp)) { Text(t("archiveAction")) }
                    },
                )
            }
        }
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.titleLarge,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(top = 32.dp, bottom = 8.dp).semantics { heading() },
    )
}

@Composable
private fun Muted(text: String) {
    Text(text, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(vertical = 8.dp))
}

@Composable
private fun Spinner() {
    Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
}

/** `_EmptyPlansCard`. */
@Composable
private fun EmptyPlans(onCreate: () -> Unit) {
    val strings = LocalStrings.current
    Surface(color = MaterialTheme.colorScheme.surfaceContainerLow, shape = MaterialTheme.shapes.extraLarge, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(24.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Icon(painterResource(R.drawable.ic_practice), contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Text(strings.string("erpPlanText", "key" to "emptyTitle"), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Text(strings.string("erpPlanText", "key" to "emptyBody"), style = MaterialTheme.typography.bodyLarge)
            Spacer(Modifier.height(4.dp))
            Button(onClick = onCreate, modifier = Modifier.heightIn(min = 48.dp)) {
                Text(strings.string("erpPlanText", "key" to "createAction"), fontWeight = FontWeight.Bold)
            }
        }
    }
}

/** The concept's practice-plan card: the latest plan, what it practises, and Start. */
@Composable
private fun FeaturedPlan(plan: ErpExercisePlan, onPractise: () -> Unit) {
    val strings = LocalStrings.current
    val template = ErpTemplate.of(plan.exerciseId)
    Surface(
        color = MaterialTheme.colorScheme.secondaryContainer,
        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
        shape = MaterialTheme.shapes.extraLarge,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(24.dp)) {
            Row(verticalAlignment = Alignment.Top) {
                Text(
                    erpExerciseTitle(strings, plan.exerciseId, plan.exerciseTitle),
                    style = MaterialTheme.typography.headlineSmall,
                    modifier = Modifier.weight(1f),
                )
                Icon(
                    painterResource(template.icon), contentDescription = null,
                    tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.padding(start = 12.dp).size(32.dp),
                )
            }
            Spacer(Modifier.height(8.dp))
            Text(plan.triggerOrExposure.orEmpty(), style = MaterialTheme.typography.bodyLarge, maxLines = 3, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.height(20.dp))
            Button(
                onClick = onPractise,
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary, contentColor = MaterialTheme.colorScheme.onSecondary),
                modifier = Modifier.heightIn(min = 48.dp),
            ) { Text(strings.string("erpFlowText", "key" to "start"), fontWeight = FontWeight.Bold) }
        }
    }
}

/** `_PlanCard` as the concept's row: tap to practise, more actions for edit and archive. */
@Composable
private fun PlanRow(plan: ErpExercisePlan, onPractise: () -> Unit, onEdit: () -> Unit, onArchive: () -> Unit) {
    val strings = LocalStrings.current
    val template = ErpTemplate.of(plan.exerciseId)
    var menu by remember { mutableStateOf(false) }
    val minutes = (((plan.defaultSeconds ?: 0L) + 59) / 60).toInt()
    Row(
        Modifier.fillMaxWidth().heightIn(min = 72.dp).clickable(role = Role.Button, onClick = onPractise).padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.size(52.dp).background(MaterialTheme.colorScheme.primaryContainer, RoundedCornerShape(16.dp)),
            contentAlignment = Alignment.Center,
        ) { Icon(painterResource(template.icon), contentDescription = null, tint = MaterialTheme.colorScheme.primary) }
        Spacer(Modifier.width(16.dp))
        Column(Modifier.weight(1f)) {
            Text(erpExerciseTitle(strings, plan.exerciseId, plan.exerciseTitle), style = MaterialTheme.typography.bodyLarge)
            Text(
                strings.string("delayMinutes", "count" to minutes),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                strings.string("erpPlanResist", "response" to plan.preventionCommitment.orEmpty()),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Box {
            IconButton(onClick = { menu = true }) {
                Icon(
                    painterResource(R.drawable.ic_more),
                    contentDescription = strings.string("erpPlanText", "key" to "moreActions"),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                DropdownMenuItem(
                    text = { Text(strings.string("erpPlanText", "key" to "editAction")) },
                    onClick = { menu = false; onEdit() },
                )
                DropdownMenuItem(
                    text = { Text(strings.string("erpPlanText", "key" to "archivePlanAction")) },
                    onClick = { menu = false; onArchive() },
                )
            }
        }
    }
}

/** `_RecentPracticeRow`. */
@Composable
private fun RecentPractice(session: ErpExerciseSession) {
    val strings = LocalStrings.current
    val dates = rememberDates()
    val learning = session.learning.orEmpty()
    val detail = learning.ifEmpty { session.triggerOrExposure.orEmpty() }
    val at = session.createdAt?.local(ZoneId.systemDefault())
    Row(Modifier.fillMaxWidth().semantics(mergeDescendants = true) {}.padding(vertical = 12.dp), verticalAlignment = Alignment.Top) {
        Column(Modifier.weight(1f)) {
            Text(erpExerciseTitle(strings, session.exerciseId, session.exerciseTitle), style = MaterialTheme.typography.bodyLarge)
            if (detail.isNotEmpty()) {
                Text(detail, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
            if (at != null) {
                Text(dates.monthDayTime(at), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Text(
            strings.string("erpPlanRatingChange", "before" to (session.anxietyBefore ?: 0L), "after" to (session.anxietyAfter ?: 0L)),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(start = 12.dp),
        )
    }
}
