package uz.tarmoqda.feature.notifications.data

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.plugins.HttpRequestTimeoutException
import io.ktor.client.request.*
import io.ktor.client.statement.HttpResponse
import io.ktor.http.ContentType
import io.ktor.http.contentType
import io.ktor.http.isSuccess
import kotlinx.io.IOException
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.*
import uz.tarmoqda.core.common.*
import uz.tarmoqda.core.database.*
import uz.tarmoqda.core.model.PageData
import uz.tarmoqda.feature.notifications.domain.*

@Serializable private data class NotificationDto(@SerialName("_id") val id: String? = null, val type: String? = null, val title: String? = null, val body: String? = null, val read: Boolean? = null, val createdAt: Long? = null, val conversationId: String? = null, val applicationId: String? = null, val postId: String? = null, val interviewId: String? = null)
@Serializable private data class PaginationDto(val page: Int = 1, val limit: Int = 20, val total: Int = 0, val pages: Int? = null, val hasMore: Boolean? = null)
@Serializable private data class PageDto(val notifications: List<NotificationDto> = emptyList(), val items: List<NotificationDto> = emptyList(), val pagination: PaginationDto? = null)
@Serializable private data class IdsBody(val ids: List<String>)
@Serializable private data class IdBody(val id: String)

class KtorNotificationsRepository(private val client: HttpClient, private val json: Json = Json { ignoreUnknownKeys = true }) : NotificationsRepository {
    override suspend fun list(accountId: String, unreadOnly: Boolean, page: Int, limit: Int): Result<NotificationPage, DataError.Network> = request {
        if (accountId.isBlank()) return@request Result.Failure(DataError.Network.UNAUTHORIZED)
        if (page < 1 || limit !in 1..100) return@request Result.Failure(DataError.Network.BAD_REQUEST)
        val response = client.get("messaging/notifications") { parameter("unreadOnly", unreadOnly); parameter("page", page); parameter("limit", limit) }
        if (!response.status.isSuccess()) return@request Result.Failure(response.error())
        val element = response.body<JsonElement>().unwrap()
        val items: List<AppNotification>; val meta: PaginationDto
        if (element is JsonArray) {
            items = json.decodeFromJsonElement<List<NotificationDto>>(element).mapNotNull(NotificationDto::domain).distinctBy(AppNotification::id)
            meta = PaginationDto(1, limit, items.size, 1, false)
        } else if (element is JsonObject && (element["notifications"] is JsonArray || element["items"] is JsonArray)) {
            val dto = json.decodeFromJsonElement<PageDto>(element)
            items = dto.notifications.ifEmpty { dto.items }.mapNotNull(NotificationDto::domain).distinctBy(AppNotification::id)
            meta = dto.pagination ?: PaginationDto(page, limit, items.size)
        } else return@request Result.Failure(DataError.Network.SERIALIZATION)
        val pages = meta.pages ?: if (meta.limit > 0) ((meta.total + meta.limit - 1) / meta.limit).coerceAtLeast(1) else 1
        Result.Success(NotificationPage(PageData(items, meta.page, meta.limit, meta.total, pages, meta.hasMore ?: (meta.page < pages))))
    }

    override suspend fun markRead(accountId: String, ids: List<String>): Result<Unit, DataError.Network> = request {
        val safe = ids.filter(String::isSafeId).distinct()
        if (accountId.isBlank()) return@request Result.Failure(DataError.Network.UNAUTHORIZED)
        if (safe.isEmpty() || safe.size != ids.size) return@request Result.Failure(DataError.Network.BAD_REQUEST)
        val response = client.put("messaging/notifications/read") { contentType(ContentType.Application.Json); setBody(IdsBody(safe)) }
        if (response.status.isSuccess()) Result.Success(Unit) else Result.Failure(response.error())
    }

    override suspend fun delete(accountId: String, id: String): Result<Unit, DataError.Network> = request {
        if (accountId.isBlank()) return@request Result.Failure(DataError.Network.UNAUTHORIZED)
        if (!id.isSafeId()) return@request Result.Failure(DataError.Network.BAD_REQUEST)
        val response = client.delete("messaging/notifications/one") { contentType(ContentType.Application.Json); setBody(IdBody(id)) }
        if (response.status.isSuccess()) Result.Success(Unit) else Result.Failure(response.error())
    }

