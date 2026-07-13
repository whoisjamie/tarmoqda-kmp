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
            skills = listOf("Kotlin"), contact = ProfileContact(), jobPreference = JobPreference(),
        )
        assertEquals(ProfileCompletion(100, emptyList()), profile.completion())
    }
}
