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
import uz.tarmoqda.feature.profile.domain.ProfileRepository
import uz.tarmoqda.feature.profile.domain.ProfileSnapshot

/**
 * UI state for the Profile Overview screen.
 *
 * @property snapshot The candidate's loaded profile profile schema.
 * @property isInitialLoading True during initial DB loading, false on successful emission.
 * @property refreshError Tracks transient failures when refreshing profile detail endpoints.
 */
data class ProfileOverviewState(
    val snapshot: ProfileSnapshot? = null,
    val isInitialLoading: Boolean = true,
    val refreshError: DataError? = null,
)

/** Actions dispatched from the Profile Overview UI. */
sealed interface ProfileOverviewAction {
    /** Pull-to-refresh action. */
    data object Refresh : ProfileOverviewAction
    
    /** Request to navigate back out of the profile tab. */
    data object Back : ProfileOverviewAction
    
    /** Requests to open a sub-editor screen (Basics, Contact, Experience, Skills, etc.) */
    data class OpenSection(val section: uz.tarmoqda.feature.profile.domain.ProfileSection) : ProfileOverviewAction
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
            ProfileOverviewAction.Refresh -> refresh()
            ProfileOverviewAction.Back -> viewModelScope.launch { mutableEvents.send(ProfileOverviewEvent.NavigateBack) }
            is ProfileOverviewAction.OpenSection -> viewModelScope.launch {
                mutableEvents.send(ProfileOverviewEvent.NavigateToSection(action.section))
            }
        }
    }

    /** Dispatches a synchronization request to pull the latest profile data. */
    private fun refresh() {
        viewModelScope.launch {
            mutableState.update { it.copy(refreshError = null) }
            when (val result = repository.refresh(accountId)) {
                is Result.Success -> Unit
                is Result.Failure -> mutableState.update { it.copy(refreshError = result.error, isInitialLoading = false) }
            }
        }
    }
}

