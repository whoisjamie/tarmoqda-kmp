package uz.tarmoqda.feature.jobs.data

import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.*
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.request.HttpRequestData
import io.ktor.client.request.HttpResponseData
import io.ktor.content.TextContent
import io.ktor.http.*
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.int
import kotlinx.serialization.json.contentOrNull
import uz.tarmoqda.core.common.DataError
import uz.tarmoqda.core.common.Result
import uz.tarmoqda.feature.jobs.domain.ReportCategory
import uz.tarmoqda.feature.jobs.domain.ReportTarget
import kotlin.test.*

class ModerationContractTest {
    @Test fun `report posts backend numeric codes and trims the optional reason`() = runTest {
        var request: HttpRequestData? = null
        val repository = repository { request = it; respond("""{"ok":true}""", HttpStatusCode.OK, headersOf(HttpHeaders.ContentType, "application/json")) }
        val result = repository.report(ReportTarget.COMPANY, "665f00000000000000000001", ReportCategory.SCAM, "  Fake vacancies  ")
        assertIs<Result.Success<Unit>>(result)
        assertEquals(HttpMethod.Post, request?.method)
        assertEquals("/open/report", request?.url?.encodedPath)
        val body = Json.parseToJsonElement((request?.body as TextContent).text).jsonObject
        assertEquals("665f00000000000000000001", body.getValue("targetId").jsonPrimitive.contentOrNull)
        assertEquals(4, body.getValue("targetType").jsonPrimitive.int) // Business
        assertEquals(2, body.getValue("category").jsonPrimitive.int) // scam
        assertEquals("Fake vacancies", body.getValue("reason").jsonPrimitive.contentOrNull)
    }

    @Test fun `blank reason is omitted and job target maps to Post`() = runTest {
        var request: HttpRequestData? = null
        val repository = repository { request = it; respond("""{"ok":true}""", HttpStatusCode.OK, headersOf(HttpHeaders.ContentType, "application/json")) }
        assertIs<Result.Success<Unit>>(repository.report(ReportTarget.JOB, "665f00000000000000000002", ReportCategory.SPAM, "   "))
        val body = Json.parseToJsonElement((request?.body as TextContent).text).jsonObject
        assertEquals(1, body.getValue("targetType").jsonPrimitive.int) // Post
        assertNull(body["reason"])
    }

    @Test fun `rate limited and invalid submissions map to typed errors`() = runTest {
        assertEquals(
            DataError.Network.RATE_LIMITED,
            assertIs<Result.Failure<DataError.Network>>(repository { respond("{}", HttpStatusCode.TooManyRequests, headersOf(HttpHeaders.ContentType, "application/json")) }.report(ReportTarget.JOB, "665f00000000000000000003", ReportCategory.OTHER, null)).error,
        )
        assertEquals(
            DataError.Network.BAD_REQUEST,
            assertIs<Result.Failure<DataError.Network>>(repository { respond("{}", HttpStatusCode.OK, headersOf(HttpHeaders.ContentType, "application/json")) }.report(ReportTarget.JOB, "not safe!", ReportCategory.OTHER, null)).error,
        )
    }

    private fun repository(handler: suspend MockRequestHandleScope.(HttpRequestData) -> HttpResponseData) =
        KtorModerationRepository(HttpClient(MockEngine(handler)) { install(ContentNegotiation) { json(Json { ignoreUnknownKeys = true }) } })
}
