package uz.tarmoqda.feature.interviews.data

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.plugins.HttpRequestTimeoutException
import io.ktor.client.request.get
import io.ktor.client.statement.HttpResponse
import io.ktor.http.isSuccess
import kotlinx.io.IOException
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.json.*
import uz.tarmoqda.core.common.*
import uz.tarmoqda.core.database.*
import uz.tarmoqda.feature.interviews.domain.*

@Serializable private data class CompanyDto(@SerialName("_id") val id: String? = null, val name: String? = null, val logo: String? = null)
@Serializable private data class PostDto(@SerialName("_id") val id: String? = null, val title: String? = null)
@Serializable private data class InterviewDto(@SerialName("_id") val id: String? = null, val title: String? = null, val type: String? = null, val status: String? = null, val scheduledAt: Long? = null, val duration: Int? = null, val location: String? = null, val interviewer: String? = null, val post: PostDto? = null, val business: CompanyDto? = null)

class KtorInterviewsRepository(private val client: HttpClient, private val json: Json = Json { ignoreUnknownKeys = true }) : InterviewsRepository {
    override suspend fun mine(accountId: String): Result<InterviewSnapshot, DataError.Network> = try {
        if (accountId.isBlank()) return Result.Failure(DataError.Network.UNAUTHORIZED)
        val response = client.get("interview/mine"); if (!response.status.isSuccess()) return Result.Failure(response.error())
        val element = response.body<JsonElement>().unwrap()
        val raw = when (element) { is JsonArray -> element; is JsonObject -> (element["interviews"] ?: element["items"]) as? JsonArray ?: return Result.Failure(DataError.Network.SERIALIZATION); else -> return Result.Failure(DataError.Network.SERIALIZATION) }
        val items = json.decodeFromJsonElement<List<InterviewDto>>(raw).mapAllOrNull(InterviewDto::domain)
            ?.distinctBy(Interview::id)
            ?.sortedBy(Interview::scheduledAtEpochMillis)
            ?: return Result.Failure(DataError.Network.SERIALIZATION)
        Result.Success(InterviewSnapshot(items))
    } catch (cancelled: CancellationException) { throw cancelled } catch (_: HttpRequestTimeoutException) { Result.Failure(DataError.Network.TIMEOUT) } catch (_: IOException) { Result.Failure(DataError.Network.OFFLINE) } catch (_: kotlinx.serialization.SerializationException) { Result.Failure(DataError.Network.SERIALIZATION) } catch (_: Throwable) { Result.Failure(DataError.Network.UNKNOWN) }
}

class OfflineInterviewsRepository(private val remote: InterviewsRepository, private val dao: CachedInterviewsDao, private val now: () -> Long, private val json: Json = Json { ignoreUnknownKeys = true }, private val freshForMillis: Long = 600_000L) : InterviewsRepository {
    override suspend fun mine(accountId: String): Result<InterviewSnapshot, DataError.Network> = when (val result = remote.mine(accountId)) {
        is Result.Success -> { dao.upsert(CachedInterviewsEntity(accountId, json.encodeToString(result.data.items.map(Interview::cached)), now())); result }
        is Result.Failure -> if (result.error.allowsCache()) dao.get(accountId)?.let { entity -> runCatching { json.decodeFromString<List<CachedInterview>>(entity.payload).map(CachedInterview::domain) }.getOrNull()?.let { Result.Success(InterviewSnapshot(it, true, entity.updatedAtEpochMillis, now() - entity.updatedAtEpochMillis > freshForMillis)) } } ?: result else result
    }
}
private fun JsonElement.unwrap() = if (this is JsonObject && this["data"] != null) getValue("data") else this
private fun HttpResponse.error() = when (status.value) { 400 -> DataError.Network.BAD_REQUEST; 401 -> DataError.Network.UNAUTHORIZED; 403 -> DataError.Network.FORBIDDEN; 404 -> DataError.Network.NOT_FOUND; 429 -> DataError.Network.RATE_LIMITED; in 500..599 -> DataError.Network.SERVER; else -> DataError.Network.UNKNOWN }
private fun DataError.Network.allowsCache() = this == DataError.Network.OFFLINE || this == DataError.Network.TIMEOUT || this == DataError.Network.SERVER
private fun InterviewDto.domain(): Interview? { val stableId = id?.takeIf(String::isNotBlank) ?: return null; val scheduled = scheduledAt?.takeIf { it > 0 } ?: return null; return Interview(stableId, title?.takeIf(String::isNotBlank) ?: post?.title?.takeIf(String::isNotBlank) ?: "Interview", InterviewType.from(type), InterviewStatus.from(status), scheduled, duration?.takeIf { it > 0 }, location, interviewer, post?.title, business?.let { InterviewCompany(it.id, it.name.orEmpty(), it.logo) }) }
@Serializable private data class CachedCompany(val id: String? = null, val name: String, val logo: String? = null)
@Serializable private data class CachedInterview(val id: String, val title: String, val type: String, val status: String, val scheduled: Long, val duration: Int? = null, val location: String? = null, val interviewer: String? = null, val postTitle: String? = null, val company: CachedCompany? = null)
private fun Interview.cached() = CachedInterview(id, title, type.wire, status.wire, scheduledAtEpochMillis, durationMinutes, location, interviewer, postTitle, company?.let { CachedCompany(it.id, it.name, it.logoUrl) })
private fun CachedInterview.domain() = Interview(id, title, InterviewType.from(type), InterviewStatus.from(status), scheduled, duration, location, interviewer, postTitle, company?.let { InterviewCompany(it.id, it.name, it.logo) })
