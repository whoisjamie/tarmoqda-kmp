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

data class ExperienceEditorState(
    val items: List<Experience> = emptyList(), val title: String = "", val company: String = "",
    val location: String = "", val description: String = "", val current: Boolean = false,
    val startEpochMillis: Long? = null, val endEpochMillis: Long? = null, val dateRangeInvalid: Boolean = false,
    val invalidFields: Set<ProfileField> = emptySet(), val isLoading: Boolean = true,
    val isMutating: Boolean = false, val hasUserEdits: Boolean = false,
    val pendingDeleteIndex: Int? = null, val showDiscardDialog: Boolean = false, val error: ProfileEditorError? = null,
)

sealed interface ExperienceEditorAction {
    data class TitleChanged(val value: String) : ExperienceEditorAction
    data class CompanyChanged(val value: String) : ExperienceEditorAction
    data class LocationChanged(val value: String) : ExperienceEditorAction
    data class DescriptionChanged(val value: String) : ExperienceEditorAction
    data class CurrentChanged(val value: Boolean) : ExperienceEditorAction
    data class StartDateChanged(val value: Long?) : ExperienceEditorAction
    data class EndDateChanged(val value: Long?) : ExperienceEditorAction
    data object Add : ExperienceEditorAction
    data class RequestDelete(val oneBasedIndex: Int) : ExperienceEditorAction
    data object ConfirmDelete : ExperienceEditorAction
    data object CancelDelete : ExperienceEditorAction
    data object Back : ExperienceEditorAction
    data object DiscardChanges : ExperienceEditorAction
    data object KeepEditing : ExperienceEditorAction
}

class ExperienceEditorViewModel(
    private val accountId: String,
    private val repository: ProfileRepository,
    savedStateHandle: SavedStateHandle,
) : ViewModel() {
    private val mutableState = MutableStateFlow(ExperienceEditorState())
    val state = mutableState.asStateFlow()
    private val mutableEvents = Channel<ProfileEditorEvent>()
    val events = mutableEvents.receiveAsFlow()
    private val drafts = DraftStore(savedStateHandle, "experience")
    init {
        if (drafts.exists) mutableState.update { it.copy(
            title = drafts.read("title"), company = drafts.read("company"), location = drafts.read("location"),
            description = drafts.read("description"), current = drafts.read("current") == "1",
            startEpochMillis = drafts.read("start").toLongOrNull(), endEpochMillis = drafts.read("end").toLongOrNull(),
            hasUserEdits = true,
        ) }
        viewModelScope.launch { repository.observe(accountId).collect { snapshot -> mutableState.update { it.copy(items = snapshot.profile?.experience.orEmpty(), isLoading = false) } } }
    }

    fun onAction(action: ExperienceEditorAction) = when (action) {
        is ExperienceEditorAction.TitleChanged -> edit(ProfileField.EXPERIENCE_TITLE) { copy(title = action.value) }
        is ExperienceEditorAction.CompanyChanged -> edit(ProfileField.COMPANY) { copy(company = action.value) }
        is ExperienceEditorAction.LocationChanged -> edit { copy(location = action.value) }
        is ExperienceEditorAction.DescriptionChanged -> edit { copy(description = action.value) }
        is ExperienceEditorAction.CurrentChanged -> edit { copy(current = action.value) }
        is ExperienceEditorAction.StartDateChanged -> edit { copy(startEpochMillis = action.value, dateRangeInvalid = false) }
        is ExperienceEditorAction.EndDateChanged -> edit { copy(endEpochMillis = action.value, dateRangeInvalid = false) }
        ExperienceEditorAction.Add -> add()
        is ExperienceEditorAction.RequestDelete -> if (!mutableState.value.isMutating && action.oneBasedIndex in 1..mutableState.value.items.size) mutableState.update { it.copy(pendingDeleteIndex = action.oneBasedIndex) } else Unit
        ExperienceEditorAction.ConfirmDelete -> delete()
        ExperienceEditorAction.CancelDelete -> mutableState.update { it.copy(pendingDeleteIndex = null) }
        ExperienceEditorAction.Back -> requestBack()
        ExperienceEditorAction.DiscardChanges -> { drafts.clear(); viewModelScope.launch { mutableEvents.send(ProfileEditorEvent.NavigateBack) } }
        ExperienceEditorAction.KeepEditing -> mutableState.update { it.copy(showDiscardDialog = false) }
    }

    private fun edit(field: ProfileField? = null, transform: ExperienceEditorState.() -> ExperienceEditorState) {
        mutableState.update { state -> state.transform().copy(hasUserEdits = true, error = null, invalidFields = field?.let { state.invalidFields - it } ?: state.invalidFields) }
        mutableState.value.let { drafts.write(
            "title" to it.title, "company" to it.company, "location" to it.location, "description" to it.description,
            "current" to if (it.current) "1" else "0",
            "start" to (it.startEpochMillis?.toString() ?: ""), "end" to (it.endEpochMillis?.toString() ?: ""),
        ) }
    }
    private fun requestBack() { if (mutableState.value.hasUserEdits) mutableState.update { it.copy(showDiscardDialog = true) } else viewModelScope.launch { mutableEvents.send(ProfileEditorEvent.NavigateBack) } }
    private fun add() {
        if (mutableState.value.isMutating) return
        val state = mutableState.value
        val invalid = buildSet { if (state.title.isBlank()) add(ProfileField.EXPERIENCE_TITLE); if (state.company.isBlank()) add(ProfileField.COMPANY) }
        if (state.startEpochMillis != null && state.endEpochMillis != null && state.startEpochMillis > state.endEpochMillis) { mutableState.update { it.copy(dateRangeInvalid = true) }; return }
        if (invalid.isNotEmpty()) { mutableState.update { it.copy(invalidFields = invalid) }; return }
        viewModelScope.launch {
            mutableState.update { it.copy(isMutating = true, error = null) }
            val value = mutableState.value.let { Experience(title = it.title, company = it.company, location = it.location, startEpochMillis = it.startEpochMillis, endEpochMillis = if (it.current) null else it.endEpochMillis, current = it.current, description = it.description) }
            finish(repository.addExperience(accountId, value))
        }
    }
    private fun delete() {
        val index = mutableState.value.pendingDeleteIndex ?: return
        if (mutableState.value.isMutating) return
        viewModelScope.launch { mutableState.update { it.copy(isMutating = true, error = null) }; finish(repository.deleteExperience(accountId, index)) }
    }
    private suspend fun finish(result: uz.tarmoqda.core.common.EmptyResult<ProfileMutationError>) = when (result) {
        is Result.Success -> { drafts.clear(); mutableState.update { it.copy(isMutating = false, hasUserEdits = false, pendingDeleteIndex = null) }; mutableEvents.send(ProfileEditorEvent.Saved) }
        is Result.Failure -> mutableState.update { it.copy(isMutating = false, pendingDeleteIndex = null, error = result.error.editorError()) }
    }
}

