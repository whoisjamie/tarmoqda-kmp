package uz.tarmoqda.feature.jobs.data

import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.json.Json
import uz.tarmoqda.core.common.DataError
import uz.tarmoqda.core.common.Result
import uz.tarmoqda.core.database.CachedJobDetailEntity
import uz.tarmoqda.core.database.CachedJobPageEntity
import uz.tarmoqda.core.database.CachedJobsDao
import uz.tarmoqda.core.database.CachedUserJobPageEntity
import uz.tarmoqda.core.database.CachedCompanyEntity
import uz.tarmoqda.core.database.CachedCompanyPageEntity
import uz.tarmoqda.core.model.PageData
import uz.tarmoqda.feature.jobs.domain.*

class OfflineJobsRepository(private val remote: JobDiscoveryRepository, private val dao: CachedJobsDao, private val now: () -> Long, private val json: Json = Json { ignoreUnknownKeys = true }, private val freshForMillis: Long = 1_800_000L) : JobDiscoveryRepository {
    override suspend fun search(filters: JobFilters, page: Int, limit: Int): Result<JobPage, DataError.Network> {
        val key = filters.key(limit)
        return when (val result = remote.search(filters, page, limit)) {
            is Result.Success -> { dao.upsertPage(CachedJobPageEntity(key, page, json.encodeToString(result.data.cached()), now())); result }
            is Result.Failure -> if (result.error.allowsCache()) cachedPage(key, page) ?: result else result
        }
    }
    override suspend fun detail(jobId: String): Result<Job, DataError.Network> = when (val result = remote.detail(jobId)) {
        is Result.Success -> { dao.upsertDetail(CachedJobDetailEntity(jobId, json.encodeToString(result.data.cached()), now())); result }
        is Result.Failure -> if (result.error.allowsCache()) dao.detail(jobId)?.let { runCatching { json.decodeFromString<CachedJob>(it.payload).domain() }.getOrNull()?.let { cached -> Result.Success(cached) } } ?: result else result
    }
    override suspend fun recommended(accountId: String, limit: Int): Result<JobPage, DataError.Network> = userPage(accountId, "recommended", 1) { remote.recommended(accountId, limit) }
    override suspend fun saved(accountId: String, page: Int, limit: Int): Result<JobPage, DataError.Network> = userPage(accountId, "saved", page) { remote.saved(accountId, page, limit) }
    override suspend fun setSaved(accountId: String, jobId: String, saved: Boolean): Result<Unit, DataError.Network> = when (val result = remote.setSaved(accountId, jobId, saved)) {
        is Result.Success -> { dao.clearUserPages(accountId, "saved"); result }
        is Result.Failure -> result
    }
    override suspend fun company(companyId: String, limit: Int): Result<CompanySnapshot, DataError.Network> = when (val result = remote.company(companyId, limit)) {
        is Result.Success -> { dao.upsertCompany(CachedCompanyEntity(companyId, json.encodeToString(result.data.cached()), now())); result }
        is Result.Failure -> if (result.error.allowsCache()) dao.company(companyId)?.let { entity -> runCatching { json.decodeFromString<CachedCompany>(entity.payload).domain() }.getOrNull()?.let { Result.Success(it.copy(fromCache = true, cachedAtEpochMillis = entity.updatedAtEpochMillis, isStale = now() - entity.updatedAtEpochMillis > freshForMillis)) } } ?: result else result
    }
    override suspend fun searchCompanies(filters: CompanyFilters, page: Int, limit: Int): Result<CompanyPage, DataError.Network> {
        val key = filters.key(limit)
        return when (val result = remote.searchCompanies(filters, page, limit)) {
            is Result.Success -> { dao.upsertCompanyPage(CachedCompanyPageEntity(key, page, json.encodeToString(result.data.cached()), now())); result }
            is Result.Failure -> if (result.error.allowsCache()) cachedCompanyPage(key, page) ?: result else result
        }
    }
    private suspend fun userPage(accountId: String, kind: String, page: Int, fetch: suspend () -> Result<JobPage, DataError.Network>): Result<JobPage, DataError.Network> {
        if (accountId.isBlank()) return Result.Failure(DataError.Network.UNAUTHORIZED)
        return when (val result = fetch()) {
            is Result.Success -> { dao.upsertUserPage(CachedUserJobPageEntity(accountId, kind, page, json.encodeToString(result.data.cached()), now())); result }
            is Result.Failure -> if (result.error.allowsCache()) dao.userPage(accountId, kind, page)?.let { entity -> runCatching { json.decodeFromString<CachedPage>(entity.payload) }.getOrNull()?.let { cached -> Result.Success(cached.domain(entity.updatedAtEpochMillis, now() - entity.updatedAtEpochMillis > freshForMillis)) } } ?: result else result
        }
    }
    private suspend fun cachedPage(key: String, page: Int): Result<JobPage, DataError.Network>? = dao.page(key, page)?.let { entity -> runCatching { json.decodeFromString<CachedPage>(entity.payload) }.getOrNull()?.let { cached -> Result.Success(JobPage(PageData(cached.jobs.map(CachedJob::domain), cached.page, cached.limit, cached.total, cached.pages, cached.hasMore), true, entity.updatedAtEpochMillis, now() - entity.updatedAtEpochMillis > freshForMillis)) } }
    private suspend fun cachedCompanyPage(key: String, page: Int): Result<CompanyPage, DataError.Network>? = dao.companyPage(key, page)?.let { entity -> runCatching { json.decodeFromString<CachedCompanyPage>(entity.payload) }.getOrNull()?.let { cached -> Result.Success(CompanyPage(PageData(cached.companies.map(CachedCompany::domainCompany), cached.page, cached.limit, cached.total, cached.pages, cached.hasMore), true, entity.updatedAtEpochMillis, now() - entity.updatedAtEpochMillis > freshForMillis)) } }
}
private fun DataError.Network.allowsCache() = this == DataError.Network.OFFLINE || this == DataError.Network.TIMEOUT || this == DataError.Network.SERVER
private fun JobFilters.key(limit: Int) = listOf(query.trim().lowercase(), type, workMode, experienceLevel, regionId, fieldId, salaryMinimum, salaryMaximum, limit).joinToString("|") { it?.toString().orEmpty() }
private fun CompanyFilters.key(limit: Int) = listOf(query.trim().lowercase(), industryId, regionId, sizeId, limit).joinToString("|") { it?.toString().orEmpty() }
@Serializable private data class CachedPage(val jobs: List<CachedJob>, val page: Int, val limit: Int, val total: Int, val pages: Int, val hasMore: Boolean)
@Serializable private data class CachedQuestion(val text: String, val required: Boolean, val type: String? = null)
@Serializable private data class CachedJob(val id: String, val title: String, val companyId: String? = null, val companyName: String? = null, val logo: String? = null, val verified: Boolean = false, val mode: String? = null, val type: String? = null, val level: String? = null, val salaryMin: Int? = null, val salaryMax: Int? = null, val salaryVisible: Boolean = true, val region: Int? = null, val field: Int? = null, val created: Long? = null, val expires: Long? = null, val description: String? = null, val requirements: String? = null, val benefits: String? = null, val address: String? = null, val questions: List<CachedQuestion> = emptyList())
@Serializable private data class CachedContact(val website: String? = null, val phone: String? = null, val telegram: String? = null, val instagram: String? = null)
@Serializable private data class CachedCompany(val id: String, val name: String, val logo: String? = null, val background: String? = null, val bio: String? = null, val industry: Int? = null, val employees: Int? = null, val address: String? = null, val taxId: String? = null, val verified: Boolean = false, val contact: CachedContact? = null, val jobs: List<CachedJob> = emptyList())
@Serializable private data class CachedCompanyPage(val companies: List<CachedCompany>, val page: Int, val limit: Int, val total: Int, val pages: Int, val hasMore: Boolean)
private fun JobPage.cached() = CachedPage(data.items.map(Job::cached), data.page, data.limit, data.total, data.pages, data.hasMore)
private fun Job.cached() = CachedJob(id, title, company?.id, company?.name, company?.logoUrl, company?.verified == true, workMode, type, experienceLevel, salary?.minimum, salary?.maximum, salary?.visible != false, regionId, fieldId, createdAt, expiresAt, description, requirements, benefits, address, questions.map { CachedQuestion(it.text, it.required, it.type) })
private fun CachedJob.domain() = Job(id, title, companyId?.let { JobCompany(it, companyName.orEmpty(), logo, verified) }, mode, type, level, Salary(salaryMin, salaryMax, salaryVisible), region, field, created, expires, description, requirements, benefits, address, questions.map { ScreeningQuestion(it.text, it.required, it.type) })
private fun CachedPage.domain(updatedAt: Long, stale: Boolean) = JobPage(PageData(jobs.map(CachedJob::domain), page, limit, total, pages, hasMore), true, updatedAt, stale)
private fun CompanySnapshot.cached() = CachedCompany(company.id, company.name, company.logoUrl, company.backgroundUrl, company.bio, company.industryId, company.employeeCount, company.address, company.taxId, company.verified, company.contact?.let { CachedContact(it.website, it.phone, it.telegram, it.instagram) }, jobs.map(Job::cached))
private fun CachedCompany.domain() = CompanySnapshot(domainCompany(), jobs.map(CachedJob::domain))
private fun Company.cached() = CachedCompany(id, name, logoUrl, backgroundUrl, bio, industryId, employeeCount, address, taxId, verified, contact?.let { CachedContact(it.website, it.phone, it.telegram, it.instagram) })
private fun CachedCompany.domainCompany() = Company(id, name, logo, background, bio, industry, employees, address, taxId, verified, contact?.let { CompanyContact(it.website, it.phone, it.telegram, it.instagram) })
private fun CompanyPage.cached() = CachedCompanyPage(data.items.map(Company::cached), data.page, data.limit, data.total, data.pages, data.hasMore)
