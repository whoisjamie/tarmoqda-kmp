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

data class ProfileOverviewState(
    val snapshot: ProfileSnapshot? = null,
    val isInitialLoading: Boolean = true,
    val refreshError: DataError? = null,
)

sealed interface ProfileOverviewAction {
    data object Refresh : ProfileOverviewAction
    data object Back : ProfileOverviewAction
    data class OpenSection(val section: uz.tarmoqda.feature.profile.domain.ProfileSection) : ProfileOverviewAction
}

sealed interface ProfileOverviewEvent {
    data object NavigateBack : ProfileOverviewEvent
    data class NavigateToSection(val section: uz.tarmoqda.feature.profile.domain.ProfileSection) : ProfileOverviewEvent
}

class ProfileOverviewViewModel(
    private val accountId: String,
    private val repository: ProfileRepository,
) : ViewModel() {
    private val mutableState = MutableStateFlow(ProfileOverviewState())
    val state: StateFlow<ProfileOverviewState> = mutableState.asStateFlow()
    private val mutableEvents = kotlinx.coroutines.channels.Channel<ProfileOverviewEvent>()
    val events = mutableEvents.receiveAsFlow()

    init {
        viewModelScope.launch {
            repository.observe(accountId).collect { snapshot ->
                mutableState.update { it.copy(snapshot = snapshot, isInitialLoading = false) }
            }
        }
        refresh()
    }

    fun onAction(action: ProfileOverviewAction) {
        when (action) {
            ProfileOverviewAction.Refresh -> refresh()
            ProfileOverviewAction.Back -> viewModelScope.launch { mutableEvents.send(ProfileOverviewEvent.NavigateBack) }
            is ProfileOverviewAction.OpenSection -> viewModelScope.launch {
                mutableEvents.send(ProfileOverviewEvent.NavigateToSection(action.section))
            }
        }
    }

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
