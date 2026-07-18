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
import uz.tarmoqda.core.designsystem.ListStatus
import uz.tarmoqda.core.designsystem.ScreenHeader
import uz.tarmoqda.core.designsystem.TarmoqdaButton
import uz.tarmoqda.core.designsystem.TarmoqdaCard
import uz.tarmoqda.core.designsystem.TarmoqdaStatusBadge
import uz.tarmoqda.core.designsystem.TarmoqdaTextField
import uz.tarmoqda.core.designsystem.premiumBackground
import uz.tarmoqda.feature.applications.domain.*
import uz.tarmoqda.feature.applications.resources.Res
import uz.tarmoqda.feature.applications.resources.*

@Composable fun ApplicationsScreen(
    state: ApplicationsState, 
    onBack: () -> Unit, 
    onStage: (ApplicationStage?) -> Unit, 
    onRetry: () -> Unit, 
    onMore: () -> Unit, 
    onOpen: (String) -> Unit
) { 
    Column(
        Modifier
            .fillMaxSize()
            .premiumBackground()
            .padding(16.dp), 
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) { 
        ScreenHeader(stringResource(Res.string.applications_title), onBack)
        
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) { 
            item { 
                FilterChip(
                    selected = state.stage == null, 
                    onClick = { onStage(null) }, 
                    label = { Text(stringResource(Res.string.stage_all)) }
                ) 
            }
            items(ApplicationStage.entries.filter { it != ApplicationStage.UNKNOWN && it != ApplicationStage.WITHDRAWN }) { stage -> 
                FilterChip(
                    selected = state.stage == stage, 
                    onClick = { onStage(stage) }, 
                    label = { Text(stage.label()) }
                ) 
            } 
        }
        
        CachedStatusChip(state.offline, stringResource(if (state.stale) Res.string.applications_cached_stale else Res.string.applications_cached))
        
        when { 
            state.loading -> Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = androidx.compose.ui.Alignment.Center) { CircularProgressIndicator() }
            state.error != null && state.items.isEmpty() -> ErrorBlock(state.error, onRetry)
            state.items.isEmpty() -> Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = androidx.compose.ui.Alignment.Center) { Text(stringResource(Res.string.applications_empty), style = MaterialTheme.typography.bodyMedium) }
        }
        
        LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(12.dp)) { 
            items(state.items, key = Application::id) { app -> 
                TarmoqdaCard(modifier = Modifier.fillMaxWidth(), onClick = { onOpen(app.id) }) { 
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) { 
                        Text(app.post?.title ?: stringResource(Res.string.application_unknown_job), style = MaterialTheme.typography.titleMedium)
                        Text(app.post?.company?.name.orEmpty(), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.height(4.dp))
                        TarmoqdaStatusBadge(label = app.stage.label()) 
                    } 
                } 
            }
            if (state.hasMore && state.items.isNotEmpty()) {
                item { 
                    TarmoqdaButton(
                        text = stringResource(if (state.loadingMore) Res.string.applications_loading else Res.string.applications_more), 
                        onClick = onMore, 
                        enabled = !state.loadingMore, 
                        modifier = Modifier.fillMaxWidth()
                    ) 
                }
            }
            state.paginationError?.let { item { ErrorBlock(it, onMore) } } 
        } 
    } 
}

