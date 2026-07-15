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

data class JobDetailState(val job: Job? = null, val loading: Boolean = true, val error: DataError.Network? = null)
class JobDetailViewModel(private val id: String, private val repository: JobsRepository) : ViewModel() {
    private val mutableState = MutableStateFlow(JobDetailState()); val state = mutableState.asStateFlow()
    init { load() }
    fun load() { viewModelScope.launch { mutableState.update { it.copy(loading = true, error = null) }; when (val result = repository.detail(id)) { is Result.Success -> mutableState.value = JobDetailState(result.data, false); is Result.Failure -> mutableState.value = JobDetailState(error = result.error, loading = false) } } }
}
@Composable fun JobDetailScreen(state: JobDetailState, onRetry: () -> Unit, onBack: () -> Unit, onCompany: (String) -> Unit = {}, onApply: (Job) -> Unit = {}) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        OutlinedButton(onBack) { Text("←") }
        if (state.loading) CircularProgressIndicator()
        state.error?.let { Text(stringResource(if (it == DataError.Network.NOT_FOUND) Res.string.job_removed else Res.string.job_detail_error), color = MaterialTheme.colorScheme.error); TarmoqdaButton(text = stringResource(Res.string.jobs_retry), onClick = onRetry, modifier = Modifier.fillMaxWidth()) }
        state.job?.let { job -> Text(job.title, style = MaterialTheme.typography.headlineMedium); job.company?.let { TextButton({ onCompany(it.id) }) { Text(it.name, style = MaterialTheme.typography.titleMedium) } }; job.description?.let { Text(it) }; job.requirements?.let { Text(stringResource(Res.string.job_requirements), style = MaterialTheme.typography.titleLarge); Text(it) }; job.benefits?.let { Text(stringResource(Res.string.job_benefits), style = MaterialTheme.typography.titleLarge); Text(it) }; TarmoqdaButton(text = stringResource(Res.string.job_apply), onClick = { onApply(job) }, modifier = Modifier.fillMaxWidth()) }
    }
}

