package uz.tarmoqda.feature.interviews.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import uz.tarmoqda.core.common.*
import uz.tarmoqda.feature.interviews.domain.*

data class InterviewsState(val items: List<Interview> = emptyList(), val loading: Boolean = true, val offline: Boolean = false, val stale: Boolean = false, val error: DataError.Network? = null)
class InterviewsViewModel(private val accountId: String, private val repository: InterviewsRepository) : ViewModel() { private val mutableState = MutableStateFlow(InterviewsState()); val state = mutableState.asStateFlow(); init { load() }; fun load() { viewModelScope.launch { mutableState.value = mutableState.value.copy(loading = true, error = null); mutableState.value = when (val result = repository.mine(accountId)) { is Result.Success -> InterviewsState(result.data.items, false, result.data.fromCache, result.data.isStale); is Result.Failure -> InterviewsState(loading = false, error = result.error) } } } }
