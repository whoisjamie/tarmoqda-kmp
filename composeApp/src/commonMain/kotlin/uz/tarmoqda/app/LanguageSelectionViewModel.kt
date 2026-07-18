package uz.tarmoqda.app

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import uz.tarmoqda.core.platform.applyLanguageOverride
import uz.tarmoqda.core.preferences.AppPreferences

/** Supported in-app language codes, shown in their own script regardless of the active locale. */
enum class AppLanguage(val code: String) { UZBEK("uz"), RUSSIAN("ru"), ENGLISH("en") }

data class LanguageSelectionState(val selected: AppLanguage = AppLanguage.UZBEK)

sealed interface LanguageSelectionEvent { data object Completed : LanguageSelectionEvent }

class LanguageSelectionViewModel(private val appPreferences: AppPreferences) : ViewModel() {
    private val mutableState = MutableStateFlow(LanguageSelectionState())
    val state = mutableState.asStateFlow()
    private val eventsChannel = Channel<LanguageSelectionEvent>(Channel.BUFFERED)
    val events = eventsChannel.receiveAsFlow()

    fun select(language: AppLanguage) {
        mutableState.value = mutableState.value.copy(selected = language)
    }

    fun confirm() {
        val language = mutableState.value.selected
        viewModelScope.launch {
            // Persist first: applying the override can trigger an immediate process restart
            // (confirmed on Android via AppCompatDelegate), which would otherwise skip
            // everything after it.
            appPreferences.setLanguage(language.code)
            appPreferences.setOnboardingComplete()
            applyLanguageOverride(language.code)
            eventsChannel.send(LanguageSelectionEvent.Completed)
        }
    }
}
