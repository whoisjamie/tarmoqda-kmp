package uz.tarmoqda.feature.jobs.domain

import uz.tarmoqda.core.common.DataError
import uz.tarmoqda.core.common.Result
import uz.tarmoqda.core.model.PageData

data class JobCompany(val id: String, val name: String, val logoUrl: String? = null, val verified: Boolean = false)
data class Salary(val minimum: Int? = null, val maximum: Int? = null, val visible: Boolean = true)
data class ScreeningQuestion(val text: String, val required: Boolean, val type: String?)
data class Job(
    val id: String, val title: String, val company: JobCompany?, val workMode: String?, val type: String?,
    val experienceLevel: String?, val salary: Salary?, val regionId: Int?, val fieldId: Int?,
    val createdAt: Long?, val expiresAt: Long?, val description: String? = null,
    val requirements: String? = null, val benefits: String? = null, val address: String? = null,
    val questions: List<ScreeningQuestion> = emptyList(),
)
data class JobFilters(
    val query: String = "", val type: String? = null, val workMode: String? = null,
    val experienceLevel: String? = null, val regionId: Int? = null, val fieldId: Int? = null,
    val salaryMinimum: Int? = null, val salaryMaximum: Int? = null,
) { val activeCount get() = listOf(type, workMode, experienceLevel, regionId, fieldId, salaryMinimum, salaryMaximum).count { it != null } }

interface JobsRepository {
    suspend fun search(filters: JobFilters, page: Int, limit: Int): Result<JobPage, DataError.Network>
    suspend fun detail(jobId: String): Result<Job, DataError.Network>
}
data class JobPage(val data: PageData<Job>, val fromCache: Boolean = false, val cachedAtEpochMillis: Long? = null, val isStale: Boolean = false)

data class CompanyContact(val website: String? = null, val phone: String? = null, val telegram: String? = null, val instagram: String? = null)
data class Company(
    val id: String, val name: String, val logoUrl: String? = null, val backgroundUrl: String? = null,
    val bio: String? = null, val industryId: Int? = null, val employeeCount: Int? = null,
    val address: String? = null, val taxId: String? = null, val verified: Boolean = false,
    val contact: CompanyContact? = null,
)
data class CompanySnapshot(val company: Company, val jobs: List<Job>, val fromCache: Boolean = false, val cachedAtEpochMillis: Long? = null, val isStale: Boolean = false)

interface JobDiscoveryRepository : JobsRepository {
    suspend fun recommended(accountId: String, limit: Int = 10): Result<JobPage, DataError.Network>
    suspend fun saved(accountId: String, page: Int, limit: Int): Result<JobPage, DataError.Network>
    suspend fun setSaved(accountId: String, jobId: String, saved: Boolean): Result<Unit, DataError.Network>
    suspend fun company(companyId: String, limit: Int = 20): Result<CompanySnapshot, DataError.Network>
}
