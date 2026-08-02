package uz.tarmoqda.feature.applications.data

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.plugins.HttpRequestTimeoutException
import io.ktor.client.request.*
import io.ktor.client.statement.HttpResponse
import io.ktor.http.isSuccess
import io.ktor.http.ContentType
import io.ktor.http.contentType
import kotlinx.io.IOException
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.json.*
import uz.tarmoqda.core.common.*
import uz.tarmoqda.core.database.*
import uz.tarmoqda.core.model.PageData
import uz.tarmoqda.feature.applications.domain.*

@Serializable private data class CompanyDto(@SerialName("_id") val id: String? = null, val name: String? = null, val logo: String? = null)
@Serializable private data class PostDto(@SerialName("_id") val id: String? = null, val title: String? = null, @SerialName("BID") val company: CompanyDto? = null)
@Serializable private data class AnswerDto(val question: String? = null, val answer: String? = null)
@Serializable private data class ApplicationDto(@SerialName("_id") val id: String? = null, val stage: String? = null, val appliedAt: Long? = null, val post: PostDto? = null, val answers: List<AnswerDto>? = null)
@Serializable private data class PaginationDto(val page: Int = 1, val limit: Int = 20, val total: Int = 0, val pages: Int? = null, val hasMore: Boolean? = null)
@Serializable private data class PageDto(val applications: List<ApplicationDto> = emptyList(), val items: List<ApplicationDto> = emptyList(), val pagination: PaginationDto? = null)
@Serializable private data class SubmitDto(val answers: List<AnswerDto> = emptyList())

class KtorApplicationsRepository(private val client: HttpClient, private val json: Json = Json { ignoreUnknownKeys = true }) : ApplicationsRepository {
    override suspend fun list(accountId: String, stage: ApplicationStage?, page: Int, limit: Int): Result<ApplicationPage, DataError.Network> = request {
        if (accountId.isBlank()) return@request Result.Failure(DataError.Network.UNAUTHORIZED)
        if (page < 1 || limit !in 1..100) return@request Result.Failure(DataError.Network.BAD_REQUEST)
        val response = client.get("client/applications") { parameter("page", page); parameter("limit", limit); parameter("stage", stage?.wire) }
        if (!response.status.isSuccess()) return@request Result.Failure(response.error())
        val element = response.body<JsonElement>().unwrap()
        val applications: List<Application>; val meta: PaginationDto
        if (element is JsonArray) {
            applications = json.decodeFromJsonElement<List<ApplicationDto>>(element).mapAllOrNull(ApplicationDto::domain)?.distinctBy(Application::id)
                ?: return@request Result.Failure(DataError.Network.SERIALIZATION)
            meta = PaginationDto(1, limit, applications.size, 1, false)
        } else {
            val dto = json.decodeFromJsonElement<PageDto>(element)
            applications = dto.applications.ifEmpty { dto.items }.mapAllOrNull(ApplicationDto::domain)?.distinctBy(Application::id)
                ?: return@request Result.Failure(DataError.Network.SERIALIZATION)
            meta = dto.pagination ?: PaginationDto(page, limit, applications.size)
        }
        val pages = meta.pages ?: if (meta.limit > 0) ((meta.total + meta.limit - 1) / meta.limit).coerceAtLeast(1) else 1
        Result.Success(ApplicationPage(PageData(applications, meta.page, meta.limit, meta.total, pages, meta.hasMore ?: (meta.page < pages))))
    }
    override suspend fun detail(accountId: String, applicationId: String): Result<Application, DataError.Network> = request {
        if (accountId.isBlank()) return@request Result.Failure(DataError.Network.UNAUTHORIZED); if (!applicationId.isSafeId()) return@request Result.Failure(DataError.Network.BAD_REQUEST)
        val response = client.get("client/applications/$applicationId"); if (!response.status.isSuccess()) return@request Result.Failure(response.error())
        val element = response.body<JsonElement>().unwrap().let { if (it is JsonObject && it["application"] != null) it.getValue("application") else it }
        json.decodeFromJsonElement<ApplicationDto>(element).domain()?.let { Result.Success(it) } ?: Result.Failure(DataError.Network.SERIALIZATION)
    }
    override suspend fun submit(accountId: String, request: SubmitApplication): Result<Application?, DataError.Network> = request call@{
        if (accountId.isBlank()) return@call Result.Failure(DataError.Network.UNAUTHORIZED); if (!request.jobId.isSafeId()) return@call Result.Failure(DataError.Network.BAD_REQUEST)
        val response = client.post("client/applications/${request.jobId}") { contentType(ContentType.Application.Json); setBody(SubmitDto(request.answers.map { AnswerDto(it.question, it.answer) })) }
        if (!response.status.isSuccess()) return@call Result.Failure(response.submitError())
        val element = runCatching { response.body<JsonElement>().unwrap() }.getOrNull()
        val application = element?.let { value -> val nested = if (value is JsonObject && value["application"] != null) value.getValue("application") else value; runCatching { json.decodeFromJsonElement<ApplicationDto>(nested).domain() }.getOrNull() }
        Result.Success(application)
    }
    override suspend fun withdraw(accountId: String, applicationId: String, currentStage: ApplicationStage): Result<Unit, DataError.Network> = request {
        if (accountId.isBlank()) return@request Result.Failure(DataError.Network.UNAUTHORIZED); if (!applicationId.isSafeId() || !currentStage.canWithdraw) return@request Result.Failure(DataError.Network.BAD_REQUEST)
        val response = client.delete("client/applications/$applicationId"); if (response.status.isSuccess()) Result.Success(Unit) else Result.Failure(response.error())
    }
    private suspend fun <T> request(block: suspend () -> Result<T, DataError.Network>) = try { block() } catch (cancelled: CancellationException) { throw cancelled } catch (_: HttpRequestTimeoutException) { Result.Failure(DataError.Network.TIMEOUT) } catch (_: IOException) { Result.Failure(DataError.Network.OFFLINE) } catch (_: kotlinx.serialization.SerializationException) { Result.Failure(DataError.Network.SERIALIZATION) } catch (_: Throwable) { Result.Failure(DataError.Network.UNKNOWN) }
}

