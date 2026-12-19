// Sesión de quien usa la app.
package com.haki.data.session

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Quién usa la app. El invitado puede usar todo; solo se le explica la cuenta al guardar un caso. */
sealed interface Session {
    data object None : Session
    data object Guest : Session
    /** [email]: el de la cuenta, para mostrarlo en Perfil. */
    data class User(val name: String?, val email: String? = null) : Session
}

interface SessionRepository {
    val session: StateFlow<Session>
    fun continueAsGuest()
    fun signIn(name: String?)
    fun signOut()
}

/** Sesión en memoria, para cuando no hay Firebase. */
class InMemorySessionRepository : SessionRepository {
    private val state = MutableStateFlow<Session>(Session.None)
    override val session: StateFlow<Session> = state.asStateFlow()

    override fun continueAsGuest() {
        state.value = Session.Guest
    }

    override fun signIn(name: String?) {
        state.value = Session.User(name)
    }

    override fun signOut() {
        state.value = Session.None
    }
}
