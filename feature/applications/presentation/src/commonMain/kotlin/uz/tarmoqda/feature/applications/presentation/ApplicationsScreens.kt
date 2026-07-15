package uz.tarmoqda.feature.applications.presentation

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import uz.tarmoqda.core.common.DataError
import uz.tarmoqda.core.designsystem.CachedStatusChip
import uz.tarmoqda.core.designsystem.ScreenHeader
import uz.tarmoqda.core.designsystem.TarmoqdaButton
import uz.tarmoqda.core.designsystem.TarmoqdaCard
import uz.tarmoqda.core.designsystem.TarmoqdaStatusBadge
import uz.tarmoqda.core.designsystem.TarmoqdaTextField
import uz.tarmoqda.feature.applications.domain.*
import uz.tarmoqda.feature.applications.resources.Res
import uz.tarmoqda.feature.applications.resources.*

@Composable fun ApplicationsScreen(state: ApplicationsState, onBack: () -> Unit, onStage: (ApplicationStage?) -> Unit, onRetry: () -> Unit, onMore: () -> Unit, onOpen: (String) -> Unit) { Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) { ScreenHeader(stringResource(Res.string.applications_title), onBack); LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) { item { FilterChip(state.stage == null, { onStage(null) }, { Text(stringResource(Res.string.stage_all)) }) }; items(ApplicationStage.entries.filter { it != ApplicationStage.UNKNOWN && it != ApplicationStage.WITHDRAWN }) { stage -> FilterChip(state.stage == stage, { onStage(stage) }, { Text(stage.label()) }) } }; CachedStatusChip(state.offline, stringResource(if (state.stale) Res.string.applications_cached_stale else Res.string.applications_cached)); when { state.loading -> CircularProgressIndicator(); state.error != null && state.items.isEmpty() -> ErrorBlock(state.error, onRetry); state.items.isEmpty() -> Text(stringResource(Res.string.applications_empty)) }; LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp)) { items(state.items, key = Application::id) { app -> TarmoqdaCard(modifier = Modifier.fillMaxWidth(), onClick = { onOpen(app.id) }) { Column(Modifier.padding(16.dp)) { Text(app.post?.title ?: stringResource(Res.string.application_unknown_job), style = MaterialTheme.typography.titleMedium); Text(app.post?.company?.name.orEmpty()); Spacer(Modifier.height(8.dp)); TarmoqdaStatusBadge(label = app.stage.label()) } } }; if (state.hasMore && state.items.isNotEmpty()) item { TarmoqdaButton(text = stringResource(if (state.loadingMore) Res.string.applications_loading else Res.string.applications_more), onClick = onMore, enabled = !state.loadingMore, modifier = Modifier.fillMaxWidth()) }; state.paginationError?.let { item { ErrorBlock(it, onMore) } } } } }

