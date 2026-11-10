package com.haki.data

import androidx.annotation.StringRes
import androidx.compose.runtime.Immutable

/**
 * Texto que puede venir de los recursos de la app (contenido incluido, traducible con el selector de
 * idioma) o del backend (ya traducido). La UI lo resuelve con `LocalizedText.resolve()`.
 */
@Immutable
sealed interface LocalizedText {
    data class Resource(@param:StringRes val id: Int) : LocalizedText
    data class Plain(val value: String) : LocalizedText
}

fun text(@StringRes id: Int): LocalizedText = LocalizedText.Resource(id)
