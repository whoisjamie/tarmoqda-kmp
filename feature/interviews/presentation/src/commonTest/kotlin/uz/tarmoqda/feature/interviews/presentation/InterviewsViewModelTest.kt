package uz.tarmoqda.feature.interviews.presentation

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.*
import uz.tarmoqda.core.common.*
import uz.tarmoqda.feature.interviews.domain.*
import kotlin.test.*

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class InterviewsViewModelTest {
    @Test fun `load propagates items and cache metadata`() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler)); try {
            val repository = FakeInterviews(Result.Success(InterviewSnapshot(listOf(interview("i1")), fromCache = true, cachedAtEpochMillis = 1L, isStale = true)))
            val viewModel = InterviewsViewModel("u1", repository); advanceUntilIdle()
            val state = viewModel.state.value
            assertEquals(listOf("i1"), state.items.map { it.id })
            assertFalse(state.loading); assertTrue(state.offline); assertTrue(state.stale); assertNull(state.error)
        } finally { Dispatchers.resetMain() }
    }

    @Test fun `failure surfaces error and retry recovers`() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler)); try {
            val repository = FakeInterviews(Result.Failure(DataError.Network.OFFLINE))
            val viewModel = InterviewsViewModel("u1", repository); advanceUntilIdle()
            assertEquals(DataError.Network.OFFLINE, viewModel.state.value.error)
            assertFalse(viewModel.state.value.loading); assertTrue(viewModel.state.value.items.isEmpty())

            repository.result = Result.Success(InterviewSnapshot(listOf(interview("i1"), interview("i2"))))
            viewModel.load(); advanceUntilIdle()
            val state = viewModel.state.value
            assertNull(state.error); assertEquals(listOf("i1", "i2"), state.items.map { it.id })
            assertFalse(state.offline); assertFalse(state.stale)
        } finally { Dispatchers.resetMain() }
    }

    @Test fun `retry shows loading and clears previous error while request is in flight`() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler)); try {
            val repository = FakeInterviews(Result.Failure(DataError.Network.SERVER))
            val viewModel = InterviewsViewModel("u1", repository); advanceUntilIdle()
            assertEquals(DataError.Network.SERVER, viewModel.state.value.error)

            repository.gate = kotlinx.coroutines.CompletableDeferred()
            viewModel.load(); runCurrent()
            assertTrue(viewModel.state.value.loading); assertNull(viewModel.state.value.error)

            repository.result = Result.Success(InterviewSnapshot(emptyList()))
            repository.gate?.complete(Unit); advanceUntilIdle()
            assertFalse(viewModel.state.value.loading)
        } finally { Dispatchers.resetMain() }
    }
}

private class FakeInterviews(var result: Result<InterviewSnapshot, DataError.Network>) : InterviewsRepository {
    var gate: kotlinx.coroutines.CompletableDeferred<Unit>? = null
    override suspend fun mine(accountId: String): Result<InterviewSnapshot, DataError.Network> {
        gate?.await()
        return result
    }
}

private fun interview(id: String) = Interview(
    id = id, title = "Interview", type = InterviewType.VIDEO, status = InterviewStatus.SCHEDULED,
    scheduledAtEpochMillis = 1_000L, durationMinutes = 30, location = "https://meet.example.com/x",
    interviewer = null, postTitle = null, company = null,
)