data class EducationEditorState(
    val items: List<Education> = emptyList(), val school: String = "", val degree: String = "",
    val fieldOfStudy: String = "", val grade: String = "", val description: String = "",
    val startEpochMillis: Long? = null, val endEpochMillis: Long? = null, val dateRangeInvalid: Boolean = false,
    val invalidFields: Set<ProfileField> = emptySet(), val isLoading: Boolean = true,
    val isMutating: Boolean = false, val hasUserEdits: Boolean = false,
    val pendingDeleteIndex: Int? = null, val showDiscardDialog: Boolean = false, val error: ProfileEditorError? = null,
)

sealed interface EducationEditorAction {
    data class SchoolChanged(val value: String) : EducationEditorAction
    data class DegreeChanged(val value: String) : EducationEditorAction
    data class FieldChanged(val value: String) : EducationEditorAction
    data class GradeChanged(val value: String) : EducationEditorAction
    data class DescriptionChanged(val value: String) : EducationEditorAction
    data class StartDateChanged(val value: Long?) : EducationEditorAction
    data class EndDateChanged(val value: Long?) : EducationEditorAction
    data object Add : EducationEditorAction
    data class RequestDelete(val oneBasedIndex: Int) : EducationEditorAction
    data object ConfirmDelete : EducationEditorAction
    data object CancelDelete : EducationEditorAction
    data object Back : EducationEditorAction
    data object DiscardChanges : EducationEditorAction
    data object KeepEditing : EducationEditorAction
}

