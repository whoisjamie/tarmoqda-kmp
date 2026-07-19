package uz.tarmoqda.feature.applications.presentation

import androidx.lifecycle.SavedStateHandle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.*
import uz.tarmoqda.core.common.*
import uz.tarmoqda.feature.applications.domain.*
import kotlin.test.*

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class ApplyViewModelTest {
    @Test fun requiredAnswerBlocksNetworkAndDraftSurvives() = runTest { Dispatchers.setMain(StandardTestDispatcher(testScheduler)); try { val repo = FakeApplications(); val vm = ApplyViewModel("u1", "j1", true, listOf(ApplyQuestion("Why?", true)), repo, SavedStateHandle()); vm.submit(); assertEquals(0, repo.submits); vm.answer("Why?", "Because"); vm.submit(); advanceUntilIdle(); assertEquals(1, repo.submits); assertTrue(vm.state.value.submitted) } finally { Dispatchers.resetMain() } }
    @Test fun answersSurviveProcessDeath() = runTest { Dispatchers.setMain(StandardTestDispatcher(testScheduler)); try {
        val handle = SavedStateHandle(); val repo = FakeApplications()
        val first = ApplyViewModel("u1", "j1", true, listOf(ApplyQuestion("Why?", true), ApplyQuestion("When?", false)), repo, handle)
        first.answer("Why?", "Because"); first.answer("When?", "Now")
        val restored = ApplyViewModel("u1", "j1", true, listOf(ApplyQuestion("Why?", true), ApplyQuestion("When?", false)), repo, handle)
        assertEquals("Because", restored.state.value.answers["Why?"]) // survives a fresh ViewModel on the same handle
        assertEquals("Now", restored.state.value.answers["When?"])
        restored.submit(); advanceUntilIdle(); assertEquals(1, repo.submits)
    } finally { Dispatchers.resetMain() } }
    @Test fun conflictDoesNotClaimSuccess() = runTest { Dispatchers.setMain(StandardTestDispatcher(testScheduler)); try { val repo = FakeApplications(DataError.Network.CONFLICT); val vm = ApplyViewModel("u1", "j1", true, emptyList(), repo, SavedStateHandle()); vm.submit(); advanceUntilIdle(); assertFalse(vm.state.value.submitted); assertEquals(DataError.Network.CONFLICT, vm.state.value.error) } finally { Dispatchers.resetMain() } }
}
private class FakeApplications(private val submitError: DataError.Network? = null) : ApplicationsRepository { var submits = 0; override suspend fun list(accountId: String, stage: ApplicationStage?, page: Int, limit: Int) = Result.Failure(DataError.Network.NOT_FOUND); override suspend fun detail(accountId: String, applicationId: String) = Result.Failure(DataError.Network.NOT_FOUND); override suspend fun submit(accountId: String, request: SubmitApplication): Result<Application?, DataError.Network> { submits++; return submitError?.let { Result.Failure(it) } ?: Result.Success(Application("a1", ApplicationStage.APPLIED, null, null)) }; override suspend fun withdraw(accountId: String, applicationId: String, currentStage: ApplicationStage) = Result.Success(Unit) }
