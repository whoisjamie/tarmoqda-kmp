package uz.tarmoqda.feature.profile.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import uz.tarmoqda.core.common.DataError
import uz.tarmoqda.core.common.EmptyResult
import uz.tarmoqda.core.common.Result
import uz.tarmoqda.core.common.map
import uz.tarmoqda.core.database.CachedResumeDao
import uz.tarmoqda.core.database.CachedResumeEntity
import uz.tarmoqda.feature.profile.domain.ProfileRepository
import uz.tarmoqda.feature.profile.domain.ProfileSnapshot
import uz.tarmoqda.feature.profile.domain.Education
import uz.tarmoqda.feature.profile.domain.Experience
import uz.tarmoqda.feature.profile.domain.JobPreference
import uz.tarmoqda.feature.profile.domain.ProfileBasicsInput
import uz.tarmoqda.feature.profile.domain.ProfileContact
import uz.tarmoqda.feature.profile.domain.ProfileField
import uz.tarmoqda.feature.profile.domain.ProfileMutationError
import uz.tarmoqda.feature.profile.domain.SkillsSnapshot

class OfflineFirstProfileRepository(
    private val remote: ProfileRemoteDataSource,
    private val dao: CachedResumeDao,
    private val nowEpochMillis: () -> Long,
) : ProfileRepository {
    private val refreshStates = MutableStateFlow<Map<String, RefreshState>>(emptyMap())

    override fun observe(accountId: String): Flow<ProfileSnapshot> =
        combine(dao.observe(accountId), refreshStates) { entity, states ->
            val state = states[accountId] ?: RefreshState()
            val profile = entity?.payload?.let { payload ->
                runCatching { json.decodeFromString(ProfileDto.serializer(), payload).toDomain() }.getOrNull()
            }
            val age = entity?.let { nowEpochMillis() - it.updatedAtEpochMillis }
            ProfileSnapshot(
                profile = profile,
                isRefreshing = state.refreshing,
                isOffline = state.offline,
                isStale = entity != null && (profile == null && entity.payload != null || age != null && age > STALE_AFTER_MILLIS),
                lastUpdatedEpochMillis = entity?.updatedAtEpochMillis,
            )
        }

    override suspend fun refresh(accountId: String): EmptyResult<DataError> {
        if (accountId.isBlank()) return Result.Failure(DataError.Local.NOT_FOUND)
        updateState(accountId) { it.copy(refreshing = true, offline = false) }
        return when (val result = remote.fetchProfile()) {
            is Result.Success -> try {
                dao.upsert(
                    CachedResumeEntity(
                        accountId = accountId,
                        payload = result.data?.toDto()?.let { json.encodeToString(it) },
                        updatedAtEpochMillis = nowEpochMillis(),
                    ),
                )
                updateState(accountId) { RefreshState() }
                Result.Success(Unit)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                updateState(accountId) { it.copy(refreshing = false) }
                Result.Failure(DataError.Local.UNKNOWN)
            }
            is Result.Failure -> {
                updateState(accountId) { it.copy(refreshing = false, offline = result.error == DataError.Network.OFFLINE) }
                Result.Failure(result.error)
            }
        }
    }

    override suspend fun clear(accountId: String): EmptyResult<DataError.Local> = try {
        dao.delete(accountId)
        refreshStates.update { it - accountId }
        Result.Success(Unit)
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (_: Exception) {
        Result.Failure(DataError.Local.UNKNOWN)
    }

    override suspend fun updateBasics(accountId: String, input: ProfileBasicsInput): EmptyResult<ProfileMutationError> {
        val invalid = buildSet {
            if (input.resumeId.isBlank()) add(ProfileField.RESUME_ID)
            if (input.firstName.isBlank()) add(ProfileField.FIRST_NAME)
            if (input.headline.isBlank()) add(ProfileField.HEADLINE)
        }
        return mutate(accountId, invalid) { remote.updateBasics(input.normalized()) }
    }

    override suspend fun updateContact(accountId: String, contact: ProfileContact) =
        mutate(accountId) { remote.updateContact(contact.normalized()) }

    override suspend fun updateSkills(accountId: String, snapshot: SkillsSnapshot) =
        mutate(accountId) { remote.updateSkills(snapshot.normalized()) }

    override suspend fun updateJobPreference(accountId: String, preference: JobPreference): EmptyResult<ProfileMutationError> {
        val minimumSalary = preference.minimumSalary
        val maximumSalary = preference.maximumSalary
        val invalid = if (minimumSalary != null && maximumSalary != null &&
            minimumSalary > maximumSalary
        ) setOf(ProfileField.SALARY_RANGE) else emptySet()
        return mutate(accountId, invalid) { remote.updateJobPreference(preference) }
    }

    override suspend fun addExperience(accountId: String, experience: Experience): EmptyResult<ProfileMutationError> {
        val start = experience.startEpochMillis
        val end = experience.endEpochMillis
        val invalid = buildSet {
            if (experience.title.isBlank()) add(ProfileField.EXPERIENCE_TITLE)
            if (experience.company.isBlank()) add(ProfileField.COMPANY)
            if (start != null && end != null && start > end) add(ProfileField.DATE_RANGE)
        }
        return mutate(accountId, invalid) { remote.addExperience(experience.normalized()) }
    }

    override suspend fun deleteExperience(accountId: String, oneBasedIndex: Int) =
        mutate(accountId, if (oneBasedIndex < 1) setOf(ProfileField.INDEX) else emptySet()) {
            remote.deleteExperience(oneBasedIndex)
        }

    override suspend fun addEducation(accountId: String, education: Education): EmptyResult<ProfileMutationError> {
        val start = education.startEpochMillis
        val end = education.endEpochMillis
        val invalid = buildSet {
            if (education.school.isBlank()) add(ProfileField.SCHOOL)
            if (education.degree.isBlank()) add(ProfileField.DEGREE)
            if (start != null && end != null && start > end) add(ProfileField.DATE_RANGE)
        }
        return mutate(accountId, invalid) { remote.addEducation(education.normalized()) }
    }

    override suspend fun deleteEducation(accountId: String, oneBasedIndex: Int) =
        mutate(accountId, if (oneBasedIndex < 1) setOf(ProfileField.INDEX) else emptySet()) {
            remote.deleteEducation(oneBasedIndex)
        }

    override suspend fun uploadAvatar(accountId: String, bytes: ByteArray, fileName: String, mimeType: String) =
        mutate(accountId) { remote.uploadAvatar(bytes, fileName, mimeType).map { } }

    override suspend fun removeAvatar(accountId: String, avatarUrl: String) =
        mutate(accountId) {
            // Stored form is "assets/avatar/<fileName>"; the delete endpoint takes the bare name.
            val fileName = avatarUrl.substringAfterLast('/').takeIf(String::isNotBlank)
                ?: return@mutate Result.Failure(DataError.Network.BAD_REQUEST)
            remote.deleteAvatar(fileName)
        }

    private suspend fun mutate(
        accountId: String,
        invalidFields: Set<ProfileField> = emptySet(),
        remoteCall: suspend () -> Result<Unit, DataError.Network>,
    ): EmptyResult<ProfileMutationError> {
        val invalid = if (accountId.isBlank()) invalidFields + ProfileField.ACCOUNT else invalidFields
        if (invalid.isNotEmpty()) return Result.Failure(ProfileMutationError.Validation(invalid))
        return when (val result = remoteCall()) {
            is Result.Failure -> Result.Failure(ProfileMutationError.Data(result.error))
            is Result.Success -> {
                refresh(accountId)
                Result.Success(Unit)
            }
        }
    }

    private fun updateState(accountId: String, transform: (RefreshState) -> RefreshState) {
        refreshStates.update { current -> current + (accountId to transform(current[accountId] ?: RefreshState())) }
    }

    private data class RefreshState(val refreshing: Boolean = false, val offline: Boolean = false)

    private companion object {
        const val STALE_AFTER_MILLIS = 24L * 60 * 60 * 1000
        val json = Json { ignoreUnknownKeys = true; explicitNulls = false }
    }
}

private fun ProfileBasicsInput.normalized() = copy(
    resumeId = resumeId.trim(), firstName = firstName.trim(), lastName = lastName.trim(),
    headline = headline.trim(), summary = summary.trim(), address = address.trim(),
)
private fun ProfileContact.normalized() = copy(
    website = website?.trim()?.takeIf(String::isNotEmpty), linkedin = linkedin?.trim()?.takeIf(String::isNotEmpty),
    telegram = telegram?.trim()?.takeIf(String::isNotEmpty), github = github?.trim()?.takeIf(String::isNotEmpty),
    x = x?.trim()?.takeIf(String::isNotEmpty), instagram = instagram?.trim()?.takeIf(String::isNotEmpty),
    phone = phone?.trim()?.takeIf(String::isNotEmpty),
)
private fun SkillsSnapshot.normalized() = copy(
    skills = skills.map(String::trim).filter(String::isNotEmpty).distinct(),
    languages = languages.map(String::trim).filter(String::isNotEmpty).distinct(),
    interests = interests.map(String::trim).filter(String::isNotEmpty).distinct(),
)
private fun Experience.normalized() = copy(
    title = title.trim(), company = company.trim(), location = location.trim(), description = description.trim(),
)
private fun Education.normalized() = copy(
    school = school.trim(), degree = degree.trim(), fieldOfStudy = fieldOfStudy.trim(),
    grade = grade.trim(), description = description.trim(),
)
