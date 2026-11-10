package com.haki.ui.auth

import androidx.annotation.StringRes
import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.haki.data.auth.AuthRepository
import com.haki.data.auth.AuthResult
import com.haki.data.network.NetworkMonitor
import com.haki.ui.hakiViewModelFactory
import com.haki.ui.navigation.RecoverRoute
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@Immutable
data class RecoverUiState(
    val email: String = "",
    @param:StringRes val error: Int? = null,
    val submitting: Boolean = false,
    val banner: AuthBanner? = null,
    val isOffline: Boolean = false,
    /** Correo al que se pidió el enlace: con él la pantalla pasa a "Revisa tu correo". */
    val sentTo: String? = null,
    val secondsUntilResend: Int = 0,
    /** El último reenvío salió bien (se anuncia una vez). */
    val resent: Boolean = false,
) {
    val canSubmit: Boolean get() = email.isNotEmpty() && !submitting
    val canResend: Boolean get() = sentTo != null && secondsUntilResend == 0 && !submitting
}

/**
 * 04 · Recuperar acceso por correo. Firebase envía un enlace para crear la contraseña nueva en su
 * propia página; la app confirma el envío, deja reenviarlo pasado un minuto y vuelve a Acceso.
 * [initialEmail] es el que la persona ya había escrito en Acceso.
 */
class RecoverViewModel(
    private val auth: AuthRepository,
    network: NetworkMonitor,
    initialEmail: String = "",
) : ViewModel() {

    private val state = MutableStateFlow(RecoverUiState(email = initialEmail.trim()))
    val uiState: StateFlow<RecoverUiState> = state.asStateFlow()
    private var countdown: Job? = null

    init {
        viewModelScope.launch {
            network.isOnline.collect { online -> state.update { it.copy(isOffline = !online) } }
        }
    }

    fun onEmailChange(input: String) = state.update { s ->
        val email = input.trim()
        s.copy(email = email, error = s.error?.let { emailError(email) }, banner = null)
    }

    fun onBlur() = state.update { it.copy(error = if (it.email.isEmpty()) null else emailError(it.email)) }

    fun submit() {
        val current = state.value
        if (current.submitting) return
        val error = emailError(current.email)
        if (error != null) {
            state.update { it.copy(error = error) }
            return
        }
        send(current.email, resend = false)
    }

    fun resend() {
        val current = state.value
        if (!current.canResend) return
        send(checkNotNull(current.sentTo), resend = true)
    }

    /** Vuelve al formulario con el correo escrito, para corregirlo. */
    fun useAnotherEmail() {
        countdown?.cancel()
        state.update { it.copy(sentTo = null, secondsUntilResend = 0, resent = false, banner = null) }
    }

    private fun send(email: String, resend: Boolean) {
        state.update { it.copy(submitting = true, banner = null, resent = false) }
        viewModelScope.launch {
            val result = auth.sendPasswordReset(email)
            state.update {
                if (result == AuthResult.Success) {
                    it.copy(submitting = false, sentTo = email, resent = resend)
                } else {
                    it.copy(submitting = false, banner = AuthBanner.from(result))
                }
            }
            if (result == AuthResult.Success) startCountdown()
        }
    }

    private fun startCountdown() {
        countdown?.cancel()
        countdown = viewModelScope.launch {
            for (seconds in RESEND_WAIT_SECONDS downTo 0) {
                state.update { it.copy(secondsUntilResend = seconds) }
                if (seconds > 0) delay(1_000)
            }
        }
    }

    companion object {
        /** Firebase limita los correos seguidos a una misma cuenta; un minuto evita reenvíos inútiles. */
        const val RESEND_WAIT_SECONDS = 60

        val Factory = hakiViewModelFactory { container, savedState ->
            RecoverViewModel(
                container.authRepository,
                container.networkMonitor,
                initialEmail = savedState.toRoute<RecoverRoute>().email,
            )
        }
    }
}
