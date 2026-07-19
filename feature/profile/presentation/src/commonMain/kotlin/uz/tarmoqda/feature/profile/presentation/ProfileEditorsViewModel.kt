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
import uz.tarmoqda.core.common.DataError
import uz.tarmoqda.core.common.Result
import uz.tarmoqda.feature.profile.domain.ProfileBasicsInput
import uz.tarmoqda.feature.profile.domain.ProfileContact
import uz.tarmoqda.feature.profile.domain.ProfileField
import uz.tarmoqda.feature.profile.domain.ProfileMutationError
import uz.tarmoqda.feature.profile.domain.ProfileRepository

enum class ProfileEditorError { OFFLINE, UNAUTHORIZED, RATE_LIMITED, SERVER, FILE_TOO_LARGE, UNKNOWN }
sealed interface ProfileEditorEvent { data object Saved : ProfileEditorEvent; data object NavigateBack : ProfileEditorEvent }

data class BasicsEditorState(
    val resumeId: String = "", val firstName: String = "", val lastName: String = "",
    val headline: String = "", val summary: String = "", val address: String = "",
    val invalidFields: Set<ProfileField> = emptySet(), val error: ProfileEditorError? = null,
    val isLoading: Boolean = true, val isSaving: Boolean = false, val hasUserEdits: Boolean = false,
    val showDiscardDialog: Boolean = false,
)

sealed interface BasicsEditorAction {
    data class FirstNameChanged(val value: String) : BasicsEditorAction
    data class LastNameChanged(val value: String) : BasicsEditorAction
    data class HeadlineChanged(val value: String) : BasicsEditorAction
    data class SummaryChanged(val value: String) : BasicsEditorAction
    data class AddressChanged(val value: String) : BasicsEditorAction
    data object Save : BasicsEditorAction
    data object Back : BasicsEditorAction
    data object DiscardChanges : BasicsEditorAction
    data object KeepEditing : BasicsEditorAction
}

