package uz.tarmoqda.feature.profile.domain

import kotlin.math.roundToInt

data class CandidateProfile(
    val id: String,
    val firstName: String = "",
    val lastName: String = "",
    val headline: String = "",
    val avatarUrl: String? = null,
    val summary: String = "",
    val objective: String = "",
    val fieldId: Int? = null,
    val regionId: Int? = null,
    val birthdayEpochMillis: Long? = null,
    val address: String = "",
    val contact: ProfileContact? = null,
    val experience: List<Experience> = emptyList(),
    val education: List<Education> = emptyList(),
    val skills: List<String> = emptyList(),
    val languages: List<String> = emptyList(),
    val interests: List<String> = emptyList(),
    val jobPreference: JobPreference? = null,
    val visibility: String? = null,
)

data class ProfileContact(
    val website: String? = null,
    val linkedin: String? = null,
    val telegram: String? = null,
    val github: String? = null,
    val x: String? = null,
    val instagram: String? = null,
    val phone: String? = null,
)

data class Experience(
    val id: String? = null,
    val title: String = "",
    val company: String = "",
    val location: String = "",
    val startEpochMillis: Long? = null,
    val endEpochMillis: Long? = null,
    val current: Boolean = false,
    val description: String = "",
)

data class Education(
    val id: String? = null,
    val school: String = "",
    val degree: String = "",
    val fieldOfStudy: String = "",
    val startEpochMillis: Long? = null,
    val endEpochMillis: Long? = null,
    val grade: String = "",
    val description: String = "",
)

data class JobPreference(
    val jobType: Int? = null,
    val fieldIds: List<Int> = emptyList(),
    val regionIds: List<Int> = emptyList(),
    val minimumSalary: Int? = null,
    val maximumSalary: Int? = null,
    val remote: Boolean = false,
)

enum class ProfileSection { BASICS, SUMMARY, EXPERIENCE, EDUCATION, SKILLS, CONTACT, JOB_PREFERENCES }

data class ProfileCompletion(val percent: Int, val missing: List<ProfileSection>)

fun CandidateProfile?.completion(): ProfileCompletion {
    val checks = linkedMapOf(
        ProfileSection.BASICS to (this != null && firstName.isNotBlank() && headline.isNotBlank()),
        ProfileSection.SUMMARY to (this != null && summary.isNotBlank()),
        ProfileSection.EXPERIENCE to (this?.experience?.isNotEmpty() == true),
        ProfileSection.EDUCATION to (this?.education?.isNotEmpty() == true),
        ProfileSection.SKILLS to (this?.skills?.isNotEmpty() == true),
        ProfileSection.CONTACT to (this?.contact != null),
        ProfileSection.JOB_PREFERENCES to (this?.jobPreference != null),
    )
    val complete = checks.values.count(Boolean::not).let { checks.size - it }
    return ProfileCompletion(
        percent = ((complete.toDouble() / checks.size) * 100).roundToInt(),
        missing = checks.filterValues { !it }.keys.toList(),
    )
}
