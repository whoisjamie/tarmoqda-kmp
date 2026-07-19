package uz.tarmoqda.feature.profile.presentation

import androidx.lifecycle.SavedStateHandle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import uz.tarmoqda.core.common.DataError
import uz.tarmoqda.core.common.EmptyResult
import uz.tarmoqda.core.common.Result
import uz.tarmoqda.feature.profile.domain.*
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class ProfileEditorsViewModelTest {
    private val dispatcher = StandardTestDispatcher()
    @BeforeTest fun setUp() = Dispatchers.setMain(dispatcher)
    @AfterTest fun tearDown() = Dispatchers.resetMain()

    @Test
    fun basicsLoadsCacheButDoesNotOverwriteUserInput() = runTest(dispatcher) {
        val repository = EditorFakeRepository(CandidateProfile("resume-1", firstName = "Ali", headline = "Engineer"))
        val viewModel = BasicsEditorViewModel("account-1", repository, SavedStateHandle())
        dispatcher.scheduler.advanceUntilIdle()
        viewModel.onAction(BasicsEditorAction.FirstNameChanged("Alisher"))
        repository.snapshots.value = ProfileSnapshot(CandidateProfile("resume-1", firstName = "Server", headline = "Engineer"))
        dispatcher.scheduler.advanceUntilIdle()

        assertEquals("Alisher", viewModel.state.value.firstName)
        assertTrue(viewModel.state.value.hasUserEdits)
    }

    @Test
    fun basicsDraftSurvivesProcessDeathAndWinsOverSnapshot() = runTest(dispatcher) {
        val handle = SavedStateHandle()
        val repository = EditorFakeRepository(CandidateProfile("resume-1", firstName = "Ali", headline = "Engineer"))
        val first = BasicsEditorViewModel("account-1", repository, handle)
        dispatcher.scheduler.advanceUntilIdle()
        first.onAction(BasicsEditorAction.FirstNameChanged("Alisher"))
        first.onAction(BasicsEditorAction.SummaryChanged("Draft summary"))

        // Simulate process death: a fresh ViewModel over the same SavedStateHandle.
        val restored = BasicsEditorViewModel("account-1", repository, handle)
        dispatcher.scheduler.advanceUntilIdle()

        assertEquals("Alisher", restored.state.value.firstName)
        assertEquals("Draft summary", restored.state.value.summary)
        assertEquals("resume-1", restored.state.value.resumeId) // needed for save validation
        assertTrue(restored.state.value.hasUserEdits) // snapshot must not clobber the draft

        restored.onAction(BasicsEditorAction.HeadlineChanged("Engineer"))
        restored.onAction(BasicsEditorAction.Save)
        dispatcher.scheduler.advanceUntilIdle()

        // A successful save consumes the draft: the next ViewModel starts clean.
        val afterSave = BasicsEditorViewModel("account-1", repository, handle)
        dispatcher.scheduler.advanceUntilIdle()
        assertFalse(afterSave.state.value.hasUserEdits)
        assertEquals("Ali", afterSave.state.value.firstName) // snapshot values again
    }

    @Test
    fun basicsValidationPreservesValuesAndSkipsRequest() = runTest(dispatcher) {
        val repository = EditorFakeRepository(CandidateProfile("resume-1", firstName = "", headline = ""))
        val viewModel = BasicsEditorViewModel("account-1", repository, SavedStateHandle())
        dispatcher.scheduler.advanceUntilIdle()
        viewModel.onAction(BasicsEditorAction.LastNameChanged("Karimov"))
        viewModel.onAction(BasicsEditorAction.Save)
        dispatcher.scheduler.advanceUntilIdle()

        assertNull(repository.basicsInput)
        assertEquals("Karimov", viewModel.state.value.lastName)
        assertTrue(ProfileField.FIRST_NAME in viewModel.state.value.invalidFields)
        assertTrue(ProfileField.HEADLINE in viewModel.state.value.invalidFields)
    }

    @Test
    fun offlineSavePreservesContactAndMapsSafeError() = runTest(dispatcher) {
        val repository = EditorFakeRepository(CandidateProfile("resume-1"))
        repository.contactResult = Result.Failure(ProfileMutationError.Data(DataError.Network.OFFLINE))
        val viewModel = ContactEditorViewModel("account-1", repository, SavedStateHandle())
        dispatcher.scheduler.advanceUntilIdle()
        viewModel.onAction(ContactEditorAction.TelegramChanged("@candidate"))
        viewModel.onAction(ContactEditorAction.Save)
        dispatcher.scheduler.advanceUntilIdle()

        assertEquals("@candidate", viewModel.state.value.telegram)
        assertEquals(ProfileEditorError.OFFLINE, viewModel.state.value.error)
        assertFalse(viewModel.state.value.isSaving)
        assertEquals("account-1", repository.mutatedAccount)
    }

    @Test
    fun editedBasicsRequiresConfirmationBeforeBack() = runTest(dispatcher) {
        val repository = EditorFakeRepository(CandidateProfile("resume-1", firstName = "Ali", headline = "Engineer"))
        val viewModel = BasicsEditorViewModel("account-1", repository, SavedStateHandle())
        dispatcher.scheduler.advanceUntilIdle()
        viewModel.onAction(BasicsEditorAction.FirstNameChanged("Alisher"))
        viewModel.onAction(BasicsEditorAction.Back)

        assertTrue(viewModel.state.value.showDiscardDialog)
        assertEquals("Alisher", viewModel.state.value.firstName)
    }

    @Test
    fun skillsSaveAlwaysPreservesAllThreeCollections() = runTest(dispatcher) {
        val repository = EditorFakeRepository(CandidateProfile("resume-1", skills = listOf("Kotlin"), languages = listOf("Uzbek"), interests = listOf("AI")))
        val viewModel = SkillsEditorViewModel("account-1", repository, SavedStateHandle())
        dispatcher.scheduler.advanceUntilIdle()
        viewModel.onAction(SkillsEditorAction.InputChanged(" Compose "))
        viewModel.onAction(SkillsEditorAction.Add)
        viewModel.onAction(SkillsEditorAction.Save)
        dispatcher.scheduler.advanceUntilIdle()

        assertEquals(listOf("Kotlin", "Compose"), repository.skillsSnapshot?.skills)
        assertEquals(listOf("Uzbek"), repository.skillsSnapshot?.languages)
        assertEquals(listOf("AI"), repository.skillsSnapshot?.interests)
    }

    @Test
    fun skillsDeduplicateIgnoringCase() = runTest(dispatcher) {
        val repository = EditorFakeRepository(CandidateProfile("resume-1", skills = listOf("Kotlin")))
        val viewModel = SkillsEditorViewModel("account-1", repository, SavedStateHandle())
        dispatcher.scheduler.advanceUntilIdle()
        viewModel.onAction(SkillsEditorAction.InputChanged("kotlin"))
        viewModel.onAction(SkillsEditorAction.Add)

        assertEquals(listOf("Kotlin"), viewModel.state.value.skills)
    }

    @Test
    fun saveCommitsPendingTextWithoutDroppingOtherGroups() = runTest(dispatcher) {
        val repository = EditorFakeRepository(CandidateProfile("resume-1", languages = listOf("Uzbek"), interests = listOf("AI")))
        val viewModel = SkillsEditorViewModel("account-1", repository, SavedStateHandle())
        dispatcher.scheduler.advanceUntilIdle()
        viewModel.onAction(SkillsEditorAction.InputChanged("Kotlin"))
        viewModel.onAction(SkillsEditorAction.Save)
        dispatcher.scheduler.advanceUntilIdle()

        assertEquals(SkillsSnapshot(listOf("Kotlin"), listOf("Uzbek"), listOf("AI")), repository.skillsSnapshot)
    }

    @Test
    fun jobPreferencePreservesUnexposedFieldAndRegionIds() = runTest(dispatcher) {
        val repository = EditorFakeRepository(CandidateProfile("resume-1", jobPreference = JobPreference(1, listOf(7, 8), listOf(3), 1_000_000, 3_000_000, false)))
        val viewModel = JobPreferenceEditorViewModel("account-1", repository, SavedStateHandle())
        dispatcher.scheduler.advanceUntilIdle()
        viewModel.onAction(JobPreferenceEditorAction.RemoteChanged(true))
        viewModel.onAction(JobPreferenceEditorAction.Save)
        dispatcher.scheduler.advanceUntilIdle()
        assertEquals(listOf(7, 8), repository.jobPreference?.fieldIds)
        assertEquals(listOf(3), repository.jobPreference?.regionIds)
        assertEquals(repository.jobPreference?.remote, true)
    }

    @Test
    fun invertedSalaryRangeIsRejectedBeforeNetwork() = runTest(dispatcher) {
        val repository = EditorFakeRepository(CandidateProfile("resume-1"))
        val viewModel = JobPreferenceEditorViewModel("account-1", repository, SavedStateHandle())
        dispatcher.scheduler.advanceUntilIdle()
        viewModel.onAction(JobPreferenceEditorAction.MinimumSalaryChanged("500"))
        viewModel.onAction(JobPreferenceEditorAction.MaximumSalaryChanged("100"))
        viewModel.onAction(JobPreferenceEditorAction.Save)
        assertNull(repository.jobPreference)
        assertTrue(viewModel.state.value.salaryRangeInvalid)
    }
}