    override suspend fun deleteMany(accountId: String, ids: List<String>): Result<Unit, DataError.Network> = request {
        if (accountId.isBlank()) return@request Result.Failure(DataError.Network.UNAUTHORIZED)
        val safe = ids.distinct()
        if (safe.isEmpty() || !safe.all(String::isSafeId)) return@request Result.Failure(DataError.Network.BAD_REQUEST)
        val response = client.delete("messaging/notifications/multiple") { contentType(ContentType.Application.Json); setBody(IdsBody(safe)) }
        if (response.status.isSuccess()) Result.Success(Unit) else Result.Failure(response.error())
    }

    private suspend fun <T> request(block: suspend () -> Result<T, DataError.Network>) = try { block() } catch (cancelled: CancellationException) { throw cancelled } catch (_: HttpRequestTimeoutException) { Result.Failure(DataError.Network.TIMEOUT) } catch (_: IOException) { Result.Failure(DataError.Network.OFFLINE) } catch (_: kotlinx.serialization.SerializationException) { Result.Failure(DataError.Network.SERIALIZATION) } catch (_: Throwable) { Result.Failure(DataError.Network.UNKNOWN) }
}

class OfflineNotificationsRepository(
    private val remote: NotificationsRepository,
    private val dao: CachedNotificationsDao,
    private val pendingDao: PendingMutationDao,
    private val syncManager: OfflineSyncManager,
    private val now: () -> Long,
    private val json: Json = Json { ignoreUnknownKeys = true },
    private val freshForMillis: Long = 300_000L
) : NotificationsRepository {

    init {
        syncManager.registerDelegate(object : OfflineSyncDelegate {
            override val type = "NOTIFICATION_MARK_READ"
            override suspend fun execute(accountId: String, targetId: String): Result<Unit, DataError.Network> {
                val ids = targetId.split(",")
                return remote.markRead(accountId, ids)
            }
        })
        syncManager.registerDelegate(object : OfflineSyncDelegate {
            override val type = "NOTIFICATION_DELETE"
            override suspend fun execute(accountId: String, targetId: String): Result<Unit, DataError.Network> {
                return remote.delete(accountId, targetId)
            }
        })
        syncManager.registerDelegate(object : OfflineSyncDelegate {
            override val type = "NOTIFICATION_DELETE_MANY"
            override suspend fun execute(accountId: String, targetId: String): Result<Unit, DataError.Network> {
                return remote.deleteMany(accountId, targetId.split(","))
            }
        })
    }

    override suspend fun list(accountId: String, unreadOnly: Boolean, page: Int, limit: Int): Result<NotificationPage, DataError.Network> = when (val result = remote.list(accountId, unreadOnly, page, limit)) {
        is Result.Success -> { dao.upsert(CachedNotificationPageEntity(accountId, unreadOnly, page, json.encodeToString(result.data.cached()), now())); result }
        is Result.Failure -> if (result.error.allowsCache()) dao.page(accountId, unreadOnly, page)?.let { entity -> runCatching { json.decodeFromString<CachedPage>(entity.payload).domain(entity.updatedAtEpochMillis, now() - entity.updatedAtEpochMillis > freshForMillis) }.getOrNull()?.let { Result.Success(it) } } ?: result else result
    }

    override suspend fun markRead(accountId: String, ids: List<String>): Result<Unit, DataError.Network> {
        pendingDao.insert(
            PendingMutationEntity(
                accountId = accountId,
                type = "NOTIFICATION_MARK_READ",
                targetId = ids.joinToString(","),
                createdAtEpochMillis = now()
            )
        )
        optimisticMarkRead(accountId, ids)
        syncManager.triggerSync()
        return Result.Success(Unit)
    }

    override suspend fun delete(accountId: String, id: String): Result<Unit, DataError.Network> {
        pendingDao.insert(
            PendingMutationEntity(
                accountId = accountId,
                type = "NOTIFICATION_DELETE",
                targetId = id,
                createdAtEpochMillis = now()
            )
        )
        optimisticDelete(accountId, id)
        syncManager.triggerSync()
        return Result.Success(Unit)
    }

    override suspend fun deleteMany(accountId: String, ids: List<String>): Result<Unit, DataError.Network> {
        val distinct = ids.distinct()
        if (distinct.isEmpty()) return Result.Success(Unit)
        pendingDao.insert(
            PendingMutationEntity(
                accountId = accountId,
                type = "NOTIFICATION_DELETE_MANY",
                targetId = distinct.joinToString(","),
                createdAtEpochMillis = now()
            )
        )
        distinct.forEach { optimisticDelete(accountId, it) }
        syncManager.triggerSync()
        return Result.Success(Unit)
    }

    private suspend fun optimisticMarkRead(accountId: String, ids: List<String>) {
        val pages = dao.allPages(accountId)
        for (pageEntity in pages) {
            val cachedPage = runCatching { json.decodeFromString<CachedPage>(pageEntity.payload) }.getOrNull() ?: continue
            var modified = false
            val updatedItems = cachedPage.items.map { item ->
                if (item.id in ids && !item.read) {
                    modified = true
                    item.copy(read = true)
                } else {
                    item
                }
            }
            if (modified) {
                val finalItems = if (pageEntity.unreadOnly) {
                    updatedItems.filter { !it.read }
                } else {
                    updatedItems
                }
                val newPage = cachedPage.copy(
                    items = finalItems,
                    total = if (pageEntity.unreadOnly) (cachedPage.total - ids.size).coerceAtLeast(0) else cachedPage.total
                )
                dao.upsert(pageEntity.copy(payload = json.encodeToString(newPage), updatedAtEpochMillis = now()))
            }
        }
    }

    private suspend fun optimisticDelete(accountId: String, id: String) {
        val pages = dao.allPages(accountId)
        for (pageEntity in pages) {
            val cachedPage = runCatching { json.decodeFromString<CachedPage>(pageEntity.payload) }.getOrNull() ?: continue
            val hasItem = cachedPage.items.any { it.id == id }
            if (hasItem) {
                val updatedItems = cachedPage.items.filter { it.id != id }
                val newPage = cachedPage.copy(
                    items = updatedItems,
                    total = (cachedPage.total - 1).coerceAtLeast(0)
                )
                dao.upsert(pageEntity.copy(payload = json.encodeToString(newPage), updatedAtEpochMillis = now()))
            }
        }
    }
}

