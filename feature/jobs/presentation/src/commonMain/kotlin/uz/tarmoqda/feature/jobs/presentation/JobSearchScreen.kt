package uz.tarmoqda.feature.jobs.presentation

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import uz.tarmoqda.core.designsystem.CachedStatusChip
import uz.tarmoqda.core.designsystem.ListStatus
import uz.tarmoqda.core.designsystem.TarmoqdaButton
import uz.tarmoqda.core.designsystem.TarmoqdaCard
import uz.tarmoqda.core.designsystem.TarmoqdaTextField
import uz.tarmoqda.feature.jobs.resources.Res
import uz.tarmoqda.feature.jobs.resources.*

@Composable fun JobSearchScreen(state: JobSearchState, onAction: (JobSearchAction) -> Unit, profileCompletionPercent: Int? = null, onOpenProfile: () -> Unit = {}, recommended: RecommendedState? = null, onRetryRecommended: () -> Unit = {}, onOpenSaved: () -> Unit = {}, onOpenApplications: () -> Unit = {}, onOpenInterviews: () -> Unit = {}, onOpenNotifications: () -> Unit = {}, onOpenMessages: () -> Unit = {}, onOpenSettings: () -> Unit = {}) {
    Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) { Text(stringResource(Res.string.jobs_title), style = MaterialTheme.typography.headlineMedium, modifier = Modifier.weight(1f)); TextButton(onOpenSaved) { Text(stringResource(Res.string.jobs_saved)) }; OutlinedButton(onOpenProfile) { Text(stringResource(Res.string.jobs_profile)) } }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) { OutlinedButton(onOpenApplications, Modifier.weight(1f)) { Text(stringResource(Res.string.jobs_applications)) }; OutlinedButton(onOpenInterviews, Modifier.weight(1f)) { Text(stringResource(Res.string.jobs_interviews)) } }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) { TextButton(onOpenNotifications, Modifier.weight(1f)) { Text(stringResource(Res.string.jobs_notifications)) }; TextButton(onOpenMessages, Modifier.weight(1f)) { Text(stringResource(Res.string.jobs_messages)) }; TextButton(onOpenSettings, Modifier.weight(1f)) { Text(stringResource(Res.string.jobs_settings)) } }
        profileCompletionPercent?.takeIf { it < 100 }?.let { percent -> TarmoqdaCard(Modifier.fillMaxWidth(), onClick = onOpenProfile) { Column(Modifier.padding(14.dp)) { Text(stringResource(Res.string.jobs_profile_completion, percent)); LinearProgressIndicator({ percent / 100f }, Modifier.fillMaxWidth()) } } }
        recommended?.let { RecommendedSection(it, onRetryRecommended, onOpenProfile) { onAction(JobSearchAction.OpenJob(it)) } }
        TarmoqdaTextField(state.filters.query, { onAction(JobSearchAction.QueryChanged(it)) }, label = stringResource(Res.string.jobs_search), modifier = Modifier.fillMaxWidth(), singleLine = true)
        CachedStatusChip(state.isOffline, stringResource(if (state.isStale) Res.string.jobs_cached_stale else Res.string.jobs_cached))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("fulltime" to Res.string.jobs_full_time, "remote" to Res.string.jobs_remote).forEach { (value, label) -> FilterChip(selected = state.filters.type == value || state.filters.workMode == value, onClick = { val next = if (value == "remote") state.filters.copy(workMode = if (state.filters.workMode == value) null else value) else state.filters.copy(type = if (state.filters.type == value) null else value); onAction(JobSearchAction.FiltersChanged(next)) }, label = { Text(stringResource(label)) }) }
        }
        Text(stringResource(Res.string.jobs_results, state.total), color = MaterialTheme.colorScheme.onSurfaceVariant)
        ListStatus(loading = state.isLoading && state.jobs.isEmpty(), errorMessage = if (state.error != null && state.jobs.isEmpty()) stringResource(Res.string.jobs_error) else null, retryLabel = stringResource(Res.string.jobs_retry), onRetry = { onAction(JobSearchAction.Retry) }, emptyMessage = if (!state.isLoading && state.error == null && state.jobs.isEmpty()) stringResource(Res.string.jobs_empty) else null)
        LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.weight(1f)) {
            items(state.jobs, key = { it.id }) { job -> JobCard(job) { onAction(JobSearchAction.OpenJob(it)) } }
            if (state.hasMore && state.jobs.isNotEmpty()) item { TarmoqdaButton(text = stringResource(if (state.isLoadingMore) Res.string.jobs_loading_more else Res.string.jobs_load_more), onClick = { onAction(JobSearchAction.LoadMore) }, enabled = !state.isLoadingMore, modifier = Modifier.fillMaxWidth()) }
            state.loadMoreError?.let { item { Text(stringResource(Res.string.jobs_load_more_error), color = MaterialTheme.colorScheme.error); OutlinedButton({ onAction(JobSearchAction.LoadMore) }) { Text(stringResource(Res.string.jobs_retry)) } } }
        }
    }
}

@Composable private fun uz.tarmoqda.feature.jobs.domain.Salary?.display(): String {
    if (this == null || !visible || (minimum == null && maximum == null)) return stringResource(Res.string.jobs_salary_negotiable)
    val min = minimum?.let(::shortSalary); val max = maximum?.let(::shortSalary)
    return when { min != null && max != null -> "$min–$max UZS"; min != null -> stringResource(Res.string.jobs_salary_from, min); else -> stringResource(Res.string.jobs_salary_up_to, max.orEmpty()) }
}
private fun shortSalary(value: Int): String = when { value >= 1_000_000 -> "${value / 1_000_000.0}".trimEnd('0').trimEnd('.') + " mln"; value >= 1_000 -> "${value / 1_000}k"; else -> value.toString() }
