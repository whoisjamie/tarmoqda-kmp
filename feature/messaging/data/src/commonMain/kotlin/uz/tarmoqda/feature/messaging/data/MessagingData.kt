package uz.tarmoqda.feature.messaging.data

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
import uz.tarmoqda.feature.messaging.domain.*

// unreadCount/muted are per-participant fields on the backend's Conversation.participants
// subdocuments (see conversationSchema/participantSchema in messaging.model.ts) — there is no
// top-level equivalent, and the top-level "archived" field the earlier DTO expected does not
// exist at all; the backend tracks that as a top-level `status: "active" | "archived"` string.
@Serializable private data class ParticipantDto(val userId: String? = null, val userType: String? = null, val unreadCount: Int? = null, val muted: Boolean? = null)
// The message subdocument's timestamp field is named `createdAt` on the wire (see messageSchema
// in messaging.model.ts, and the `lastMessage` projection built in messaging.repository.ts) — a
// field previously named `sentAt` here never matched any real key and silently deserialized to
// null, which is why conversations sorted by `lastMessage` timestamp were effectively unordered.
@Serializable private data class MessageDto(@SerialName("_id") val id: String? = null, val text: String? = null, val senderId: String? = null, val createdAt: Long? = null, val messageType: String? = null)
@Serializable private data class ConversationDto(@SerialName("_id") val id: String? = null, val chatType: String? = null, val title: String? = null, val lastMessage: MessageDto? = null, val status: String? = null, val participants: List<ParticipantDto>? = null)
@Serializable private data class SendBody(val text: String, val messageType: String = "text")
@Serializable private data class MessagesPageDto(val messages: List<MessageDto>? = null, val total: Int? = null, val hasMore: Boolean? = null)

class KtorMessagingRepository(private val client: HttpClient, private val json: Json = Json { ignoreUnknownKeys = true }) : MessagingRepository {
    override suspend fun conversations(accountId: String): Result<ConversationSnapshot, DataError.Network> = request {
        if (accountId.isBlank()) return@request Result.Failure(DataError.Network.UNAUTHORIZED)
        val response = client.get("messaging/list"); if (!response.status.isSuccess()) return@request Result.Failure(response.error())
        val element = response.body<JsonElement>().unwrap()
        val raw = when { element is JsonArray -> element; element is JsonObject && element["conversations"] is JsonArray -> element.getValue("conversations") as JsonArray; else -> return@request Result.Failure(DataError.Network.SERIALIZATION) }
        val dtos = json.decodeFromJsonElement<List<ConversationDto>>(raw)
        val items = dtos.mapAllOrNull { it.domain(accountId) }
            ?.distinctBy(Conversation::id)
            ?.sortedByDescending { it.lastMessage?.sentAtEpochMillis ?: 0L }
            ?: return@request Result.Failure(DataError.Network.SERIALIZATION)
        Result.Success(ConversationSnapshot(items))
    }
    override suspend fun send(accountId: String, conversationId: String, text: String): Result<Message, DataError.Network> = request {
        val normalized = text.trim()
        if (accountId.isBlank()) return@request Result.Failure(DataError.Network.UNAUTHORIZED)
        if (!conversationId.isSafeId() || normalized.length !in 1..4_000) return@request Result.Failure(DataError.Network.BAD_REQUEST)
        val response = client.post("messaging/send/$conversationId") { contentType(ContentType.Application.Json); setBody(SendBody(normalized)) }
        if (!response.status.isSuccess()) return@request Result.Failure(response.error())
        val element = response.body<JsonElement>().unwrap().let { if (it is JsonObject && it["message"] != null) it.getValue("message") else it }
        json.decodeFromJsonElement<MessageDto>(element).domain()?.let { Result.Success(it) } ?: Result.Failure(DataError.Network.SERIALIZATION)
    }
    override suspend fun history(accountId: String, conversationId: String, before: Long?, limit: Int): Result<MessagePage, DataError.Network> = request {
        if (accountId.isBlank()) return@request Result.Failure(DataError.Network.UNAUTHORIZED)
        if (!conversationId.isSafeId() || limit !in 1..100 || before != null && before <= 0L) return@request Result.Failure(DataError.Network.BAD_REQUEST)
        val response = client.get("messaging/$conversationId/messages") {
            parameter("limit", limit)
            before?.let { parameter("before", it) }
        }
        if (!response.status.isSuccess()) return@request Result.Failure(response.error())
        val element = response.body<JsonElement>().unwrap() as? JsonObject ?: return@request Result.Failure(DataError.Network.SERIALIZATION)
        val dto = json.decodeFromJsonElement<MessagesPageDto>(element)
        val total = dto.total?.takeIf { it >= 0 } ?: return@request Result.Failure(DataError.Network.SERIALIZATION)
        val hasMore = dto.hasMore ?: return@request Result.Failure(DataError.Network.SERIALIZATION)
        val messages = dto.messages?.mapAllOrNull(MessageDto::domain)
            ?.distinctBy(Message::id)
            ?.sortedBy { it.sentAtEpochMillis ?: 0L }
            ?: return@request Result.Failure(DataError.Network.SERIALIZATION)
        Result.Success(MessagePage(messages, total, hasMore))
    }
    override suspend fun markRead(accountId: String, conversationId: String) = mutation(accountId, conversationId, "messaging/read/$conversationId")
    override suspend fun toggleArchive(accountId: String, conversationId: String) = mutation(accountId, conversationId, "messaging/archive/$conversationId")
    override suspend fun toggleMute(accountId: String, conversationId: String) = mutation(accountId, conversationId, "messaging/mute/$conversationId")