private fun JsonElement.unwrap() = if (this is JsonObject && this["data"] != null) getValue("data") else this
private fun HttpResponse.error() = when (status.value) { 400 -> DataError.Network.BAD_REQUEST; 401 -> DataError.Network.UNAUTHORIZED; 403 -> DataError.Network.FORBIDDEN; 404 -> DataError.Network.NOT_FOUND; 409 -> DataError.Network.CONFLICT; 429 -> DataError.Network.RATE_LIMITED; in 500..599 -> DataError.Network.SERVER; else -> DataError.Network.UNKNOWN }
private fun DataError.Network.allowsCache() = this == DataError.Network.OFFLINE || this == DataError.Network.TIMEOUT || this == DataError.Network.SERVER
private fun String.isSafeId() = length in 1..128 && all { it.isLetterOrDigit() || it == '-' || it == '_' }
private fun NotificationDto.domain(): AppNotification? = id?.takeIf(String::isSafeId)?.let { AppNotification(it, type, title, body, read == true, createdAt?.takeIf { value -> value > 0 }, conversationId, applicationId, postId, interviewId) }
@Serializable private data class CachedNotification(val id: String, val type: String? = null, val title: String? = null, val body: String? = null, val read: Boolean, val createdAt: Long? = null, val conversationId: String? = null, val applicationId: String? = null, val postId: String? = null, val interviewId: String? = null)
@Serializable private data class CachedPage(val items: List<CachedNotification>, val page: Int, val limit: Int, val total: Int, val pages: Int, val hasMore: Boolean)
private fun AppNotification.cached() = CachedNotification(id, type, title, body, read, createdAtEpochMillis, conversationId, applicationId, postId, interviewId)
private fun CachedNotification.domain() = AppNotification(id, type, title, body, read, createdAt, conversationId, applicationId, postId, interviewId)
private fun NotificationPage.cached() = CachedPage(data.items.map(AppNotification::cached), data.page, data.limit, data.total, data.pages, data.hasMore)
private fun CachedPage.domain(updated: Long, stale: Boolean) = NotificationPage(PageData(items.map(CachedNotification::domain), page, limit, total, pages, hasMore), true, updated, stale)
