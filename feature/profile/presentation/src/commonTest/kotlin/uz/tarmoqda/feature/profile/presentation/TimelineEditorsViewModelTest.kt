package uz.tarmoqda.feature.profile.presentation

import androidx.lifecycle.SavedStateHandle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import uz.tarmoqda.core.common.*
import uz.tarmoqda.feature.profile.domain.*
import kotlin.test.*

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class TimelineEditorsViewModelTest {
    private val dispatcher = StandardTestDispatcher()
    @BeforeTest fun setup() = Dispatchers.setMain(dispatcher)
    @AfterTest fun teardown() = Dispatchers.resetMain()

    @Test fun invalidExperienceNeverCallsServerAndKeepsDraft() = runTest(dispatcher) {
        val repository = TimelineFakeRepository()
        val viewModel = ExperienceEditorViewModel("a1", repository, SavedStateHandle())
        dispatcher.scheduler.advanceUntilIdle()
        viewModel.onAction(ExperienceEditorAction.LocationChanged("Tashkent"))
        viewModel.onAction(ExperienceEditorAction.Add)
        assertNull(repository.addedExperience)
        assertEquals("Tashkent", viewModel.state.value.location)
        assertTrue(ProfileField.EXPERIENCE_TITLE in viewModel.state.value.invalidFields)
        assertTrue(ProfileField.COMPANY in viewModel.state.value.invalidFields)
    }

    @Test fun experienceDeleteUsesDisplayedOneBasedIndexAfterConfirmation() = runTest(dispatcher) {
        val repository = TimelineFakeRepository(CandidateProfile("r1", experience = listOf(Experience(title = "A", company = "X"), Experience(title = "B", company = "Y"))))
        val viewModel = ExperienceEditorViewModel("a1", repository, SavedStateHandle())
        dispatcher.scheduler.advanceUntilIdle()
        viewModel.onAction(ExperienceEditorAction.RequestDelete(2))
        assertEquals(2, viewModel.state.value.pendingDeleteIndex)
        viewModel.onAction(ExperienceEditorAction.ConfirmDelete)
        dispatcher.scheduler.advanceUntilIdle()
        assertEquals(2, repository.deletedExperienceIndex)
    }

    @Test fun offlineEducationAddPreservesDraftAndMapsError() = runTest(dispatcher) {
        val repository = TimelineFakeRepository()
        repository.addEducationResult = Result.Failure(ProfileMutationError.Data(DataError.Network.OFFLINE))
        val viewModel = EducationEditorViewModel("a1", repository, SavedStateHandle())
        dispatcher.scheduler.advanceUntilIdle()
        viewModel.onAction(EducationEditorAction.SchoolChanged("TUIT"))
        viewModel.onAction(EducationEditorAction.DegreeChanged("Bachelor"))
        viewModel.onAction(EducationEditorAction.Add)
        dispatcher.scheduler.advanceUntilIdle()
        assertEquals("TUIT", viewModel.state.value.school)
        assertEquals(ProfileEditorError.OFFLINE, viewModel.state.value.error)
        assertFalse(viewModel.state.value.isMutating)
    }

    @Test fun reversedExperienceDatesAreRejectedBeforeNetwork() = runTest(dispatcher) {
        val repository = TimelineFakeRepository()
        val viewModel = ExperienceEditorViewModel("a1", repository, SavedStateHandle())
        dispatcher.scheduler.advanceUntilIdle()
        viewModel.onAction(ExperienceEditorAction.TitleChanged("Engineer"))
        viewModel.onAction(ExperienceEditorAction.CompanyChanged("Tarmoqda"))
        viewModel.onAction(ExperienceEditorAction.StartDateChanged(2_000L))
        viewModel.onAction(ExperienceEditorAction.EndDateChanged(1_000L))
        viewModel.onAction(ExperienceEditorAction.Add)
        assertNull(repository.addedExperience)
        assertTrue(viewModel.state.value.dateRangeInvalid)
    }
}

private class TimelineFakeRepository(profile: CandidateProfile? = null) : ProfileRepository {
    private val snapshots = MutableStateFlow(ProfileSnapshot(profile))
    var addedExperience: Experience? = null
    var deletedExperienceIndex: Int? = null
    var addEducationResult: EmptyResult<ProfileMutationError> = Result.Success(Unit)
    override fun observe(accountId: String): Flow<ProfileSnapshot> = snapshots
    override suspend fun refresh(accountId: String): EmptyResult<DataError> = Result.Success(Unit)
    override suspend fun clear(accountId: String): EmptyResult<DataError.Local> = Result.Success(Unit)
    override suspend fun updateBasics(accountId: String, input: ProfileBasicsInput) = Result.Success(Unit)
    override suspend fun updateContact(accountId: String, contact: ProfileContact) = Result.Success(Unit)
    override suspend fun updateSkills(accountId: String, snapshot: SkillsSnapshot) = Result.Success(Unit)
    override suspend fun updateJobPreference(accountId: String, preference: JobPreference) = Result.Success(Unit)
    override suspend fun addExperience(accountId: String, experience: Experience): EmptyResult<ProfileMutationError> { addedExperience = experience; return Result.Success(Unit) }
    override suspend fun deleteExperience(accountId: String, oneBasedIndex: Int): EmptyResult<ProfileMutationError> { deletedExperienceIndex = oneBasedIndex; return Result.Success(Unit) }
    override suspend fun addEducation(accountId: String, education: Education): EmptyResult<ProfileMutationError> = addEducationResult
    override suspend fun deleteEducation(accountId: String, oneBasedIndex: Int) = Result.Success(Unit)
    override suspend fun uploadAvatar(accountId: String, bytes: ByteArray, fileName: String, mimeType: String) = Result.Success(Unit)
    override suspend fun removeAvatar(accountId: String, avatarUrl: String) = Result.Success(Unit)
}