@Composable
fun ApplicationDetailScreen(
    state: ApplicationDetailState, 
    onBack: () -> Unit, 
    onRetry: () -> Unit, 
    onRequestWithdraw: () -> Unit, 
    onDismissWithdraw: () -> Unit, 
    onConfirmWithdraw: () -> Unit, 
    onJob: (String) -> Unit
) {
    Column(
        Modifier
            .fillMaxSize()
            .premiumBackground()
            .padding(16.dp), 
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        ScreenHeader(
            title = stringResource(Res.string.application_progress), 
            onBack = onBack
        )
        
        when {
            state.loading -> Box(Modifier.fillMaxSize(), contentAlignment = androidx.compose.ui.Alignment.Center) { CircularProgressIndicator() }
            state.error != null -> ErrorBlock(state.error, onRetry)
            else -> state.application?.let { app ->
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    TarmoqdaCard(modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(app.post?.title ?: stringResource(Res.string.application_unknown_job), style = MaterialTheme.typography.headlineSmall)
                            Text(app.post?.company?.name.orEmpty(), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    
                    TarmoqdaCard(modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(stringResource(Res.string.application_progress), style = MaterialTheme.typography.titleMedium)
                            app.progression().forEach { stage -> 
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
                                ) {
                                    Text("• ${stage.label()}", style = MaterialTheme.typography.bodyMedium)
                                    if (stage == app.stage) {
                                        TarmoqdaStatusBadge(label = stringResource(Res.string.stage_active))
                                    }
                                }
                            }
                        }
                    }
                    
                    if (app.answers.isNotEmpty()) {
                        TarmoqdaCard(modifier = Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(stringResource(Res.string.application_answers), style = MaterialTheme.typography.titleMedium)
                                app.answers.forEach { answer -> 
                                    Column(modifier = Modifier.padding(vertical = 4.dp)) {
                                        Text(answer.question, style = MaterialTheme.typography.titleSmall)
                                        Text(answer.answer, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }
                        }
                    }
                    
                    Spacer(Modifier.weight(1f))
                    
                    app.post?.id?.let { jobId -> 
                        OutlinedButton(onClick = { onJob(jobId) }, modifier = Modifier.fillMaxWidth()) { 
                            Text(stringResource(Res.string.application_view_job)) 
                        } 
                    }
                    
                    if (app.stage.canWithdraw && !state.withdrawn) {
                        TarmoqdaButton(
                            text = stringResource(if (state.withdrawing) Res.string.application_withdrawing else Res.string.application_withdraw), 
                            onClick = onRequestWithdraw, 
                            enabled = !state.withdrawing, 
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    if (state.withdrawn) {
                        Text(
                            text = stringResource(Res.string.application_withdrawn), 
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                    state.mutationError?.let { ErrorBlock(it, onRequestWithdraw) }
                }
            }
        }
    }
    
    if (state.confirmWithdrawal) {
        AlertDialog(
            onDismissRequest = onDismissWithdraw,
            title = { Text(stringResource(Res.string.application_withdraw_title)) },
            text = { Text(stringResource(Res.string.application_withdraw_warning)) },
            confirmButton = { 
                TarmoqdaButton(
                    text = stringResource(Res.string.application_withdraw), 
                    onClick = onConfirmWithdraw
                ) 
            },
            dismissButton = { 
                TextButton(onClick = onDismissWithdraw) { 
                    Text(stringResource(Res.string.application_cancel)) 
                } 
            },
        )
    }
}

@Composable fun ApplyScreen(
    state: ApplyState, 
    onBack: () -> Unit, 
    onProfile: () -> Unit, 
    onAnswer: (String, String) -> Unit, 
    onSubmit: () -> Unit, 
    onApplications: () -> Unit
) { 
    Column(
        Modifier
            .fillMaxSize()
            .premiumBackground()
            .padding(16.dp), 
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) { 
        ScreenHeader(
            title = stringResource(Res.string.apply_title), 
            onBack = onBack
        )
        
        when { 
            !state.eligible -> { 
                Column(
                    modifier = Modifier.fillMaxSize(), 
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = androidx.compose.ui.Alignment.CenterHorizontally
                ) {
                    Text(stringResource(Res.string.apply_resume_required), style = MaterialTheme.typography.titleMedium) 
                    Spacer(Modifier.height(16.dp))
                    TarmoqdaButton(text = stringResource(Res.string.apply_complete_profile), onClick = onProfile, modifier = Modifier.fillMaxWidth()) 
                }
            }
            state.submitted -> { 
                Column(
                    modifier = Modifier.fillMaxSize(), 
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = androidx.compose.ui.Alignment.CenterHorizontally
                ) {
                    Text(stringResource(Res.string.apply_success), color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.titleLarge) 
                    Spacer(Modifier.height(16.dp))
                    TarmoqdaButton(text = stringResource(Res.string.apply_view_status), onClick = onApplications, modifier = Modifier.fillMaxWidth()) 
                }
            } 
            else -> { 
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    if (state.questions.isEmpty()) {
                        Text(stringResource(Res.string.apply_ready), style = MaterialTheme.typography.bodyMedium)
                    }
                    state.questions.forEach { q -> 
                        TarmoqdaTextField(
                            value = state.answers[q.text].orEmpty(), 
                            onValueChange = { onAnswer(q.text, it) }, 
                            label = (q.text + if (q.required) " *" else ""), 
                            enabled = !state.submitting, 
                            modifier = Modifier.fillMaxWidth()
                        ) 
                    } 
                    state.error?.let {
                        Text(
                            text = stringResource(
                                when (it) {
                                    DataError.Network.CONFLICT -> Res.string.apply_duplicate
                                    DataError.Network.NOT_FOUND -> Res.string.apply_no_resume
                                    DataError.Network.BAD_REQUEST -> Res.string.apply_required_error
                                    else -> Res.string.apply_error
                                }
                            ),
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodyMedium
                        )
                        if (it == DataError.Network.NOT_FOUND) {
                            TarmoqdaButton(
                                text = stringResource(Res.string.apply_complete_profile),
                                onClick = onProfile,
                                secondary = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                    Spacer(Modifier.weight(1f))
                    TarmoqdaButton(
                        text = stringResource(if (state.submitting) Res.string.apply_submitting else Res.string.apply_submit), 
                        onClick = onSubmit, 
                        enabled = !state.submitting, 
                        modifier = Modifier.fillMaxWidth()
                    ) 
                } 
            } 
        } 
    } 
}
 
@Composable private fun ErrorBlock(error: DataError.Network, retry: () -> Unit) { 
    Row(
        Modifier.fillMaxWidth().padding(8.dp), 
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
    ) { 
        Text(
            text = stringResource(if (error == DataError.Network.OFFLINE) Res.string.applications_offline_error else Res.string.applications_error), 
            modifier = Modifier.weight(1f), 
            color = MaterialTheme.colorScheme.error,
            style = MaterialTheme.typography.bodyMedium
        )
        TextButton(onClick = retry) { 
            Text(stringResource(Res.string.applications_retry)) 
        } 
    } 
}

@Composable private fun ApplicationStage.label() = stringResource(when (this) { ApplicationStage.APPLIED -> Res.string.stage_applied; ApplicationStage.SCREENING -> Res.string.stage_screening; ApplicationStage.INTERVIEW -> Res.string.stage_interview; ApplicationStage.OFFER -> Res.string.stage_offer; ApplicationStage.HIRED -> Res.string.stage_hired; ApplicationStage.REJECTED -> Res.string.stage_rejected; ApplicationStage.WITHDRAWN -> Res.string.stage_withdrawn; ApplicationStage.UNKNOWN -> Res.string.stage_unknown })

