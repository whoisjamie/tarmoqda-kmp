package uz.tarmoqda.feature.jobs.data

import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.*
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.http.*
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.json.Json
import uz.tarmoqda.core.common.DataError
import uz.tarmoqda.core.common.Result
import uz.tarmoqda.feature.jobs.domain.JobFilters
import kotlin.test.*

class JobsContractTest {
    @Test fun invalidPathIdIsRejectedBeforeNetworking() = runTest {
        var calls = 0
        val repository = KtorJobsRepository(HttpClient(MockEngine { calls++; respondOk() }))
        assertIs<Result.Failure<*>>(repository.detail("../session"))
        assertEquals(0, calls)
    }

    @Test fun cancellationIsNeverConvertedToUnknownFailure() = runTest {
        val repository = KtorJobsRepository(HttpClient(MockEngine { throw CancellationException("stale search") }))
        assertFailsWith<CancellationException> { repository.search(JobFilters(), 1, 20) }
    }

    @Test fun searchParsesEnvelopePaginationAndDeduplicates() = runTest {
        var requestedUrl = ""
        val engine = MockEngine { request -> requestedUrl = request.url.toString(); respond("""{"ok":true,"data":{"jobs":[{"_id":"j1","title":"Engineer"},{"_id":"j1","title":"Engineer"}],"pagination":{"page":1,"limit":20,"total":1,"pages":1,"hasMore":false}}}""", HttpStatusCode.OK, headersOf(HttpHeaders.ContentType, "application/json")) }
        val client = HttpClient(engine) { install(ContentNegotiation) { json(Json { ignoreUnknownKeys = true }) } }
        val result = KtorJobsRepository(client).search(JobFilters(query = "Kotlin", type = "fulltime"), 1, 20)
        val page = (assertIs<Result.Success<*>>(result).data as uz.tarmoqda.feature.jobs.domain.JobPage).data
        assertEquals(1, page.items.size)
        assertFalse(page.hasMore)
        assertTrue("search=Kotlin" in requestedUrl)
        assertTrue("type=fulltime" in requestedUrl)
    }

    @Test fun malformedJobWithoutStableIdIsRejected() = runTest {
        val engine = MockEngine { respond("""{"data":{"job":{"title":"Missing ID"}}}""", HttpStatusCode.OK, headersOf(HttpHeaders.ContentType, "application/json")) }
        val client = HttpClient(engine) { install(ContentNegotiation) { json(Json { ignoreUnknownKeys = true }) } }
        assertIs<Result.Failure<*>>(KtorJobsRepository(client).detail("j1"))
    }

    @Test fun successfulJobListsRejectOneMalformedRecordInsteadOfReturningPartialData() = runTest {
        val paged = KtorJobsRepository(client("""{"data":{"jobs":[{"_id":"j1","title":"Engineer"},{"title":"Missing ID"}]}}"""))
        val array = KtorJobsRepository(client("""{"data":[{"_id":"j1","title":"Engineer"},{"_id":"j2"}]}"""))

        assertEquals(DataError.Network.SERIALIZATION, assertIs<Result.Failure<DataError.Network>>(paged.search(JobFilters(), 1, 20)).error)
        assertEquals(DataError.Network.SERIALIZATION, assertIs<Result.Failure<DataError.Network>>(array.recommended("u1", 20)).error)
    }

    @Test fun malformedScreeningQuestionRejectsItsJob() = runTest {
        val repository = KtorJobsRepository(client("""{"data":{"job":{"_id":"j1","title":"Engineer","questions":[{"question":"Why?"},{}]}}}"""))

        assertEquals(DataError.Network.SERIALIZATION, assertIs<Result.Failure<DataError.Network>>(repository.detail("j1")).error)
    }

    @Test fun authenticatedDiscoveryUsesVerifiedPathsAndPagination() = runTest {
        val paths = mutableListOf<String>()
        val engine = MockEngine { request -> paths += request.url.encodedPath; respond("""{"data":{"jobs":[{"_id":"j1","title":"Engineer"}],"pagination":{"page":1,"limit":20,"total":1,"hasMore":false}}}""", HttpStatusCode.OK, headersOf(HttpHeaders.ContentType, "application/json")) }
        val repository = KtorJobsRepository(HttpClient(engine) { install(ContentNegotiation) { json(Json { ignoreUnknownKeys = true }) } })
        assertIs<Result.Success<*>>(repository.recommended("u1", 20))
        assertIs<Result.Success<*>>(repository.saved("u1", 1, 20))
        assertEquals(listOf("/client/jobs/recommended", "/client/jobs/saved"), paths)
    }

