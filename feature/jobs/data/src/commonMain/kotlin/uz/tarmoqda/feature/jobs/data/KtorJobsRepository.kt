package uz.tarmoqda.feature.jobs.data

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.plugins.HttpRequestTimeoutException
import io.ktor.client.request.get
import io.ktor.client.request.post
import io.ktor.client.request.delete
import io.ktor.client.request.parameter
import io.ktor.client.statement.HttpResponse
import io.ktor.http.isSuccess
import kotlinx.io.IOException
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.decodeFromJsonElement
import uz.tarmoqda.core.common.DataError
import uz.tarmoqda.core.common.Result
import uz.tarmoqda.core.common.mapAllOrNull
import uz.tarmoqda.core.model.PageData
import uz.tarmoqda.feature.jobs.domain.*

// --- Remote DTO layer ---
// These DTOs mirror the backend JSON shapes and are kept private to prevent
// serialization details from leaking into the domain layer.

@Serializable private data class CompanyContactDto(val website: String? = null, val phone: String? = null, val telegram: String? = null, val instagram: String? = null)
@Serializable private data class CompanyDto(@SerialName("_id") val id: String? = null, val name: String? = null, val logo: String? = null, val bg: String? = null, val bio: String? = null, val industry: Int? = null, val size: Int? = null, val address: String? = null, val tin: String? = null, val status: String? = null, val verified: Boolean? = null, val contact: CompanyContactDto? = null)
@Serializable private data class SalaryDto(val min: Int? = null, val max: Int? = null, val visible: Boolean? = null)
@Serializable private data class QuestionDto(val question: String? = null, val required: Boolean? = null, val type: String? = null)
@Serializable private data class JobDto(@SerialName("_id") val id: String? = null, val title: String? = null, @SerialName("BID") val company: CompanyDto? = null, val location: String? = null, val type: String? = null, val experienceLevel: String? = null, val salary: SalaryDto? = null, val region: Int? = null, val field: Int? = null, val createdAt: Long? = null, val expiresAt: Long? = null, val description: String? = null, val requirements: String? = null, val benefits: String? = null, val address: String? = null, val questions: List<QuestionDto>? = null)
@Serializable private data class PaginationDto(val page: Int = 1, val limit: Int = 20, val total: Int = 0, val pages: Int? = null, val hasMore: Boolean? = null)
@Serializable private data class JobPageDto(val jobs: List<JobDto> = emptyList(), val items: List<JobDto> = emptyList(), val pagination: PaginationDto? = null)
// /open/biz/search's pagination object has no "pages" field (unlike job search) — reuses
// PaginationDto anyway since it's optional there too, computed the same way when absent.
@Serializable private data class CompanyPageDto(val companies: List<CompanyDto> = emptyList(), val items: List<CompanyDto> = emptyList(), val pagination: PaginationDto? = null)

/**
 * Network-first implementation of [JobDiscoveryRepository] backed by Ktor HTTP client.
 *
 * Talks directly to the Tarmoqda REST API (both `/open/` public and `/client/`
 * authenticated endpoints). Handles:
 * - **Envelope unwrapping**: Backend wraps some responses in `{ "data": ... }`.
 * - **Flexible list keys**: Jobs may arrive as `"jobs"` or `"items"` depending on endpoint.
 * - **Deduplication**: Results are deduplicated by stable ID before returning.
 * - **Error mapping**: HTTP status codes → typed [DataError.Network] variants.
 * - **Input validation**: Path parameters are validated against injection before any network call.
 *
 * This class is stateless and safe to share across coroutine scopes.
 *
 * @param client Ktor [HttpClient] with bearer auth and content negotiation pre-configured.
 * @param json JSON serializer instance; defaults to lenient (ignoreUnknownKeys).
 */