class OfflineApplicationsRepository(private val remote: ApplicationsRepository, private val dao: CachedApplicationsDao, private val now: () -> Long, private val json: Json = Json { ignoreUnknownKeys = true }, private val freshForMillis: Long = 600_000L) : ApplicationsRepository {
    override suspend fun list(accountId: String, stage: ApplicationStage?, page: Int, limit: Int): Result<ApplicationPage, DataError.Network> { val key = stage?.wire ?: "all"; return when (val result = remote.list(accountId, stage, page, limit)) { is Result.Success -> { dao.upsertPage(CachedApplicationPageEntity(accountId, key, page, json.encodeToString(result.data.cached()), now())); result }; is Result.Failure -> if (result.error.allowsCache()) dao.page(accountId, key, page)?.let { entity -> runCatching { json.decodeFromString<CachedPage>(entity.payload).domain(entity.updatedAtEpochMillis, now() - entity.updatedAtEpochMillis > freshForMillis) }.getOrNull()?.let { Result.Success(it) } } ?: result else result } }
    override suspend fun detail(accountId: String, applicationId: String): Result<Application, DataError.Network> = when (val result = remote.detail(accountId, applicationId)) { is Result.Success -> { dao.upsertDetail(CachedApplicationDetailEntity(accountId, applicationId, json.encodeToString(result.data.cached()), now())); result }; is Result.Failure -> if (result.error.allowsCache()) dao.detail(accountId, applicationId)?.let { runCatching { json.decodeFromString<CachedApplication>(it.payload).domain() }.getOrNull()?.let { app -> Result.Success(app) } } ?: result else result }
    override suspend fun submit(accountId: String, request: SubmitApplication): Result<Application?, DataError.Network> = when (val result = remote.submit(accountId, request)) { is Result.Success -> { dao.clearPages(accountId); result.data?.let { dao.upsertDetail(CachedApplicationDetailEntity(accountId, it.id, json.encodeToString(it.cached()), now())) }; result }; is Result.Failure -> result }
    override suspend fun withdraw(accountId: String, applicationId: String, currentStage: ApplicationStage): Result<Unit, DataError.Network> = when (val result = remote.withdraw(accountId, applicationId, currentStage)) { is Result.Success -> { dao.clearPages(accountId); dao.clearDetails(accountId); result }; is Result.Failure -> result }
}

