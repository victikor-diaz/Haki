package com.haki.data.auth

import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.EmailAuthProvider
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.userProfileChangeRequest
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.SetOptions
import com.haki.data.firebase.FirebaseBackend
import com.haki.data.network.NetworkMonitor
import com.haki.data.session.SessionRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.tasks.await
import java.util.Locale

/**
 * Cuentas con Firebase Auth (correo y contraseña). El perfil (nombre, correo y, si los dio,
 * celular y documento) queda en `users/{uid}`.
 *
 * Si la persona venía como invitada, su cuenta anónima se convierte en la nueva cuenta y
 * conserva el chat y los casos.
 *
 * [languageTag]: idioma de la app, para que el correo de recuperación llegue en español.
 */
class FirebaseAuthRepository(
    private val backend: FirebaseBackend,
    private val network: NetworkMonitor,
    private val session: SessionRepository,
    private val languageTag: () -> String,
) : AuthRepository {

    private val auth get() = backend.auth

    override suspend fun signIn(email: String, password: String): AuthResult = guarded {
        val user = checkNotNull(auth.signInWithEmailAndPassword(email, password).await().user)
        session.signIn(user.displayName)
        AuthResult.Success
    }

    override suspend fun signUp(request: SignUpRequest): AuthResult = guarded {
        val credential = EmailAuthProvider.getCredential(request.email, request.password)
        val current = auth.currentUser
        val user: FirebaseUser = checkNotNull(
            if (current != null && current.isAnonymous) {
                current.linkWithCredential(credential).await().user
            } else {
                auth.createUserWithEmailAndPassword(request.email, request.password).await().user
            },
        )
        user.updateProfile(userProfileChangeRequest { displayName = request.name }).await()
        // La cuenta ya existe: el perfil no se espera, Firestore lo sube cuando pueda (sin señal,
        // o si las reglas lo rechazan) y el registro no falla por eso.
        backend.userDocument(user.uid).set(
            buildMap {
                put("name", request.name)
                put("email", request.email)
                request.phone?.let { put("phone", it) }
                put("document", request.document)
                put("acceptsNotifications", request.acceptsNotifications)
                put("createdAt", FieldValue.serverTimestamp())
            },
            SetOptions.merge(),
        )
        session.signIn(request.name)
        AuthResult.Success
    }

    override suspend fun sendPasswordReset(email: String): AuthResult = guarded {
        auth.setLanguageCode(Locale.forLanguageTag(languageTag()).language)
        try {
            auth.sendPasswordResetEmail(email).await()
        } catch (e: FirebaseAuthInvalidUserException) {
            // Sin cuenta con ese correo: se responde igual que si existiera (la protección contra
            // enumeración de Firebase hace lo mismo cuando está activa).
        }
        AuthResult.Success
    }

    private suspend fun guarded(block: suspend () -> AuthResult): AuthResult {
        if (!network.isOnline.first()) return AuthResult.Offline
        return try {
            block()
        } catch (e: FirebaseNetworkException) {
            AuthResult.Offline
        } catch (e: FirebaseAuthInvalidCredentialsException) {
            AuthResult.InvalidCredentials
        } catch (e: FirebaseAuthUserCollisionException) {
            AuthResult.AccountExists
        } catch (e: FirebaseAuthInvalidUserException) {
            AuthResult.InvalidCredentials
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            AuthResult.Unknown
        }
    }
}
