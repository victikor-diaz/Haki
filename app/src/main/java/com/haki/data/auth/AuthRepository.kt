// Contrato de las cuentas: acceso, registro y recuperación por correo.
package com.haki.data.auth

/** Datos del registro; el celular y el documento son opcionales y solo van al perfil. */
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

interface AuthRepository {
    /** [email] va sin espacios. */
    suspend fun signIn(email: String, password: String): AuthResult
    suspend fun signUp(request: SignUpRequest): AuthResult

    /** Envía el enlace de recuperación. Responde Success exista o no la cuenta, para no revelar quién está registrado. */
    suspend fun sendPasswordReset(email: String): AuthResult
}