class EducationEditorViewModel(
    private val accountId: String,
    private val repository: ProfileRepository,
    savedStateHandle: SavedStateHandle,
) : ViewModel() {
    private val mutableState = MutableStateFlow(EducationEditorState())
    val state = mutableState.asStateFlow()
    private val mutableEvents = Channel<ProfileEditorEvent>()
    val events = mutableEvents.receiveAsFlow()
    private val drafts = DraftStore(savedStateHandle, "education")
    init {
        if (drafts.exists) mutableState.update { it.copy(
            school = drafts.read("school"), degree = drafts.read("degree"), fieldOfStudy = drafts.read("fieldOfStudy"),
            grade = drafts.read("grade"), description = drafts.read("description"),
            startEpochMillis = drafts.read("start").toLongOrNull(), endEpochMillis = drafts.read("end").toLongOrNull(),
            hasUserEdits = true,
        ) }
        viewModelScope.launch { repository.observe(accountId).collect { snapshot -> mutableState.update { it.copy(items = snapshot.profile?.education.orEmpty(), isLoading = false) } } }
    }

    fun onAction(action: EducationEditorAction) = when (action) {
        is EducationEditorAction.SchoolChanged -> edit(ProfileField.SCHOOL) { copy(school = action.value) }
        is EducationEditorAction.DegreeChanged -> edit(ProfileField.DEGREE) { copy(degree = action.value) }
        is EducationEditorAction.FieldChanged -> edit { copy(fieldOfStudy = action.value) }
        is EducationEditorAction.GradeChanged -> edit { copy(grade = action.value) }
        is EducationEditorAction.DescriptionChanged -> edit { copy(description = action.value) }
        is EducationEditorAction.StartDateChanged -> edit { copy(startEpochMillis = action.value, dateRangeInvalid = false) }
        is EducationEditorAction.EndDateChanged -> edit { copy(endEpochMillis = action.value, dateRangeInvalid = false) }
        EducationEditorAction.Add -> add()
        is EducationEditorAction.RequestDelete -> if (!mutableState.value.isMutating && action.oneBasedIndex in 1..mutableState.value.items.size) mutableState.update { it.copy(pendingDeleteIndex = action.oneBasedIndex) } else Unit
        EducationEditorAction.ConfirmDelete -> delete()
        EducationEditorAction.CancelDelete -> mutableState.update { it.copy(pendingDeleteIndex = null) }
        EducationEditorAction.Back -> requestBack()
        EducationEditorAction.DiscardChanges -> { drafts.clear(); viewModelScope.launch { mutableEvents.send(ProfileEditorEvent.NavigateBack) } }
        EducationEditorAction.KeepEditing -> mutableState.update { it.copy(showDiscardDialog = false) }
    }
    private fun edit(field: ProfileField? = null, transform: EducationEditorState.() -> EducationEditorState) {
        mutableState.update { state -> state.transform().copy(hasUserEdits = true, error = null, invalidFields = field?.let { state.invalidFields - it } ?: state.invalidFields) }
        mutableState.value.let { drafts.write(
            "school" to it.school, "degree" to it.degree, "fieldOfStudy" to it.fieldOfStudy,
            "grade" to it.grade, "description" to it.description,
            "start" to (it.startEpochMillis?.toString() ?: ""), "end" to (it.endEpochMillis?.toString() ?: ""),
        ) }
    }
    private fun requestBack() { if (mutableState.value.hasUserEdits) mutableState.update { it.copy(showDiscardDialog = true) } else viewModelScope.launch { mutableEvents.send(ProfileEditorEvent.NavigateBack) } }
    private fun add() {
        if (mutableState.value.isMutating) return
        val state = mutableState.value
        val invalid = buildSet { if (state.school.isBlank()) add(ProfileField.SCHOOL); if (state.degree.isBlank()) add(ProfileField.DEGREE) }
        if (state.startEpochMillis != null && state.endEpochMillis != null && state.startEpochMillis > state.endEpochMillis) { mutableState.update { it.copy(dateRangeInvalid = true) }; return }
        if (invalid.isNotEmpty()) { mutableState.update { it.copy(invalidFields = invalid) }; return }
        viewModelScope.launch { mutableState.update { it.copy(isMutating = true, error = null) }; val value = mutableState.value.let { Education(school = it.school, degree = it.degree, fieldOfStudy = it.fieldOfStudy, startEpochMillis = it.startEpochMillis, endEpochMillis = it.endEpochMillis, grade = it.grade, description = it.description) }; finish(repository.addEducation(accountId, value)) }
    }
    private fun delete() { val index = mutableState.value.pendingDeleteIndex ?: return; if (mutableState.value.isMutating) return; viewModelScope.launch { mutableState.update { it.copy(isMutating = true, error = null) }; finish(repository.deleteEducation(accountId, index)) } }
    private suspend fun finish(result: uz.tarmoqda.core.common.EmptyResult<ProfileMutationError>) = when (result) {
        is Result.Success -> { drafts.clear(); mutableState.update { it.copy(isMutating = false, hasUserEdits = false, pendingDeleteIndex = null) }; mutableEvents.send(ProfileEditorEvent.Saved) }
        is Result.Failure -> mutableState.update { it.copy(isMutating = false, pendingDeleteIndex = null, error = result.error.editorError()) }
    }
}

private fun ProfileMutationError.editorError() = when (this) {
    is ProfileMutationError.Data -> error.asProfileEditorError()
    is ProfileMutationError.Validation -> ProfileEditorError.UNKNOWN
}
