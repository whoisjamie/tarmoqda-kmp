package uz.tarmoqda.feature.profile.domain

import kotlinx.coroutines.flow.Flow
import uz.tarmoqda.core.common.DataError
import uz.tarmoqda.core.common.EmptyResult
import uz.tarmoqda.core.common.Error

data class ProfileSnapshot(
    val profile: CandidateProfile?,
    val isRefreshing: Boolean = false,
    val isOffline: Boolean = false,
    val isStale: Boolean = false,
    val lastUpdatedEpochMillis: Long? = null,
)

interface ProfileRepository {
    fun observe(accountId: String): Flow<ProfileSnapshot>
    suspend fun refresh(accountId: String): EmptyResult<DataError>
    suspend fun clear(accountId: String): EmptyResult<DataError.Local>
    suspend fun updateBasics(accountId: String, input: ProfileBasicsInput): EmptyResult<ProfileMutationError>
    suspend fun updateContact(accountId: String, contact: ProfileContact): EmptyResult<ProfileMutationError>
    suspend fun updateSkills(accountId: String, snapshot: SkillsSnapshot): EmptyResult<ProfileMutationError>
    suspend fun updateJobPreference(accountId: String, preference: JobPreference): EmptyResult<ProfileMutationError>
    suspend fun addExperience(accountId: String, experience: Experience): EmptyResult<ProfileMutationError>
    suspend fun deleteExperience(accountId: String, oneBasedIndex: Int): EmptyResult<ProfileMutationError>
    suspend fun addEducation(accountId: String, education: Education): EmptyResult<ProfileMutationError>
    suspend fun deleteEducation(accountId: String, oneBasedIndex: Int): EmptyResult<ProfileMutationError>
    suspend fun uploadAvatar(accountId: String, bytes: ByteArray, fileName: String, mimeType: String): EmptyResult<ProfileMutationError>

    /**
     * Removes the candidate's current avatar. [avatarUrl] must be the stored avatar URL from the
     * profile snapshot; the backend only deletes the image attached to the caller's own record.
     */
    suspend fun removeAvatar(accountId: String, avatarUrl: String): EmptyResult<ProfileMutationError>
}

data class ProfileBasicsInput(
    val resumeId: String,
    val firstName: String,
    val lastName: String,
    val headline: String,
    val summary: String,
    val address: String,
)

data class SkillsSnapshot(
    val skills: List<String>,
    val languages: List<String>,
    val interests: List<String>,
)

enum class ProfileField { ACCOUNT, RESUME_ID, FIRST_NAME, HEADLINE, EXPERIENCE_TITLE, COMPANY, SCHOOL, DEGREE, INDEX, SALARY_RANGE, DATE_RANGE }

sealed interface ProfileMutationError : Error {
    data class Validation(val fields: Set<ProfileField>) : ProfileMutationError
    data class Data(val error: DataError) : ProfileMutationError
}
