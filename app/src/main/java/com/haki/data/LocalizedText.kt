// Texto que viene de los recursos de la app o ya escrito por la IA.
package com.haki.data

import androidx.annotation.StringRes
import androidx.compose.runtime.Immutable

/** La pantalla lo convierte en texto con `LocalizedText.resolve()`. */
@Immutable
sealed interface LocalizedText {
    data class Resource(@param:StringRes val id: Int) : LocalizedText
    data class Plain(val value: String) : LocalizedText
}

/** Atajo para crear un texto desde un recurso. */
fun text(@StringRes id: Int): LocalizedText = LocalizedText.Resource(id)
