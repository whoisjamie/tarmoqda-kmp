package uz.tarmoqda.feature.profile.data

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.plugins.HttpRequestTimeoutException
import io.ktor.client.request.forms.formData
import io.ktor.client.request.forms.submitFormWithBinaryData
import io.ktor.client.request.get
import io.ktor.client.request.put
import io.ktor.client.request.delete
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.Headers
import io.ktor.http.HttpHeaders
import io.ktor.http.contentType
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.CancellationException
import kotlinx.io.IOException
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.jsonPrimitive
import uz.tarmoqda.core.common.DataError
import uz.tarmoqda.core.common.Result
import uz.tarmoqda.core.network.unwrapEnvelope
import uz.tarmoqda.feature.profile.domain.CandidateProfile
import uz.tarmoqda.feature.profile.domain.Education
import uz.tarmoqda.feature.profile.domain.Experience
import uz.tarmoqda.feature.profile.domain.JobPreference
import uz.tarmoqda.feature.profile.domain.ProfileBasicsInput
import uz.tarmoqda.feature.profile.domain.ProfileContact
import uz.tarmoqda.feature.profile.domain.SkillsSnapshot

interface ProfileRemoteDataSource {
    suspend fun fetchProfile(): Result<CandidateProfile?, DataError.Network>
    suspend fun updateBasics(input: ProfileBasicsInput): Result<Unit, DataError.Network>
    suspend fun updateContact(contact: ProfileContact): Result<Unit, DataError.Network>
    suspend fun updateSkills(snapshot: SkillsSnapshot): Result<Unit, DataError.Network>
    suspend fun updateJobPreference(preference: JobPreference): Result<Unit, DataError.Network>
    suspend fun addExperience(experience: Experience): Result<Unit, DataError.Network>
    suspend fun deleteExperience(oneBasedIndex: Int): Result<Unit, DataError.Network>
    suspend fun addEducation(education: Education): Result<Unit, DataError.Network>
    suspend fun deleteEducation(oneBasedIndex: Int): Result<Unit, DataError.Network>
    suspend fun uploadAvatar(bytes: ByteArray, fileName: String, mimeType: String): Result<String, DataError.Network>
    suspend fun deleteAvatar(fileName: String): Result<Unit, DataError.Network>
}

class KtorProfileRemoteDataSource(private val client: HttpClient) : ProfileRemoteDataSource {
    override suspend fun fetchProfile(): Result<CandidateProfile?, DataError.Network> = safeRequest {
        val response = client.get("resume/me")
        when (response.status) {
            HttpStatusCode.NotFound -> Result.Success(null)
            HttpStatusCode.Unauthorized -> Result.Failure(DataError.Network.UNAUTHORIZED)
            HttpStatusCode.Forbidden -> Result.Failure(DataError.Network.FORBIDDEN)
            HttpStatusCode.TooManyRequests -> Result.Failure(DataError.Network.RATE_LIMITED)
            HttpStatusCode.OK, HttpStatusCode.Created, HttpStatusCode.Accepted, HttpStatusCode.NoContent -> {
                val data = response.body<JsonElement>().unwrapEnvelope()
                    ?: return@safeRequest Result.Failure(DataError.Network.SERIALIZATION)
                val resume = data["resume"] ?: data
                val dto = runCatching { json.decodeFromJsonElement(ProfileDto.serializer(), resume) }.getOrNull()
                    ?: return@safeRequest Result.Failure(DataError.Network.SERIALIZATION)
                val domain = dto.toDomain() ?: return@safeRequest Result.Failure(DataError.Network.SERIALIZATION)
                Result.Success(domain)
            }
            else -> if (response.status.value >= 500) Result.Failure(DataError.Network.SERVER)
            else Result.Failure(DataError.Network.UNKNOWN)
        }
    }

