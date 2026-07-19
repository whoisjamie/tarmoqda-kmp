package uz.tarmoqda.feature.settings.domain

import uz.tarmoqda.core.common.DataError
import uz.tarmoqda.core.common.EmptyResult
import uz.tarmoqda.core.common.Error

/** Fields of a support inquiry that can fail client-side validation. */
enum class SupportField { NAME, EMAIL, TEXT }

sealed interface SupportError : Error {
    data class Validation(val fields: Set<SupportField>) : SupportError
    data class Data(val error: DataError.Network) : SupportError
}

/**
 * Sends support/contact inquiries to the backend's public inquiry endpoint
 * (`POST /open/contact`). Unauthenticated; the backend rate-limits per device/email,
 * surfaced as [DataError.Network.RATE_LIMITED] inside [SupportError.Data].
 */
interface SupportRepository {
    /**
     * Submits an inquiry. Inputs are trimmed; limits mirror the backend schema:
     * name 1–100 chars, valid email, text 1–3000 chars.
     */
    suspend fun submitInquiry(name: String, email: String, text: String): EmptyResult<SupportError>
}