@Composable
fun ApplicationDetailScreen(state: ApplicationDetailState, onBack: () -> Unit, onRetry: () -> Unit, onRequestWithdraw: () -> Unit, onDismissWithdraw: () -> Unit, onConfirmWithdraw: () -> Unit, onJob: (String) -> Unit) {
    Column(Modifier.fillMaxSize().padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        TextButton(onBack) { Text("←") }
        when {
            state.loading -> CircularProgressIndicator()
            state.error != null -> ErrorBlock(state.error, onRetry)
            else -> state.application?.let { app ->
                Text(app.post?.title ?: stringResource(Res.string.application_unknown_job), style = MaterialTheme.typography.headlineMedium)
                Text(app.post?.company?.name.orEmpty())
                Text(stringResource(Res.string.application_progress), style = MaterialTheme.typography.titleLarge)
                app.progression().forEach { stage -> Text("• ${stage.label()}") }
                if (app.answers.isNotEmpty()) {
                    Text(stringResource(Res.string.application_answers), style = MaterialTheme.typography.titleLarge)
                    app.answers.forEach { answer -> Text(answer.question, style = MaterialTheme.typography.titleSmall); Text(answer.answer) }
                }
                app.post?.id?.let { jobId -> OutlinedButton({ onJob(jobId) }) { Text(stringResource(Res.string.application_view_job)) } }
                if (app.stage.canWithdraw && !state.withdrawn) TarmoqdaButton(text = stringResource(if (state.withdrawing) Res.string.application_withdrawing else Res.string.application_withdraw), onClick = onRequestWithdraw, enabled = !state.withdrawing, modifier = Modifier.fillMaxWidth())
                if (state.withdrawn) Text(stringResource(Res.string.application_withdrawn))
                state.mutationError?.let { ErrorBlock(it, onRequestWithdraw) }
            }
        }
    }
    if (state.confirmWithdrawal) AlertDialog(
        onDismissRequest = onDismissWithdraw,
        title = { Text(stringResource(Res.string.application_withdraw_title)) },
        text = { Text(stringResource(Res.string.application_withdraw_warning)) },
        confirmButton = { TarmoqdaButton(text = stringResource(Res.string.application_withdraw), onClick = onConfirmWithdraw) },
        dismissButton = { TextButton(onClick = onDismissWithdraw) { Text(stringResource(Res.string.application_cancel)) } },
    )
}

@Composable fun ApplyScreen(state: ApplyState, onBack: () -> Unit, onProfile: () -> Unit, onAnswer: (String, String) -> Unit, onSubmit: () -> Unit, onApplications: () -> Unit) { Column(Modifier.fillMaxSize().padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) { TextButton(onBack) { Text("←") }; Text(stringResource(Res.string.apply_title), style = MaterialTheme.typography.headlineMedium); when { !state.eligible -> { Text(stringResource(Res.string.apply_resume_required)); TarmoqdaButton(text = stringResource(Res.string.apply_complete_profile), onClick = onProfile, modifier = Modifier.fillMaxWidth()) }; state.submitted -> { Text(stringResource(Res.string.apply_success), color = MaterialTheme.colorScheme.primary); TarmoqdaButton(text = stringResource(Res.string.apply_view_status), onClick = onApplications, modifier = Modifier.fillMaxWidth()) }; else -> { if (state.questions.isEmpty()) Text(stringResource(Res.string.apply_ready)); state.questions.forEach { q -> TarmoqdaTextField(state.answers[q.text].orEmpty(), { onAnswer(q.text, it) }, label = (q.text + if (q.required) " *" else ""), enabled = !state.submitting, modifier = Modifier.fillMaxWidth()) }; state.error?.let { Text(stringResource(if (it == DataError.Network.CONFLICT) Res.string.apply_duplicate else if (it == DataError.Network.BAD_REQUEST) Res.string.apply_required_error else Res.string.apply_error), color = MaterialTheme.colorScheme.error) }; TarmoqdaButton(text = stringResource(if (state.submitting) Res.string.apply_submitting else Res.string.apply_submit), onClick = onSubmit, enabled = !state.submitting, modifier = Modifier.fillMaxWidth()) } } } }
 
@Composable private fun ErrorBlock(error: DataError.Network, retry: () -> Unit) { Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) { Text(stringResource(if (error == DataError.Network.OFFLINE) Res.string.applications_offline_error else Res.string.applications_error), Modifier.weight(1f), color = MaterialTheme.colorScheme.error); TextButton(retry) { Text(stringResource(Res.string.applications_retry)) } } }
@Composable private fun ApplicationStage.label() = stringResource(when (this) { ApplicationStage.APPLIED -> Res.string.stage_applied; ApplicationStage.SCREENING -> Res.string.stage_screening; ApplicationStage.INTERVIEW -> Res.string.stage_interview; ApplicationStage.OFFER -> Res.string.stage_offer; ApplicationStage.HIRED -> Res.string.stage_hired; ApplicationStage.REJECTED -> Res.string.stage_rejected; ApplicationStage.WITHDRAWN -> Res.string.stage_withdrawn; ApplicationStage.UNKNOWN -> Res.string.stage_unknown })
