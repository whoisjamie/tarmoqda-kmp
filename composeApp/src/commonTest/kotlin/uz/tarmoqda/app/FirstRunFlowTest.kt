package uz.tarmoqda.app

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import uz.tarmoqda.core.preferences.AppPreferences
import uz.tarmoqda.core.preferences.AppPreferencesSnapshot
import uz.tarmoqda.core.preferences.ThemeMode

/**
 * First run is two persisted facts, not one.
 *
 * Applying a language override can restart the Android process mid-first-run. If picking a
 * language also marked onboarding complete, that restart would drop the user into an app that
 * considers first run finished — silently skipping the three value slides that now follow. These
 * tests pin the two writes to their separate steps.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class FirstRunFlowTest {

    @BeforeTest fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @AfterTest fun tearDown() = Dispatchers.resetMain()

    @Test
    fun choosingALanguageDoesNotFinishFirstRun() = runTest {
        val preferences = RecordingAppPreferences()
        val viewModel = LanguageSelectionViewModel(preferences)

        viewModel.select(AppLanguage.UZBEK)
        viewModel.confirm()

        assertEquals("uz", preferences.language)
        assertFalse(
            preferences.onboardingComplete,
            "Language selection must not complete onboarding; a process restart would skip the slides.",
        )
    }

    @Test
    fun finishingTheSlidesCompletesFirstRun() = runTest {
        val preferences = RecordingAppPreferences()

        OnboardingViewModel(preferences).complete()

        assertTrue(preferences.onboardingComplete)
    }

    @Test
    fun confirmWithoutASelectionWritesNothing() = runTest {
        val preferences = RecordingAppPreferences()

        LanguageSelectionViewModel(preferences).confirm()

        assertEquals(null, preferences.language)
        assertFalse(preferences.onboardingComplete)
    }

    /**
     * Mirrors the start-destination branch in `App.kt`. Kept as a pure function here because the
     * real one lives inside a composable and cannot be exercised without a Compose host.
     */
    @Test
    fun startDestinationDistinguishesEachFirstRunStage() {
        assertEquals(Stage.LANGUAGE, stageFor(AppPreferencesSnapshot()))
        assertEquals(
            Stage.ONBOARDING,
            stageFor(AppPreferencesSnapshot(languageCode = "uz", onboardingComplete = false)),
            "A restart after choosing a language must resume at the slides, not repeat the picker.",
        )
        assertEquals(
            Stage.READY,
            stageFor(AppPreferencesSnapshot(languageCode = "uz", onboardingComplete = true)),
        )
    }

    private enum class Stage { LANGUAGE, ONBOARDING, READY }

    private fun stageFor(snapshot: AppPreferencesSnapshot): Stage = when {
        snapshot.languageCode == null -> Stage.LANGUAGE
        !snapshot.onboardingComplete -> Stage.ONBOARDING
        else -> Stage.READY
    }
}

private class RecordingAppPreferences : AppPreferences {
    var language: String? = null
    var onboardingComplete: Boolean = false

    override suspend fun read() = AppPreferencesSnapshot(
        languageCode = language,
        onboardingComplete = onboardingComplete,
    )

    override suspend fun setLanguage(code: String?) { language = code }
    override suspend fun setThemeMode(mode: ThemeMode) = Unit
    override suspend fun setOnboardingComplete(complete: Boolean) { onboardingComplete = complete }
}
