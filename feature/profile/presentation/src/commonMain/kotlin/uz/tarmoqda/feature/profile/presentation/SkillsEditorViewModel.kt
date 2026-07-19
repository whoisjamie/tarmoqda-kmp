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
import uz.tarmoqda.feature.profile.domain.ProfileMutationError
import uz.tarmoqda.feature.profile.domain.ProfileRepository
import uz.tarmoqda.feature.profile.domain.SkillsSnapshot

enum class SkillGroup { SKILLS, LANGUAGES, INTERESTS }

data class SkillsEditorState(
    val skills: List<String> = emptyList(), val languages: List<String> = emptyList(),
    val interests: List<String> = emptyList(), val input: String = "", val selectedGroup: SkillGroup = SkillGroup.SKILLS,
    val isLoading: Boolean = true, val isSaving: Boolean = false, val hasUserEdits: Boolean = false,
    val showDiscardDialog: Boolean = false, val error: ProfileEditorError? = null,
)

sealed interface SkillsEditorAction {
    data class SelectGroup(val group: SkillGroup) : SkillsEditorAction
    data class InputChanged(val value: String) : SkillsEditorAction
    data object Add : SkillsEditorAction
    data class Remove(val group: SkillGroup, val value: String) : SkillsEditorAction
    data object Save : SkillsEditorAction
    data object Back : SkillsEditorAction
    data object DiscardChanges : SkillsEditorAction
    data object KeepEditing : SkillsEditorAction
}

class SkillsEditorViewModel(
    private val accountId: String,
    private val repository: ProfileRepository,
    savedStateHandle: SavedStateHandle,
) : ViewModel() {
    private val mutableState = MutableStateFlow(SkillsEditorState())
    val state = mutableState.asStateFlow()
    private val mutableEvents = Channel<ProfileEditorEvent>()
    val events = mutableEvents.receiveAsFlow()
    private val drafts = DraftStore(savedStateHandle, "skills")

    init {
        if (drafts.exists) mutableState.update {
            it.copy(
                skills = drafts.read("skills").splitDraft(),
                languages = drafts.read("languages").splitDraft(),
                interests = drafts.read("interests").splitDraft(),
                input = drafts.read("input"),
                selectedGroup = drafts.read("group").let { name -> SkillGroup.entries.firstOrNull { g -> g.name == name } ?: SkillGroup.SKILLS },
                hasUserEdits = true,
            )
        }
        viewModelScope.launch {
            repository.observe(accountId).collect { snapshot ->
                val profile = snapshot.profile
                mutableState.update { current ->
                    if (current.hasUserEdits || profile == null) current.copy(isLoading = false)
                    else current.copy(skills = profile.skills, languages = profile.languages, interests = profile.interests, isLoading = false)
                }
            }
        }
    }

    fun onAction(action: SkillsEditorAction) {
        when (action) {
            is SkillsEditorAction.SelectGroup -> { mutableState.update { it.commitInput().copy(selectedGroup = action.group) }; persistDraft() }
            is SkillsEditorAction.InputChanged -> { mutableState.update { it.copy(input = action.value, error = null, hasUserEdits = true) }; persistDraft() }
            SkillsEditorAction.Add -> add()
            is SkillsEditorAction.Remove -> remove(action.group, action.value)
            SkillsEditorAction.Save -> save()
            SkillsEditorAction.Back -> requestBack()
            SkillsEditorAction.DiscardChanges -> { drafts.clear(); viewModelScope.launch { mutableEvents.send(ProfileEditorEvent.NavigateBack) } }
            SkillsEditorAction.KeepEditing -> mutableState.update { it.copy(showDiscardDialog = false) }
        }
    }

    private fun add() {
        mutableState.update(SkillsEditorState::commitInput)
        persistDraft()
    }

    private fun remove(group: SkillGroup, value: String) {
        mutableState.update { state -> when (group) {
            SkillGroup.SKILLS -> state.copy(skills = state.skills - value, hasUserEdits = true)
            SkillGroup.LANGUAGES -> state.copy(languages = state.languages - value, hasUserEdits = true)
            SkillGroup.INTERESTS -> state.copy(interests = state.interests - value, hasUserEdits = true)
        } }
        persistDraft()
    }

    private fun persistDraft() = mutableState.value.let {
        drafts.write(
            "skills" to it.skills.joinDraft(), "languages" to it.languages.joinDraft(),
            "interests" to it.interests.joinDraft(), "input" to it.input, "group" to it.selectedGroup.name,
        )
    }

    private fun requestBack() {
        if (mutableState.value.hasUserEdits) mutableState.update { it.copy(showDiscardDialog = true) }
        else viewModelScope.launch { mutableEvents.send(ProfileEditorEvent.NavigateBack) }
    }

    private fun save() {
        if (mutableState.value.isSaving) return
        viewModelScope.launch {
            mutableState.update { it.commitInput().copy(isSaving = true, error = null) }
            val state = mutableState.value
            when (val result = repository.updateSkills(accountId, SkillsSnapshot(state.skills, state.languages, state.interests))) {
                is Result.Success -> {
                    drafts.clear()
                    mutableState.update { it.copy(isSaving = false, hasUserEdits = false) }
                    mutableEvents.send(ProfileEditorEvent.Saved)
                }
                is Result.Failure -> mutableState.update {
                    when (val error = result.error) {
                        is ProfileMutationError.Validation -> it.copy(isSaving = false, error = ProfileEditorError.UNKNOWN)
                        is ProfileMutationError.Data -> it.copy(isSaving = false, error = error.error.asProfileEditorError())
                    }
                }
            }
        }
    }
}

private fun SkillsEditorState.commitInput(): SkillsEditorState {
    val value = input.trim()
    if (value.isEmpty()) return copy(input = "")
    return when (selectedGroup) {
        SkillGroup.SKILLS -> copy(skills = skills.addUnique(value), input = "", hasUserEdits = true)
        SkillGroup.LANGUAGES -> copy(languages = languages.addUnique(value), input = "", hasUserEdits = true)
        SkillGroup.INTERESTS -> copy(interests = interests.addUnique(value), input = "", hasUserEdits = true)
    }
}

private fun List<String>.addUnique(value: String): List<String> =
    if (any { it.equals(value, ignoreCase = true) }) this else this + value