class BasicsEditorViewModel(
    private val accountId: String,
    private val repository: ProfileRepository,
    savedStateHandle: SavedStateHandle,
) : ViewModel() {
    private val mutableState = MutableStateFlow(BasicsEditorState())
    val state = mutableState.asStateFlow()
    private val mutableEvents = Channel<ProfileEditorEvent>()
    val events = mutableEvents.receiveAsFlow()
    private val drafts = DraftStore(savedStateHandle, "basics")

    init {
        // Restore before observing: hasUserEdits keeps the profile snapshot from
        // overwriting a draft that survived process death.
        if (drafts.exists) mutableState.update {
            it.copy(
                resumeId = drafts.read("resumeId"), firstName = drafts.read("firstName"),
                lastName = drafts.read("lastName"), headline = drafts.read("headline"),
                summary = drafts.read("summary"), address = drafts.read("address"),
                hasUserEdits = true,
            )
        }
        viewModelScope.launch {
            repository.observe(accountId).collect { snapshot ->
                val profile = snapshot.profile
                mutableState.update { current ->
                    if (current.hasUserEdits || profile == null) current.copy(isLoading = false)
                    else current.copy(
                        resumeId = profile.id, firstName = profile.firstName, lastName = profile.lastName,
                        headline = profile.headline, summary = profile.summary, address = profile.address,
                        isLoading = false,
                    )
                }
            }
        }
    }

    fun onAction(action: BasicsEditorAction) {
        when (action) {
            is BasicsEditorAction.FirstNameChanged -> change(ProfileField.FIRST_NAME) { copy(firstName = action.value) }
            is BasicsEditorAction.LastNameChanged -> change { copy(lastName = action.value) }
            is BasicsEditorAction.HeadlineChanged -> change(ProfileField.HEADLINE) { copy(headline = action.value) }
            is BasicsEditorAction.SummaryChanged -> change { copy(summary = action.value) }
            is BasicsEditorAction.AddressChanged -> change { copy(address = action.value) }
            BasicsEditorAction.Save -> save()
            BasicsEditorAction.Back -> requestBack()
            BasicsEditorAction.DiscardChanges -> { drafts.clear(); viewModelScope.launch { mutableEvents.send(ProfileEditorEvent.NavigateBack) } }
            BasicsEditorAction.KeepEditing -> mutableState.update { it.copy(showDiscardDialog = false) }
        }
    }

    private fun requestBack() {
        if (mutableState.value.hasUserEdits) mutableState.update { it.copy(showDiscardDialog = true) }
        else viewModelScope.launch { mutableEvents.send(ProfileEditorEvent.NavigateBack) }
    }

    private fun change(field: ProfileField? = null, transform: BasicsEditorState.() -> BasicsEditorState) {
        mutableState.update { state ->
            state.transform().copy(hasUserEdits = true, error = null, invalidFields = field?.let { state.invalidFields - it } ?: state.invalidFields)
        }
        mutableState.value.let {
            drafts.write(
                "resumeId" to it.resumeId, "firstName" to it.firstName, "lastName" to it.lastName,
                "headline" to it.headline, "summary" to it.summary, "address" to it.address,
            )
        }
    }

    private fun save() {
        if (mutableState.value.isSaving) return
        val state = mutableState.value
        val invalid = buildSet {
            if (state.resumeId.isBlank()) add(ProfileField.RESUME_ID)
            if (state.firstName.isBlank()) add(ProfileField.FIRST_NAME)
            if (state.headline.isBlank()) add(ProfileField.HEADLINE)
        }
        if (invalid.isNotEmpty()) {
            mutableState.update { it.copy(invalidFields = invalid, error = null) }
            return
        }
        viewModelScope.launch {
            mutableState.update { it.copy(isSaving = true, error = null) }
            val current = mutableState.value
            val input = ProfileBasicsInput(current.resumeId, current.firstName, current.lastName, current.headline, current.summary, current.address)
            when (val result = repository.updateBasics(accountId, input)) {
                is Result.Success -> {
                    drafts.clear()
                    mutableState.update { it.copy(isSaving = false, hasUserEdits = false) }
                    mutableEvents.send(ProfileEditorEvent.Saved)
                }
                is Result.Failure -> mutableState.update { it.withFailure(result.error) }
            }
        }
    }
}

data class ContactEditorState(
    val website: String = "", val linkedin: String = "", val telegram: String = "",
    val github: String = "", val phone: String = "", val error: ProfileEditorError? = null,
    val isLoading: Boolean = true, val isSaving: Boolean = false, val hasUserEdits: Boolean = false,
    val showDiscardDialog: Boolean = false,
)

sealed interface ContactEditorAction {
    data class WebsiteChanged(val value: String) : ContactEditorAction
    data class LinkedinChanged(val value: String) : ContactEditorAction
    data class TelegramChanged(val value: String) : ContactEditorAction
    data class GithubChanged(val value: String) : ContactEditorAction
    data class PhoneChanged(val value: String) : ContactEditorAction
    data object Save : ContactEditorAction
    data object Back : ContactEditorAction
    data object DiscardChanges : ContactEditorAction
    data object KeepEditing : ContactEditorAction
}