    // The backend's combined polling endpoint (GET /messaging) already filters to conversations
    // with a nonzero unread count for this user and to unread notifications, so this reuses the
    // same conversation DTO mapping as the full list and only needs the notification array's size.
    override suspend fun unreadCounts(accountId: String): Result<UnreadCounts, DataError.Network> = request {
        if (accountId.isBlank()) return@request Result.Failure(DataError.Network.UNAUTHORIZED)
        val response = client.get("messaging")
        if (!response.status.isSuccess()) return@request Result.Failure(response.error())
        val payload = response.body<JsonElement>().unwrap() as? JsonObject ?: return@request Result.Failure(DataError.Network.SERIALIZATION)
        val conversations = payload["conversations"] as? JsonArray ?: return@request Result.Failure(DataError.Network.SERIALIZATION)
        val notifications = payload["notifications"] as? JsonArray ?: return@request Result.Failure(DataError.Network.SERIALIZATION)
        val dtos = json.decodeFromJsonElement<List<ConversationDto>>(conversations)
        // Muted conversations still accumulate unreadCount server-side, but a muted chat should
        // not light up the Home badge — matching how archived conversations are treated.
        val mappedConversations = dtos.mapAllOrNull { it.domain(accountId) }
            ?: return@request Result.Failure(DataError.Network.SERIALIZATION)
        val messages = mappedConversations.filterNot { it.archived || it.muted }.sumOf { it.unreadCount }
        Result.Success(UnreadCounts(messages, notifications.size))
    }
    private suspend fun mutation(accountId: String, id: String, path: String): Result<Unit, DataError.Network> = request { if (accountId.isBlank()) return@request Result.Failure(DataError.Network.UNAUTHORIZED); if (!id.isSafeId()) return@request Result.Failure(DataError.Network.BAD_REQUEST); val response = client.put(path); if (response.status.isSuccess()) Result.Success(Unit) else Result.Failure(response.error()) }
    private suspend fun <T> request(block: suspend () -> Result<T, DataError.Network>) = try { block() } catch (cancelled: CancellationException) { throw cancelled } catch (_: HttpRequestTimeoutException) { Result.Failure(DataError.Network.TIMEOUT) } catch (_: IOException) { Result.Failure(DataError.Network.OFFLINE) } catch (_: kotlinx.serialization.SerializationException) { Result.Failure(DataError.Network.SERIALIZATION) } catch (_: Throwable) { Result.Failure(DataError.Network.UNKNOWN) }
}

