package uz.tarmoqda.feature.jobs.presentation

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import uz.tarmoqda.core.designsystem.CachedStatusChip
import uz.tarmoqda.core.designsystem.ListStatus
import uz.tarmoqda.core.designsystem.ScreenHeader
import uz.tarmoqda.core.designsystem.rememberTarmoqdaHaptics
import uz.tarmoqda.core.designsystem.TarmoqdaEmptyState
import uz.tarmoqda.core.designsystem.TarmoqdaListSkeleton
import uz.tarmoqda.core.designsystem.TarmoqdaRefreshBox
import uz.tarmoqda.core.designsystem.PendingSyncChip
import uz.tarmoqda.core.designsystem.TarmoqdaButton
import uz.tarmoqda.core.designsystem.TarmoqdaCard
import uz.tarmoqda.core.designsystem.TarmoqdaIcons
import uz.tarmoqda.core.designsystem.TarmoqdaSizes
import uz.tarmoqda.core.designsystem.TarmoqdaSpacing
import uz.tarmoqda.core.designsystem.TarmoqdaTextField
import uz.tarmoqda.feature.jobs.domain.JobFilters
import uz.tarmoqda.feature.jobs.resources.Res
import uz.tarmoqda.feature.jobs.resources.*

/**
 * The Jobs tab: intent-driven search.
 *
 * Since the Home/Jobs split (ADR 0007) this screen owns only discovery — the profile card,
 * activity counters and cross-feature entry points it used to host now live on Home. Filters moved
 * off the scrolling list into [JobFilterSheet] so the result list starts near the top of the
 * viewport instead of below four rows of controls, and so salary and experience have somewhere to
 * live without pushing results further down.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable fun JobSearchScreen(
    state: JobSearchState,
    onAction: (JobSearchAction) -> Unit,
    onOpenSaved: () -> Unit = {},
    onOpenCompanies: () -> Unit = {},
    onOpenNotifications: () -> Unit = {},
    unreadNotifications: Int = 0,
    pendingSyncCount: Int = 0,
    listState: LazyListState = rememberLazyListState(),
) {
    var filtersVisible by remember { mutableStateOf(false) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()

    Column(Modifier.fillMaxSize()) {
        JobSearchTopBar(
            filters = state.filters,
            onAction = onAction,
            onOpenFilters = { filtersVisible = true },
            onOpenNotifications = onOpenNotifications,
            onOpenSaved = onOpenSaved,
            onOpenCompanies = onOpenCompanies,
            unreadNotifications = unreadNotifications,
        )
        TarmoqdaRefreshBox(
            isRefreshing = state.isRefreshing,
            onRefresh = { onAction(JobSearchAction.Refresh) },
        ) {
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = TarmoqdaSpacing.md,
                    end = TarmoqdaSpacing.md,
                    top = TarmoqdaSpacing.sm,
                    bottom = TarmoqdaSpacing.lg,
                ),
                verticalArrangement = Arrangement.spacedBy(TarmoqdaSpacing.sm),
            ) {
                item { PendingSyncChip(pendingSyncCount, stringResource(Res.string.jobs_pending_sync, pendingSyncCount)) }
                item { CachedStatusChip(state.isOffline, stringResource(if (state.isStale) Res.string.jobs_cached_stale else Res.string.jobs_cached)) }
                item {
                    Text(
                        text = stringResource(Res.string.jobs_results, state.total),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                // Initial load only: a pull-refresh keeps the existing rows, and the pull indicator
                // already reports that work is in flight.
                if (state.isLoading && state.jobs.isEmpty()) {
                    item { TarmoqdaListSkeleton(count = 5) }
                }
                if (state.error != null && state.jobs.isEmpty()) {
                    item {
                        ListStatus(
                            loading = false,
                            errorMessage = stringResource(Res.string.jobs_error),
                            retryLabel = stringResource(Res.string.jobs_retry),
                            onRetry = { onAction(JobSearchAction.Retry) },
                        )
                    }
                }
                if (!state.isLoading && state.error == null && state.jobs.isEmpty()) {
                    item {
                        TarmoqdaEmptyState(
                            icon = TarmoqdaIcons.Briefcase,
                            title = stringResource(Res.string.jobs_empty_title),
                            description = stringResource(Res.string.jobs_empty),
                        )
                    }
                }
                items(state.jobs, key = { it.id }) { job -> JobCard(job) { id -> onAction(JobSearchAction.OpenJob(id)) } }
                if (state.hasMore && state.jobs.isNotEmpty()) {
                    item {
                        TarmoqdaButton(
                            text = stringResource(if (state.isLoadingMore) Res.string.jobs_loading_more else Res.string.jobs_load_more),
                            onClick = { onAction(JobSearchAction.LoadMore) },
                            enabled = !state.isLoadingMore,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
                state.loadMoreError?.let {
                    item {
                        TarmoqdaCard(Modifier.fillMaxWidth()) {
                            Column(Modifier.fillMaxWidth().padding(TarmoqdaSpacing.md), horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(stringResource(Res.string.jobs_load_more_error), color = MaterialTheme.colorScheme.error)
                                TextButton(onClick = { onAction(JobSearchAction.LoadMore) }) { Text(stringResource(Res.string.jobs_retry)) }
                            }
                        }
                    }
                }
            }
        }
    }

    if (filtersVisible) {
        ModalBottomSheet(
            onDismissRequest = { filtersVisible = false },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surface,
        ) {
            JobFilterSheet(
                filters = state.filters,
                total = state.total,
                onApply = { next ->
                    onAction(JobSearchAction.FiltersChanged(next))
                    scope.launch { sheetState.hide() }.invokeOnCompletion { filtersVisible = false }
                },
            )
        }
    }
}

@Composable
private fun JobSearchTopBar(
    filters: JobFilters,
    onAction: (JobSearchAction) -> Unit,
    onOpenFilters: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenSaved: () -> Unit,
    onOpenCompanies: () -> Unit,
    unreadNotifications: Int,
) {
    Surface(color = MaterialTheme.colorScheme.surface) {
        Column(Modifier.fillMaxWidth().padding(horizontal = TarmoqdaSpacing.md)) {
            ScreenHeader(
                title = stringResource(Res.string.jobs_title),
                onBack = null,
                // Two trailing icons, so the title is kept clear of 48dp on each side twice over.
                titleModifier = Modifier.padding(horizontal = TarmoqdaSizes.minimumTouchTarget),
                style = MaterialTheme.typography.titleLarge,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onOpenSaved) {
                        Icon(TarmoqdaIcons.Star, contentDescription = stringResource(Res.string.jobs_saved))
                    }
                    NotificationBellButton(unreadNotifications, onOpenNotifications)
                }
            }
            Row(
                Modifier.fillMaxWidth().padding(bottom = TarmoqdaSpacing.sm),
                horizontalArrangement = Arrangement.spacedBy(TarmoqdaSpacing.xs),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TarmoqdaTextField(
                    value = filters.query,
                    onValueChange = { onAction(JobSearchAction.QueryChanged(it)) },
                    label = stringResource(Res.string.jobs_search),
                    modifier = Modifier.weight(1f),
                    singleLine = true,
                )
                FilterButton(activeCount = filters.activeCount, onClick = onOpenFilters)
            }
            Row(
                Modifier.fillMaxWidth().padding(bottom = TarmoqdaSpacing.sm),
                horizontalArrangement = Arrangement.spacedBy(TarmoqdaSpacing.xs),
            ) {
                TextButton(onClick = onOpenCompanies) {
                    Text(stringResource(Res.string.jobs_companies), style = MaterialTheme.typography.labelMedium)
                }
            }
        }
    }
}

/** Filter trigger carrying the active-filter count, so the sheet's effect stays visible when closed. */
@Composable
private fun FilterButton(activeCount: Int, onClick: () -> Unit) {
    BadgedBox(
        badge = { if (activeCount > 0) Badge { Text(activeCount.toString()) } },
    ) {
        FilledTonalIconButton(
            onClick = onClick,
            modifier = Modifier.size(TarmoqdaSizes.minimumTouchTarget),
        ) {
            Icon(TarmoqdaIcons.Sliders, contentDescription = stringResource(Res.string.jobs_filters))
        }
    }
}

