package uz.tarmoqda.feature.jobs.presentation

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.*
import uz.tarmoqda.core.common.*
import uz.tarmoqda.core.model.PageData
import uz.tarmoqda.feature.jobs.domain.*
import kotlin.test.*

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class CompanySearchViewModelTest {
    private val dispatcher = StandardTestDispatcher()
    @BeforeTest fun setup() = Dispatchers.setMain(dispatcher)
    @AfterTest fun teardown() = Dispatchers.resetMain()

    @Test fun latestDebouncedQueryWins() = runTest(dispatcher) {
        val repository = FakeDiscoveryRepository()
        val viewModel = CompanySearchViewModel(repository) {}
        viewModel.onAction(CompanySearchAction.QueryChanged("Ac"))
        viewModel.onAction(CompanySearchAction.QueryChanged("Acme"))
        dispatcher.scheduler.advanceTimeBy(351); dispatcher.scheduler.runCurrent()
        assertEquals("Acme", repository.lastQuery)
    }

    @Test fun paginationDeduplicatesStableIds() = runTest(dispatcher) {
        val repository = FakeDiscoveryRepository()
        repository.pages[1] = listOf(Company("1", "One"))
        repository.pages[2] = listOf(Company("1", "One"), Company("2", "Two"))
        val viewModel = CompanySearchViewModel(repository) {}; dispatcher.scheduler.advanceUntilIdle()
        viewModel.onAction(CompanySearchAction.LoadMore); dispatcher.scheduler.advanceUntilIdle()
        assertEquals(listOf("1", "2"), viewModel.state.value.companies.map { it.id })
    }

    @Test fun openCompanyDelegatesToCallback() = runTest(dispatcher) {
        val repository = FakeDiscoveryRepository()
        var opened: String? = null
        val viewModel = CompanySearchViewModel(repository) { opened = it }
        viewModel.onAction(CompanySearchAction.OpenCompany("c1"))
        assertEquals("c1", opened)
    }
}

private class FakeDiscoveryRepository : JobDiscoveryRepository {
    val pages = mutableMapOf<Int, List<Company>>()
    var lastQuery: String? = null
    override suspend fun search(filters: JobFilters, page: Int, limit: Int): Result<JobPage, DataError.Network> = Result.Failure(DataError.Network.NOT_FOUND)
    override suspend fun detail(jobId: String): Result<Job, DataError.Network> = Result.Failure(DataError.Network.NOT_FOUND)
    override suspend fun recommended(accountId: String, limit: Int): Result<JobPage, DataError.Network> = Result.Failure(DataError.Network.NOT_FOUND)
    override suspend fun saved(accountId: String, page: Int, limit: Int): Result<JobPage, DataError.Network> = Result.Failure(DataError.Network.NOT_FOUND)
    override suspend fun setSaved(accountId: String, jobId: String, saved: Boolean) = Result.Success(Unit)
    override suspend fun company(companyId: String, limit: Int): Result<CompanySnapshot, DataError.Network> = Result.Failure(DataError.Network.NOT_FOUND)
    override suspend fun searchCompanies(filters: CompanyFilters, page: Int, limit: Int): Result<CompanyPage, DataError.Network> {
        lastQuery = filters.query
        val items = pages[page].orEmpty()
        return Result.Success(CompanyPage(PageData(items, page, limit, pages.values.flatten().distinctBy { it.id }.size, 2, page < 2)))
    }
}
