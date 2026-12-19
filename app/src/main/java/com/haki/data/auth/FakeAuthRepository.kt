// Cuentas simuladas para trabajar la interfaz sin backend.
package com.haki.data.auth

import com.haki.data.network.NetworkMonitor
import com.haki.data.session.SessionRepository
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first

/** [WRONG_PASSWORD] hace fallar el acceso y [EXISTING_EMAIL] el registro; cualquier otro dato entra. */
class FakeAuthRepository(
    private val network: NetworkMonitor,
    private val session: SessionRepository,
    private val latencyMillis: Long = 900,
) : AuthRepository {

    /** Correos a los que se pidió el enlace, en orden (para las pruebas). */
    val resetRequests = mutableListOf<String>()

    override suspend fun signIn(email: String, password: String): AuthResult = simulate {
        if (password == WRONG_PASSWORD) {
            AuthResult.InvalidCredentials
        } else {
            session.signIn(name = null)
            AuthResult.Success
        }
    }

    override suspend fun signUp(request: SignUpRequest): AuthResult = simulate {
        if (request.email == EXISTING_EMAIL) {
            AuthResult.AccountExists
        } else {
            session.signIn(name = request.name)
            AuthResult.Success
        }
    }

    override suspend fun sendPasswordReset(email: String): AuthResult = simulate {
        resetRequests += email
        AuthResult.Success
    }

    /** Falla sin conexión; con conexión espera un momento y responde. */
    private suspend fun simulate(block: suspend () -> AuthResult): AuthResult {
        if (!network.isOnline.first()) return AuthResult.Offline
        delay(latencyMillis)
        return block()
    }

    companion object {
        const val WRONG_PASSWORD = "incorrecta1"
        const val EXISTING_EMAIL = "existe@haki.app"
    }
}
