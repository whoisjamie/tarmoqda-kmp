package uz.tarmoqda.feature.jobs.presentation

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.*
import uz.tarmoqda.core.common.DataError
import uz.tarmoqda.core.common.Result
import uz.tarmoqda.feature.jobs.domain.ModerationRepository
import uz.tarmoqda.feature.jobs.domain.ReportCategory
import uz.tarmoqda.feature.jobs.domain.ReportTarget
import kotlin.test.*

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class ReportViewModelTest {
    private val dispatcher = StandardTestDispatcher()
    @BeforeTest fun setup() = Dispatchers.setMain(dispatcher)
    @AfterTest fun teardown() = Dispatchers.resetMain()

    @Test fun `submit requires a category and reports the selected one`() = runTest(dispatcher) {
        val repository = FakeModeration()
        val viewModel = ReportViewModel(ReportTarget.JOB, "j1", repository)
        viewModel.onAction(ReportAction.Open)
        viewModel.onAction(ReportAction.Submit); dispatcher.scheduler.advanceUntilIdle()
        assertNull(repository.submitted) // no category selected yet
        viewModel.onAction(ReportAction.CategoryChanged(ReportCategory.SCAM))
        viewModel.onAction(ReportAction.ReasonChanged("Details"))
        viewModel.onAction(ReportAction.Submit); dispatcher.scheduler.advanceUntilIdle()
        assertEquals(Triple(ReportTarget.JOB, "j1", ReportCategory.SCAM), repository.submitted)
        assertTrue(viewModel.state.value.sent)
    }

    @Test fun `failure surfaces the error and dismiss resets everything`() = runTest(dispatcher) {
        val repository = FakeModeration(error = DataError.Network.RATE_LIMITED)
        val viewModel = ReportViewModel(ReportTarget.COMPANY, "c1", repository)
        viewModel.onAction(ReportAction.Open)
        viewModel.onAction(ReportAction.CategoryChanged(ReportCategory.OTHER))
        viewModel.onAction(ReportAction.Submit); dispatcher.scheduler.advanceUntilIdle()
        assertEquals(DataError.Network.RATE_LIMITED, viewModel.state.value.error)
        assertFalse(viewModel.state.value.sent)
        viewModel.onAction(ReportAction.Dismiss)
        assertEquals(ReportState(), viewModel.state.value)
    }
}

private class FakeModeration(private val error: DataError.Network? = null) : ModerationRepository {
    var submitted: Triple<ReportTarget, String, ReportCategory>? = null
    override suspend fun report(target: ReportTarget, targetId: String, category: ReportCategory, reason: String?): Result<Unit, DataError.Network> {
        error?.let { return Result.Failure(it) }
        submitted = Triple(target, targetId, category)
        return Result.Success(Unit)
    }
}
