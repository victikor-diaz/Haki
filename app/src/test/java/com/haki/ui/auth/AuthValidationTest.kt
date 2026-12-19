// Reglas de celular, correo y contraseña.
package com.haki.ui.auth

import androidx.compose.ui.text.AnnotatedString
import com.haki.R
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AuthValidationTest {

    @Test
    fun phoneDigits_keepsOnlyTenDigits() {
        assertEquals("3001234567", AuthValidation.phoneDigits("300 123-4567 89"))
    }

    @Test
    fun phone_mustHaveTenDigitsAndStartWithThree() {
        assertTrue(AuthValidation.isValidPhone("3001234567"))
        assertFalse(AuthValidation.isValidPhone("300123456"))
        assertFalse(AuthValidation.isValidPhone("6011234567"))
    }

    @Test
    fun email_requiresAtAndDomain() {
        assertTrue(AuthValidation.isValidEmail("tucorreo@gmail.com"))
        assertTrue(AuthValidation.isValidEmail(" maria@haki.co "))
        assertFalse(AuthValidation.isValidEmail("tucorreo@"))
        assertFalse(AuthValidation.isValidEmail("tucorreo@gmail"))
        assertFalse(AuthValidation.isValidEmail("tu correo@gmail.com"))
    }

    @Test
    fun emailError_requiredThenFormat() {
        assertEquals(R.string.error_email_required, emailError(""))
        assertEquals(R.string.error_email_invalid, emailError("maria@correo"))
        assertNull(emailError("maria.r@gmail.com"))
    }

    @Test
    fun passwordChecks_followRequirementList() {
        val weak = AuthValidation.passwordChecks("abcdefgh", "abcdefgh")
        assertTrue(weak.length)
        assertFalse(weak.letterAndNumber)
        assertTrue(weak.match)

        val ok = AuthValidation.passwordChecks("haki2026", "haki2026")
        assertTrue(ok.rulesMet && ok.match)

        assertFalse(AuthValidation.passwordChecks("", "").match)
        assertFalse(AuthValidation.passwordChecks("haki2026", "haki2025").match)
    }

    @Test
    fun phoneTransformation_formatsLikeDesignAndMapsCursor() {
        val transformed = PhoneVisualTransformation.filter(AnnotatedString("3001234567"))
        assertEquals("300 123 4567", transformed.text.text)
        val mapping = transformed.offsetMapping
        for (offset in 0..10) {
            assertEquals(offset, mapping.transformedToOriginal(mapping.originalToTransformed(offset)))
        }
        assertEquals(12, mapping.originalToTransformed(10))
    }
}
