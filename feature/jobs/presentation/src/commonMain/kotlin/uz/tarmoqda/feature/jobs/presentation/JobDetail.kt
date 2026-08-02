package uz.tarmoqda.feature.jobs.presentation

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import uz.tarmoqda.core.common.DataError
import uz.tarmoqda.core.common.Result
import uz.tarmoqda.core.designsystem.TarmoqdaButton
import uz.tarmoqda.core.designsystem.StatePanel
import uz.tarmoqda.core.designsystem.SectionHeader
import uz.tarmoqda.core.designsystem.TarmoqdaSpacing
import uz.tarmoqda.core.designsystem.TarmoqdaStatusBadge
import uz.tarmoqda.feature.jobs.domain.Job
import uz.tarmoqda.feature.jobs.domain.JobsRepository
import org.jetbrains.compose.resources.stringResource
import uz.tarmoqda.feature.jobs.resources.Res
import uz.tarmoqda.feature.jobs.resources.*

import uz.tarmoqda.core.designsystem.premiumBackground
import uz.tarmoqda.core.designsystem.ScreenHeader

data class JobDetailState(val job: Job? = null, val loading: Boolean = true, val error: DataError.Network? = null)
class JobDetailViewModel(private val id: String, private val repository: JobsRepository) : ViewModel() {
    private val mutableState = MutableStateFlow(JobDetailState()); val state = mutableState.asStateFlow()
    init { load() }
    fun load() { viewModelScope.launch { mutableState.update { it.copy(loading = true, error = null) }; when (val result = repository.detail(id)) { is Result.Success -> mutableState.value = JobDetailState(result.data, false); is Result.Failure -> mutableState.value = JobDetailState(error = result.error, loading = false) } } }
}

@Composable fun JobDetailScreen(
    state: JobDetailState,
    onRetry: () -> Unit,
    onBack: () -> Unit,
    onCompany: (String) -> Unit = {},
    onApply: (Job) -> Unit = {},
    report: ReportState? = null,
    onReport: (ReportAction) -> Unit = {}
) {
    report?.let { ReportDialog(it, onReport) }
    Column(Modifier.fillMaxSize().premiumBackground()) {
        ScreenHeader(
            title = stringResource(Res.string.jobs_title),
            onBack = onBack,
            modifier = Modifier.padding(horizontal = TarmoqdaSpacing.lg, vertical = TarmoqdaSpacing.xs),
        )
        when {
            state.loading -> StatePanel(Modifier.padding(TarmoqdaSpacing.lg)) { CircularProgressIndicator(strokeWidth = 2.dp) }
            state.error != null -> {
                StatePanel(Modifier.padding(TarmoqdaSpacing.lg)) {
                    Text(
                        stringResource(if (state.error == DataError.Network.NOT_FOUND) Res.string.job_removed else Res.string.job_detail_error),
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.titleMedium,
                    )
                    TarmoqdaButton(text = stringResource(Res.string.jobs_retry), onClick = onRetry, modifier = Modifier.fillMaxWidth())
                }
            }
            else -> state.job?.let { job ->
                Box(modifier = Modifier.weight(1f)) {
                    Column(
                        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(
                            start = TarmoqdaSpacing.lg,
                            end = TarmoqdaSpacing.lg,
                            top = TarmoqdaSpacing.md,
                            bottom = 104.dp,
                        ),
                        verticalArrangement = Arrangement.spacedBy(TarmoqdaSpacing.lg),
                    ) {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = MaterialTheme.shapes.extraLarge,
                            color = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                        ) {
                            Column(Modifier.padding(TarmoqdaSpacing.lg), verticalArrangement = Arrangement.spacedBy(TarmoqdaSpacing.xs)) {
                                Text(job.title, style = MaterialTheme.typography.headlineLarge)
                                job.company?.let { company ->
                                    TextButton(
                                        onClick = { onCompany(company.id) },
                                        colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.onPrimary),
                                        contentPadding = PaddingValues(0.dp),
                                    ) { Text(company.name, style = MaterialTheme.typography.titleMedium) }
                                }
                                val metadata = listOfNotNull(job.type, job.workMode).joinToString(" • ")
                                if (metadata.isNotBlank()) {
                                    TarmoqdaStatusBadge(
                                        label = metadata,
                                        containerColor = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.14f),
                                        contentColor = MaterialTheme.colorScheme.onPrimary,
                                    )
                                }
                            }
                        }

                        job.description?.takeIf(String::isNotBlank)?.let { description ->
                            JobDetailSection(title = stringResource(Res.string.job_description), body = description)
                        }
                        job.requirements?.takeIf(String::isNotBlank)?.let { requirements ->
                            JobDetailSection(title = stringResource(Res.string.job_requirements), body = requirements)
                        }
                        job.benefits?.takeIf(String::isNotBlank)?.let { benefits ->
                            JobDetailSection(title = stringResource(Res.string.job_benefits), body = benefits)
                        }
                        if (report != null) {
                            TextButton(onClick = { onReport(ReportAction.Open) }, modifier = Modifier.fillMaxWidth()) {
                                Text(stringResource(Res.string.report_action), color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                    Surface(
                        modifier = Modifier.fillMaxWidth().align(androidx.compose.ui.Alignment.BottomCenter),
                        color = MaterialTheme.colorScheme.background,
                    ) {
                        TarmoqdaButton(
                            text = stringResource(Res.string.job_apply),
                            onClick = { onApply(job) },
                            modifier = Modifier.fillMaxWidth().padding(horizontal = TarmoqdaSpacing.lg, vertical = TarmoqdaSpacing.md),
                        )
                    }
                }
            } ?: StatePanel(Modifier.padding(TarmoqdaSpacing.lg)) {
                Text(stringResource(Res.string.job_detail_error), color = MaterialTheme.colorScheme.error)
                TarmoqdaButton(text = stringResource(Res.string.jobs_retry), onClick = onRetry, modifier = Modifier.fillMaxWidth())
            }
        }
    }
}

@Composable
private fun JobDetailSection(title: String, body: String) {
    Column(verticalArrangement = Arrangement.spacedBy(TarmoqdaSpacing.sm)) {
        SectionHeader(title = title)
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surfaceContainerLow,
        ) {
            Text(
                text = body,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(TarmoqdaSpacing.md),
            )
        }
    }
}