    override suspend fun updateBasics(input: ProfileBasicsInput) = mutation { client.put("resume/basics") { jsonBody(input.toRequestDto()) } }
    override suspend fun updateContact(contact: ProfileContact) = mutation { client.put("resume/contact") { jsonBody(contact.toDto()) } }
    override suspend fun updateSkills(snapshot: SkillsSnapshot) = mutation { client.put("resume/skills") { jsonBody(snapshot.toRequestDto()) } }
    override suspend fun updateJobPreference(preference: JobPreference) = mutation { client.put("resume/jobpref") { jsonBody(preference.toDto()) } }
    override suspend fun addExperience(experience: Experience) = mutation { client.put("resume/experience") { jsonBody(experience.toDto()) } }
    override suspend fun deleteExperience(oneBasedIndex: Int) = mutation { client.delete("resume/experience/$oneBasedIndex") }
    override suspend fun addEducation(education: Education) = mutation { client.put("resume/education") { jsonBody(education.toDto()) } }
    override suspend fun deleteEducation(oneBasedIndex: Int) = mutation { client.delete("resume/education/$oneBasedIndex") }

    override suspend fun uploadAvatar(bytes: ByteArray, fileName: String, mimeType: String): Result<String, DataError.Network> = safeRequest {
        val response = client.submitFormWithBinaryData(
            url = "upload/img/avatar",
            formData = formData {
                append("image", bytes, Headers.build {
                    append(HttpHeaders.ContentType, mimeType)
                    append(HttpHeaders.ContentDisposition, "filename=\"$fileName\"")
                })
            },
        )
        when (response.status.value) {
            in 200..299 -> {
                val url = response.body<JsonElement>().unwrapEnvelope()?.get("url")?.jsonPrimitive?.content
                if (url.isNullOrBlank()) Result.Failure(DataError.Network.SERIALIZATION) else Result.Success(url)
            }
            400, 422 -> Result.Failure(DataError.Network.BAD_REQUEST)
            401 -> Result.Failure(DataError.Network.UNAUTHORIZED)
            403 -> Result.Failure(DataError.Network.FORBIDDEN)
            413 -> Result.Failure(DataError.Network.PAYLOAD_TOO_LARGE)
            429 -> Result.Failure(DataError.Network.RATE_LIMITED)
            in 500..599 -> Result.Failure(DataError.Network.SERVER)
            else -> Result.Failure(DataError.Network.UNKNOWN)
        }
    }

    override suspend fun deleteAvatar(fileName: String) = mutation { client.delete("upload/img/avatar/$fileName") }

    private suspend fun mutation(call: suspend () -> io.ktor.client.statement.HttpResponse): Result<Unit, DataError.Network> = safeRequest {
        val response = call()
        when (response.status.value) {
            in 200..299 -> Result.Success(Unit)
            400, 422 -> Result.Failure(DataError.Network.BAD_REQUEST)
            401 -> Result.Failure(DataError.Network.UNAUTHORIZED)
            403 -> Result.Failure(DataError.Network.FORBIDDEN)
            404 -> Result.Failure(DataError.Network.NOT_FOUND)
            409 -> Result.Failure(DataError.Network.CONFLICT)
            429 -> Result.Failure(DataError.Network.RATE_LIMITED)
            in 500..599 -> Result.Failure(DataError.Network.SERVER)
            else -> Result.Failure(DataError.Network.UNKNOWN)
        }
    }

    private companion object {
        val json = Json { ignoreUnknownKeys = true; explicitNulls = false }
    }
}

private inline fun <reified T> io.ktor.client.request.HttpRequestBuilder.jsonBody(value: T) {
    contentType(ContentType.Application.Json)
    setBody(value)
}

private suspend inline fun <T> safeRequest(block: () -> Result<T, DataError.Network>): Result<T, DataError.Network> = try {
    block()
} catch (cancelled: CancellationException) {
    throw cancelled
} catch (_: HttpRequestTimeoutException) {
    Result.Failure(DataError.Network.TIMEOUT)
} catch (_: IOException) {
    Result.Failure(DataError.Network.OFFLINE)
} catch (_: SerializationException) {
    Result.Failure(DataError.Network.SERIALIZATION)
} catch (_: Exception) {
    Result.Failure(DataError.Network.UNKNOWN)
}
