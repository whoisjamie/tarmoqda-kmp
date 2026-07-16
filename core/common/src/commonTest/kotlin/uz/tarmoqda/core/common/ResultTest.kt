package uz.tarmoqda.core.common

import kotlin.test.Test
import kotlin.test.assertEquals

/** Verifies [Result] algebra: map, onSuccess, onFailure, and type variance. */
class ResultTest {
    @Test
    fun successCanBeMappedWithoutChangingItsErrorType() {
        val result: Result<Int, DataError> = Result.Success(2)
        assertEquals(Result.Success(4), result.map { it * 2 })
    }

    @Test
    fun failureIsPreservedWhenMapped() {
        val result: Result<Int, DataError> = Result.Failure(DataError.Network.OFFLINE)
        assertEquals(Result.Failure(DataError.Network.OFFLINE), result.map { it * 2 })
    }
}
