package uz.tarmoqda.feature.jobs.presentation

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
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
import uz.tarmoqda.core.designsystem.PillTone
import uz.tarmoqda.core.designsystem.ScreenHeader
import uz.tarmoqda.core.designsystem.TarmoqdaCrest
import uz.tarmoqda.core.designsystem.TarmoqdaPill
import uz.tarmoqda.core.designsystem.SectionHeader
import uz.tarmoqda.core.designsystem.StatePanel
import uz.tarmoqda.core.designsystem.TarmoqdaButton
import uz.tarmoqda.core.designsystem.TarmoqdaCard
import uz.tarmoqda.core.designsystem.TarmoqdaStatusBadge
import uz.tarmoqda.core.designsystem.TarmoqdaTextField
import uz.tarmoqda.core.designsystem.TarmoqdaSpacing
import uz.tarmoqda.core.designsystem.premiumBackground
import uz.tarmoqda.feature.jobs.domain.Company
import uz.tarmoqda.feature.jobs.domain.Job
import uz.tarmoqda.feature.jobs.resources.Res
import uz.tarmoqda.feature.jobs.resources.*

@Composable fun RecommendedSection(state: RecommendedState, onRetry: () -> Unit, onProfile: () -> Unit, onJob: (String) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(TarmoqdaSpacing.sm)) {
        SectionHeader(title = stringResource(Res.string.jobs_recommended))
        when {
            state.loading -> LinearProgressIndicator(Modifier.fillMaxWidth().height(4.dp))
            state.needsProfile -> TarmoqdaCard(Modifier.fillMaxWidth(), onClick = onProfile) { Text(stringResource(Res.string.jobs_recommended_profile), Modifier.padding(TarmoqdaSpacing.md)) }
            state.error != null -> TarmoqdaCard(Modifier.fillMaxWidth()) {
                Row(Modifier.padding(TarmoqdaSpacing.md), horizontalArrangement = Arrangement.spacedBy(TarmoqdaSpacing.xs), verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(Res.string.jobs_recommended_error), Modifier.weight(1f))
                    TextButton(onRetry) { Text(stringResource(Res.string.jobs_retry)) }
                }
            }
            state.jobs.isEmpty() -> Text(stringResource(Res.string.jobs_recommended_empty), color = MaterialTheme.colorScheme.onSurfaceVariant)
            else -> LazyRow(horizontalArrangement = Arrangement.spacedBy(TarmoqdaSpacing.sm)) {
                items(state.jobs.take(3), key = Job::id) { job -> JobCard(job, Modifier.width(280.dp), onJob) }
            }
        }
    }
}

@Composable fun SavedJobsScreen(state: SavedJobsState, onBack: () -> Unit, onRetry: () -> Unit, onMore: () -> Unit, onOpen: (String) -> Unit, onRemove: (String) -> Unit) {
    LazyColumn(
        modifier = Modifier.fillMaxSize().premiumBackground(),
        contentPadding = PaddingValues(horizontal = TarmoqdaSpacing.lg, vertical = TarmoqdaSpacing.md),
        verticalArrangement = Arrangement.spacedBy(TarmoqdaSpacing.md),
    ) {
        item { ScreenHeader(stringResource(Res.string.jobs_saved), onBack) }
        item { CachedStatusChip(state.offline, stringResource(Res.string.jobs_cached)) }
        item {
            ListStatus(
                loading = state.loading && state.jobs.isEmpty(),
                errorMessage = if (state.error != null && state.jobs.isEmpty()) stringResource(Res.string.jobs_error) else null,
                retryLabel = stringResource(Res.string.jobs_retry),
                onRetry = onRetry,
                emptyMessage = if (!state.loading && state.error == null && state.jobs.isEmpty()) stringResource(Res.string.jobs_saved_empty) else null,
            )
        }
        items(state.jobs, key = Job::id) { job ->
            TarmoqdaCard(modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(TarmoqdaSpacing.md), verticalArrangement = Arrangement.spacedBy(TarmoqdaSpacing.xs)) {
                    JobSummary(job, modifier = Modifier.clickable { onOpen(job.id) }.fillMaxWidth())
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    TextButton(
                        onClick = { onRemove(job.id) },
                        enabled = state.mutationJobId == null,
                        colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                        modifier = Modifier.align(Alignment.End),
                    ) { Text(stringResource(Res.string.jobs_unsave), style = MaterialTheme.typography.labelLarge) }
                }
            }
        }
        if (state.hasMore && state.jobs.isNotEmpty()) {
            item {
                TarmoqdaButton(
                    text = stringResource(if (state.loadingMore) Res.string.jobs_loading_more else Res.string.jobs_load_more),
                    onClick = onMore,
                    enabled = !state.loadingMore,
                    loading = state.loadingMore,
                    modifier = Modifier.fillMaxWidth(),
                )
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
            .padding(horizontal = TarmoqdaSpacing.lg, vertical = TarmoqdaSpacing.md),
        verticalArrangement = Arrangement.spacedBy(TarmoqdaSpacing.md),
    ) {
        ScreenHeader(stringResource(Res.string.jobs_profile), onBack)
        
        when { 
            state.loading -> StatePanel { CircularProgressIndicator(strokeWidth = 2.dp) }
            state.error != null -> {
                StatePanel {
                    Text(stringResource(Res.string.company_unavailable), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.titleMedium)
                    TarmoqdaButton(text = stringResource(Res.string.jobs_retry), onClick = onRetry, modifier = Modifier.fillMaxWidth())
                }
            }
            else -> state.snapshot?.let { snapshot ->
                val company = snapshot.company
                LazyColumn(verticalArrangement = Arrangement.spacedBy(TarmoqdaSpacing.md), modifier = Modifier.fillMaxSize()) {
                    item {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = MaterialTheme.shapes.extraLarge,
                            color = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                        ) {
                            Column(Modifier.padding(TarmoqdaSpacing.lg), verticalArrangement = Arrangement.spacedBy(TarmoqdaSpacing.xs)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(company.name, style = MaterialTheme.typography.headlineMedium)
                                    if (company.verified) {
                                        TarmoqdaStatusBadge(
                                            label = stringResource(Res.string.company_verified),
                                            containerColor = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.14f),
                                            contentColor = MaterialTheme.colorScheme.onPrimary,
                                        )
                                    }
                                }
                                company.bio?.takeIf(String::isNotBlank)?.let { Text(it, style = MaterialTheme.typography.bodyLarge) }
                                company.address?.takeIf(String::isNotBlank)?.let {
                                    Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.76f))
                                }
                            }
                        }
                    }
                    if (snapshot.fromCache) {
                        item { CachedStatusChip(true, stringResource(Res.string.jobs_cached)) }
                    }
                    item {
                        SectionHeader(title = stringResource(Res.string.company_open_jobs, snapshot.jobs.size))
                    }
                    if (snapshot.jobs.isEmpty()) {
                        item { StatePanel { Text(stringResource(Res.string.company_no_jobs), color = MaterialTheme.colorScheme.onSurfaceVariant) } }
                    } else {
                        items(snapshot.jobs, key = Job::id) { JobCard(it, onOpen = onJob) }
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
            } ?: StatePanel { Text(stringResource(Res.string.company_unavailable), color = MaterialTheme.colorScheme.error) }
        }
    }
}

