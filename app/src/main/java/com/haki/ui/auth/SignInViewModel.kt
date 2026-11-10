package com.haki.ui.auth

import androidx.annotation.StringRes
import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.haki.R
import com.haki.data.auth.AuthRepository
import com.haki.data.auth.AuthResult
import com.haki.data.network.NetworkMonitor
import com.haki.data.session.SessionRepository
import com.haki.ui.hakiViewModelFactory
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@Immutable
data class SignInUiState(
    val email: String = "",
    val password: String = "",
    @param:StringRes val emailError: Int? = null,
    @param:StringRes val passwordError: Int? = null,
    val submitting: Boolean = false,
    val banner: AuthBanner? = null,
    val isOffline: Boolean = false,
    val signedIn: Boolean = false,
) {
    /** Habilitado cuando hay correo y contraseña; el formato del correo se revisa al enviar. */
    val canSubmit: Boolean get() = email.isNotEmpty() && password.isNotEmpty() && !submitting
}

/**
 * 02 · Acceso con correo y contraseña. El celular ya no sirve para entrar: es un dato opcional
 * del registro. Los errores aparecen al salir de cada campo o al enviar, y se corrigen en vivo
 * mientras se escribe.
 */
class SignInViewModel(
    private val auth: AuthRepository,
    private val session: SessionRepository,
    network: NetworkMonitor,
) : ViewModel() {

    private val state = MutableStateFlow(SignInUiState())
    val uiState: StateFlow<SignInUiState> = state.asStateFlow()

    init {
        viewModelScope.launch {
            network.isOnline.collect { online -> state.update { it.copy(isOffline = !online) } }
        }
    }

    // Un error visible se recalcula en cada cambio (desaparece al corregirlo); si no había, no aparece
    // mientras la persona escribe: se espera a que salga del campo o envíe.
    fun onEmailChange(input: String) = state.update { s ->
        val email = input.trim()
        s.copy(email = email, emailError = s.emailError?.let { emailError(email) }, banner = null)
    }

    fun onPasswordChange(input: String) = state.update { s ->
        s.copy(password = input, passwordError = s.passwordError?.let { passwordError(input) }, banner = null)
    }

    fun onEmailBlur() = state.update { it.copy(emailError = if (it.email.isEmpty()) null else emailError(it.email)) }

    fun submit() {
        val current = state.value
        if (current.submitting) return
        val emailError = emailError(current.email)
        val passwordError = passwordError(current.password)
        state.update { it.copy(emailError = emailError, passwordError = passwordError) }
        if (emailError != null || passwordError != null) return

        state.update { it.copy(submitting = true, banner = null) }
        viewModelScope.launch {
            val result = auth.signIn(email = current.email, password = current.password)
            state.update {
                when (result) {
                    AuthResult.Success -> it.copy(submitting = false, signedIn = true)
                    else -> it.copy(
                        submitting = false,
                        banner = AuthBanner.from(result) { failure ->
                            if (failure == AuthResult.InvalidCredentials) {
                                AuthBanner.Error(R.string.sign_in_failed_title, R.string.sign_in_failed_body)
                            } else {
                                null
                            }
                        },
                    )
                }
            }
        }
    }

    fun continueAsGuest() = session.continueAsGuest()

    /** La pantalla ya navegó; evita repetir la navegación al volver. */
    fun onSignedInHandled() = state.update { it.copy(signedIn = false) }

    companion object {
        val Factory = hakiViewModelFactory { container, _ ->
            SignInViewModel(container.authRepository, container.sessionRepository, container.networkMonitor)
        }
    }
}

/** Correo obligatorio y con formato válido (lo comparten Acceso, Crear cuenta y Recuperar). */
@StringRes
internal fun emailError(email: String): Int? = when {
    email.isEmpty() -> R.string.error_email_required
    !AuthValidation.isValidEmail(email) -> R.string.error_email_invalid
    else -> null
}

private fun passwordError(password: String): Int? =
    if (password.isEmpty()) R.string.error_password_required else null