/**
 * Notification centre entry point, shared by the Jobs top bar and the Home header.
 *
 * Public rather than internal because Home lives in `composeApp` — features may not depend on one
 * another, so the app shell reuses this directly instead of a second copy of the same control.
 * The dot never replaces the spoken count.
 */
@Composable
fun NotificationBellButton(unread: Int, onClick: () -> Unit) {
    BadgedBox(badge = { if (unread > 0) Badge() }) {
        IconButton(onClick = onClick) {
            Icon(
                imageVector = TarmoqdaIcons.Bell,
                contentDescription = if (unread > 0) {
                    stringResource(Res.string.jobs_notifications_unread, unread)
                } else {
                    stringResource(Res.string.jobs_notifications)
                },
            )
        }
    }
}

/**
 * Filter sheet: job type, work mode, experience and salary.
 *
 * Edits are staged locally and only committed on "apply", so each toggle does not fire a search
 * request while the sheet is open.
 */
@Composable
private fun JobFilterSheet(
    filters: JobFilters,
    total: Int,
    onApply: (JobFilters) -> Unit,
) {
    var draft by remember(filters) { mutableStateOf(filters) }

    Column(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = TarmoqdaSpacing.md)
            .padding(bottom = TarmoqdaSpacing.lg),
        verticalArrangement = Arrangement.spacedBy(TarmoqdaSpacing.md),
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = stringResource(Res.string.jobs_filters),
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.weight(1f),
            )
            TextButton(onClick = { draft = JobFilters(query = draft.query) }) {
                Text(stringResource(Res.string.jobs_filters_reset))
            }
        }

        FilterGroup(stringResource(Res.string.jobs_filter_type)) {
            listOf(
                "fulltime" to Res.string.jobs_full_time,
                "parttime" to Res.string.jobs_part_time,
                "contract" to Res.string.jobs_contract,
                "internship" to Res.string.jobs_internship,
            ).forEach { (value, label) ->
                FilterChip(
                    selected = draft.type == value,
                    onClick = { draft = draft.copy(type = if (draft.type == value) null else value) },
                    label = { Text(stringResource(label)) },
                )
            }
        }

        FilterGroup(stringResource(Res.string.jobs_filter_work_mode)) {
            listOf(
                "onsite" to Res.string.jobs_onsite,
                "hybrid" to Res.string.jobs_hybrid,
                "remote" to Res.string.jobs_remote,
            ).forEach { (value, label) ->
                FilterChip(
                    selected = draft.workMode == value,
                    onClick = { draft = draft.copy(workMode = if (draft.workMode == value) null else value) },
                    label = { Text(stringResource(label)) },
                )
            }
        }

        FilterGroup(stringResource(Res.string.jobs_filter_experience)) {
            listOf(
                "junior" to Res.string.jobs_level_junior,
                "mid" to Res.string.jobs_level_mid,
                "senior" to Res.string.jobs_level_senior,
            ).forEach { (value, label) ->
                FilterChip(
                    selected = draft.experienceLevel == value,
                    onClick = { draft = draft.copy(experienceLevel = if (draft.experienceLevel == value) null else value) },
                    label = { Text(stringResource(label)) },
                )
            }
        }

        Text(stringResource(Res.string.jobs_filter_salary), style = MaterialTheme.typography.titleSmall)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(TarmoqdaSpacing.xs)) {
            TarmoqdaTextField(
                value = draft.salaryMinimum?.toString().orEmpty(),
                onValueChange = { raw -> draft = draft.copy(salaryMinimum = raw.filter(Char::isDigit).take(9).toIntOrNull()) },
                label = stringResource(Res.string.jobs_salary_min),
                modifier = Modifier.weight(1f),
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            )
            TarmoqdaTextField(
                value = draft.salaryMaximum?.toString().orEmpty(),
                onValueChange = { raw -> draft = draft.copy(salaryMaximum = raw.filter(Char::isDigit).take(9).toIntOrNull()) },
                label = stringResource(Res.string.jobs_salary_max),
                modifier = Modifier.weight(1f),
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            )
        }

        val haptics = rememberTarmoqdaHaptics()
        TarmoqdaButton(
            text = stringResource(Res.string.jobs_filters_apply, total),
            onClick = { haptics.toggleOn(); onApply(draft) },
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FilterGroup(title: String, content: @Composable FlowRowScope.() -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(TarmoqdaSpacing.xs)) {
        Text(title, style = MaterialTheme.typography.titleSmall)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(TarmoqdaSpacing.xs), content = content)
    }
}

/** Shared by the search list, saved list and company listings — see [JobCard]'s summary block. */
@Composable internal fun uz.tarmoqda.feature.jobs.domain.Salary?.display(): String {
    if (this == null || !visible || (minimum == null && maximum == null)) return stringResource(Res.string.jobs_salary_negotiable)
    val min = minimum?.let(::shortSalary); val max = maximum?.let(::shortSalary)
    return when { min != null && max != null -> "$min–$max UZS"; min != null -> stringResource(Res.string.jobs_salary_from, min); else -> stringResource(Res.string.jobs_salary_up_to, max.orEmpty()) }
}
private fun shortSalary(value: Int): String = when { value >= 1_000_000 -> "${value / 1_000_000.0}".trimEnd('0').trimEnd('.') + " mln"; value >= 1_000 -> "${value / 1_000}k"; else -> value.toString() }
