package uz.tarmoqda.feature.profile.domain

import kotlin.math.roundToInt

// --- Domain models for the candidate profile feature ---
// These types are pure Kotlin with no platform, framework, or serialization dependencies.
// Data and presentation layers map to/from these types at their respective boundaries.

/**
 * Complete candidate resume/profile as understood by the domain layer.
 *
 * [id] is the stable backend resume ID (`_id`); a profile without it is considered malformed.
 * [fieldId] and [regionId] remain opaque backend numeric codes until lookup endpoints are confirmed.
 */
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

/** Social/contact links attached to the candidate profile. All fields are optional free-text. */
data class ProfileContact(
    val website: String? = null,
    val linkedin: String? = null,
    val telegram: String? = null,
    val github: String? = null,
    val x: String? = null,
    val instagram: String? = null,
    val phone: String? = null,
) {
    /** True when at least one contact channel is actually filled in. */
    fun hasAnyValue(): Boolean =
        listOf(website, linkedin, telegram, github, x, instagram, phone).any { !it.isNullOrBlank() }
}

/**
 * A single work-experience entry. Dates are epoch milliseconds.
 * When [current] is true, [endEpochMillis] is omitted in outbound requests.
 */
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

/** A single education entry. Dates are epoch milliseconds; start must not be later than end. */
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

/**
 * Candidate's job-seeking preferences.
 *
 * [jobType] uses verified backend codes: 1=full-time, 2=part-time, 3=internship, 4=contract
 * (`resume.model.ts`'s `jobtype` field comment on the backend; note this differs from the job
 * post `type` string enum used elsewhere, and its order does not match "full-time, part-time,
 * contract, internship").
 * [fieldIds] and [regionIds] are opaque backend IDs preserved byte-for-value until lookup endpoints exist.
 * [minimumSalary] must not exceed [maximumSalary] when both are set.
 */
data class JobPreference(
    val jobType: Int? = null,
    val fieldIds: List<Int> = emptyList(),
    val regionIds: List<Int> = emptyList(),
    val minimumSalary: Int? = null,
    val maximumSalary: Int? = null,
    val remote: Boolean = false,
) {
    /** True when the candidate has expressed at least one concrete preference. */
    fun hasAnyValue(): Boolean =
        jobType != null || fieldIds.isNotEmpty() || regionIds.isNotEmpty() ||
            minimumSalary != null || maximumSalary != null || remote
}

/** Logical sections of the candidate profile used for completion tracking and navigation. */
enum class ProfileSection { BASICS, SUMMARY, EXPERIENCE, EDUCATION, SKILLS, CONTACT, JOB_PREFERENCES }

/** Result of profile completion analysis: a [percent] score (0–100) and a list of [missing] sections. */
data class ProfileCompletion(val percent: Int, val missing: List<ProfileSection>)

/**
 * Calculates profile completion by checking seven weighted sections equally.
 * A `null` receiver (no profile yet) yields 0 % with every section missing.
 *
 * @return [ProfileCompletion] with the rounded percentage and ordered list of incomplete sections.
 */
fun CandidateProfile?.completion(): ProfileCompletion {
    val checks = linkedMapOf(
        ProfileSection.BASICS to (this != null && firstName.isNotBlank() && headline.isNotBlank()),
        ProfileSection.SUMMARY to (this != null && summary.isNotBlank()),
        ProfileSection.EXPERIENCE to (this?.experience?.isNotEmpty() == true),
        ProfileSection.EDUCATION to (this?.education?.isNotEmpty() == true),
        ProfileSection.SKILLS to (this?.skills?.isNotEmpty() == true),
        ProfileSection.CONTACT to (this?.contact?.hasAnyValue() == true),
        ProfileSection.JOB_PREFERENCES to (this?.jobPreference?.hasAnyValue() == true),
    )
    val complete = checks.values.count(Boolean::not).let { checks.size - it }
    return ProfileCompletion(
        percent = ((complete.toDouble() / checks.size) * 100).roundToInt(),
        missing = checks.filterValues { !it }.keys.toList(),
    )
}
