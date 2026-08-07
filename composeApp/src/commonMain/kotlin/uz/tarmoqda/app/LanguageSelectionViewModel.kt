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

data class LanguageSelectionState(val selected: AppLanguage? = null)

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
        val language = mutableState.value.selected ?: return
        viewModelScope.launch {
            // Persist first: applying the override can trigger an immediate process restart
            // (confirmed on Android via AppCompatDelegate), which would otherwise skip
            // everything after it.
            //
            // Onboarding completion is deliberately NOT set here. The three onboarding slides now
            // follow this screen, and that restart would otherwise land the user back in an app
            // that already considers first run finished — skipping the slides entirely. The start
            // destination distinguishes the two states by reading languageCode and
            // onboardingComplete separately.
            appPreferences.setLanguage(language.code)
            applyLanguageOverride(language.code)
            eventsChannel.send(LanguageSelectionEvent.Completed)
        }
    }
}

/** Marks first run finished once the value-proposition slides have been seen or skipped. */
class OnboardingViewModel(private val appPreferences: AppPreferences) : ViewModel() {
    private val eventsChannel = Channel<LanguageSelectionEvent>(Channel.BUFFERED)
    val events = eventsChannel.receiveAsFlow()

    fun complete() {
        viewModelScope.launch {
            appPreferences.setOnboardingComplete()
            eventsChannel.send(LanguageSelectionEvent.Completed)
        }
    }
}