private class EditorFakeRepository(profile: CandidateProfile?) : ProfileRepository {
    val snapshots = MutableStateFlow(ProfileSnapshot(profile))
    var basicsInput: ProfileBasicsInput? = null
    var skillsSnapshot: SkillsSnapshot? = null
    var jobPreference: JobPreference? = null
    var mutatedAccount: String? = null
    var basicsResult: EmptyResult<ProfileMutationError> = Result.Success(Unit)
    var contactResult: EmptyResult<ProfileMutationError> = Result.Success(Unit)
    override fun observe(accountId: String): Flow<ProfileSnapshot> = snapshots
    override suspend fun refresh(accountId: String): EmptyResult<DataError> = Result.Success(Unit)
    override suspend fun clear(accountId: String): EmptyResult<DataError.Local> = Result.Success(Unit)
    override suspend fun updateBasics(accountId: String, input: ProfileBasicsInput): EmptyResult<ProfileMutationError> { mutatedAccount = accountId; basicsInput = input; return basicsResult }
    override suspend fun updateContact(accountId: String, contact: ProfileContact): EmptyResult<ProfileMutationError> { mutatedAccount = accountId; return contactResult }
    override suspend fun updateSkills(accountId: String, snapshot: SkillsSnapshot): EmptyResult<ProfileMutationError> { mutatedAccount = accountId; skillsSnapshot = snapshot; return Result.Success(Unit) }
    override suspend fun updateJobPreference(accountId: String, preference: JobPreference): EmptyResult<ProfileMutationError> { jobPreference = preference; return Result.Success(Unit) }
    override suspend fun addExperience(accountId: String, experience: Experience) = Result.Success(Unit)
    override suspend fun deleteExperience(accountId: String, oneBasedIndex: Int) = Result.Success(Unit)
    override suspend fun addEducation(accountId: String, education: Education) = Result.Success(Unit)
    override suspend fun deleteEducation(accountId: String, oneBasedIndex: Int) = Result.Success(Unit)
    override suspend fun uploadAvatar(accountId: String, bytes: ByteArray, fileName: String, mimeType: String) = Result.Success(Unit)
    override suspend fun removeAvatar(accountId: String, avatarUrl: String) = Result.Success(Unit)
}
