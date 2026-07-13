package uz.tarmoqda.feature.messaging.domain

import uz.tarmoqda.core.common.DataError
import uz.tarmoqda.core.common.Result

data class Participant(val userId: String?, val userType: String?)
data class Message(val id: String, val text: String, val senderId: String?, val sentAtEpochMillis: Long?, val type: String = "text")
data class Conversation(val id: String, val type: String?, val title: String, val lastMessage: Message?, val unreadCount: Int, val muted: Boolean, val archived: Boolean, val participants: List<Participant>)
data class ConversationSnapshot(val items: List<Conversation>, val fromCache: Boolean = false, val cachedAtEpochMillis: Long? = null, val isStale: Boolean = false)

interface MessagingRepository {
    suspend fun conversations(accountId: String): Result<ConversationSnapshot, DataError.Network>
    suspend fun send(accountId: String, conversationId: String, text: String): Result<Message, DataError.Network>
    suspend fun markRead(accountId: String, conversationId: String): Result<Unit, DataError.Network>
    suspend fun toggleArchive(accountId: String, conversationId: String): Result<Unit, DataError.Network>
}

enum class DeliveryState { PENDING, SENT, FAILED }
data class ChatMessage(val stableKey: String, val serverId: String?, val text: String, val mine: Boolean, val sentAtEpochMillis: Long?, val delivery: DeliveryState)
