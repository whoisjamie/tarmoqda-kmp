package uz.tarmoqda.feature.profile.domain

import kotlin.test.Test
import kotlin.test.assertEquals

class ProfileCompletionTest {
    @Test
    fun emptyProfileReportsEverySectionMissing() {
        val result = null.completion()
        assertEquals(0, result.percent)
        assertEquals(ProfileSection.entries, result.missing)
    }

    @Test
    fun completedProfileScoresOneHundred() {
        val profile = CandidateProfile(
            id = "r1", firstName = "Ali", headline = "Engineer", summary = "Summary",
            experience = listOf(Experience(title = "Engineer")),
            education = listOf(Education(school = "University")),
            skills = listOf("Kotlin"),
            contact = ProfileContact(telegram = "@ali"),
            jobPreference = JobPreference(jobType = 1),
        )
        assertEquals(ProfileCompletion(100, emptyList()), profile.completion())
    }

    @Test
    fun emptyContactAndPreferencesObjectsStillCountAsMissing() {
        val profile = CandidateProfile(
            id = "r1", firstName = "Ali", headline = "Engineer", summary = "Summary",
            experience = listOf(Experience(title = "Engineer")),
            education = listOf(Education(school = "University")),
            skills = listOf("Kotlin"),
            contact = ProfileContact(),
            jobPreference = JobPreference(),
        )
        val result = profile.completion()
        assertEquals(listOf(ProfileSection.CONTACT, ProfileSection.JOB_PREFERENCES), result.missing)
        assertEquals(71, result.percent)
    }

    @Test
    fun remoteOnlyPreferenceCountsAsExpressed() {
        val profile = CandidateProfile(id = "r1", jobPreference = JobPreference(remote = true))
        val result = profile.completion()
        assertEquals(false, ProfileSection.JOB_PREFERENCES in result.missing)
    }
}
