package uz.tarmoqda.feature.applications.data

import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.*
import io.ktor.client.request.HttpRequestData
import io.ktor.client.request.HttpResponseData
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.http.*
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.json.Json
import uz.tarmoqda.core.common.DataError
import uz.tarmoqda.core.common.Result
import uz.tarmoqda.feature.applications.domain.*
import kotlin.test.*

class ApplicationsContractTest {
    @Test fun unsafeIdIsRejectedBeforeNetworking() = runTest { var calls = 0; val repo = repository { calls++; respondOk() }; assertIs<Result.Failure<*>>(repo.detail("u1", "../session")); assertEquals(0, calls) }
    @Test fun cancellationIsNeverConvertedToUnknownFailure() = runTest { val repo = repository { throw CancellationException("left screen") }; assertFailsWith<CancellationException> { repo.list("u1", null, 1, 20) } }
    @Test fun listParsesPaginationAndStableIds() = runTest { var url = ""; val repo = repository { request -> url = request.url.toString(); respond("""{"data":{"applications":[{"_id":"a1","stage":"screening","post":{"_id":"j1","title":"Engineer"}}],"pagination":{"page":2,"limit":20,"total":21,"pages":2,"hasMore":false}}}""", HttpStatusCode.OK, jsonHeaders) }; val page = assertIs<Result.Success<ApplicationPage>>(repo.list("u1", ApplicationStage.SCREENING, 2, 20)).data.data; assertEquals("a1", page.items.single().id); assertFalse(page.hasMore); assertTrue("stage=screening" in url) }
    // The backend never sends 409 for a duplicate application — applyToJob in client.service.ts
    // always responds via badRequest() (400) with the message "Allaqachon ariza yuborilgan",
    // whether the duplicate was caught by the pre-check or by the unique-index race (code 11000).
    // submit() peeks at that message and remaps it to CONFLICT so the UI's existing
    // apply_duplicate copy (keyed on DataError.Network.CONFLICT) still shows correctly.
    @Test fun duplicateSubmissionMapsConflict() = runTest { val repo = repository { respond("""{"error":"Allaqachon ariza yuborilgan"}""", HttpStatusCode.BadRequest, jsonHeaders) }; val result = repo.submit("u1", SubmitApplication("j1", emptyList())); assertEquals(DataError.Network.CONFLICT, assertIs<Result.Failure<DataError.Network>>(result).error) }
    @Test fun unrelatedBadRequestStaysBadRequest() = runTest { val repo = repository { respond("""{"error":"Ariza yuborishdan oldin rezyumengizni to'ldiring"}""", HttpStatusCode.BadRequest, jsonHeaders) }; val result = repo.submit("u1", SubmitApplication("j1", emptyList())); assertEquals(DataError.Network.BAD_REQUEST, assertIs<Result.Failure<DataError.Network>>(result).error) }
    @Test fun invalidStageNeverWithdraws() = runTest { var calls = 0; val repo = repository { calls++; respond("{}", HttpStatusCode.OK, jsonHeaders) }; assertIs<Result.Failure<*>>(repo.withdraw("u1", "a1", ApplicationStage.INTERVIEW)); assertEquals(0, calls) }
    private fun repository(handler: suspend MockRequestHandleScope.(HttpRequestData) -> HttpResponseData) = KtorApplicationsRepository(HttpClient(MockEngine(handler)) { install(ContentNegotiation) { json(Json { ignoreUnknownKeys = true }) } })
    private companion object { val jsonHeaders = headersOf(HttpHeaders.ContentType, "application/json") }
}
