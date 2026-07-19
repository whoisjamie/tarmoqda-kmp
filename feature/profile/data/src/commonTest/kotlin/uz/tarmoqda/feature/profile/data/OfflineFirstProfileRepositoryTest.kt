package uz.tarmoqda.feature.profile.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.runTest
import uz.tarmoqda.core.common.DataError
import uz.tarmoqda.core.common.Result
import uz.tarmoqda.core.database.CachedResumeDao
import uz.tarmoqda.core.database.CachedResumeEntity
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.test.assertIs
import uz.tarmoqda.feature.profile.domain.*

class OfflineFirstProfileRepositoryTest {
    @Test
    fun refreshedProfileIsVisibleOnlyToOwningAccount() = runTest {
        val dao = MemoryResumeDao()
        val repository = OfflineFirstProfileRepository(
            remote = FakeRemote(Result.Success(CandidateProfile(id = "resume-1", firstName = "Ali"))),
            dao = dao,
            nowEpochMillis = { 1_000L },
        )

        assertEquals(Result.Success(Unit), repository.refresh("account-a"))
        assertEquals("Ali", repository.observe("account-a").first().profile?.firstName)
        assertNull(repository.observe("account-b").first().profile)
    }

    @Test
    fun offlineRefreshKeepsCachedProfileAndMarksSnapshotOffline() = runTest {
        val dao = MemoryResumeDao()
        val success = OfflineFirstProfileRepository(FakeRemote(Result.Success(CandidateProfile(id = "r1"))), dao) { 1_000L }
        success.refresh("account-a")
        val offline = OfflineFirstProfileRepository(FakeRemote(Result.Failure(DataError.Network.OFFLINE)), dao) { 2_000L }

        assertEquals(Result.Failure(DataError.Network.OFFLINE), offline.refresh("account-a"))
        val snapshot = offline.observe("account-a").first()
        assertEquals("r1", snapshot.profile?.id)
        assertTrue(snapshot.isOffline)
        assertFalse(snapshot.isRefreshing)
    }

    @Test
    fun skillsMutationSendsAllNormalizedArraysAndRefreshesCache() = runTest {
        val remote = RecordingRemote()
        val dao = MemoryResumeDao()
        val repository = OfflineFirstProfileRepository(remote, dao) { 1_000L }

        val result = repository.updateSkills(
            "account-a",
            SkillsSnapshot(listOf(" Kotlin ", "Kotlin"), listOf(" Uzbek "), listOf(" Mobile ")),
        )

        assertEquals(Result.Success(Unit), result)
        assertEquals(SkillsSnapshot(listOf("Kotlin"), listOf("Uzbek"), listOf("Mobile")), remote.skills)
        assertEquals(1, remote.fetchCount)
    }

    @Test
    fun removeAvatarSendsBareFileNameAndRefreshesCache() = runTest {
        val remote = RecordingRemote()
        val repository = OfflineFirstProfileRepository(remote, MemoryResumeDao()) { 1_000L }

        assertEquals(Result.Success(Unit), repository.removeAvatar("account-a", "assets/avatar/pic-1.png"))
        assertEquals(listOf("pic-1.png"), remote.deletedAvatars)
        assertEquals(1, remote.fetchCount) // successful mutation refreshes the cached profile

        val invalid = repository.removeAvatar("account-a", "assets/avatar/")
        assertIs<Result.Failure<ProfileMutationError>>(invalid)
        assertEquals(listOf("pic-1.png"), remote.deletedAvatars) // nothing extra sent
    }

    @Test
    fun invalidOneBasedIndexNeverCallsServer() = runTest {
        val remote = RecordingRemote()
        val repository = OfflineFirstProfileRepository(remote, MemoryResumeDao()) { 1_000L }

        val result = repository.deleteExperience("account-a", 0)

        val error = assertIs<Result.Failure<ProfileMutationError>>(result).error
        assertEquals(setOf(ProfileField.INDEX), assertIs<ProfileMutationError.Validation>(error).fields)
        assertEquals(0, remote.deleteExperienceCount)
    }
}

private class RecordingRemote : ProfileRemoteDataSource {
    var skills: SkillsSnapshot? = null
    val deletedAvatars = mutableListOf<String>()
    var fetchCount = 0
    var deleteExperienceCount = 0
    override suspend fun fetchProfile(): Result<CandidateProfile?, DataError.Network> { fetchCount++; return Result.Success(CandidateProfile("r1")) }
    override suspend fun updateSkills(snapshot: SkillsSnapshot): Result<Unit, DataError.Network> { skills = snapshot; return Result.Success(Unit) }
    override suspend fun deleteExperience(oneBasedIndex: Int): Result<Unit, DataError.Network> { deleteExperienceCount++; return Result.Success(Unit) }
    override suspend fun updateBasics(input: ProfileBasicsInput) = Result.Success(Unit)
    override suspend fun updateContact(contact: ProfileContact) = Result.Success(Unit)
    override suspend fun updateJobPreference(preference: JobPreference) = Result.Success(Unit)
    override suspend fun addExperience(experience: Experience) = Result.Success(Unit)
    override suspend fun addEducation(education: Education) = Result.Success(Unit)
    override suspend fun deleteEducation(oneBasedIndex: Int) = Result.Success(Unit)
    override suspend fun uploadAvatar(bytes: ByteArray, fileName: String, mimeType: String) = Result.Success("assets/avatar/x.png")
    override suspend fun deleteAvatar(fileName: String): Result<Unit, DataError.Network> { deletedAvatars += fileName; return Result.Success(Unit) }
}

private class FakeRemote(private val result: Result<CandidateProfile?, DataError.Network>) : ProfileRemoteDataSource {
    val deletedAvatars = mutableListOf<String>()
    override suspend fun fetchProfile() = result
    override suspend fun updateBasics(input: uz.tarmoqda.feature.profile.domain.ProfileBasicsInput) = Result.Success(Unit)
    override suspend fun updateContact(contact: uz.tarmoqda.feature.profile.domain.ProfileContact) = Result.Success(Unit)
    override suspend fun updateSkills(snapshot: uz.tarmoqda.feature.profile.domain.SkillsSnapshot) = Result.Success(Unit)
    override suspend fun updateJobPreference(preference: uz.tarmoqda.feature.profile.domain.JobPreference) = Result.Success(Unit)
    override suspend fun addExperience(experience: uz.tarmoqda.feature.profile.domain.Experience) = Result.Success(Unit)
    override suspend fun deleteExperience(oneBasedIndex: Int) = Result.Success(Unit)
    override suspend fun addEducation(education: uz.tarmoqda.feature.profile.domain.Education) = Result.Success(Unit)
    override suspend fun deleteEducation(oneBasedIndex: Int) = Result.Success(Unit)
    override suspend fun uploadAvatar(bytes: ByteArray, fileName: String, mimeType: String) = Result.Success("assets/avatar/x.png")
    override suspend fun deleteAvatar(fileName: String): Result<Unit, DataError.Network> { deletedAvatars += fileName; return Result.Success(Unit) }
}

private class MemoryResumeDao : CachedResumeDao {
    private val rows = MutableStateFlow<Map<String, CachedResumeEntity>>(emptyMap())
    override fun observe(accountId: String): Flow<CachedResumeEntity?> = rows.map { it[accountId] }
    override suspend fun get(accountId: String) = rows.value[accountId]
    override suspend fun upsert(entity: CachedResumeEntity) { rows.value += entity.accountId to entity }
    override suspend fun delete(accountId: String) { rows.value -= accountId }
    override suspend fun clearAll() { rows.value = emptyMap() }
}