class ContactEditorViewModel(
    private val accountId: String,
    private val repository: ProfileRepository,
    savedStateHandle: SavedStateHandle,
) : ViewModel() {
    private val mutableState = MutableStateFlow(ContactEditorState())
    val state = mutableState.asStateFlow()
    private val mutableEvents = Channel<ProfileEditorEvent>()
    val events = mutableEvents.receiveAsFlow()
    private val drafts = DraftStore(savedStateHandle, "contact")

    init {
        if (drafts.exists) mutableState.update {
            it.copy(
                website = drafts.read("website"), linkedin = drafts.read("linkedin"),
                telegram = drafts.read("telegram"), github = drafts.read("github"),
                phone = drafts.read("phone"), hasUserEdits = true,
            )
        }
        viewModelScope.launch {
            repository.observe(accountId).collect { snapshot ->
                val contact = snapshot.profile?.contact
                mutableState.update { current ->
                    if (current.hasUserEdits) current.copy(isLoading = false) else current.copy(
                        website = contact?.website.orEmpty(), linkedin = contact?.linkedin.orEmpty(),
                        telegram = contact?.telegram.orEmpty(), github = contact?.github.orEmpty(),
                        phone = contact?.phone.orEmpty(), isLoading = false,
                    )
                }
            }
        }
    }

    fun onAction(action: ContactEditorAction) {
        when (action) {
            is ContactEditorAction.WebsiteChanged -> change { copy(website = action.value) }
            is ContactEditorAction.LinkedinChanged -> change { copy(linkedin = action.value) }
            is ContactEditorAction.TelegramChanged -> change { copy(telegram = action.value) }
            is ContactEditorAction.GithubChanged -> change { copy(github = action.value) }
            is ContactEditorAction.PhoneChanged -> change { copy(phone = action.value) }
            ContactEditorAction.Save -> save()
            ContactEditorAction.Back -> requestBack()
            ContactEditorAction.DiscardChanges -> { drafts.clear(); viewModelScope.launch { mutableEvents.send(ProfileEditorEvent.NavigateBack) } }
            ContactEditorAction.KeepEditing -> mutableState.update { it.copy(showDiscardDialog = false) }
        }
    }

    private fun requestBack() {
        if (mutableState.value.hasUserEdits) mutableState.update { it.copy(showDiscardDialog = true) }
        else viewModelScope.launch { mutableEvents.send(ProfileEditorEvent.NavigateBack) }
    }

    private fun change(transform: ContactEditorState.() -> ContactEditorState) {
        mutableState.update { it.transform().copy(hasUserEdits = true, error = null) }
        mutableState.value.let {
            drafts.write(
                "website" to it.website, "linkedin" to it.linkedin, "telegram" to it.telegram,
                "github" to it.github, "phone" to it.phone,
            )
        }
    }

    private fun save() {
        if (mutableState.value.isSaving) return
        viewModelScope.launch {
            mutableState.update { it.copy(isSaving = true, error = null) }
            val state = mutableState.value
            val contact = ProfileContact(website = state.website, linkedin = state.linkedin, telegram = state.telegram, github = state.github, phone = state.phone)
            when (val result = repository.updateContact(accountId, contact)) {
                is Result.Success -> {
                    drafts.clear()
                    mutableState.update { it.copy(isSaving = false, hasUserEdits = false) }
                    mutableEvents.send(ProfileEditorEvent.Saved)
                }
                is Result.Failure -> mutableState.update {
                    val error = result.error
                    when (error) {
                        is ProfileMutationError.Validation -> it.copy(isSaving = false)
                        is ProfileMutationError.Data -> it.copy(isSaving = false, error = error.error.asProfileEditorError())
                    }
                }
            }
        }
    }
}

private fun BasicsEditorState.withFailure(error: ProfileMutationError) = when (error) {
    is ProfileMutationError.Validation -> copy(isSaving = false, invalidFields = error.fields)
    is ProfileMutationError.Data -> copy(isSaving = false, error = error.error.asProfileEditorError())
}

internal fun DataError.asProfileEditorError() = when (this) {
    DataError.Network.OFFLINE, DataError.Network.TIMEOUT -> ProfileEditorError.OFFLINE
    DataError.Network.UNAUTHORIZED, DataError.Network.FORBIDDEN -> ProfileEditorError.UNAUTHORIZED
    DataError.Network.RATE_LIMITED -> ProfileEditorError.RATE_LIMITED
    DataError.Network.SERVER -> ProfileEditorError.SERVER
    DataError.Network.PAYLOAD_TOO_LARGE -> ProfileEditorError.FILE_TOO_LARGE
    else -> ProfileEditorError.UNKNOWN
}