    @Test fun saveAndUnsaveUsePostAndDelete() = runTest {
        val methods = mutableListOf<HttpMethod>()
        val engine = MockEngine { request -> methods += request.method; respond("{}", HttpStatusCode.OK, headersOf(HttpHeaders.ContentType, "application/json")) }
        val repository = KtorJobsRepository(HttpClient(engine) { install(ContentNegotiation) { json(Json { ignoreUnknownKeys = true }) } })
        assertIs<Result.Success<*>>(repository.setSaved("u1", "j1", true))
        assertIs<Result.Success<*>>(repository.setSaved("u1", "j1", false))
        assertEquals(listOf(HttpMethod.Post, HttpMethod.Delete), methods)
    }

    @Test fun searchCompaniesParsesEnvelopePaginationAndDeduplicates() = runTest {
        var requestedUrl = ""
        val engine = MockEngine { request -> requestedUrl = request.url.toString(); respond("""{"ok":true,"data":{"companies":[{"_id":"c1","name":"Acme","status":"verified"},{"_id":"c1","name":"Acme","status":"verified"}],"pagination":{"page":1,"limit":20,"total":1,"hasMore":false}}}""", HttpStatusCode.OK, headersOf(HttpHeaders.ContentType, "application/json")) }
        val client = HttpClient(engine) { install(ContentNegotiation) { json(Json { ignoreUnknownKeys = true }) } }
        val result = KtorJobsRepository(client).searchCompanies(uz.tarmoqda.feature.jobs.domain.CompanyFilters(query = "Acme"), 1, 20)
        val page = (assertIs<Result.Success<*>>(result).data as uz.tarmoqda.feature.jobs.domain.CompanyPage).data
        assertEquals(1, page.items.size) // deduplicated by stable id
        assertTrue(page.items.single().verified)
        assertFalse(page.hasMore)
        assertTrue("/open/biz/search" in requestedUrl)
        assertTrue("search=Acme" in requestedUrl)
    }

    @Test fun searchCompaniesComputesPagesWhenBackendOmitsThem() = runTest {
        // /open/biz/search's pagination object has no "pages" field, unlike job search.
        val engine = MockEngine { respond("""{"data":{"companies":[{"_id":"c1","name":"Acme"}],"pagination":{"page":1,"limit":20,"total":45,"hasMore":true}}}""", HttpStatusCode.OK, headersOf(HttpHeaders.ContentType, "application/json")) }
        val client = HttpClient(engine) { install(ContentNegotiation) { json(Json { ignoreUnknownKeys = true }) } }
        val result = KtorJobsRepository(client).searchCompanies(uz.tarmoqda.feature.jobs.domain.CompanyFilters(), 1, 20)
        val page = (assertIs<Result.Success<*>>(result).data as uz.tarmoqda.feature.jobs.domain.CompanyPage).data
        assertEquals(3, page.pages) // ceil(45 / 20)
    }

    @Test fun successfulCompanyListRejectsOneMalformedRecordInsteadOfReturningPartialData() = runTest {
        val repository = KtorJobsRepository(client("""{"data":{"companies":[{"_id":"c1","name":"Acme"},{"_id":"c2"}]}}"""))

        assertEquals(
            DataError.Network.SERIALIZATION,
            assertIs<Result.Failure<DataError.Network>>(repository.searchCompanies(uz.tarmoqda.feature.jobs.domain.CompanyFilters(), 1, 20)).error,
        )
    }

    @Test fun companyCombinesProfileAndOpenJobs() = runTest {
        var call = 0
        val engine = MockEngine { request -> call++; val body = if (request.url.encodedPath.endsWith("/jobs")) """{"data":{"jobs":[{"_id":"j1","title":"Engineer"}]}}""" else """{"data":{"company":{"_id":"c1","name":"Acme","status":"verified"}}}"""; respond(body, HttpStatusCode.OK, headersOf(HttpHeaders.ContentType, "application/json")) }
        val repository = KtorJobsRepository(HttpClient(engine) { install(ContentNegotiation) { json(Json { ignoreUnknownKeys = true }) } })
        val snapshot = assertIs<Result.Success<uz.tarmoqda.feature.jobs.domain.CompanySnapshot>>(repository.company("c1")).data
        assertTrue(snapshot.company.verified)
        assertEquals("j1", snapshot.jobs.single().id)
        assertEquals(2, call)
    }

    private fun client(body: String) = HttpClient(MockEngine {
        respond(body, HttpStatusCode.OK, headersOf(HttpHeaders.ContentType, "application/json"))
    }) {
        install(ContentNegotiation) { json(Json { ignoreUnknownKeys = true }) }
    }
}