private fun JsonElement.unwrap() = if (this is JsonObject && this["data"] != null) getValue("data") else this
private fun HttpResponse.error() = when (status.value) { 400 -> DataError.Network.BAD_REQUEST; 401 -> DataError.Network.UNAUTHORIZED; 403 -> DataError.Network.FORBIDDEN; 404 -> DataError.Network.NOT_FOUND; 409 -> DataError.Network.CONFLICT; 429 -> DataError.Network.RATE_LIMITED; in 500..599 -> DataError.Network.SERVER; else -> DataError.Network.UNKNOWN }

/**
 * The backend reports both "no resume on file" and "already applied" as a 400 with a
 * documented message marker — it never sends 409/Conflict for either case (confirmed against
 * `applyToJob` in client.service.ts, which always responds via `badRequest()`). The status
 * alone can't distinguish these from other validation failures, so submit peeks at the
 * message and remaps: "rezyume" -> NOT_FOUND, "allaqachon" (already applied) -> CONFLICT.
 */
private suspend fun HttpResponse.submitError(): DataError.Network {
    if (status.value == 400 || status.value == 404) {
        val message = runCatching { body<JsonElement>() }.getOrNull()
            ?.let { (it as? JsonObject)?.get("error")?.jsonPrimitive?.contentOrNull }
        if (message?.contains("rezyume", ignoreCase = true) == true) return DataError.Network.NOT_FOUND
        if (message?.contains("allaqachon", ignoreCase = true) == true) return DataError.Network.CONFLICT
    }
    return error()
}
private fun String.isSafeId() = length in 1..128 && all { it.isLetterOrDigit() || it == '-' || it == '_' }
private fun DataError.Network.allowsCache() = this == DataError.Network.OFFLINE || this == DataError.Network.TIMEOUT || this == DataError.Network.SERVER
private fun ApplicationDto.domain(): Application? {
    val stable = id?.takeIf(String::isNotBlank) ?: return null
    val screeningAnswers = answers.orEmpty().mapAllOrNull { answer ->
        answer.question?.takeIf(String::isNotBlank)?.let { ScreeningAnswer(it, answer.answer.orEmpty()) }
    } ?: return null
    return Application(stable, ApplicationStage.from(stage), appliedAt, post?.let { ApplicationPost(it.id, it.title.orEmpty(), it.company?.let { c -> ApplicationCompany(c.id, c.name.orEmpty(), c.logo) }) }, screeningAnswers)
}
@Serializable private data class CachedCompany(val id: String? = null, val name: String, val logo: String? = null)
@Serializable private data class CachedPost(val id: String? = null, val title: String, val company: CachedCompany? = null)
@Serializable private data class CachedAnswer(val question: String, val answer: String)
@Serializable private data class CachedApplication(val id: String, val stage: String, val appliedAt: Long? = null, val post: CachedPost? = null, val answers: List<CachedAnswer> = emptyList())
@Serializable private data class CachedPage(val items: List<CachedApplication>, val page: Int, val limit: Int, val total: Int, val pages: Int, val hasMore: Boolean)
private fun Application.cached() = CachedApplication(id, stage.wire, appliedAtEpochMillis, post?.let { CachedPost(it.id, it.title, it.company?.let { c -> CachedCompany(c.id, c.name, c.logoUrl) }) }, answers.map { CachedAnswer(it.question, it.answer) })
private fun CachedApplication.domain() = Application(id, ApplicationStage.from(stage), appliedAt, post?.let { ApplicationPost(it.id, it.title, it.company?.let { c -> ApplicationCompany(c.id, c.name, c.logo) }) }, answers.map { ScreeningAnswer(it.question, it.answer) })
private fun ApplicationPage.cached() = CachedPage(data.items.map(Application::cached), data.page, data.limit, data.total, data.pages, data.hasMore)
private fun CachedPage.domain(updated: Long, stale: Boolean) = ApplicationPage(PageData(items.map(CachedApplication::domain), page, limit, total, pages, hasMore), true, updated, stale)
