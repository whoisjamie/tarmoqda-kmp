package uz.tarmoqda.feature.jobs.presentation

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import uz.tarmoqda.core.designsystem.CachedStatusChip
import uz.tarmoqda.core.designsystem.ListStatus
import uz.tarmoqda.core.designsystem.ScreenHeader
import uz.tarmoqda.core.designsystem.TarmoqdaButton
import uz.tarmoqda.core.designsystem.TarmoqdaCard
import uz.tarmoqda.core.designsystem.TarmoqdaStatusBadge
import uz.tarmoqda.core.designsystem.TarmoqdaTextField
import uz.tarmoqda.core.designsystem.premiumBackground
import uz.tarmoqda.feature.jobs.domain.Company
import uz.tarmoqda.feature.jobs.domain.Job
import uz.tarmoqda.feature.jobs.resources.Res
import uz.tarmoqda.feature.jobs.resources.*

@Composable fun RecommendedSection(state: RecommendedState, onRetry: () -> Unit, onProfile: () -> Unit, onJob: (String) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(stringResource(Res.string.jobs_recommended), style = MaterialTheme.typography.titleLarge)
        when {
            state.loading -> LinearProgressIndicator(Modifier.fillMaxWidth())
            state.needsProfile -> TarmoqdaCard(Modifier.fillMaxWidth(), onClick = onProfile) { Text(stringResource(Res.string.jobs_recommended_profile), Modifier.padding(14.dp)) }
            state.error != null -> Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { Text(stringResource(Res.string.jobs_recommended_error), Modifier.weight(1f)); TextButton(onRetry) { Text(stringResource(Res.string.jobs_retry)) } }
            state.jobs.isEmpty() -> Text(stringResource(Res.string.jobs_recommended_empty), color = MaterialTheme.colorScheme.onSurfaceVariant)
            else -> state.jobs.take(3).forEach { JobCard(it, onJob) }
        }
    }
}

@Composable fun SavedJobsScreen(state: SavedJobsState, onBack: () -> Unit, onRetry: () -> Unit, onMore: () -> Unit, onOpen: (String) -> Unit, onRemove: (String) -> Unit) {
    Column(
        Modifier
            .fillMaxSize()
            .premiumBackground()
            .padding(16.dp), 
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        ScreenHeader(stringResource(Res.string.jobs_saved), onBack)
        CachedStatusChip(state.offline, stringResource(Res.string.jobs_cached))
        ListStatus(loading = state.loading, errorMessage = if (state.error != null && state.jobs.isEmpty()) stringResource(Res.string.jobs_error) else null, retryLabel = stringResource(Res.string.jobs_retry), onRetry = onRetry, emptyMessage = if (state.jobs.isEmpty()) stringResource(Res.string.jobs_saved_empty) else null)
        LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            items(state.jobs, key = Job::id) { job ->
                TarmoqdaCard(modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        JobSummary(job, modifier = Modifier.clickable { onOpen(job.id) }.fillMaxWidth())
                        HorizontalDivider()
                        TextButton(
                            onClick = { onRemove(job.id) }, 
                            enabled = state.mutationJobId == null,
                            colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                        ) { 
                            Text(stringResource(Res.string.jobs_unsave), style = MaterialTheme.typography.bodyMedium) 
                        }
                    }
                }
            }
            if (state.hasMore && state.jobs.isNotEmpty()) {
                item { 
                    TarmoqdaButton(
                        text = stringResource(if (state.loadingMore) Res.string.jobs_loading_more else Res.string.jobs_load_more), 
                        onClick = onMore, 
                        enabled = !state.loadingMore, 
                        modifier = Modifier.fillMaxWidth()
                    ) 
                }
            }
        }
    }
}

