package uz.tarmoqda.feature.profile.presentation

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
import uz.tarmoqda.feature.profile.domain.CandidateProfile
import uz.tarmoqda.feature.profile.domain.ProfileMutationError
import uz.tarmoqda.feature.profile.domain.ProfileRepository
import uz.tarmoqda.feature.profile.domain.ProfileSnapshot
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class ProfileOverviewViewModelTest {
    private val dispatcher = StandardTestDispatcher()
    @BeforeTest fun setUp() { Dispatchers.setMain(dispatcher) }
    @AfterTest fun tearDown() { Dispatchers.resetMain() }

    @Test
    fun cachedProfileAppearsWhenRefreshIsOffline() = runTest(dispatcher) {
        val repository = FakeProfileRepository(
            snapshot = ProfileSnapshot(CandidateProfile(id = "r1"), isOffline = true),
            refreshResult = Result.Failure(DataError.Network.OFFLINE),
        )
        val viewModel = ProfileOverviewViewModel("account-1", repository)
        dispatcher.scheduler.advanceUntilIdle()

        assertEquals("r1", viewModel.state.value.snapshot?.profile?.id)
        assertEquals(DataError.Network.OFFLINE, viewModel.state.value.refreshError)
        assertFalse(viewModel.state.value.isInitialLoading)
        assertEquals("account-1", repository.refreshedAccount)
    }

    @Test
    fun retryClearsPreviousErrorAfterSuccess() = runTest(dispatcher) {
        val repository = FakeProfileRepository(ProfileSnapshot(null), Result.Failure(DataError.Network.SERVER))
        val viewModel = ProfileOverviewViewModel("account-1", repository)
        dispatcher.scheduler.advanceUntilIdle()
        repository.refreshResult = Result.Success(Unit)

        viewModel.onAction(ProfileOverviewAction.Refresh)
        dispatcher.scheduler.advanceUntilIdle()

        assertEquals(null, viewModel.state.value.refreshError)
    }

    @Test
    fun removeAvatarSendsStoredUrlAndSurfacesFailures() = runTest(dispatcher) {
        val repository = FakeProfileRepository(
            snapshot = ProfileSnapshot(CandidateProfile(id = "r1", avatarUrl = "assets/avatar/a.png")),
            refreshResult = Result.Success(Unit),
        )
        val viewModel = ProfileOverviewViewModel("account-1", repository)
        dispatcher.scheduler.advanceUntilIdle()

        viewModel.onAction(ProfileOverviewAction.RemoveAvatar)
        dispatcher.scheduler.advanceUntilIdle()
        assertEquals("assets/avatar/a.png", repository.removedAvatarUrl)
        assertFalse(viewModel.state.value.isUploadingAvatar)
        assertEquals(null, viewModel.state.value.avatarError)

        repository.removeResult = Result.Failure(ProfileMutationError.Data(DataError.Network.OFFLINE))
        viewModel.onAction(ProfileOverviewAction.RemoveAvatar)
        dispatcher.scheduler.advanceUntilIdle()
        assertEquals(ProfileEditorError.OFFLINE, viewModel.state.value.avatarError)
    }

    @Test
    fun removeAvatarIsIgnoredWithoutAnAvatar() = runTest(dispatcher) {
        val repository = FakeProfileRepository(ProfileSnapshot(CandidateProfile(id = "r1")), Result.Success(Unit))
        val viewModel = ProfileOverviewViewModel("account-1", repository)
        dispatcher.scheduler.advanceUntilIdle()

        viewModel.onAction(ProfileOverviewAction.RemoveAvatar)
        dispatcher.scheduler.advanceUntilIdle()
        assertEquals(null, repository.removedAvatarUrl)
    }
}

private class FakeProfileRepository(
    snapshot: ProfileSnapshot,
    var refreshResult: EmptyResult<DataError>,
) : ProfileRepository {
    private val snapshots = MutableStateFlow(snapshot)
    var refreshedAccount: String? = null
    var removedAvatarUrl: String? = null
    var removeResult: EmptyResult<ProfileMutationError> = Result.Success(Unit)
    override fun observe(accountId: String): Flow<ProfileSnapshot> = snapshots
    override suspend fun refresh(accountId: String): EmptyResult<DataError> {
        refreshedAccount = accountId
        return refreshResult
    }
    override suspend fun clear(accountId: String): EmptyResult<DataError.Local> = Result.Success(Unit)
    override suspend fun updateBasics(accountId: String, input: uz.tarmoqda.feature.profile.domain.ProfileBasicsInput) = Result.Success(Unit)
    override suspend fun updateContact(accountId: String, contact: uz.tarmoqda.feature.profile.domain.ProfileContact) = Result.Success(Unit)
    override suspend fun updateSkills(accountId: String, snapshot: uz.tarmoqda.feature.profile.domain.SkillsSnapshot) = Result.Success(Unit)
    override suspend fun updateJobPreference(accountId: String, preference: uz.tarmoqda.feature.profile.domain.JobPreference) = Result.Success(Unit)
    override suspend fun addExperience(accountId: String, experience: uz.tarmoqda.feature.profile.domain.Experience) = Result.Success(Unit)
    override suspend fun deleteExperience(accountId: String, oneBasedIndex: Int) = Result.Success(Unit)
    override suspend fun addEducation(accountId: String, education: uz.tarmoqda.feature.profile.domain.Education) = Result.Success(Unit)
    override suspend fun deleteEducation(accountId: String, oneBasedIndex: Int) = Result.Success(Unit)
    override suspend fun uploadAvatar(accountId: String, bytes: ByteArray, fileName: String, mimeType: String) = Result.Success(Unit)
    override suspend fun removeAvatar(accountId: String, avatarUrl: String): EmptyResult<ProfileMutationError> { removedAvatarUrl = avatarUrl; return removeResult }
}
