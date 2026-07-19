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
    Column(
        Modifier
            .fillMaxSize()
            .premiumBackground()
            .padding(16.dp), 
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        ScreenHeader(
            title = stringResource(Res.string.jobs_title), 
            onBack = onBack
        )
        
        when {
            state.loading -> Box(Modifier.fillMaxSize(), contentAlignment = androidx.compose.ui.Alignment.Center) { CircularProgressIndicator() }
            state.error != null -> {
                Column(
                    modifier = Modifier.fillMaxSize(), 
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = androidx.compose.ui.Alignment.CenterHorizontally
                ) {
                    Text(
                        stringResource(if (state.error == DataError.Network.NOT_FOUND) Res.string.job_removed else Res.string.job_detail_error), 
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.titleMedium
                    )
                    Spacer(Modifier.height(16.dp))
                    TarmoqdaButton(text = stringResource(Res.string.jobs_retry), onClick = onRetry, modifier = Modifier.fillMaxWidth())
                }
            }
            else -> state.job?.let { job ->
                Column(
                    modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // Job Meta Info Card
                    uz.tarmoqda.core.designsystem.TarmoqdaCard(modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(job.title, style = MaterialTheme.typography.headlineMedium)
                            job.company?.let { company ->
                                TextButton(
                                    onClick = { onCompany(company.id) },
                                    modifier = Modifier.padding(start = 0.dp)
                                ) { 
                                    Text(company.name, style = MaterialTheme.typography.titleMedium) 
                                } 
                            }
                            Text(listOfNotNull(job.type, job.workMode).joinToString(" • "), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    
                    // Description Section
                    job.description?.takeIf(String::isNotBlank)?.let { description ->
                        Text(stringResource(Res.string.jobs_title), style = MaterialTheme.typography.titleLarge)
                        Text(description, style = MaterialTheme.typography.bodyMedium)
                    }
                    
                    // Requirements Section
                    job.requirements?.takeIf(String::isNotBlank)?.let { requirements ->
                        Text(stringResource(Res.string.job_requirements), style = MaterialTheme.typography.titleLarge)
                        Text(requirements, style = MaterialTheme.typography.bodyMedium)
                    }
                    
                    // Benefits Section
                    job.benefits?.takeIf(String::isNotBlank)?.let { benefits ->
                        Text(stringResource(Res.string.job_benefits), style = MaterialTheme.typography.titleLarge)
                        Text(benefits, style = MaterialTheme.typography.bodyMedium)
                    }
                    
                    Spacer(Modifier.height(16.dp))
                    
                    TarmoqdaButton(
                        text = stringResource(Res.string.job_apply),
                        onClick = { onApply(job) },
                        modifier = Modifier.fillMaxWidth()
                    )

                    if (report != null) {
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


