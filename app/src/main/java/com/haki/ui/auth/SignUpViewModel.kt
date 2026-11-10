package com.haki.ui.auth

import androidx.annotation.StringRes
import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.haki.R
import com.haki.data.auth.AuthRepository
import com.haki.data.auth.AuthResult
import com.haki.data.auth.SignUpRequest
import com.haki.data.network.NetworkMonitor
import com.haki.ui.hakiViewModelFactory
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@Immutable
data class SignUpUiState(
    val name: String = "",
    val email: String = "",
    val phone: String = "",
    val document: String = "",
    val password: String = "",
    val confirmation: String = "",
    val acceptsData: Boolean = false,
    val acceptsNotifications: Boolean = false,
    @param:StringRes val nameError: Int? = null,
    @param:StringRes val emailError: Int? = null,
    @param:StringRes val phoneError: Int? = null,
    @param:StringRes val passwordError: Int? = null,
    @param:StringRes val confirmationError: Int? = null,
    @param:StringRes val consentError: Int? = null,
    val submitting: Boolean = false,
    val banner: AuthBanner? = null,
    val isOffline: Boolean = false,
    val signedUp: Boolean = false,
) {
    val passwordChecks: PasswordChecks get() = AuthValidation.passwordChecks(password, confirmation)

    val canSubmit: Boolean
        get() = name.isNotBlank() && email.isNotEmpty() && password.isNotEmpty() &&
            confirmation.isNotEmpty() && !submitting
}

/**
 * 03 · Crear cuenta. La cuenta se crea con el correo (con él se entra y se recupera la contraseña),
 * más contraseña y confirmación con su lista de requisitos. El celular, el documento y los avisos
 * son opcionales; el tratamiento de datos es obligatorio.
 */
class SignUpViewModel(
    private val auth: AuthRepository,
    network: NetworkMonitor,
) : ViewModel() {

    private val state = MutableStateFlow(SignUpUiState())
    val uiState: StateFlow<SignUpUiState> = state.asStateFlow()

    init {
        viewModelScope.launch {
            network.isOnline.collect { online -> state.update { it.copy(isOffline = !online) } }
        }
    }

    fun onNameChange(input: String) = state.update { s ->
        s.copy(name = input, nameError = s.nameError?.let { nameError(input) }, banner = null)
    }

    fun onEmailChange(input: String) = state.update { s ->
        val email = input.trim()
        s.copy(email = email, emailError = s.emailError?.let { emailError(email) }, banner = null)
    }

    fun onPhoneChange(input: String) = state.update { s ->
        val phone = AuthValidation.phoneDigits(input)
        s.copy(phone = phone, phoneError = s.phoneError?.let { phoneError(phone) }, banner = null)
    }

    fun onDocumentChange(input: String) = state.update { it.copy(document = input.trim(), banner = null) }

    fun onPasswordChange(input: String) = state.update { s ->
        s.copy(
            password = input,
            passwordError = s.passwordError?.let { passwordError(input) },
            confirmationError = s.confirmationError?.let { confirmationError(input, s.confirmation) },
            banner = null,
        )
    }

    fun onConfirmationChange(input: String) = state.update { s ->
        s.copy(
            confirmation = input,
            confirmationError = s.confirmationError?.let { confirmationError(s.password, input) },
            banner = null,
        )
    }

    fun onAcceptsDataChange(accepted: Boolean) = state.update {
        it.copy(acceptsData = accepted, consentError = if (accepted) null else it.consentError)
    }

    fun onAcceptsNotificationsChange(accepted: Boolean) = state.update { it.copy(acceptsNotifications = accepted) }

    fun onNameBlur() = state.update { it.copy(nameError = nameError(it.name)) }

    fun onEmailBlur() = state.update { it.copy(emailError = if (it.email.isEmpty()) null else emailError(it.email)) }

    fun onPhoneBlur() = state.update { it.copy(phoneError = phoneError(it.phone)) }

    fun onPasswordBlur() = state.update {
        it.copy(passwordError = if (it.password.isEmpty()) null else passwordError(it.password))
    }

    fun onConfirmationBlur() = state.update {
        it.copy(confirmationError = if (it.confirmation.isEmpty()) null else confirmationError(it.password, it.confirmation))
    }

    fun submit() {
        val current = state.value
        if (current.submitting) return
        val validated = current.copy(
            nameError = nameError(current.name),
            emailError = emailError(current.email),
            phoneError = phoneError(current.phone),
            passwordError = passwordError(current.password),
            confirmationError = confirmationError(current.password, current.confirmation),
            consentError = if (current.acceptsData) null else R.string.error_consent_required,
        )
        val hasErrors = listOf(
            validated.nameError, validated.emailError, validated.phoneError, validated.passwordError,
            validated.confirmationError, validated.consentError,
        ).any { it != null }
        if (hasErrors) {
            state.value = validated
            return
        }

        state.value = validated.copy(submitting = true, banner = null)
        viewModelScope.launch {
            val result = auth.signUp(
                SignUpRequest(
                    name = current.name.trim(),
                    email = current.email,
                    phone = current.phone.ifEmpty { null },
                    document = current.document.ifEmpty { null },
                    password = current.password,
                    acceptsNotifications = current.acceptsNotifications,
                ),
            )
            state.update {
                if (result == AuthResult.Success) {
                    it.copy(submitting = false, signedUp = true)
                } else {
                    it.copy(
                        submitting = false,
                        banner = AuthBanner.from(result) { failure ->
                            if (failure == AuthResult.AccountExists) {
                                AuthBanner.Error(R.string.sign_up_exists_title, R.string.sign_up_exists_body)
                            } else {
                                null
                            }
                        },
                    )
                }
            }
        }
    }

    fun onSignedUpHandled() = state.update { it.copy(signedUp = false) }

    private fun nameError(name: String): Int? = if (name.isBlank()) R.string.error_name_required else null

    /** El celular es opcional: solo se revisa si se escribió. */
    private fun phoneError(phone: String): Int? =
        if (phone.isNotEmpty() && !AuthValidation.isValidPhone(phone)) R.string.error_phone_invalid else null

    private fun passwordError(password: String): Int? = when {
        password.isEmpty() -> R.string.error_password_required
        !AuthValidation.passwordChecks(password, "").rulesMet -> R.string.error_password_rules
        else -> null
    }

    private fun confirmationError(password: String, confirmation: String): Int? = when {
        confirmation.isEmpty() -> R.string.error_confirmation_required
        password != confirmation -> R.string.error_password_mismatch
        else -> null
    }

    companion object {
        val Factory = hakiViewModelFactory { container, _ ->
            SignUpViewModel(container.authRepository, container.networkMonitor)
        }
    }
}
