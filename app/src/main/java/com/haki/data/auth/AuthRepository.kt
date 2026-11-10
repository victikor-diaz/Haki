package com.haki.data.auth

/**
 * Datos del registro. La cuenta se crea con el correo; el celular y el documento son opcionales
 * y solo se guardan en el perfil.
 */
data class SignUpRequest(
    val name: String,
    val email: String,
    val phone: String?,
    val document: String?,
    val password: String,
    val acceptsNotifications: Boolean,
)

/** Resultado de una operación de acceso. Los errores se traducen a mensajes en la capa de UI. */
sealed interface AuthResult {
    data object Success : AuthResult
    data object InvalidCredentials : AuthResult
    /** Registro con un correo que ya tiene cuenta. */
    data object AccountExists : AuthResult
    data object Offline : AuthResult
    data object Unknown : AuthResult
}

/** Acceso con correo y contraseña, registro y recuperación de la contraseña por correo. */
interface AuthRepository {
    /** [email] va sin espacios. */
    suspend fun signIn(email: String, password: String): AuthResult
    suspend fun signUp(request: SignUpRequest): AuthResult

    /**
     * Envía al [email] un enlace para crear una contraseña nueva. Responde [AuthResult.Success]
     * exista o no una cuenta con ese correo, para no revelar quién está registrado.
     */
    suspend fun sendPasswordReset(email: String): AuthResult
}
