package uz.tarmoqda.feature.auth.data

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement
import uz.tarmoqda.core.network.firstString
import uz.tarmoqda.core.network.preferredTokenSource
import uz.tarmoqda.core.network.unwrapEnvelope
import uz.tarmoqda.feature.auth.domain.AuthSession

@Serializable
data class SignInRequestDto(val phone: String, val password: String)

@Serializable data class PhoneRequestDto(val phone: String)
@Serializable data class OtpRequestDto(val phone: String, val otp: String)
@Serializable data class ResetPasswordRequestDto(val phone: String, val password: String)
@Serializable
data class CreateAccountRequestDto(
    val first: String,
    val last: String,
    val phone: String,
    val username: String,
    val password: String,
)

@Serializable
data class AuthTokensDto(
    @SerialName("accessToken") val accessToken: String,
    @SerialName("refreshToken") val refreshToken: String,
    val userId: String? = null,
) {
    fun toDomain() = AuthSession(userId = userId, accessToken = accessToken, refreshToken = refreshToken)

    companion object {
        fun fromApi(element: JsonElement): AuthTokensDto? {
            val data = element.unwrapEnvelope() ?: return null
            val source = data.preferredTokenSource()
            val access = source.firstString("accessToken", "access_token", "access", "token") ?: return null
            val refresh = source.firstString("refreshToken", "refresh_token", "refresh") ?: return null
            return AuthTokensDto(access, refresh, data.firstString("userId", "uid", "id"))
        }
    }
}
