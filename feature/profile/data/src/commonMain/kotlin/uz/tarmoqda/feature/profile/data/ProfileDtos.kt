package uz.tarmoqda.feature.profile.data

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import uz.tarmoqda.feature.profile.domain.CandidateProfile
import uz.tarmoqda.feature.profile.domain.Education
import uz.tarmoqda.feature.profile.domain.Experience
import uz.tarmoqda.feature.profile.domain.JobPreference
import uz.tarmoqda.feature.profile.domain.ProfileContact
import uz.tarmoqda.feature.profile.domain.ProfileBasicsInput
import uz.tarmoqda.feature.profile.domain.SkillsSnapshot

@Serializable
data class ProfileDto(
    @SerialName("_id") val id: String? = null,
    @SerialName("firstname") val firstName: String? = null,
    @SerialName("lastname") val lastName: String? = null,
    val headline: String? = null,
    val avatar: String? = null,
    val bio: String? = null,
    val objective: String? = null,
    val field: Int? = null,
    val region: Int? = null,
    val birthday: Long? = null,
    val address: String? = null,
    val contact: ContactDto? = null,
    val experience: List<ExperienceDto>? = null,
    val education: List<EducationDto>? = null,
    val skills: List<String>? = null,
    val langs: List<String>? = null,
    val interests: List<String>? = null,
    @SerialName("jobPref") val jobPreference: JobPreferenceDto? = null,
    val visibility: String? = null,
)

@Serializable data class ContactDto(
    val web: String? = null, val linkedin: String? = null, val telegram: String? = null,
    val github: String? = null, val x: String? = null, val ig: String? = null, val phone: String? = null,
)
@Serializable data class ExperienceDto(
    @SerialName("_id") val id: String? = null, val title: String? = null, val company: String? = null,
    val location: String? = null, val start: Long? = null, val end: Long? = null,
    val current: Boolean? = null, @SerialName("desc") val description: String? = null,
)
@Serializable data class EducationDto(
    @SerialName("_id") val id: String? = null, val school: String? = null, val degree: String? = null,
    val field: String? = null, val start: Long? = null, val end: Long? = null,
    val grade: String? = null, @SerialName("desc") val description: String? = null,
)
@Serializable data class JobPreferenceDto(
    val jobtype: Int? = null, val field: List<Int>? = null, val location: List<Int>? = null,
    val min: Int? = null, val max: Int? = null, val remote: Boolean? = null,
)

@Serializable data class ProfileBasicsRequestDto(
    val rid: String,
    val firstname: String,
    val lastname: String,
    val headline: String,
    val bio: String,
    val address: String,
)

@Serializable data class SkillsRequestDto(
    val skills: List<String>,
    val langs: List<String>,
    val interests: List<String>,
)

fun ProfileDto.toDomain(): CandidateProfile? {
    val profileId = id?.takeIf(String::isNotBlank) ?: return null
    return CandidateProfile(
        id = profileId, firstName = firstName.orEmpty(), lastName = lastName.orEmpty(),
        headline = headline.orEmpty(), avatarUrl = avatar, summary = bio.orEmpty(), objective = objective.orEmpty(),
        fieldId = field, regionId = region, birthdayEpochMillis = birthday, address = address.orEmpty(),
        contact = contact?.let { ProfileContact(it.web, it.linkedin, it.telegram, it.github, it.x, it.ig, it.phone) },
        experience = experience.orEmpty().map { Experience(it.id, it.title.orEmpty(), it.company.orEmpty(), it.location.orEmpty(), it.start, it.end, it.current == true, it.description.orEmpty()) },
        education = education.orEmpty().map { Education(it.id, it.school.orEmpty(), it.degree.orEmpty(), it.field.orEmpty(), it.start, it.end, it.grade.orEmpty(), it.description.orEmpty()) },
        skills = skills.orEmpty().distinct(), languages = langs.orEmpty().distinct(), interests = interests.orEmpty().distinct(),
        jobPreference = jobPreference?.let { JobPreference(it.jobtype, it.field.orEmpty(), it.location.orEmpty(), it.min, it.max, it.remote == true) },
        visibility = visibility,
    )
}

fun CandidateProfile.toDto() = ProfileDto(
    id = id, firstName = firstName, lastName = lastName, headline = headline, avatar = avatarUrl,
    bio = summary, objective = objective, field = fieldId, region = regionId, birthday = birthdayEpochMillis,
    address = address,
    contact = contact?.let { ContactDto(it.website, it.linkedin, it.telegram, it.github, it.x, it.instagram, it.phone) },
    experience = experience.map { ExperienceDto(it.id, it.title, it.company, it.location, it.startEpochMillis, it.endEpochMillis, it.current, it.description) },
    education = education.map { EducationDto(it.id, it.school, it.degree, it.fieldOfStudy, it.startEpochMillis, it.endEpochMillis, it.grade, it.description) },
    skills = skills, langs = languages, interests = interests,
    jobPreference = jobPreference?.let { JobPreferenceDto(it.jobType, it.fieldIds, it.regionIds, it.minimumSalary, it.maximumSalary, it.remote) },
    visibility = visibility,
)

fun ProfileBasicsInput.toRequestDto() = ProfileBasicsRequestDto(resumeId, firstName, lastName, headline, summary, address)
fun ProfileContact.toDto() = ContactDto(website, linkedin, telegram, github, x, instagram, phone)
fun SkillsSnapshot.toRequestDto() = SkillsRequestDto(skills, languages, interests)
fun JobPreference.toDto() = JobPreferenceDto(jobType, fieldIds, regionIds, minimumSalary, maximumSalary, remote)
fun Experience.toDto() = ExperienceDto(id, title, company, location, startEpochMillis, endEpochMillis, current, description)
fun Education.toDto() = EducationDto(id, school, degree, fieldOfStudy, startEpochMillis, endEpochMillis, grade, description)
