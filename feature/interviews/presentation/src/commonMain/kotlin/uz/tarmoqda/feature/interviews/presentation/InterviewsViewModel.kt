package uz.tarmoqda.feature.interviews.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import uz.tarmoqda.core.common.*
import uz.tarmoqda.feature.interviews.domain.*

/**
 * UI State for the interviews screen.
 *
 * Tracks the list of interview sessions, loading progress, offline cache fallback, and error channels.
 */
data class InterviewsState(
    val items: List<Interview> = emptyList(), 
    val loading: Boolean = true, 
    val offline: Boolean = false, 
    val stale: Boolean = false, 
    val error: DataError.Network? = null
)

/**
 * ViewModel responsible for displaying interviews (upcoming, past, or cancelled)
 * that the candidate has with potential employers.
 */
class InterviewsViewModel(
    private val accountId: String, 
    private val repository: InterviewsRepository
) : ViewModel() { 
    private val mutableState = MutableStateFlow(InterviewsState())
    val state = mutableState.asStateFlow()
    
    init { 
        load() 
    } 
    
    /**
     * Loads the interview listings from the repository.
     */
    fun load() { 
        viewModelScope.launch { 
            mutableState.value = mutableState.value.copy(loading = true, error = null)
            mutableState.value = when (val result = repository.mine(accountId)) { 
                is Result.Success -> InterviewsState(
                    items = result.data.items, 
                    loading = false, 
                    offline = result.data.fromCache, 
                    stale = result.data.isStale
                )
                is Result.Failure -> InterviewsState(
                    loading = false, 
                    error = result.error
                ) 
            } 
        } 
    } 
}