@Composable fun CompanySearchScreen(state: CompanySearchState, onBack: () -> Unit, onAction: (CompanySearchAction) -> Unit) {
    LazyColumn(
        modifier = Modifier.fillMaxSize().premiumBackground(),
        contentPadding = PaddingValues(horizontal = TarmoqdaSpacing.lg, vertical = TarmoqdaSpacing.md),
        verticalArrangement = Arrangement.spacedBy(TarmoqdaSpacing.md),
    ) {
        item { ScreenHeader(stringResource(Res.string.company_search_title), onBack) }
        item {
            TarmoqdaTextField(
                value = state.query,
                onValueChange = { onAction(CompanySearchAction.QueryChanged(it)) },
                label = stringResource(Res.string.company_search_hint),
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
            )
        }
        item { CachedStatusChip(state.isOffline, stringResource(Res.string.jobs_cached)) }
        item {
            ListStatus(
                loading = state.isLoading && state.companies.isEmpty(),
                errorMessage = if (state.error != null && state.companies.isEmpty()) stringResource(Res.string.company_search_error) else null,
                retryLabel = stringResource(Res.string.jobs_retry),
                onRetry = { onAction(CompanySearchAction.Retry) },
                emptyMessage = if (!state.isLoading && state.error == null && state.companies.isEmpty()) stringResource(Res.string.company_search_empty) else null,
            )
        }
        items(state.companies, key = Company::id) { company ->
            CompanyResultCard(company) { onAction(CompanySearchAction.OpenCompany(company.id)) }
        }
        if (state.hasMore && state.companies.isNotEmpty()) {
            item {
                TarmoqdaButton(
                    text = stringResource(if (state.isLoadingMore) Res.string.jobs_loading_more else Res.string.jobs_load_more),
                    onClick = { onAction(CompanySearchAction.LoadMore) },
                    enabled = !state.isLoadingMore,
                    loading = state.isLoadingMore,
                    modifier = Modifier.fillMaxWidth(),
                )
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

@Composable internal fun JobCard(job: Job, modifier: Modifier = Modifier.fillMaxWidth(), onOpen: (String) -> Unit) {
    TarmoqdaCard(modifier = modifier, onClick = { onOpen(job.id) }) {
        JobSummary(job, modifier = Modifier.padding(TarmoqdaSpacing.md))
    }
}

/**
 * Title/company/tags/salary block shared by [JobCard], the saved-jobs list and company listings.
 *
 * The company crest is generated locally: the backend's `companyName`/`companyLogo` fields are
 * documented as never populated on real posts, so a letter crest keyed off the company ID is the
 * only stable visual anchor available. Salary leads in the accent colour because it is the single
 * most scanned value on a job list.
 */
@Composable private fun JobSummary(job: Job, modifier: Modifier = Modifier) {
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(TarmoqdaSpacing.sm)) {
        val company = job.company?.name?.takeIf(String::isNotBlank)
        TarmoqdaCrest(name = company ?: job.title, key = job.company?.id ?: job.id)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(TarmoqdaSpacing.xxs)) {
            Text(job.title, style = MaterialTheme.typography.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
            if (company != null) {
                Text(
                    company,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            val tags = listOfNotNull(job.type, job.workMode, job.experienceLevel)
            if (tags.isNotEmpty()) {
                Row(
                    Modifier.padding(top = 2.dp),
                    horizontalArrangement = Arrangement.spacedBy(TarmoqdaSpacing.xxs + 1.dp),
                ) {
                    tags.take(3).forEach { tag ->
                        TarmoqdaPill(
                            text = tag,
                            tone = if (tag == job.workMode && tag.equals("remote", ignoreCase = true)) {
                                PillTone.Positive
                            } else {
                                PillTone.Neutral
                            },
                        )
                    }
                }
            }
            Text(
                text = job.salary.display(),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(top = 2.dp),
            )
        }
    }
}
