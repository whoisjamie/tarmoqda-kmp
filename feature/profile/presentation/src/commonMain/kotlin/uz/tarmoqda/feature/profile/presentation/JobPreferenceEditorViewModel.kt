package uz.tarmoqda.feature.profile.presentation

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import uz.tarmoqda.core.common.Result
import uz.tarmoqda.feature.profile.domain.*

data class JobPreferenceEditorState(
    val jobType: Int? = null, val minimumSalary: String = "", val maximumSalary: String = "",
    val remote: Boolean = false, val preservedFieldIds: List<Int> = emptyList(), val preservedRegionIds: List<Int> = emptyList(),
    val isLoading: Boolean = true, val isSaving: Boolean = false, val hasUserEdits: Boolean = false,
    val salaryRangeInvalid: Boolean = false, val showDiscardDialog: Boolean = false, val error: ProfileEditorError? = null,
)

sealed interface JobPreferenceEditorAction {
    data class JobTypeChanged(val value: Int?) : JobPreferenceEditorAction
    data class MinimumSalaryChanged(val value: String) : JobPreferenceEditorAction
    data class MaximumSalaryChanged(val value: String) : JobPreferenceEditorAction
    data class RemoteChanged(val value: Boolean) : JobPreferenceEditorAction
    data object Save : JobPreferenceEditorAction
    data object Back : JobPreferenceEditorAction
    data object DiscardChanges : JobPreferenceEditorAction
    data object KeepEditing : JobPreferenceEditorAction
}

class JobPreferenceEditorViewModel(
    private val accountId: String,
    private val repository: ProfileRepository,
    savedStateHandle: SavedStateHandle,
) : ViewModel() {
    private val mutableState = MutableStateFlow(JobPreferenceEditorState())
    val state = mutableState.asStateFlow()
    private val mutableEvents = Channel<ProfileEditorEvent>()
    val events = mutableEvents.receiveAsFlow()
    private val drafts = DraftStore(savedStateHandle, "jobpref")
    init {
        if (drafts.exists) mutableState.update { it.copy(
            jobType = drafts.read("jobType").toIntOrNull(),
            minimumSalary = drafts.read("min"), maximumSalary = drafts.read("max"),
            remote = drafts.read("remote") == "1",
            preservedFieldIds = drafts.read("fieldIds").split(",").mapNotNull(String::toIntOrNull),
            preservedRegionIds = drafts.read("regionIds").split(",").mapNotNull(String::toIntOrNull),
            hasUserEdits = true,
        ) }
        viewModelScope.launch { repository.observe(accountId).collect { snapshot ->
        val preference = snapshot.profile?.jobPreference
        mutableState.update { current -> if (current.hasUserEdits) current.copy(isLoading = false) else current.copy(
            jobType = preference?.jobType, minimumSalary = preference?.minimumSalary?.toString().orEmpty(), maximumSalary = preference?.maximumSalary?.toString().orEmpty(),
            remote = preference?.remote == true, preservedFieldIds = preference?.fieldIds.orEmpty(), preservedRegionIds = preference?.regionIds.orEmpty(), isLoading = false,
        ) }
    } } }

    fun onAction(action: JobPreferenceEditorAction) = when (action) {
        is JobPreferenceEditorAction.JobTypeChanged -> edit { copy(jobType = action.value) }
        is JobPreferenceEditorAction.MinimumSalaryChanged -> edit { copy(minimumSalary = action.value.filter(Char::isDigit)) }
        is JobPreferenceEditorAction.MaximumSalaryChanged -> edit { copy(maximumSalary = action.value.filter(Char::isDigit)) }
        is JobPreferenceEditorAction.RemoteChanged -> edit { copy(remote = action.value) }
        JobPreferenceEditorAction.Save -> save()
        JobPreferenceEditorAction.Back -> if (mutableState.value.hasUserEdits) mutableState.update { it.copy(showDiscardDialog = true) } else viewModelScope.launch { mutableEvents.send(ProfileEditorEvent.NavigateBack) }
        JobPreferenceEditorAction.DiscardChanges -> { drafts.clear(); viewModelScope.launch { mutableEvents.send(ProfileEditorEvent.NavigateBack) } }
        JobPreferenceEditorAction.KeepEditing -> mutableState.update { it.copy(showDiscardDialog = false) }
    }
    private fun edit(transform: JobPreferenceEditorState.() -> JobPreferenceEditorState) {
        mutableState.update { it.transform().copy(hasUserEdits = true, salaryRangeInvalid = false, error = null) }
        mutableState.value.let { drafts.write(
            "jobType" to (it.jobType?.toString() ?: ""), "min" to it.minimumSalary, "max" to it.maximumSalary,
            "remote" to if (it.remote) "1" else "0",
            "fieldIds" to it.preservedFieldIds.joinToString(","), "regionIds" to it.preservedRegionIds.joinToString(","),
        ) }
    }
    private fun save() {
        if (mutableState.value.isSaving) return
        val state = mutableState.value
        val minimum = state.minimumSalary.toIntOrNull()
        val maximum = state.maximumSalary.toIntOrNull()
        if (minimum != null && maximum != null && minimum > maximum) { mutableState.update { it.copy(salaryRangeInvalid = true) }; return }
        viewModelScope.launch {
            mutableState.update { it.copy(isSaving = true, error = null) }
            val preference = JobPreference(state.jobType, state.preservedFieldIds, state.preservedRegionIds, minimum, maximum, state.remote)
            when (val result = repository.updateJobPreference(accountId, preference)) {
                is Result.Success -> { drafts.clear(); mutableState.update { it.copy(isSaving = false, hasUserEdits = false) }; mutableEvents.send(ProfileEditorEvent.Saved) }
                is Result.Failure -> mutableState.update { current -> when (val error = result.error) {
                    is ProfileMutationError.Validation -> current.copy(isSaving = false, salaryRangeInvalid = ProfileField.SALARY_RANGE in error.fields)
                    is ProfileMutationError.Data -> current.copy(isSaving = false, error = error.error.asProfileEditorError())
                } }
            }
        }
    }
}
