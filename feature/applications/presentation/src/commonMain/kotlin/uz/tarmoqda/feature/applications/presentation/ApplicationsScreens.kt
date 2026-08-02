package uz.tarmoqda.feature.applications.presentation

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import uz.tarmoqda.core.common.DataError
import uz.tarmoqda.core.designsystem.*
import uz.tarmoqda.feature.applications.domain.*
import uz.tarmoqda.feature.applications.resources.Res
import uz.tarmoqda.feature.applications.resources.*

@Composable
fun ApplicationsScreen(
    state: ApplicationsState,
    onBack: () -> Unit,
    onStage: (ApplicationStage?) -> Unit,
    onRetry: () -> Unit,
    onMore: () -> Unit,
    onOpen: (String) -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize().premiumBackground(),
        contentPadding = PaddingValues(horizontal = TarmoqdaSpacing.lg, vertical = TarmoqdaSpacing.md),
        verticalArrangement = Arrangement.spacedBy(TarmoqdaSpacing.md),
    ) {
        item { ScreenHeader(stringResource(Res.string.applications_title), onBack) }
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(TarmoqdaSpacing.xs)) {
                item {
                    FilterChip(
                        selected = state.stage == null,
                        onClick = { onStage(null) },
                        label = { Text(stringResource(Res.string.stage_all)) },
                    )
                }
                items(
                    items = ApplicationStage.entries.filter { it != ApplicationStage.UNKNOWN && it != ApplicationStage.WITHDRAWN },
                    key = ApplicationStage::name,
                ) { stage ->
                    FilterChip(
                        selected = state.stage == stage,
                        onClick = { onStage(stage) },
                        label = { Text(stage.label()) },
                    )
                }
            }
        }
        item {
            CachedStatusChip(
                visible = state.offline,
                label = stringResource(if (state.stale) Res.string.applications_cached_stale else Res.string.applications_cached),
            )
        }
        item {
            ListStatus(
                loading = state.loading && state.items.isEmpty(),
                errorMessage = if (state.error != null && state.items.isEmpty()) state.error.applicationErrorMessage() else null,
                retryLabel = stringResource(Res.string.applications_retry),
                onRetry = onRetry,
                emptyMessage = if (!state.loading && state.error == null && state.items.isEmpty()) stringResource(Res.string.applications_empty) else null,
            )
        }
        items(state.items, key = Application::id) { application ->
            ApplicationRow(application = application, onClick = { onOpen(application.id) })
        }
        if (state.hasMore && state.items.isNotEmpty()) {
            item {
                TarmoqdaButton(
                    text = stringResource(if (state.loadingMore) Res.string.applications_loading else Res.string.applications_more),
                    onClick = onMore,
                    enabled = !state.loadingMore,
                    loading = state.loadingMore,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
        state.paginationError?.let { error -> item { ApplicationErrorPanel(error = error, retry = onMore) } }
    }
}

@Composable
private fun ApplicationRow(application: Application, onClick: () -> Unit) {
    TarmoqdaCard(modifier = Modifier.fillMaxWidth(), onClick = onClick) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(TarmoqdaSpacing.md),
            verticalArrangement = Arrangement.spacedBy(TarmoqdaSpacing.xs),
        ) {
            Text(
                text = application.post?.title ?: stringResource(Res.string.application_unknown_job),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            application.post?.company?.name?.takeIf(String::isNotBlank)?.let { company ->
                Text(company, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            val tone = application.stage.tone()
            TarmoqdaStatusBadge(
                label = application.stage.label(),
                containerColor = tone.container,
                contentColor = tone.content,
            )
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
    onJob: (String) -> Unit,
) {
    Column(modifier = Modifier.fillMaxSize().premiumBackground()) {
        ScreenHeader(
            title = stringResource(Res.string.application_progress),
            onBack = onBack,
            modifier = Modifier.padding(horizontal = TarmoqdaSpacing.lg, vertical = TarmoqdaSpacing.xs),
        )
        when {
            state.loading -> StatePanel(modifier = Modifier.padding(TarmoqdaSpacing.lg)) { CircularProgressIndicator(strokeWidth = 2.dp) }
            state.error != null -> ApplicationErrorPanel(
                error = state.error,
                retry = onRetry,
                modifier = Modifier.padding(TarmoqdaSpacing.lg),
            )
            else -> state.application?.let { application ->
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(horizontal = TarmoqdaSpacing.lg, vertical = TarmoqdaSpacing.md),
                    verticalArrangement = Arrangement.spacedBy(TarmoqdaSpacing.lg),
                ) {
                    item { ApplicationHero(application) }
                    item {
                        SectionHeader(title = stringResource(Res.string.application_progress))
                        Spacer(Modifier.height(TarmoqdaSpacing.sm))
                        GroupedSurface {
                            val progression = application.progression()
                            progression.forEachIndexed { index, stage ->
                                ProgressionRow(stage = stage, active = stage == application.stage)
                                if (index < progression.lastIndex) GroupDivider()
                            }
                        }
                    }
                    if (application.answers.isNotEmpty()) {
                        item { SectionHeader(title = stringResource(Res.string.application_answers)) }
                        itemsIndexed(application.answers) { index, answer ->
                            TarmoqdaCard(Modifier.fillMaxWidth()) {
                                Column(Modifier.padding(TarmoqdaSpacing.md), verticalArrangement = Arrangement.spacedBy(TarmoqdaSpacing.xs)) {
                                    Text(answer.question, style = MaterialTheme.typography.titleSmall)
                                    Text(answer.answer, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                    state.mutationError?.let { error -> item { ApplicationErrorPanel(error = error, retry = onRequestWithdraw) } }
                    item { Spacer(Modifier.height(TarmoqdaSpacing.sm)) }
                }

                Surface(color = MaterialTheme.colorScheme.background) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = TarmoqdaSpacing.lg, vertical = TarmoqdaSpacing.md),
                        verticalArrangement = Arrangement.spacedBy(TarmoqdaSpacing.xs),
                    ) {
                        application.post?.id?.let { jobId ->
                            TarmoqdaButton(
                                text = stringResource(Res.string.application_view_job),
                                onClick = { onJob(jobId) },
                                secondary = true,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                        if (application.stage.canWithdraw && !state.withdrawn) {
                            OutlinedButton(
                                onClick = onRequestWithdraw,
                                enabled = !state.withdrawing,
                                modifier = Modifier.fillMaxWidth().heightIn(min = TarmoqdaSizes.controlHeight),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                            ) {
                                if (state.withdrawing) CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                                else Text(stringResource(Res.string.application_withdraw))
                            }
                        }
                        if (state.withdrawn) {
                            Surface(
                                color = MaterialTheme.colorScheme.errorContainer,
                                contentColor = MaterialTheme.colorScheme.onErrorContainer,
                                shape = MaterialTheme.shapes.medium,
                            ) {
                                Text(
                                    text = stringResource(Res.string.application_withdrawn),
                                    style = MaterialTheme.typography.labelLarge,
                                    modifier = Modifier.fillMaxWidth().padding(TarmoqdaSpacing.sm),
                                )
                            }
                        }
                    }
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
                TextButton(
                    onClick = onConfirmWithdraw,
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                ) { Text(stringResource(Res.string.application_withdraw)) }
            },
            dismissButton = { TextButton(onClick = onDismissWithdraw) { Text(stringResource(Res.string.application_cancel)) } },
        )
    }
}

@Composable
private fun ApplicationHero(application: Application) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.primary,
        contentColor = MaterialTheme.colorScheme.onPrimary,
    ) {
        Column(Modifier.padding(TarmoqdaSpacing.lg), verticalArrangement = Arrangement.spacedBy(TarmoqdaSpacing.xs)) {
            Text(
                text = application.post?.title ?: stringResource(Res.string.application_unknown_job),
                style = MaterialTheme.typography.headlineMedium,
            )
            application.post?.company?.name?.takeIf(String::isNotBlank)?.let { company ->
                Text(company, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.76f))
            }
            val tone = application.stage.tone()
            TarmoqdaStatusBadge(label = application.stage.label(), containerColor = tone.container, contentColor = tone.content)
        }
    }
}

@Composable
private fun ProgressionRow(stage: ApplicationStage, active: Boolean) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(TarmoqdaSpacing.md),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(stage.label(), style = if (active) MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodyLarge)
        if (active) {
            TarmoqdaStatusBadge(
                label = stringResource(Res.string.stage_active),
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            )
        }
    }
}

@Composable
fun ApplyScreen(
    state: ApplyState,
    onBack: () -> Unit,
    onProfile: () -> Unit,
    onAnswer: (String, String) -> Unit,
    onSubmit: () -> Unit,
    onApplications: () -> Unit,
) {
    Column(modifier = Modifier.fillMaxSize().premiumBackground()) {
        ScreenHeader(
            title = stringResource(Res.string.apply_title),
            onBack = onBack,
            modifier = Modifier.padding(horizontal = TarmoqdaSpacing.lg, vertical = TarmoqdaSpacing.xs),
        )
        when {
            !state.eligible -> ApplyOutcome(
                message = stringResource(Res.string.apply_resume_required),
                actionLabel = stringResource(Res.string.apply_complete_profile),
                onAction = onProfile,
                modifier = Modifier.weight(1f),
            )
            state.submitted -> ApplyOutcome(
                message = stringResource(Res.string.apply_success),
                actionLabel = stringResource(Res.string.apply_view_status),
                onAction = onApplications,
                success = true,
                modifier = Modifier.weight(1f),
            )
            else -> {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(horizontal = TarmoqdaSpacing.lg, vertical = TarmoqdaSpacing.md),
                    verticalArrangement = Arrangement.spacedBy(TarmoqdaSpacing.md),
                ) {
                    item {
                        SectionHeader(
                            title = stringResource(Res.string.apply_title),
                            supportingText = stringResource(Res.string.apply_ready),
                        )
                    }
                    if (state.questions.isEmpty()) {
                        item {
                            StatePanel { Text(stringResource(Res.string.apply_ready), color = MaterialTheme.colorScheme.onSurfaceVariant) }
                        }
                    } else {
                        items(state.questions, key = ApplyQuestion::text) { question ->
                            TarmoqdaTextField(
                                value = state.answers[question.text].orEmpty(),
                                onValueChange = { onAnswer(question.text, it) },
                                label = question.text + if (question.required) " *" else "",
                                enabled = !state.submitting,
                                singleLine = false,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                    state.error?.let { error ->
                        item {
                            ApplyErrorPanel(error = error)
                            if (error == DataError.Network.NOT_FOUND) {
                                Spacer(Modifier.height(TarmoqdaSpacing.xs))
                                TarmoqdaButton(
                                    text = stringResource(Res.string.apply_complete_profile),
                                    onClick = onProfile,
                                    secondary = true,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                        }
                    }
                }
                Surface(color = MaterialTheme.colorScheme.background) {
                    TarmoqdaButton(
                        text = stringResource(if (state.submitting) Res.string.apply_submitting else Res.string.apply_submit),
                        onClick = onSubmit,
                        enabled = !state.submitting,
                        loading = state.submitting,
                        modifier = Modifier.fillMaxWidth().padding(horizontal = TarmoqdaSpacing.lg, vertical = TarmoqdaSpacing.md),
                    )
                }
            }
        }
    }
}

@Composable
private fun ApplyOutcome(
    message: String,
    actionLabel: String,
    onAction: () -> Unit,
    modifier: Modifier = Modifier,
    success: Boolean = false,
) {
    Box(modifier = modifier.fillMaxWidth().padding(TarmoqdaSpacing.lg), contentAlignment = Alignment.Center) {
        StatePanel {
            Text(
                text = message,
                style = MaterialTheme.typography.titleLarge,
                color = if (success) TarmoqdaColors.Success else MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
            )
            TarmoqdaButton(text = actionLabel, onClick = onAction, modifier = Modifier.fillMaxWidth())
        }
    }
}

@Composable
private fun ApplyErrorPanel(error: DataError.Network) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.errorContainer,
        contentColor = MaterialTheme.colorScheme.onErrorContainer,
        shape = MaterialTheme.shapes.large,
    ) {
        Text(
            text = stringResource(
                when (error) {
                    DataError.Network.CONFLICT -> Res.string.apply_duplicate
                    DataError.Network.NOT_FOUND -> Res.string.apply_no_resume
                    DataError.Network.BAD_REQUEST -> Res.string.apply_required_error
                    else -> Res.string.apply_error
                },
            ),
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.padding(TarmoqdaSpacing.md),
        )
    }
}

@Composable
private fun ApplicationErrorPanel(error: DataError.Network, retry: () -> Unit, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.errorContainer,
        contentColor = MaterialTheme.colorScheme.onErrorContainer,
        shape = MaterialTheme.shapes.large,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(TarmoqdaSpacing.md),
            horizontalArrangement = Arrangement.spacedBy(TarmoqdaSpacing.xs),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(error.applicationErrorMessage(), modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
            TextButton(onClick = retry) { Text(stringResource(Res.string.applications_retry)) }
        }
    }
}

@Composable
private fun DataError.Network.applicationErrorMessage(): String =
    stringResource(if (this == DataError.Network.OFFLINE) Res.string.applications_offline_error else Res.string.applications_error)

private data class StageTone(val container: Color, val content: Color)

@Composable
private fun ApplicationStage.tone(): StageTone = when (this) {
    ApplicationStage.HIRED -> StageTone(TarmoqdaColors.SuccessContainer, TarmoqdaColors.Success)
    ApplicationStage.REJECTED, ApplicationStage.WITHDRAWN -> StageTone(MaterialTheme.colorScheme.errorContainer, MaterialTheme.colorScheme.onErrorContainer)
    ApplicationStage.INTERVIEW, ApplicationStage.OFFER -> StageTone(MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.onPrimaryContainer)
    else -> StageTone(MaterialTheme.colorScheme.secondaryContainer, MaterialTheme.colorScheme.onSecondaryContainer)
}

@Composable
private fun ApplicationStage.label() = stringResource(
    when (this) {
        ApplicationStage.APPLIED -> Res.string.stage_applied
        ApplicationStage.SCREENING -> Res.string.stage_screening
        ApplicationStage.INTERVIEW -> Res.string.stage_interview
        ApplicationStage.OFFER -> Res.string.stage_offer
        ApplicationStage.HIRED -> Res.string.stage_hired
        ApplicationStage.REJECTED -> Res.string.stage_rejected
        ApplicationStage.WITHDRAWN -> Res.string.stage_withdrawn
        ApplicationStage.UNKNOWN -> Res.string.stage_unknown
    },
)
