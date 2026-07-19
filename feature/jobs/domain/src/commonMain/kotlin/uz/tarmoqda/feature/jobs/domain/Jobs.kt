package uz.tarmoqda.feature.jobs.domain

import uz.tarmoqda.core.common.DataError
import uz.tarmoqda.core.common.Result
import uz.tarmoqda.core.model.PageData

/**
 * Lightweight company summary embedded within a [Job] listing.
 *
 * Contains only the subset of company data needed for job cards and search results.
 * Full company details are available via [JobDiscoveryRepository.company].
 */
data class JobCompany(val id: String, val name: String, val logoUrl: String? = null, val verified: Boolean = false)

/**
 * Salary range for a job posting.
 *
 * @property minimum Lower bound in UZS, `null` when undisclosed.
 * @property maximum Upper bound in UZS, `null` when undisclosed.
 * @property visible Whether the employer chose to display salary publicly.
 */
data class Salary(val minimum: Int? = null, val maximum: Int? = null, val visible: Boolean = true)

/**
 * An employer-defined screening question attached to a job posting.
 *
 * @property text The question prompt shown to the candidate.
 * @property required Whether the candidate must answer before applying.
 * @property type Backend-provided question type hint (e.g. "text", "choice"); `null` for free-form.
 */
data class ScreeningQuestion(val text: String, val required: Boolean, val type: String?)

/**
 * Core domain model representing a job posting.
 *
 * Mapped from remote DTOs at the data layer boundary. Used across presentation
 * and domain layers — never serialized directly for cache; the data layer maintains
 * its own [Serializable] cache models.
 *
 * @property id Stable backend identifier (MongoDB ObjectId string).
 * @property title Human-readable job title.
 * @property company Embedded company summary, `null` if the backend omitted it.
 * @property workMode Location/mode string (e.g. "remote", "office").
 * @property type Employment type string (e.g. "fulltime", "parttime").
 * @property experienceLevel Required seniority (e.g. "junior", "senior").
 * @property regionId Backend region enum ID for filtering.
 * @property fieldId Backend industry/field enum ID for filtering.
 * @property createdAt Unix epoch millis when the job was posted.
 * @property expiresAt Unix epoch millis when the posting expires.
 * @property questions Employer screening questions; empty when the job has none.
 */
data class Job(
    val id: String, val title: String, val company: JobCompany?, val workMode: String?, val type: String?,
    val experienceLevel: String?, val salary: Salary?, val regionId: Int?, val fieldId: Int?,
    val createdAt: Long?, val expiresAt: Long?, val description: String? = null,
    val requirements: String? = null, val benefits: String? = null, val address: String? = null,
    val questions: List<ScreeningQuestion> = emptyList(),
)

/**
 * Filter criteria for job search.
 *
 * All fields default to "no filter". [activeCount] tracks how many optional
 * filters are set so the UI can display a filter badge count.
 */
data class JobFilters(
    val query: String = "", val type: String? = null, val workMode: String? = null,
    val experienceLevel: String? = null, val regionId: Int? = null, val fieldId: Int? = null,
    val salaryMinimum: Int? = null, val salaryMaximum: Int? = null,
) { val activeCount get() = listOf(type, workMode, experienceLevel, regionId, fieldId, salaryMinimum, salaryMaximum).count { it != null } }

/**
 * Read-only repository contract for basic job operations: search and detail.
 *
 * Extended by [JobDiscoveryRepository] for authenticated discovery features.
 * Implementations return typed [Result] with [DataError.Network] on failure.
 */
interface JobsRepository {
    /** Search jobs with the given [filters], returning a paginated result. */
    suspend fun search(filters: JobFilters, page: Int, limit: Int): Result<JobPage, DataError.Network>

    /** Fetch full details for a single job by its [jobId]. */
    suspend fun detail(jobId: String): Result<Job, DataError.Network>
}

/**
 * A paginated page of jobs with optional offline/cache metadata.
 *
 * @property data The paginated job items and pagination metadata.
 * @property fromCache `true` when the data was served from the Room cache instead of the network.
 * @property cachedAtEpochMillis Timestamp when the cached data was stored, `null` for live data.
 * @property isStale `true` when the cache age exceeds the staleness threshold.
 */
data class JobPage(val data: PageData<Job>, val fromCache: Boolean = false, val cachedAtEpochMillis: Long? = null, val isStale: Boolean = false)

/** Contact information for a [Company]. All fields are optional. */
data class CompanyContact(val website: String? = null, val phone: String? = null, val telegram: String? = null, val instagram: String? = null)

/**
 * Full company profile domain model.
 *
 * Loaded via the public `/open/biz/{id}` endpoint. Contains details
 * not available in the lightweight [JobCompany] embedded in job listings.
 */
data class Company(
    val id: String, val name: String, val logoUrl: String? = null, val backgroundUrl: String? = null,
    val bio: String? = null, val industryId: Int? = null, val employeeCount: Int? = null,
    val address: String? = null, val taxId: String? = null, val verified: Boolean = false,
    val contact: CompanyContact? = null,
)

/**
 * Aggregated company profile with its currently open job listings.
 *
 * Combines the company detail and a slice of its active jobs into a single
 * domain result returned by [JobDiscoveryRepository.company].
 */
data class CompanySnapshot(val company: Company, val jobs: List<Job>, val fromCache: Boolean = false, val cachedAtEpochMillis: Long? = null, val isStale: Boolean = false)

/**
 * Search filters for [JobDiscoveryRepository.searchCompanies].
 *
 * [industryId] and [regionId] remain opaque backend numeric codes until a lookup endpoint is
 * confirmed — mirrors [JobFilters.regionId]/[JobFilters.fieldId].
 */
data class CompanyFilters(val query: String = "", val industryId: Int? = null, val regionId: Int? = null, val sizeId: Int? = null)

/**
 * A paginated page of companies with optional offline/cache metadata.
 *
 * @property data The paginated company items and pagination metadata.
 * @property fromCache `true` when the data was served from the Room cache instead of the network.
 * @property cachedAtEpochMillis Timestamp when the cached data was stored, `null` for live data.
 * @property isStale `true` when the cache age exceeds the staleness threshold.
 */
data class CompanyPage(val data: PageData<Company>, val fromCache: Boolean = false, val cachedAtEpochMillis: Long? = null, val isStale: Boolean = false)

/**
 * Extended job repository contract for authenticated discovery features.
 *
 * Adds personalized recommendations, saved jobs management, and company
 * profile retrieval on top of the base [JobsRepository] search/detail.
 * All authenticated endpoints require a valid [accountId].
 */
interface JobDiscoveryRepository : JobsRepository {
    /** Fetch personalized job recommendations for the given account. */
    suspend fun recommended(accountId: String, limit: Int = 10): Result<JobPage, DataError.Network>

    /** Retrieve the user's saved/bookmarked jobs list with pagination. */
    suspend fun saved(accountId: String, page: Int, limit: Int): Result<JobPage, DataError.Network>

    /**
     * Toggle the saved/bookmarked state of a job.
     *
     * @param saved `true` to bookmark, `false` to remove the bookmark.
     */
    suspend fun setSaved(accountId: String, jobId: String, saved: Boolean): Result<Unit, DataError.Network>

    /** Load a company profile along with a slice of its open job postings. */
    suspend fun company(companyId: String, limit: Int = 20): Result<CompanySnapshot, DataError.Network>

    /** Search public company profiles with the given [filters], returning a paginated result. Unauthenticated. */
    suspend fun searchCompanies(filters: CompanyFilters, page: Int, limit: Int): Result<CompanyPage, DataError.Network>
}
