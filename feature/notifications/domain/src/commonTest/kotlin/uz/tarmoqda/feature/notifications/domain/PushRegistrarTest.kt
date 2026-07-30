package uz.tarmoqda.feature.notifications.domain

import kotlinx.coroutines.test.runTest
import uz.tarmoqda.core.common.DataError
import uz.tarmoqda.core.common.Result
import kotlin.test.Test
import kotlin.test.assertEquals

class PushRegistrarTest {
    @Test fun `sync does nothing when the provider has no token`() = runTest {
        val repository = FakeRegistration()
        PushRegistrar(PushTokenProvider { null }, repository).sync("u1")
        assertEquals(0, repository.calls.size)
    }

    @Test fun `sync does nothing for a blank account id`() = runTest {
        val repository = FakeRegistration()
        PushRegistrar(PushTokenProvider { PushToken("t", "android") }, repository).sync(" ")
        assertEquals(0, repository.calls.size)
    }

    @Test fun `sync registers once and skips a repeat call with the same account and token`() = runTest {
        val repository = FakeRegistration()
        val registrar = PushRegistrar(PushTokenProvider { PushToken("t", "android") }, repository)
        registrar.sync("u1")
        registrar.sync("u1")
        assertEquals(listOf(PushToken("t", "android")), repository.calls)
    }

    @Test fun `sync re-registers under a different account even with the same token`() = runTest {
        val repository = FakeRegistration()
        val registrar = PushRegistrar(PushTokenProvider { PushToken("t", "android") }, repository)
        registrar.sync("u1")
        registrar.sync("u2")
        assertEquals(2, repository.calls.size)
    }

    @Test fun `a failed registration is retried on the next sync`() = runTest {
        val repository = FakeRegistration()
        repository.nextResult = Result.Failure(DataError.Network.SERVER)
        val registrar = PushRegistrar(PushTokenProvider { PushToken("t", "android") }, repository)
        registrar.sync("u1")
        repository.nextResult = Result.Success(Unit)
        registrar.sync("u1")
        assertEquals(2, repository.calls.size)
    }

    @Test fun `onTokenRotated clears dedup state and re-registers immediately`() = runTest {
        val repository = FakeRegistration()
        val registrar = PushRegistrar(PushTokenProvider { PushToken("t", "android") }, repository)
        registrar.sync("u1")
        registrar.onTokenRotated("u1")
        assertEquals(2, repository.calls.size)
    }

    @Test fun `clear does nothing when nothing was registered this session`() = runTest {
        val repository = FakeRegistration()
        PushRegistrar(PushTokenProvider { null }, repository).clear()
        assertEquals(0, repository.unregisterCalls)
    }

    @Test fun `clear drops the token after a successful registration and allows re-sync`() = runTest {
        val repository = FakeRegistration()
        val registrar = PushRegistrar(PushTokenProvider { PushToken("t", "android") }, repository)
        registrar.sync("u1")
        registrar.clear()
        assertEquals(1, repository.unregisterCalls)
        registrar.sync("u1")
        assertEquals(2, repository.calls.size)
    }
}

private class FakeRegistration : PushRegistrationRepository {
    val calls = mutableListOf<PushToken>()
    var unregisterCalls = 0
    var nextResult: Result<Unit, DataError.Network> = Result.Success(Unit)
    override suspend fun register(token: PushToken): Result<Unit, DataError.Network> {
        calls += token
        return nextResult
    }
    override suspend fun unregister(): Result<Unit, DataError.Network> {
        unregisterCalls++
        return Result.Success(Unit)
    }
}