class KtorJobsRepository(private val client: HttpClient, private val json: Json = Json { ignoreUnknownKeys = true }) : JobDiscoveryRepository {
    override suspend fun search(filters: JobFilters, page: Int, limit: Int): Result<JobPage, DataError.Network> = request {
        if (page < 1 || limit !in 1..100) return@request Result.Failure(DataError.Network.BAD_REQUEST)
        val response = client.get("open/jobs/search") { parameter("page", page); parameter("limit", limit); parameter("search", filters.query.takeIf(String::isNotBlank)); parameter("type", filters.type); parameter("location", filters.workMode); parameter("experienceLevel", filters.experienceLevel); parameter("region", filters.regionId); parameter("field", filters.fieldId); parameter("salaryMin", filters.salaryMinimum); parameter("salaryMax", filters.salaryMaximum) }
        if (!response.status.isSuccess()) return@request Result.Failure(response.error())
        val element = response.body<JsonElement>().unwrap()
        val dto = json.decodeFromJsonElement<JobPageDto>(element)
        val meta = dto.pagination ?: PaginationDto(page, limit, dto.jobs.size + dto.items.size)
        val jobs = (dto.jobs.ifEmpty { dto.items }).mapAllOrNull(JobDto::domain)?.distinctBy(Job::id)
            ?: return@request Result.Failure(DataError.Network.SERIALIZATION)
        val pages = meta.pages ?: if (meta.limit > 0) ((meta.total + meta.limit - 1) / meta.limit).coerceAtLeast(1) else 1
        Result.Success(JobPage(PageData(jobs, meta.page, meta.limit, meta.total, pages, meta.hasMore ?: (meta.page < pages))))
    }
    override suspend fun detail(jobId: String): Result<Job, DataError.Network> = request {
        if (!jobId.isSafeId()) return@request Result.Failure(DataError.Network.BAD_REQUEST)
        val response = client.get("open/jobs/$jobId")
        if (!response.status.isSuccess()) return@request Result.Failure(response.error())
        val element = response.body<JsonElement>().unwrap().let { if (it is JsonObject && it["job"] != null) it.getValue("job") else it }
        json.decodeFromJsonElement<JobDto>(element).domain()?.let { Result.Success(it) } ?: Result.Failure(DataError.Network.SERIALIZATION)
    }
    override suspend fun recommended(accountId: String, limit: Int): Result<JobPage, DataError.Network> = request {
        if (accountId.isBlank()) return@request Result.Failure(DataError.Network.UNAUTHORIZED)
        if (limit !in 1..100) return@request Result.Failure(DataError.Network.BAD_REQUEST)
        val response = client.get("client/jobs/recommended") { parameter("limit", limit) }
        if (!response.status.isSuccess()) return@request Result.Failure(response.error())
        response.jobsPage(page = 1, limit = limit)
    }
    override suspend fun saved(accountId: String, page: Int, limit: Int): Result<JobPage, DataError.Network> = request {
        if (accountId.isBlank()) return@request Result.Failure(DataError.Network.UNAUTHORIZED)
        if (page < 1 || limit !in 1..100) return@request Result.Failure(DataError.Network.BAD_REQUEST)
        val response = client.get("client/jobs/saved") { parameter("page", page); parameter("limit", limit) }
        if (!response.status.isSuccess()) return@request Result.Failure(response.error())
        response.jobsPage(page, limit)
    }
    override suspend fun setSaved(accountId: String, jobId: String, saved: Boolean): Result<Unit, DataError.Network> = request {
        if (accountId.isBlank()) return@request Result.Failure(DataError.Network.UNAUTHORIZED)
        if (!jobId.isSafeId()) return@request Result.Failure(DataError.Network.BAD_REQUEST)
        val response = if (saved) client.post("client/jobs/$jobId/save") else client.delete("client/jobs/$jobId/save")
        if (response.status.isSuccess()) Result.Success(Unit) else Result.Failure(response.error())
    }
    override suspend fun company(companyId: String, limit: Int): Result<CompanySnapshot, DataError.Network> = request {
        if (!companyId.isSafeId() || limit !in 1..100) return@request Result.Failure(DataError.Network.BAD_REQUEST)
        val companyResponse = client.get("open/biz/$companyId")
        if (!companyResponse.status.isSuccess()) return@request Result.Failure(companyResponse.error())
        val companyElement = companyResponse.body<JsonElement>().unwrap().let { if (it is JsonObject && it["company"] != null) it.getValue("company") else it }
        val company = json.decodeFromJsonElement<CompanyDto>(companyElement).domainCompany()
            ?: return@request Result.Failure(DataError.Network.SERIALIZATION)
        val jobsResponse = client.get("open/biz/$companyId/jobs") { parameter("page", 1); parameter("limit", limit) }
        if (!jobsResponse.status.isSuccess()) return@request Result.Failure(jobsResponse.error())
        when (val jobs = jobsResponse.jobsPage(1, limit)) {
            is Result.Success -> Result.Success(CompanySnapshot(company, jobs.data.data.items))
            is Result.Failure -> jobs
        }
    }
    override suspend fun searchCompanies(filters: CompanyFilters, page: Int, limit: Int): Result<CompanyPage, DataError.Network> = request {
        if (page < 1 || limit !in 1..100) return@request Result.Failure(DataError.Network.BAD_REQUEST)
        val response = client.get("open/biz/search") { parameter("page", page); parameter("limit", limit); parameter("search", filters.query.takeIf(String::isNotBlank)); parameter("industry", filters.industryId); parameter("region", filters.regionId); parameter("size", filters.sizeId) }
        if (!response.status.isSuccess()) return@request Result.Failure(response.error())
        val element = response.body<JsonElement>().unwrap()
        val dto = json.decodeFromJsonElement<CompanyPageDto>(element)
        val meta = dto.pagination ?: PaginationDto(page, limit, dto.companies.size + dto.items.size)
        val companies = (dto.companies.ifEmpty { dto.items }).mapAllOrNull(CompanyDto::domainCompany)?.distinctBy(Company::id)
            ?: return@request Result.Failure(DataError.Network.SERIALIZATION)
        val pages = meta.pages ?: if (meta.limit > 0) ((meta.total + meta.limit - 1) / meta.limit).coerceAtLeast(1) else 1
        Result.Success(CompanyPage(PageData(companies, meta.page, meta.limit, meta.total, pages, meta.hasMore ?: (meta.page < pages))))
    }

