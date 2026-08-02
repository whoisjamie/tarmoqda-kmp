package uz.tarmoqda.feature.jobs.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import uz.tarmoqda.core.common.DataError
import uz.tarmoqda.core.common.Result
import uz.tarmoqda.core.designsystem.TarmoqdaTextField
import uz.tarmoqda.core.designsystem.TarmoqdaColors
import uz.tarmoqda.core.designsystem.TarmoqdaSpacing
import uz.tarmoqda.feature.jobs.domain.ModerationRepository
import uz.tarmoqda.feature.jobs.domain.ReportCategory
import uz.tarmoqda.feature.jobs.domain.ReportTarget
import uz.tarmoqda.feature.jobs.resources.Res
import uz.tarmoqda.feature.jobs.resources.*

/** UI state for the report-a-problem dialog attached to job and company screens. */
data class ReportState(
    val visible: Boolean = false,
    val category: ReportCategory? = null,
    val reason: String = "",
    val submitting: Boolean = false,
    val sent: Boolean = false,
    val error: DataError.Network? = null,
)

sealed interface ReportAction {
    data object Open : ReportAction
    data object Dismiss : ReportAction
    data class CategoryChanged(val value: ReportCategory) : ReportAction
    data class ReasonChanged(val value: String) : ReportAction
    data object Submit : ReportAction
}

/**
 * Drives one report dialog for a single target ([ReportTarget] + id).
 *
 * Instantiated per screen via Koin parameters so the job detail and company
 * screens share the same flow without duplicating submission logic.
 */
class ReportViewModel(
    private val target: ReportTarget,
    private val targetId: String,
    private val repository: ModerationRepository,
) : ViewModel() {
    private val mutableState = MutableStateFlow(ReportState())
    val state = mutableState.asStateFlow()

    fun onAction(action: ReportAction) {
        when (action) {
            ReportAction.Open -> mutableState.update { it.copy(visible = true, error = null) }
            ReportAction.Dismiss -> mutableState.value = ReportState()
            is ReportAction.CategoryChanged -> mutableState.update { it.copy(category = action.value) }
            is ReportAction.ReasonChanged -> if (action.value.length <= 1_000) mutableState.update { it.copy(reason = action.value) }
            ReportAction.Submit -> submit()
        }
    }

    private fun submit() {
        val current = mutableState.value
        val category = current.category ?: return
        if (current.submitting || current.sent) return
        mutableState.update { it.copy(submitting = true, error = null) }
        viewModelScope.launch {
            when (val result = repository.report(target, targetId, category, current.reason)) {
                is Result.Success -> mutableState.update { it.copy(submitting = false, sent = true) }
                is Result.Failure -> mutableState.update { it.copy(submitting = false, error = result.error) }
            }
        }
    }
}

internal fun ReportCategory.label(): StringResource = when (this) {
    ReportCategory.SPAM -> Res.string.report_category_spam
    ReportCategory.SCAM -> Res.string.report_category_scam
    ReportCategory.INAPPROPRIATE -> Res.string.report_category_inappropriate
    ReportCategory.DUPLICATE -> Res.string.report_category_duplicate
    ReportCategory.OTHER -> Res.string.report_category_other
}

@Composable fun ReportDialog(state: ReportState, onAction: (ReportAction) -> Unit) {
    if (!state.visible) return
    AlertDialog(
        onDismissRequest = { onAction(ReportAction.Dismiss) },
        title = { Text(stringResource(Res.string.report_title)) },
        text = {
            if (state.sent) {
                Text(
                    stringResource(Res.string.report_sent),
                    color = TarmoqdaColors.Success,
                    style = MaterialTheme.typography.bodyLarge,
                )
            } else {
                Column(
                    modifier = Modifier.heightIn(max = 440.dp).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(TarmoqdaSpacing.xs),
                ) {
                    ReportCategory.entries.forEach { category ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .selectable(
                                    selected = state.category == category,
                                    onClick = { onAction(ReportAction.CategoryChanged(category)) },
                                    role = Role.RadioButton,
                                )
                                .padding(vertical = TarmoqdaSpacing.xxs),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(TarmoqdaSpacing.xs),
                        ) {
                            RadioButton(selected = state.category == category, onClick = null)
                            Text(stringResource(category.label()), style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                    TarmoqdaTextField(
                        value = state.reason,
                        onValueChange = { onAction(ReportAction.ReasonChanged(it)) },
                        label = stringResource(Res.string.report_reason_hint),
                        singleLine = false,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    state.error?.let {
                        Surface(
                            color = MaterialTheme.colorScheme.errorContainer,
                            contentColor = MaterialTheme.colorScheme.onErrorContainer,
                            shape = MaterialTheme.shapes.medium,
                        ) {
                            Text(
                                stringResource(if (it == DataError.Network.RATE_LIMITED) Res.string.report_rate_limited else Res.string.report_error),
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.fillMaxWidth().padding(TarmoqdaSpacing.sm),
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            if (state.sent) {
                TextButton({ onAction(ReportAction.Dismiss) }) { Text(stringResource(Res.string.report_close)) }
            } else {
                TextButton(
                    onClick = { onAction(ReportAction.Submit) },
                    enabled = state.category != null && !state.submitting,
                ) { Text(stringResource(if (state.submitting) Res.string.report_submitting else Res.string.report_submit)) }
            }
        },
        dismissButton = {
            if (!state.sent) {
                TextButton({ onAction(ReportAction.Dismiss) }) { Text(stringResource(Res.string.report_cancel)) }
            }
        },
    )
}
