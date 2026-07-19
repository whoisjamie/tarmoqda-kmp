package uz.tarmoqda.feature.jobs.data

import kotlinx.coroutines.test.runTest
import uz.tarmoqda.core.common.*
import uz.tarmoqda.core.database.*
import uz.tarmoqda.core.model.PageData
import uz.tarmoqda.feature.jobs.domain.*
import kotlin.test.*

class OfflineJobsRepositoryTest {
    @Test fun offlineSearchReturnsStaleNormalizedCache() = runTest {
        val dao = FakeJobsDao(); val remote = FakeRemoteJobs(); var now = 1_000L
        val repository = OfflineJobsRepository(remote, dao, { now }, freshForMillis = 100)
        repository.search(JobFilters(query = " Kotlin "), 1, 20)
        remote.searchError = DataError.Network.OFFLINE; now = 2_000L
        val cached = assertIs<Result.Success<JobPage>>(repository.search(JobFilters(query = "kotlin"), 1, 20)).data
        assertTrue(cached.fromCache); assertTrue(cached.isStale); assertEquals("j1", cached.data.items.single().id)
    }
    @Test fun unauthorizedNeverFallsBackToCache() = runTest {
        val dao = FakeJobsDao(); val remote = FakeRemoteJobs(); val repository = OfflineJobsRepository(remote, dao, { 1_000L })
        repository.search(JobFilters(), 1, 20); remote.searchError = DataError.Network.UNAUTHORIZED
        assertIs<Result.Failure<*>>(repository.search(JobFilters(), 1, 20))
    }
    @Test fun offlineCompanySearchReturnsStaleNormalizedCache() = runTest {
        val dao = FakeJobsDao(); val remote = FakeRemoteJobs(); var now = 1_000L
        val repository = OfflineJobsRepository(remote, dao, { now }, freshForMillis = 100)
        repository.searchCompanies(CompanyFilters(query = " Acme "), 1, 20)
        remote.searchCompaniesError = DataError.Network.OFFLINE; now = 2_000L
        val cached = assertIs<Result.Success<CompanyPage>>(repository.searchCompanies(CompanyFilters(query = "acme"), 1, 20)).data
        assertTrue(cached.fromCache); assertTrue(cached.isStale); assertEquals("c1", cached.data.items.single().id)
    }
}
private class FakeRemoteJobs : JobDiscoveryRepository {
    var searchError: DataError.Network? = null
    var searchCompaniesError: DataError.Network? = null
    override suspend fun search(filters: JobFilters, page: Int, limit: Int): Result<JobPage, DataError.Network> = searchError?.let { Result.Failure(it) } ?: Result.Success(JobPage(PageData(listOf(Job("j1", "Engineer", null, null, null, null, null, null, null, null, null)), page, limit, 1, 1, false)))
    override suspend fun detail(jobId: String): Result<Job, DataError.Network> = Result.Failure(DataError.Network.NOT_FOUND)
    override suspend fun recommended(accountId: String, limit: Int) = Result.Failure(DataError.Network.NOT_FOUND)
    override suspend fun saved(accountId: String, page: Int, limit: Int) = Result.Failure(DataError.Network.NOT_FOUND)
    override suspend fun setSaved(accountId: String, jobId: String, saved: Boolean) = Result.Success(Unit)
    override suspend fun company(companyId: String, limit: Int) = Result.Failure(DataError.Network.NOT_FOUND)
    override suspend fun searchCompanies(filters: CompanyFilters, page: Int, limit: Int): Result<CompanyPage, DataError.Network> = searchCompaniesError?.let { Result.Failure(it) } ?: Result.Success(CompanyPage(PageData(listOf(Company("c1", "Acme")), page, limit, 1, 1, false)))
}
private class FakeJobsDao : CachedJobsDao {
    private val pages = mutableMapOf<Pair<String, Int>, CachedJobPageEntity>(); private val details = mutableMapOf<String, CachedJobDetailEntity>(); private val userPages = mutableMapOf<Triple<String, String, Int>, CachedUserJobPageEntity>(); private val companies = mutableMapOf<String, CachedCompanyEntity>(); private val companyPages = mutableMapOf<Pair<String, Int>, CachedCompanyPageEntity>()
    override suspend fun page(searchKey: String, page: Int) = pages[searchKey to page]
    override suspend fun upsertPage(entity: CachedJobPageEntity) { pages[entity.searchKey to entity.page] = entity }
    override suspend fun detail(jobId: String) = details[jobId]
    override suspend fun upsertDetail(entity: CachedJobDetailEntity) { details[entity.jobId] = entity }
    override suspend fun clearPages() { pages.clear() }
    override suspend fun clearDetails() { details.clear() }
    override suspend fun userPage(accountId: String, kind: String, page: Int) = userPages[Triple(accountId, kind, page)]
    override suspend fun upsertUserPage(entity: CachedUserJobPageEntity) { userPages[Triple(entity.accountId, entity.kind, entity.page)] = entity }
    override suspend fun clearUserPages(accountId: String) { userPages.keys.removeAll { it.first == accountId } }
    override suspend fun clearUserPages(accountId: String, kind: String) { userPages.keys.removeAll { it.first == accountId && it.second == kind } }
    override suspend fun clearAllUserPages() { userPages.clear() }
    override suspend fun company(companyId: String) = companies[companyId]
    override suspend fun upsertCompany(entity: CachedCompanyEntity) { companies[entity.companyId] = entity }
    override suspend fun companyPage(searchKey: String, page: Int) = companyPages[searchKey to page]
    override suspend fun upsertCompanyPage(entity: CachedCompanyPageEntity) { companyPages[entity.searchKey to entity.page] = entity }
    override suspend fun clearCompanyPages() { companyPages.clear() }
}