    /**
     * Parses an [HttpResponse] body into a [JobPage], tolerating both
     * array-of-jobs and object-with-pagination response shapes from the backend.
     */
    private suspend fun HttpResponse.jobsPage(page: Int, limit: Int): Result<JobPage, DataError.Network> {
        val element = body<JsonElement>().unwrap()
        if (element !is JsonObject) {
            val list = runCatching { json.decodeFromJsonElement<List<JobDto>>(element) }.getOrNull()
                ?: return Result.Failure(DataError.Network.SERIALIZATION)
            val jobs = list.mapAllOrNull(JobDto::domain)?.distinctBy(Job::id)
                ?: return Result.Failure(DataError.Network.SERIALIZATION)
            return Result.Success(JobPage(PageData(jobs, 1, limit, jobs.size, 1, false)))
        }
        val dto = json.decodeFromJsonElement<JobPageDto>(element)
        val jobs = dto.jobs.ifEmpty { dto.items }.mapAllOrNull(JobDto::domain)?.distinctBy(Job::id)
            ?: return Result.Failure(DataError.Network.SERIALIZATION)
        val meta = dto.pagination ?: PaginationDto(page, limit, jobs.size)
        val pages = meta.pages ?: if (meta.limit > 0) ((meta.total + meta.limit - 1) / meta.limit).coerceAtLeast(1) else 1
        return Result.Success(JobPage(PageData(jobs, meta.page, meta.limit, meta.total, pages, meta.hasMore ?: (meta.page < pages))))
    }

    /**
     * Wraps a suspending network [block] with structured exception handling.
     *
     * Catches known failure modes and maps them to typed [DataError.Network] values.
     * [CancellationException] is always re-thrown to preserve structured concurrency.
     */
    private suspend fun <T> request(block: suspend () -> Result<T, DataError.Network>) = try { block() } catch (cancelled: CancellationException) { throw cancelled } catch (_: HttpRequestTimeoutException) { Result.Failure(DataError.Network.TIMEOUT) } catch (_: IOException) { Result.Failure(DataError.Network.OFFLINE) } catch (_: kotlinx.serialization.SerializationException) { Result.Failure(DataError.Network.SERIALIZATION) } catch (_: Throwable) { Result.Failure(DataError.Network.UNKNOWN) }

    /** Unwraps the backend's `{ "data": ... }` envelope if present. */
    private suspend fun JsonElement.unwrap(): JsonElement = if (this is JsonObject && this["data"] != null) getValue("data") else this
}

// --- Response and input helpers ---

/** Maps HTTP status codes to typed [DataError.Network] variants. */
private fun HttpResponse.error() = when (status.value) { 400 -> DataError.Network.BAD_REQUEST; 401 -> DataError.Network.UNAUTHORIZED; 403 -> DataError.Network.FORBIDDEN; 404 -> DataError.Network.NOT_FOUND; 409 -> DataError.Network.CONFLICT; 429 -> DataError.Network.RATE_LIMITED; in 500..599 -> DataError.Network.SERVER; else -> DataError.Network.UNKNOWN }

/** Validates that a string is safe for use as a URL path segment (prevents path traversal). */
private fun String.isSafeId() = length in 1..128 && all { it.isLetterOrDigit() || it == '-' || it == '_' }

// --- DTO → Domain mapping ---

/** Maps a [JobDto] to a domain [Job], returning `null` if the DTO lacks a stable ID or title. */
private fun JobDto.domain(): Job? {
    val stableId = id?.takeIf(String::isNotBlank) ?: return null
    val stableTitle = title?.takeIf(String::isNotBlank) ?: return null
    val screeningQuestions = questions.orEmpty().mapAllOrNull { question ->
        question.question?.takeIf(String::isNotBlank)?.let {
            ScreeningQuestion(it, question.required == true, question.type)
        }
    } ?: return null
    return Job(stableId, stableTitle, company?.id?.takeIf(String::isNotBlank)?.let { JobCompany(it, company.name.orEmpty(), company.logo, company.verified == true) }, location, type, experienceLevel, salary?.let { Salary(it.min, it.max, it.visible != false) }, region, field, createdAt, expiresAt, description, requirements, benefits, address, screeningQuestions)
}

/** Maps a [CompanyDto] to a domain [Company], returning `null` if essential fields are missing. */
private fun CompanyDto.domainCompany(): Company? = id?.takeIf(String::isNotBlank)?.let { stableId -> Company(stableId, name?.takeIf(String::isNotBlank) ?: return null, logo, bg, bio, industry, size, address, tin, verified == true || status == "verified", contact?.let { CompanyContact(it.website, it.phone, it.telegram, it.instagram) }) }
