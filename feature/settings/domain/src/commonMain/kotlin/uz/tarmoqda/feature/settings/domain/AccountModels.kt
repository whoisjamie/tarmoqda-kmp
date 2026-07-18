package uz.tarmoqda.feature.settings.domain

import uz.tarmoqda.core.common.DataError
import uz.tarmoqda.core.common.EmptyResult
import uz.tarmoqda.core.common.Error
import uz.tarmoqda.core.common.Result

/**
 * Notification-delivery channel toggles, stored server-side under the client account's
 * `settings.notifications`. Defaults mirror the backend schema's own defaults (all enabled).
 */
data class NotificationPreferences(
    val push: Boolean = true,
    val email: Boolean = true,
    val sms: Boolean = true,
    val messages: Boolean = true,
    val applicationUpdates: Boolean = true,
    val interviews: Boolean = true,
)

/**
 * Account-level identity fields from the `Client` record — distinct from the candidate resume
 * ([uz.tarmoqda.feature.profile.domain.CandidateProfile], a separate document).
 *
 * [backendLanguageCode] and [backendThemeMode] are opaque, preserved byte-for-value on writes:
 * `PUT /client/me` replaces the whole `settings` object rather than merging individual keys, and
 * this client manages language/theme purely on-device via [uz.tarmoqda.core.preferences.AppPreferences],
 * so these must be round-tripped unchanged to avoid clobbering values another client may have set.
 */
data class AccountProfile(
    val email: String?,
    val notificationPreferences: NotificationPreferences,
    val backendLanguageCode: String? = null,
    val backendThemeMode: String? = null,
)

enum class AccountField { EMAIL }

sealed interface AccountMutationError : Error {
    data class Validation(val fields: Set<AccountField>) : AccountMutationError
    data class Data(val error: DataError) : AccountMutationError
}

interface AccountRepository {
    suspend fun fetch(): Result<AccountProfile, DataError.Network>

    /** Sends the complete [profile] snapshot; callers must include every field, not just the changed one. */
    suspend fun update(profile: AccountProfile): EmptyResult<AccountMutationError>
}
