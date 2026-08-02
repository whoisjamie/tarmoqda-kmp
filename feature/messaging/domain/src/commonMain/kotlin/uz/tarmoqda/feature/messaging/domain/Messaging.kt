package uz.tarmoqda.feature.messaging.domain

import uz.tarmoqda.core.common.DataError
import uz.tarmoqda.core.common.Result

/**
 * A participant in a [Conversation].
 *
 * Both fields are nullable because the backend may omit identifiers for
 * system-generated participants or anonymous employer placeholders.
 */
data class Participant(val userId: String?, val userType: String?)

/**
 * A single message within a conversation.
 *
 * @property id Server-assigned stable identifier (validated as a safe ID on deserialization).
 * @property text Message body — always trimmed and non-empty after mapping from DTO.
 * @property senderId Nullable sender reference; `null` for system-generated messages.
 * @property sentAtEpochMillis Server timestamp in epoch milliseconds; `null` if the backend omitted it.
 * @property type Wire-format message type (e.g. "text"). Defaults to `"text"`.
 */
data class Message(val id: String, val text: String, val senderId: String?, val sentAtEpochMillis: Long?, val type: String = "text")

/**
 * An employer–candidate conversation containing its latest message and read state.
 *
 * @property id Unique conversation identifier from the backend.
 * @property type Backend-assigned chat type (e.g. "direct").
 * @property title Display title — falls back to "Conversation" when the backend supplies none.
 * @property lastMessage Most recent [Message] in this conversation; `null` if no messages exist.
 * @property unreadCount Number of unread messages, clamped to ≥ 0.
 * @property muted Whether the candidate has muted notifications for this conversation.
 * @property archived Whether the conversation is archived by the candidate.
 * @property participants List of [Participant]s in this conversation.
 */
data class Conversation(val id: String, val type: String?, val title: String, val lastMessage: Message?, val unreadCount: Int, val muted: Boolean, val archived: Boolean, val participants: List<Participant>)

/**
 * A point-in-time snapshot of conversations returned by [MessagingRepository.conversations].
 *
 * Supports offline-first semantics by tracking cache provenance.
 *
 * @property items Conversations sorted by most-recent message descending.
 * @property fromCache `true` when this snapshot was served from the local Room cache.
 * @property cachedAtEpochMillis Timestamp of the cache row, or `null` for fresh network data.
 * @property isStale `true` when the cache age exceeds the freshness threshold.
 */
data class ConversationSnapshot(val items: List<Conversation>, val fromCache: Boolean = false, val cachedAtEpochMillis: Long? = null, val isStale: Boolean = false)

/**
 * A page of a conversation's message history, ascending by [Message.sentAtEpochMillis]
 * (oldest first — matches the wire order from `GET /messaging/:id/messages`).
 *
 * @property total Total message count in the conversation, independent of page size.
 * @property hasMore Whether older messages exist before the oldest item in [messages].
 */
data class MessagePage(val messages: List<Message>, val total: Int, val hasMore: Boolean)

/**
 * Repository contract for the messaging feature.
 *
 * All methods require a validated [accountId]; blank values return [DataError.Network.UNAUTHORIZED].
 * Implementations follow the offline-first pattern: network-first with Room cache fallback.
 */
interface MessagingRepository {
    /** Fetches all conversations for [accountId], sorted by last-message recency. */
    suspend fun conversations(accountId: String): Result<ConversationSnapshot, DataError.Network>

    /**
     * Fetches a page of message history for [conversationId], ascending by send time.
     *
     * @param before When set, only messages strictly older than this epoch-millis timestamp are
     *   returned (used to page backward into older history); `null` fetches the most recent page.
     * @param limit Page size, 1–100.
     */
    suspend fun history(accountId: String, conversationId: String, before: Long?, limit: Int = 50): Result<MessagePage, DataError.Network>

    /**
     * Sends a text message to a conversation.
     *
     * @param text Raw input; will be trimmed. Must be 1–4000 chars after trim.
     * @return The server-acknowledged [Message] on success.
     */
    suspend fun send(accountId: String, conversationId: String, text: String): Result<Message, DataError.Network>

    /** Marks all messages in [conversationId] as read. */
    suspend fun markRead(accountId: String, conversationId: String): Result<Unit, DataError.Network>

    /** Toggles the archive state of [conversationId]. */
    suspend fun toggleArchive(accountId: String, conversationId: String): Result<Unit, DataError.Network>

    /**
     * Toggles this account's mute flag for [conversationId].
     *
     * Muting only affects notification/badge behavior ([unreadCounts] excludes muted
     * conversations); it does not mark anything read.
     */
    suspend fun toggleMute(accountId: String, conversationId: String): Result<Unit, DataError.Network>

    /**
     * Lightweight unread counts for frequent polling (e.g. Home badges).
     *
     * Served by the backend's combined polling endpoint (`GET /messaging`), which returns both
     * unread conversations and unread notifications in a single response — hence this one call
     * carries the notification count too, so pollers don't fetch the same endpoint twice.
     * Muted and archived conversations do not contribute to [UnreadCounts.messages].
     */
    suspend fun unreadCounts(accountId: String): Result<UnreadCounts, DataError.Network>
}

/**
 * Badge counts from the combined polling endpoint.
 *
 * @property messages Total unread messages across non-archived, non-muted conversations.
 * @property notifications Number of unread notifications.
 */
data class UnreadCounts(val messages: Int, val notifications: Int)

/**
 * Client-side delivery lifecycle of a chat message.
 *
 * - [PENDING]: Message is stored locally or in-flight to the server.
 * - [SENT]: Server has acknowledged receipt (does **not** imply the recipient read it).
 * - [FAILED]: Delivery attempt failed; the user can retry or cancel.
 */
enum class DeliveryState { PENDING, SENT, FAILED }

/**
 * Presentation-oriented chat message that tracks local delivery lifecycle.
 *
 * @property stableKey Client-generated unique key (e.g. `"local-{timestamp}-{seq}"`)
 *   used as the Compose `LazyColumn` key. Survives retry cycles.
 * @property serverId Server-assigned ID once acknowledged; `null` while [PENDING][DeliveryState.PENDING].
 * @property mine `true` when the current user authored the message.
 * @property delivery Current [DeliveryState] — drives retry/cancel affordances in the UI.
 */
data class ChatMessage(val stableKey: String, val serverId: String?, val text: String, val mine: Boolean, val sentAtEpochMillis: Long?, val delivery: DeliveryState)
