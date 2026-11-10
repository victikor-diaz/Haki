package com.haki.data.session

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

/**
 * Sesión respaldada por Firebase Auth: sobrevive al cierre de la app. El invitado es un usuario
 * anónimo, así sus casos y su chat quedan guardados y la IA lo reconoce.
 */
class FirebaseSessionRepository(
    private val auth: FirebaseAuth,
    private val scope: CoroutineScope,
) : SessionRepository {

    private val state = MutableStateFlow(auth.currentUser.toSession())
    override val session: StateFlow<Session> = state.asStateFlow()

    /** Nombre recién registrado: Auth tarda en reflejar el displayName. */
    private var pendingName: String? = null

    init {
        auth.addAuthStateListener { firebase ->
            val user = firebase.currentUser
            // Sin conexión el invitado sigue como invitado aunque el usuario anónimo aún no exista.
            if (user == null && state.value == Session.Guest) return@addAuthStateListener
            state.value = user.toSession(pendingName)
        }
    }

    override fun continueAsGuest() {
        state.value = Session.Guest
        if (auth.currentUser == null) {
            scope.launch { runCatching { auth.signInAnonymously().await() } }
        }
    }

    override fun signIn(name: String?) {
        pendingName = name
        state.value = Session.User(name ?: auth.currentUser?.displayName, auth.currentUser?.visibleEmail())
    }

    override fun signOut() {
        pendingName = null
        state.value = Session.None
        auth.signOut()
    }

    private fun FirebaseUser?.toSession(name: String? = null): Session = when {
        this == null -> Session.None
        isAnonymous -> Session.Guest
        else -> Session.User(displayName?.takeIf { it.isNotBlank() } ?: name, visibleEmail())
    }

    /**
     * Correo de la cuenta. Las cuentas antiguas creadas con celular tienen un correo interno
     * (`<celular>@celular.haki.app`) que no se muestra.
     */
    private fun FirebaseUser.visibleEmail(): String? =
        email?.takeIf { it.isNotBlank() && !it.endsWith("@$LEGACY_PHONE_DOMAIN") }

    private companion object {
        const val LEGACY_PHONE_DOMAIN = "celular.haki.app"
    }
}
