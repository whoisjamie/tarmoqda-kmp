package uz.tarmoqda.feature.applications.presentation

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import uz.tarmoqda.core.common.DataError
import uz.tarmoqda.core.common.Result
import uz.tarmoqda.core.model.PageData
import uz.tarmoqda.feature.applications.domain.Application
import uz.tarmoqda.feature.applications.domain.ApplicationPage
import uz.tarmoqda.feature.applications.domain.ApplicationStage
import uz.tarmoqda.feature.applications.domain.ApplicationsRepository
import uz.tarmoqda.feature.applications.domain.SubmitApplication
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * Pull-to-refresh and the first load look the same to the repository but must not look the same on
 * screen: `loading` swaps the list for skeletons, `refreshing` leaves the rows in place under the
 * pull indicator. These pin the difference.
 */
@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class ApplicationsViewModelRefreshTest {
    private val dispatcher = StandardTestDispatcher()

    @BeforeTest fun setUp() = Dispatchers.setMain(dispatcher)

    @AfterTest fun tearDown() = Dispatchers.resetMain()

    @Test fun `refresh over existing rows raises refreshing rather than loading`() = runTest(dispatcher) {
        val repository = FakeList(listOf(Application("a1", ApplicationStage.APPLIED, null, null)), delayMillis = 100)
        val viewModel = ApplicationsViewModel("u1", repository, openDetail = {})
        advanceUntilIdle()

        viewModel.refresh()
        dispatcher.scheduler.runCurrent()

        val inFlight = viewModel.state.value
        assertTrue(inFlight.refreshing)
        assertFalse(inFlight.loading)
        assertEquals(listOf("a1"), inFlight.items.map(Application::id))

        advanceUntilIdle()
        assertFalse(viewModel.state.value.refreshing)
    }

    @Test fun `refresh with nothing on screen falls back to the initial loading state`() = runTest(dispatcher) {
        val repository = FakeList(emptyList(), delayMillis = 100)
        val viewModel = ApplicationsViewModel("u1", repository, openDetail = {})
        advanceUntilIdle()

        viewModel.refresh()
        dispatcher.scheduler.runCurrent()

        assertTrue(viewModel.state.value.loading)
        assertFalse(viewModel.state.value.refreshing)
    }

    @Test fun `a failed refresh clears the indicator instead of spinning forever`() = runTest(dispatcher) {
        val repository = FakeList(listOf(Application("a1", ApplicationStage.APPLIED, null, null)))
        val viewModel = ApplicationsViewModel("u1", repository, openDetail = {})
        advanceUntilIdle()

        repository.fails = true
        viewModel.refresh()
        advanceUntilIdle()

        assertFalse(viewModel.state.value.refreshing)
        assertEquals(DataError.Network.SERVER, viewModel.state.value.error)
    }
}

private class FakeList(
    private val items: List<Application>,
    private val delayMillis: Long = 0,
) : ApplicationsRepository {
    var fails = false

    override suspend fun list(accountId: String, stage: ApplicationStage?, page: Int, limit: Int): Result<ApplicationPage, DataError.Network> {
        if (delayMillis > 0) delay(delayMillis)
        if (fails) return Result.Failure(DataError.Network.SERVER)
        return Result.Success(ApplicationPage(PageData(items, page, limit, items.size, 1, false)))
    }

    override suspend fun detail(accountId: String, applicationId: String): Result<Application, DataError.Network> =
        Result.Failure(DataError.Network.NOT_FOUND)

    override suspend fun submit(accountId: String, request: SubmitApplication): Result<Application?, DataError.Network> =
        Result.Failure(DataError.Network.UNKNOWN)

    override suspend fun withdraw(accountId: String, applicationId: String, currentStage: ApplicationStage): Result<Unit, DataError.Network> =
        Result.Success(Unit)
}
