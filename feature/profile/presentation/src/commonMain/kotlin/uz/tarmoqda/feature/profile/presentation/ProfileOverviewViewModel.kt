package uz.tarmoqda.feature.profile.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import uz.tarmoqda.core.common.DataError
import uz.tarmoqda.core.common.Result
import uz.tarmoqda.feature.profile.domain.ProfileMutationError
import uz.tarmoqda.feature.profile.domain.ProfileRepository
import uz.tarmoqda.feature.profile.domain.ProfileSnapshot

/**
 * UI state for the Profile Overview screen.
 *
 * @property snapshot The candidate's loaded profile profile schema.
 * @property isInitialLoading True during initial DB loading, false on successful emission.
 * @property refreshError Tracks transient failures when refreshing profile detail endpoints.
 * @property isUploadingAvatar True while an avatar image is being uploaded.
 * @property avatarError Tracks the most recent avatar upload failure, if any.
 */
data class ProfileOverviewState(
    val snapshot: ProfileSnapshot? = null,
    val isInitialLoading: Boolean = true,
    val refreshError: DataError? = null,
    /**
     * True only for a refresh the user asked for by pulling. Distinct from the repository's own
     * [ProfileSnapshot.isRefreshing], which is also raised by the automatic sync on entering the
     * screen — driving the pull indicator from that would spin it every time Profile is opened.
     */
    val isUserRefreshing: Boolean = false,
    val isUploadingAvatar: Boolean = false,
    val avatarError: ProfileEditorError? = null,
)

/** Actions dispatched from the Profile Overview UI. */
sealed interface ProfileOverviewAction {
    /** Pull-to-refresh action. */
    data object Refresh : ProfileOverviewAction

    /** Request to navigate back out of the profile tab. */
    data object Back : ProfileOverviewAction

    /** Requests to open a sub-editor screen (Basics, Contact, Experience, Skills, etc.) */
    data class OpenSection(val section: uz.tarmoqda.feature.profile.domain.ProfileSection) : ProfileOverviewAction

    /** Requests to upload a newly picked image as the candidate's avatar. */
    class UploadAvatar(val bytes: ByteArray, val fileName: String, val mimeType: String) : ProfileOverviewAction

    /** Requests removal of the candidate's current avatar. */
    data object RemoveAvatar : ProfileOverviewAction

    /** Dismisses the current avatar upload error. */
    data object DismissAvatarError : ProfileOverviewAction
}

/** One-shot navigation events emitted by the Profile Overview model. */
sealed interface ProfileOverviewEvent {
    data object NavigateBack : ProfileOverviewEvent
    data class NavigateToSection(val section: uz.tarmoqda.feature.profile.domain.ProfileSection) : ProfileOverviewEvent
}

/**
 * ViewModel managing the main profile dashboard.
 *
 * Automatically observes Room db flows for the logged-in [accountId] to reflect updates.
 * Dispatches pull-to-refresh requests to sync with backend changes.
 */
class ProfileOverviewViewModel(
    private val accountId: String,
    private val repository: ProfileRepository,
) : ViewModel() {
    private val mutableState = MutableStateFlow(ProfileOverviewState())
    val state: StateFlow<ProfileOverviewState> = mutableState.asStateFlow()
    private val mutableEvents = kotlinx.coroutines.channels.Channel<ProfileOverviewEvent>()
    val events = mutableEvents.receiveAsFlow()

    init {
        // Collect DB changes and update StateFlow flow transactionally
        viewModelScope.launch {
            repository.observe(accountId).collect { snapshot ->
                mutableState.update { it.copy(snapshot = snapshot, isInitialLoading = false) }
            }
        }
        refresh()
    }

    /** Handles UI interactions from the candidate. */
    fun onAction(action: ProfileOverviewAction) {
        when (action) {
            ProfileOverviewAction.Refresh -> refresh(userInitiated = true)
            ProfileOverviewAction.Back -> viewModelScope.launch { mutableEvents.send(ProfileOverviewEvent.NavigateBack) }
            is ProfileOverviewAction.OpenSection -> viewModelScope.launch {
                mutableEvents.send(ProfileOverviewEvent.NavigateToSection(action.section))
            }
            is ProfileOverviewAction.UploadAvatar -> uploadAvatar(action.bytes, action.fileName, action.mimeType)
            ProfileOverviewAction.RemoveAvatar -> removeAvatar()
            ProfileOverviewAction.DismissAvatarError -> mutableState.update { it.copy(avatarError = null) }
        }
    }

    /** Dispatches a synchronization request to pull the latest profile data. */
    private fun refresh(userInitiated: Boolean = false) {
        if (userInitiated && mutableState.value.isUserRefreshing) return
        viewModelScope.launch {
            mutableState.update { it.copy(refreshError = null, isUserRefreshing = userInitiated) }
            when (val result = repository.refresh(accountId)) {
                is Result.Success -> mutableState.update { it.copy(isUserRefreshing = false) }
                is Result.Failure -> mutableState.update {
                    it.copy(refreshError = result.error, isInitialLoading = false, isUserRefreshing = false)
                }
            }
        }
    }

    private fun removeAvatar() {
        if (mutableState.value.isUploadingAvatar) return
        val avatarUrl = mutableState.value.snapshot?.profile?.avatarUrl?.takeIf(String::isNotBlank) ?: return
        viewModelScope.launch {
            // Reuses the upload busy flag so the avatar shows the same in-progress overlay.
            mutableState.update { it.copy(isUploadingAvatar = true, avatarError = null) }
            when (val result = repository.removeAvatar(accountId, avatarUrl)) {
                is Result.Success -> mutableState.update { it.copy(isUploadingAvatar = false) }
                is Result.Failure -> mutableState.update {
                    val error = result.error
                    it.copy(
                        isUploadingAvatar = false,
                        avatarError = when (error) {
                            is ProfileMutationError.Validation -> null
                            is ProfileMutationError.Data -> error.error.asProfileEditorError()
                        },
                    )
                }
            }
        }
    }

    private fun uploadAvatar(bytes: ByteArray, fileName: String, mimeType: String) {
        if (mutableState.value.isUploadingAvatar) return
        viewModelScope.launch {
            mutableState.update { it.copy(isUploadingAvatar = true, avatarError = null) }
            when (val result = repository.uploadAvatar(accountId, bytes, fileName, mimeType)) {
                is Result.Success -> mutableState.update { it.copy(isUploadingAvatar = false) }
                is Result.Failure -> mutableState.update {
                    val error = result.error
                    it.copy(
                        isUploadingAvatar = false,
                        avatarError = when (error) {
                            is ProfileMutationError.Validation -> null
                            is ProfileMutationError.Data -> error.error.asProfileEditorError()
                        },
                    )
                }
            }
        }
    }
}

