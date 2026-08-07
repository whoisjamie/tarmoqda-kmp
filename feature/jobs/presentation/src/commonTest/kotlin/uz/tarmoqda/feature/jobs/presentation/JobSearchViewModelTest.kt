package uz.tarmoqda.feature.jobs.presentation

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.*
import uz.tarmoqda.core.common.*
import uz.tarmoqda.core.model.PageData
import uz.tarmoqda.feature.jobs.domain.*
import kotlin.test.*

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class JobSearchViewModelTest {
    private val dispatcher = StandardTestDispatcher()
    @BeforeTest fun setup() = Dispatchers.setMain(dispatcher)
    @AfterTest fun teardown() = Dispatchers.resetMain()

    @Test fun latestDebouncedQueryWins() = runTest(dispatcher) {
        val repository = FakeJobsRepository()
        val viewModel = JobSearchViewModel(repository)
        viewModel.onAction(JobSearchAction.QueryChanged("Kot"))
        viewModel.onAction(JobSearchAction.QueryChanged("Kotlin"))
        dispatcher.scheduler.advanceTimeBy(351); dispatcher.scheduler.runCurrent()
        assertEquals("Kotlin", repository.lastFilters?.query)
    }

    @Test fun chipFiltersSearchImmediatelyWhileSalaryTypingIsDebounced() = runTest(dispatcher) {
        val repository = FakeJobsRepository()
        val viewModel = JobSearchViewModel(repository); dispatcher.scheduler.advanceUntilIdle()
        viewModel.onAction(JobSearchAction.FiltersChanged(JobFilters(experienceLevel = "senior")))
        dispatcher.scheduler.runCurrent()
        assertEquals("senior", repository.lastFilters?.experienceLevel) // no delay for chip taps

        viewModel.onAction(JobSearchAction.FiltersChanged(JobFilters(experienceLevel = "senior", salaryMinimum = 5), debounce = true))
        viewModel.onAction(JobSearchAction.FiltersChanged(JobFilters(experienceLevel = "senior", salaryMinimum = 500), debounce = true))
        dispatcher.scheduler.runCurrent()
        assertEquals(null, repository.lastFilters?.salaryMinimum) // still inside the debounce window
        dispatcher.scheduler.advanceTimeBy(351); dispatcher.scheduler.runCurrent()
        assertEquals(500, repository.lastFilters?.salaryMinimum) // only the last typed value searched
    }

    @Test fun refreshKeepsExistingRowsVisibleWhileReloading() = runTest(dispatcher) {
        val repository = FakeJobsRepository(searchDelayMillis = 100)
        repository.pages[1] = listOf(Job("1", "One", null, null, null, null, null, null, null, null, null))
        val viewModel = JobSearchViewModel(repository); dispatcher.scheduler.advanceUntilIdle()

        viewModel.onAction(JobSearchAction.Refresh); dispatcher.scheduler.runCurrent()
        // isLoading is what collapses the list into skeletons; a pull must not raise it.
        assertTrue(viewModel.state.value.isRefreshing)
        assertFalse(viewModel.state.value.isLoading)
        assertEquals(listOf("1"), viewModel.state.value.jobs.map { it.id })

        dispatcher.scheduler.advanceUntilIdle()
        assertFalse(viewModel.state.value.isRefreshing)
    }

    @Test fun refreshOnAnEmptyListFallsBackToTheInitialLoadingState() = runTest(dispatcher) {
        val repository = FakeJobsRepository(searchDelayMillis = 100)
        val viewModel = JobSearchViewModel(repository); dispatcher.scheduler.advanceUntilIdle()

        viewModel.onAction(JobSearchAction.Refresh); dispatcher.scheduler.runCurrent()
        // Nothing on screen to preserve, so the skeletons are the right feedback.
        assertTrue(viewModel.state.value.isLoading)
        assertFalse(viewModel.state.value.isRefreshing)
    }

    @Test fun paginationDeduplicatesStableIds() = runTest(dispatcher) {
        val repository = FakeJobsRepository()
        repository.pages[1] = listOf(Job("1", "One", null, null, null, null, null, null, null, null, null))
        repository.pages[2] = listOf(Job("1", "One", null, null, null, null, null, null, null, null, null), Job("2", "Two", null, null, null, null, null, null, null, null, null))
        val viewModel = JobSearchViewModel(repository); dispatcher.scheduler.advanceUntilIdle()
        viewModel.onAction(JobSearchAction.LoadMore); dispatcher.scheduler.advanceUntilIdle()
        assertEquals(listOf("1", "2"), viewModel.state.value.jobs.map { it.id })
    }
}
/** [searchDelayMillis] lets a test observe the in-flight state instead of only the settled one. */
private class FakeJobsRepository(private val searchDelayMillis: Long = 0) : JobsRepository {
    val pages = mutableMapOf<Int, List<Job>>(); var lastFilters: JobFilters? = null
    override suspend fun search(filters: JobFilters, page: Int, limit: Int): Result<JobPage, DataError.Network> { lastFilters = filters; if (searchDelayMillis > 0) kotlinx.coroutines.delay(searchDelayMillis); val items = pages[page].orEmpty(); return Result.Success(JobPage(PageData(items, page, limit, pages.values.flatten().distinctBy { it.id }.size, 2, page < 2))) }
    override suspend fun detail(jobId: String): Result<Job, DataError.Network> = Result.Failure(DataError.Network.NOT_FOUND)
}