class OfflineMessagingRepository(
    private val remote: MessagingRepository, 
    private val dao: CachedConversationsDao, 
    private val syncManager: OfflineSyncManager,
    private val now: () -> Long, 
    private val json: Json = Json { ignoreUnknownKeys = true }, 
    private val freshForMillis: Long = 300_000L
) : MessagingRepository {

    init {
        syncManager.registerDelegate(object : OfflineSyncDelegate {
            override val type = "CONVERSATION_TOGGLE_ARCHIVE"
            override suspend fun execute(accountId: String, targetId: String): Result<Unit, DataError.Network> {
                return remote.toggleArchive(accountId, targetId)
            }
        })
        syncManager.registerDelegate(object : OfflineSyncDelegate {
            override val type = "CONVERSATION_TOGGLE_MUTE"
            override suspend fun execute(accountId: String, targetId: String): Result<Unit, DataError.Network> {
                return remote.toggleMute(accountId, targetId)
            }
        })
    }

    override suspend fun conversations(accountId: String): Result<ConversationSnapshot, DataError.Network> = when (val result = remote.conversations(accountId)) { is Result.Success -> { dao.upsert(CachedConversationsEntity(accountId, json.encodeToString(result.data.items.map(Conversation::cached)), now())); result }; is Result.Failure -> if (result.error.allowsCache()) dao.get(accountId)?.let { row -> runCatching { json.decodeFromString<List<CachedConversation>>(row.payload).map(CachedConversation::domain) }.getOrNull()?.let { Result.Success(ConversationSnapshot(it, true, row.updatedAtEpochMillis, now() - row.updatedAtEpochMillis > freshForMillis)) } } ?: result else result }
    // Always live: history is fetched on-demand per screen visit and paged by a `before` cursor,
    // which doesn't fit the whole-conversations-list cache this repository keeps offline.
    override suspend fun history(accountId: String, conversationId: String, before: Long?, limit: Int): Result<MessagePage, DataError.Network> = remote.history(accountId, conversationId, before, limit)
    override suspend fun send(accountId: String, conversationId: String, text: String) = remote.send(accountId, conversationId, text).also { if (it is Result.Success) dao.clear(accountId) }
    override suspend fun markRead(accountId: String, conversationId: String) = remote.markRead(accountId, conversationId).also { if (it is Result.Success) dao.clear(accountId) }

    override suspend fun toggleArchive(accountId: String, conversationId: String): Result<Unit, DataError.Network> =
        confirmedToggle(
            accountId = accountId,
            conversationId = conversationId,
            operation = { remote.toggleArchive(accountId, conversationId) },
            transform = { it.copy(archived = !it.archived) },
        )

    override suspend fun toggleMute(accountId: String, conversationId: String): Result<Unit, DataError.Network> =
        confirmedToggle(
            accountId = accountId,
            conversationId = conversationId,
            operation = { remote.toggleMute(accountId, conversationId) },
            transform = { it.copy(muted = !it.muted) },
        )

    private suspend fun confirmedToggle(
        accountId: String,
        conversationId: String,
        operation: suspend () -> Result<Unit, DataError.Network>,
        transform: (CachedConversation) -> CachedConversation,
    ): Result<Unit, DataError.Network> {
        val result = operation()
        if (result is Result.Success) {
            optimisticUpdate(accountId, conversationId, transform)
        }
        return result
    }

    private suspend fun optimisticUpdate(accountId: String, conversationId: String, transform: (CachedConversation) -> CachedConversation) {
        val row = dao.get(accountId) ?: return
        val list = runCatching { json.decodeFromString<List<CachedConversation>>(row.payload) }.getOrNull() ?: return
        var modified = false
        val updated = list.map { conv ->
            if (conv.id == conversationId) {
                modified = true
                transform(conv)
            } else {
                conv
            }
        }
        if (modified) {
            dao.upsert(row.copy(payload = json.encodeToString(updated), updatedAtEpochMillis = now()))
        }
    }

    // Always live: a badge poll gains nothing from an offline-cached count, and the underlying
    // GET /messaging call is already the cheapest one this feature makes.
    override suspend fun unreadCounts(accountId: String): Result<UnreadCounts, DataError.Network> = remote.unreadCounts(accountId)
}

private fun JsonElement.unwrap() = if (this is JsonObject && this["data"] != null) getValue("data") else this
private fun HttpResponse.error() = when (status.value) { 400 -> DataError.Network.BAD_REQUEST; 401 -> DataError.Network.UNAUTHORIZED; 403 -> DataError.Network.FORBIDDEN; 404 -> DataError.Network.NOT_FOUND; 409 -> DataError.Network.CONFLICT; 413 -> DataError.Network.PAYLOAD_TOO_LARGE; 429 -> DataError.Network.RATE_LIMITED; in 500..599 -> DataError.Network.SERVER; else -> DataError.Network.UNKNOWN }
private fun DataError.Network.allowsCache() = this == DataError.Network.OFFLINE || this == DataError.Network.TIMEOUT || this == DataError.Network.SERVER
private fun String.isSafeId() = length in 1..128 && all { it.isLetterOrDigit() || it == '-' || it == '_' }
private fun MessageDto.domain(): Message? { val stable = id?.takeIf(String::isSafeId) ?: return null; val value = text?.trim()?.takeIf(String::isNotEmpty) ?: return null; return Message(stable, value, senderId, createdAt?.takeIf { it > 0 }, messageType ?: "text") }
private fun ConversationDto.domain(accountId: String): Conversation? {
    val stable = id?.takeIf(String::isSafeId) ?: return null
    val me = participants.orEmpty().find { it.userId == accountId }
    val mappedLastMessage = lastMessage?.domain()
    if (lastMessage != null && mappedLastMessage == null) return null
    return Conversation(
        stable,
        chatType,
        title?.takeIf(String::isNotBlank) ?: "Conversation",
        mappedLastMessage,
        (me?.unreadCount ?: 0).coerceAtLeast(0),
        me?.muted == true,
        status == "archived",
        participants.orEmpty().map { Participant(it.userId, it.userType) },
    )
}
@Serializable private data class CachedMessage(val id: String, val text: String, val senderId: String? = null, val sentAt: Long? = null, val type: String)
@Serializable private data class CachedConversation(val id: String, val type: String? = null, val title: String, val last: CachedMessage? = null, val unread: Int, val muted: Boolean, val archived: Boolean, val participants: List<CachedParticipant>)
@Serializable private data class CachedParticipant(val id: String? = null, val type: String? = null)
private fun Message.cached() = CachedMessage(id, text, senderId, sentAtEpochMillis, type)
private fun CachedMessage.domain() = Message(id, text, senderId, sentAt, type)
private fun Conversation.cached() = CachedConversation(id, type, title, lastMessage?.cached(), unreadCount, muted, archived, participants.map { CachedParticipant(it.userId, it.userType) })
private fun CachedConversation.domain() = Conversation(id, type, title, last?.domain(), unread, muted, archived, participants.map { Participant(it.id, it.type) })