@Composable fun CompanyScreen(
    state: CompanyState,
    onBack: () -> Unit,
    onRetry: () -> Unit,
    onJob: (String) -> Unit,
    report: ReportState? = null,
    onReport: (ReportAction) -> Unit = {},
) {
    report?.let { ReportDialog(it, onReport) }
    Column(
        Modifier
            .fillMaxSize()
            .premiumBackground()
            .padding(16.dp), 
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        ScreenHeader(stringResource(Res.string.jobs_profile), onBack)
        
        when { 
            state.loading -> Box(Modifier.fillMaxSize(), contentAlignment = androidx.compose.ui.Alignment.Center) { CircularProgressIndicator() }
            state.error != null -> { 
                Column(
                    modifier = Modifier.fillMaxSize(), 
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = androidx.compose.ui.Alignment.CenterHorizontally
                ) {
                    Text(stringResource(Res.string.company_unavailable), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(16.dp))
                    TarmoqdaButton(text = stringResource(Res.string.jobs_retry), onClick = onRetry, modifier = Modifier.fillMaxWidth()) 
                }
            } 
            else -> state.snapshot?.let { snapshot ->
                val company = snapshot.company
                LazyColumn(verticalArrangement = Arrangement.spacedBy(16.dp), modifier = Modifier.fillMaxSize()) {
                    item { 
                        TarmoqdaCard(modifier = Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
                                ) {
                                    Text(company.name, style = MaterialTheme.typography.headlineMedium)
                                    if (company.verified) {
                                        uz.tarmoqda.core.designsystem.TarmoqdaStatusBadge(
                                            label = stringResource(Res.string.company_verified),
                                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                                        )
                                    }
                                }
                                company.bio?.takeIf(String::isNotBlank)?.let { Text(it, style = MaterialTheme.typography.bodyMedium) }
                                company.address?.takeIf(String::isNotBlank)?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                                if (snapshot.fromCache) {
                                    Spacer(Modifier.height(4.dp))
                                    AssistChip(onClick = {}, label = { Text(stringResource(Res.string.jobs_cached)) })
                                }
                            }
                        }
                    }
                    item { 
                        Text(
                            stringResource(Res.string.company_open_jobs, snapshot.jobs.size), 
                            style = MaterialTheme.typography.titleLarge
                        ) 
                    }
                    if (snapshot.jobs.isEmpty()) {
                        item { Text(stringResource(Res.string.company_no_jobs), style = MaterialTheme.typography.bodyMedium) }
                    } else {
                        items(snapshot.jobs, key = Job::id) { JobCard(it, onJob) }
                    }
                    if (report != null) {
                        item {
                            TextButton(
                                onClick = { onReport(ReportAction.Open) },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(stringResource(Res.string.report_action), color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            } 
        }
    }
}

@Composable fun CompanySearchScreen(state: CompanySearchState, onBack: () -> Unit, onAction: (CompanySearchAction) -> Unit) {
    Column(
        Modifier
            .fillMaxSize()
            .premiumBackground()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        ScreenHeader(stringResource(Res.string.company_search_title), onBack)
        TarmoqdaTextField(
            value = state.query,
            onValueChange = { onAction(CompanySearchAction.QueryChanged(it)) },
            label = stringResource(Res.string.company_search_hint),
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
        )
        CachedStatusChip(state.isOffline, stringResource(Res.string.jobs_cached))
        ListStatus(
            loading = state.isLoading && state.companies.isEmpty(),
            errorMessage = if (state.error != null && state.companies.isEmpty()) stringResource(Res.string.company_search_error) else null,
            retryLabel = stringResource(Res.string.jobs_retry),
            onRetry = { onAction(CompanySearchAction.Retry) },
            emptyMessage = if (!state.isLoading && state.error == null && state.companies.isEmpty()) stringResource(Res.string.company_search_empty) else null,
        )
        LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            items(state.companies, key = Company::id) { company ->
                CompanyResultCard(company) { onAction(CompanySearchAction.OpenCompany(company.id)) }
            }
            if (state.hasMore && state.companies.isNotEmpty()) {
                item {
                    TarmoqdaButton(
                        text = stringResource(if (state.isLoadingMore) Res.string.jobs_loading_more else Res.string.jobs_load_more),
                        onClick = { onAction(CompanySearchAction.LoadMore) },
                        enabled = !state.isLoadingMore,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
    }
}

@Composable private fun CompanyResultCard(company: Company, onOpen: () -> Unit) {
    TarmoqdaCard(modifier = Modifier.fillMaxWidth(), onClick = onOpen) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(company.name, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                if (company.verified) {
                    TarmoqdaStatusBadge(
                        label = stringResource(Res.string.company_verified),
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                }
            }
            company.bio?.takeIf(String::isNotBlank)?.let {
                Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
            company.address?.takeIf(String::isNotBlank)?.let {
                Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable internal fun JobCard(job: Job, onOpen: (String) -> Unit) {
    TarmoqdaCard(modifier = Modifier.fillMaxWidth(), onClick = { onOpen(job.id) }) {
        JobSummary(job, modifier = Modifier.padding(16.dp))
    }
}

/** Title/company/type-workMode summary block shared by [JobCard] and the saved-jobs list. */
@Composable private fun JobSummary(job: Job, modifier: Modifier = Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(job.title, style = MaterialTheme.typography.titleMedium)
        job.company?.name?.takeIf(String::isNotBlank)?.let { Text(it, style = MaterialTheme.typography.bodyMedium) }
        Text(listOfNotNull(job.type, job.workMode).joinToString(" • "), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}


