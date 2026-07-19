package uz.tarmoqda.feature.jobs.presentation

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import uz.tarmoqda.core.designsystem.CachedStatusChip
import uz.tarmoqda.core.designsystem.ListStatus
import uz.tarmoqda.core.designsystem.PendingSyncChip
import uz.tarmoqda.core.designsystem.TarmoqdaButton
import uz.tarmoqda.core.designsystem.TarmoqdaCard
import uz.tarmoqda.core.designsystem.TarmoqdaTextField
import uz.tarmoqda.core.designsystem.premiumBackground
import uz.tarmoqda.feature.jobs.resources.Res
import uz.tarmoqda.feature.jobs.resources.*

@Composable fun JobSearchScreen(
    state: JobSearchState, 
    onAction: (JobSearchAction) -> Unit, 
    profileCompletionPercent: Int? = null, 
    onOpenProfile: () -> Unit = {}, 
    recommended: RecommendedState? = null, 
    onRetryRecommended: () -> Unit = {}, 
    onOpenSaved: () -> Unit = {},
    onOpenCompanies: () -> Unit = {},
    onOpenApplications: () -> Unit = {},
    onOpenInterviews: () -> Unit = {},
    onOpenNotifications: () -> Unit = {},
    onOpenMessages: () -> Unit = {},
    onOpenSettings: () -> Unit = {},
    unreadNotifications: Int = 0,
    unreadMessages: Int = 0,
    activeApplications: Int = 0,
    upcomingInterviews: Int = 0,
    pendingSyncCount: Int = 0,
) {
    Column(
        Modifier
            .fillMaxSize()
            .premiumBackground()
            .padding(16.dp), 
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // App Header Section
        Row(
            Modifier.fillMaxWidth(), 
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
        ) { 
            Text(
                text = stringResource(Res.string.jobs_title), 
                style = MaterialTheme.typography.headlineMedium, 
                modifier = Modifier.weight(1f)
            )
            TextButton(onClick = onOpenSettings) {
                Text(stringResource(Res.string.jobs_settings), style = MaterialTheme.typography.bodyMedium)
            }
            Spacer(Modifier.width(4.dp))
            OutlinedButton(onClick = onOpenProfile) { 
                Text(stringResource(Res.string.jobs_profile), style = MaterialTheme.typography.bodyMedium) 
            } 
        }

        PendingSyncChip(pendingSyncCount, stringResource(Res.string.jobs_pending_sync, pendingSyncCount))

        // Navigation Quick Actions Row
        Row(
            Modifier.fillMaxWidth(), 
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(onClick = onOpenApplications, modifier = Modifier.weight(1f)) {
                Text(stringResource(Res.string.jobs_applications), style = MaterialTheme.typography.bodySmall)
                CountBadge(activeApplications)
            }
            OutlinedButton(onClick = onOpenInterviews, modifier = Modifier.weight(1f)) {
                Text(stringResource(Res.string.jobs_interviews), style = MaterialTheme.typography.bodySmall)
                CountBadge(upcomingInterviews)
            }
            OutlinedButton(onClick = onOpenSaved, modifier = Modifier.weight(1f)) {
                Text(stringResource(Res.string.jobs_saved), style = MaterialTheme.typography.bodySmall)
            }
            OutlinedButton(onClick = onOpenCompanies, modifier = Modifier.weight(1f)) {
                Text(stringResource(Res.string.jobs_companies), style = MaterialTheme.typography.bodySmall)
            }
        }
        
        Row(
            Modifier.fillMaxWidth(), 
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            TextButton(onClick = onOpenNotifications, modifier = Modifier.weight(1f)) {
                Text(stringResource(Res.string.jobs_notifications), style = MaterialTheme.typography.bodySmall)
                CountBadge(unreadNotifications)
            }
            TextButton(onClick = onOpenMessages, modifier = Modifier.weight(1f)) {
                Text(stringResource(Res.string.jobs_messages), style = MaterialTheme.typography.bodySmall)
                CountBadge(unreadMessages)
            }
        }

        // Profile Completion Notice
        profileCompletionPercent?.takeIf { it < 100 }?.let { percent -> 
            TarmoqdaCard(Modifier.fillMaxWidth(), onClick = onOpenProfile) { 
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) { 
                    Text(
                        stringResource(Res.string.jobs_profile_completion, percent),
                        style = MaterialTheme.typography.titleMedium
                    )
                    LinearProgressIndicator(
                        progress = { percent / 100f }, 
                        modifier = Modifier.fillMaxWidth(),
                        color = MaterialTheme.colorScheme.primary,
                        trackColor = MaterialTheme.colorScheme.surfaceVariant
                    ) 
                } 
            } 
        }
        
        // Recommended Jobs Section
        recommended?.let { 
            RecommendedSection(it, onRetryRecommended, onOpenProfile) { onAction(JobSearchAction.OpenJob(it)) } 
        }

        // Search Input
        TarmoqdaTextField(
            value = state.filters.query, 
            onValueChange = { onAction(JobSearchAction.QueryChanged(it)) }, 
            label = stringResource(Res.string.jobs_search), 
            modifier = Modifier.fillMaxWidth(), 
            singleLine = true
        )
        
        // Offline Status
        CachedStatusChip(state.isOffline, stringResource(if (state.isStale) Res.string.jobs_cached_stale else Res.string.jobs_cached))
        
        // Filters chips
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("fulltime" to Res.string.jobs_full_time, "remote" to Res.string.jobs_remote).forEach { (value, label) ->
                FilterChip(
                    selected = state.filters.type == value || state.filters.workMode == value,
                    onClick = {
                        val next = if (value == "remote") {
                            state.filters.copy(workMode = if (state.filters.workMode == value) null else value)
                        } else {
                            state.filters.copy(type = if (state.filters.type == value) null else value)
                        }
                        onAction(JobSearchAction.FiltersChanged(next))
                    },
                    label = { Text(stringResource(label)) }
                )
            }
        }

        // Experience level chips — backend enum: junior | mid | senior
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("junior" to Res.string.jobs_level_junior, "mid" to Res.string.jobs_level_mid, "senior" to Res.string.jobs_level_senior).forEach { (value, label) ->
                FilterChip(
                    selected = state.filters.experienceLevel == value,
                    onClick = {
                        onAction(JobSearchAction.FiltersChanged(state.filters.copy(experienceLevel = if (state.filters.experienceLevel == value) null else value)))
                    },
                    label = { Text(stringResource(label)) }
                )
            }
        }

        // Salary range — digits only, debounced like the text query
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TarmoqdaTextField(
                value = state.filters.salaryMinimum?.toString().orEmpty(),
                onValueChange = { raw ->
                    val amount = raw.filter(Char::isDigit).take(9).toIntOrNull()
                    onAction(JobSearchAction.FiltersChanged(state.filters.copy(salaryMinimum = amount), debounce = true))
                },
                label = stringResource(Res.string.jobs_salary_min),
                modifier = Modifier.weight(1f),
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            )
            TarmoqdaTextField(
                value = state.filters.salaryMaximum?.toString().orEmpty(),
                onValueChange = { raw ->
                    val amount = raw.filter(Char::isDigit).take(9).toIntOrNull()
                    onAction(JobSearchAction.FiltersChanged(state.filters.copy(salaryMaximum = amount), debounce = true))
                },
                label = stringResource(Res.string.jobs_salary_max),
                modifier = Modifier.weight(1f),
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            )
        }
        
        // Jobs count indicator
        Text(
            text = stringResource(Res.string.jobs_results, state.total), 
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        
        // Jobs results status/list
        ListStatus(
            loading = state.isLoading && state.jobs.isEmpty(), 
            errorMessage = if (state.error != null && state.jobs.isEmpty()) stringResource(Res.string.jobs_error) else null, 
            retryLabel = stringResource(Res.string.jobs_retry), 
            onRetry = { onAction(JobSearchAction.Retry) }, 
            emptyMessage = if (!state.isLoading && state.error == null && state.jobs.isEmpty()) stringResource(Res.string.jobs_empty) else null
        )
        
        LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.weight(1f)) {
            items(state.jobs, key = { it.id }) { job -> 
                JobCard(job) { onAction(JobSearchAction.OpenJob(it)) } 
            }
            if (state.hasMore && state.jobs.isNotEmpty()) {
                item { 
                    TarmoqdaButton(
                        text = stringResource(if (state.isLoadingMore) Res.string.jobs_loading_more else Res.string.jobs_load_more), 
                        onClick = { onAction(JobSearchAction.LoadMore) }, 
                        enabled = !state.isLoadingMore, 
                        modifier = Modifier.fillMaxWidth()
                    ) 
                }
            }
            state.loadMoreError?.let { 
                item { 
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(8.dp),
                        horizontalAlignment = androidx.compose.ui.Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(stringResource(Res.string.jobs_load_more_error), color = MaterialTheme.colorScheme.error)
                        OutlinedButton(onClick = { onAction(JobSearchAction.LoadMore) }) { 
                            Text(stringResource(Res.string.jobs_retry)) 
                        } 
                    }
                } 
            }
        }
    }
}

@Composable private fun CountBadge(count: Int) {
    if (count > 0) {
        Spacer(Modifier.width(6.dp))
        Badge { Text(if (count > 99) "99+" else count.toString()) }
    }
}

@Composable private fun uz.tarmoqda.feature.jobs.domain.Salary?.display(): String {
    if (this == null || !visible || (minimum == null && maximum == null)) return stringResource(Res.string.jobs_salary_negotiable)
    val min = minimum?.let(::shortSalary); val max = maximum?.let(::shortSalary)
    return when { min != null && max != null -> "$min–$max UZS"; min != null -> stringResource(Res.string.jobs_salary_from, min); else -> stringResource(Res.string.jobs_salary_up_to, max.orEmpty()) }
}
private fun shortSalary(value: Int): String = when { value >= 1_000_000 -> "${value / 1_000_000.0}".trimEnd('0').trimEnd('.') + " mln"; value >= 1_000 -> "${value / 1_000}k"; else -> value.toString() }

