// Reglas de los formularios de acceso, sin Android para poder probarlas.
package com.haki.ui.auth

import androidx.compose.runtime.Immutable
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation

object AuthValidation {
    const val PHONE_LENGTH = 10
    const val PASSWORD_MIN_LENGTH = 8

    private val EmailPattern = Regex("^[^\\s@]+@[^\\s@]+\\.[^\\s@]{2,}$")

    /** Deja solo dígitos y corta en 10: el teclado numérico admite espacios y guiones al pegar. */
    fun phoneDigits(input: String): String = input.filter(Char::isDigit).take(PHONE_LENGTH)

    /** Celular colombiano: 10 dígitos que empiezan por 3. */
    fun isValidPhone(digits: String): Boolean = digits.length == PHONE_LENGTH && digits.first() == '3'

    fun isValidEmail(email: String): Boolean = EmailPattern.matches(email.trim())

    /** Compara la contraseña con la lista de requisitos. */
    fun passwordChecks(password: String, confirmation: String) = PasswordChecks(
        length = password.length >= PASSWORD_MIN_LENGTH,
        letterAndNumber = password.any(Char::isLetter) && password.any(Char::isDigit),
        match = password.isNotEmpty() && password == confirmation,
    )
}

/** Requisitos de la lista "Tu contraseña debe tener:". */
@Immutable
data class PasswordChecks(
    val length: Boolean = false,
    val letterAndNumber: Boolean = false,
    val match: Boolean = false,
) {
    val rulesMet: Boolean get() = length && letterAndNumber
}

/** Muestra el celular como en el diseño ("300 123 4567") sin guardar los espacios. */
object PhoneVisualTransformation : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        val digits = text.text
        val formatted = buildString {
            digits.forEachIndexed { index, char ->
                if (index == 3 || index == 6) append(' ')
                append(char)
            }
        }
        val mapping = object : OffsetMapping {
            override fun originalToTransformed(offset: Int): Int =
                offset + (if (offset > 3) 1 else 0) + (if (offset > 6) 1 else 0)

            override fun transformedToOriginal(offset: Int): Int =
                (offset - (if (offset > 3) 1 else 0) - (if (offset > 7) 1 else 0)).coerceIn(0, digits.length)
        }
        return TransformedText(AnnotatedString(formatted), mapping)
    }
}
