package uz.tarmoqda.feature.auth.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import uz.tarmoqda.core.common.Result

class ValidateSignInTest {
    private val validate = ValidateSignIn()

    @Test
    fun acceptsFormattedUzbekPhoneAndStrongPassword() {
        val result = validate(SignInCredentials("+998 90 123 45 67", "password1"))
        assertIs<Result.Success<SignInCredentials>>(result)
    }

    @Test
    fun returnsFieldSpecificErrorsWithoutLosingInput() {
        val result = validate(SignInCredentials("90 123", "short"))
        val error = assertIs<Result.Failure<AuthError.Validation>>(result).error
        assertEquals(SignInValidationError.PHONE_INVALID, error.fields["phone"])
        assertEquals(SignInValidationError.PASSWORD_TOO_SHORT, error.fields["password"])
    }
}
