package uz.tarmoqda.feature.interviews.data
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
import uz.tarmoqda.feature.interviews.domain.InterviewSnapshot
import kotlin.test.*
class InterviewsContractTest {
    @Test fun cancellationIsNeverConvertedToUnknownFailure() = runTest { val repo = KtorInterviewsRepository(HttpClient(MockEngine { throw CancellationException("left screen") })); assertFailsWith<CancellationException> { repo.mine("u1") } }
    @Test fun parsesEnvelopeDeduplicatesAndSorts() = runTest { val repo = repository("""{"data":{"interviews":[{"_id":"i2","scheduledAt":2000},{"_id":"i1","scheduledAt":1000},{"_id":"i1","scheduledAt":1000}]}}"""); val items = assertIs<Result.Success<InterviewSnapshot>>(repo.mine("u1")).data.items; assertEquals(listOf("i1", "i2"), items.map { it.id }) }
    @Test fun successfulListRejectsOneMalformedRecordInsteadOfReturningPartialData() = runTest {
        val result = repository("""{"data":{"interviews":[{"_id":"i1","scheduledAt":1000},{"_id":"i2","scheduledAt":0}]}}""").mine("u1")

        assertEquals(DataError.Network.SERIALIZATION, assertIs<Result.Failure<DataError.Network>>(result).error)
    }
    @Test fun successfulUnknownEnvelopeIsMalformedNotEmpty() = runTest { assertIs<Result.Failure<*>>(repository("""{"data":{"value":[]}}""").mine("u1")) }
    private fun repository(body: String) = KtorInterviewsRepository(HttpClient(MockEngine { respond(body, HttpStatusCode.OK, headersOf(HttpHeaders.ContentType, "application/json")) }) { install(ContentNegotiation) { json(Json { ignoreUnknownKeys = true }) } })
}
