package uz.tarmoqda.feature.profile.data

import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import io.ktor.http.HttpMethod
import io.ktor.http.content.TextContent
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import uz.tarmoqda.core.common.DataError
import uz.tarmoqda.core.common.Result
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue
import uz.tarmoqda.feature.profile.domain.*

class ProfileRemoteContractTest {
    @Test
    fun nestedResumeMapsDocumentedFields() = runTest {
        val source = source(HttpStatusCode.OK, """{"ok":true,"data":{"resume":{"_id":"r1","firstname":"Ali","headline":"Engineer","skills":["Kotlin","Kotlin"],"langs":["Uzbek"],"jobPref":{"jobtype":1,"remote":true}}}}""")
        val result = assertIs<Result.Success<*>>(source.fetchProfile()).data
        val profile = assertIs<uz.tarmoqda.feature.profile.domain.CandidateProfile>(result)
        assertEquals("r1", profile.id)
        assertEquals(listOf("Kotlin"), profile.skills)
        assertEquals(true, profile.jobPreference?.remote)
    }

    @Test
    fun missingResumeIsNotAnError() = runTest {
        val result = assertIs<Result.Success<*>>(source(HttpStatusCode.NotFound, "").fetchProfile())
        assertNull(result.data)
    }

    @Test
    fun malformedSuccessfulResumeIsTypedSerializationFailure() = runTest {
        val result = assertIs<Result.Failure<*>>(source(HttpStatusCode.OK, """{"ok":true,"data":{"resume":{"firstname":"No id"}}}""").fetchProfile())
        assertEquals(DataError.Network.SERIALIZATION, result.error)
    }

    @Test
    fun mutationsUseDocumentedMethodsPathsAndReplacementArrays() = runTest {
        val expected = mutableListOf(
            HttpMethod.Put to "/resume/basics", HttpMethod.Put to "/resume/contact",
            HttpMethod.Put to "/resume/skills", HttpMethod.Put to "/resume/jobpref",
            HttpMethod.Put to "/resume/experience", HttpMethod.Delete to "/resume/experience/2",
            HttpMethod.Put to "/resume/education", HttpMethod.Delete to "/resume/education/3",
        )
        val bodies = mutableListOf<String>()
        val engine = MockEngine { request ->
            val (method, path) = expected.removeAt(0)
            assertEquals(method, request.method)
            assertEquals(path, request.url.encodedPath)
            (request.body as? TextContent)?.text?.let(bodies::add)
            respond("""{"ok":true}""", HttpStatusCode.OK, headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString()))
        }
        val client = HttpClient(engine) { install(ContentNegotiation) { json(Json { explicitNulls = false }) } }
        val source = KtorProfileRemoteDataSource(client)

        source.updateBasics(ProfileBasicsInput("r1", "Ali", "Valiyev", "Engineer", "Bio", "Tashkent"))
        source.updateContact(ProfileContact(website = "https://example.com"))
        source.updateSkills(SkillsSnapshot(listOf("Kotlin"), listOf("Uzbek"), listOf("Mobile")))
        source.updateJobPreference(JobPreference(jobType = 1, minimumSalary = 10, maximumSalary = 20))
        source.addExperience(Experience(title = "Engineer", company = "Company"))
        source.deleteExperience(2)
        source.addEducation(Education(school = "University", degree = "BS"))
        source.deleteEducation(3)

        assertTrue(expected.isEmpty())
        assertTrue(bodies.any { it.contains("\"rid\":\"r1\"") })
        assertTrue(bodies.any { it.contains("\"skills\":[\"Kotlin\"]") && it.contains("\"langs\":[\"Uzbek\"]") && it.contains("\"interests\":[\"Mobile\"]") })
    }

    private fun source(status: HttpStatusCode, body: String): KtorProfileRemoteDataSource {
        val engine = MockEngine { request ->
            assertEquals("/resume/me", request.url.encodedPath)
            respond(body, status, headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString()))
        }
        val client = HttpClient(engine) { install(ContentNegotiation) { json(Json { ignoreUnknownKeys = true }) } }
        return KtorProfileRemoteDataSource(client)
    }
}
