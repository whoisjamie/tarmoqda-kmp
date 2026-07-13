package uz.tarmoqda.feature.auth.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import uz.tarmoqda.core.common.Result

class ValidateAccountDetailsTest {
    @Test
    fun rejectsInvalidUsernameAndShortPasswordByField() {
        val result = ValidateAccountDetails()(AccountDetails("998901234567", "Ali", "Valiyev", "a!", "short"))
        val error = assertIs<Result.Failure<AuthError.AccountValidation>>(result).error
        assertEquals(AccountValidationError.USERNAME_INVALID, error.fields["username"])
        assertEquals(AccountValidationError.PASSWORD_TOO_SHORT, error.fields["password"])
    }
}
