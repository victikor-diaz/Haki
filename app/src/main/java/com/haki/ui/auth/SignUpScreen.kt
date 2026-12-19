// 03 · Crear cuenta: formulario de registro.
package com.haki.ui.auth

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.autofill.ContentType
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.haki.R
import com.haki.ui.components.HakiButton
import com.haki.ui.components.HakiCheckRow
import com.haki.ui.components.HakiFootnote
import com.haki.ui.components.HakiFormLayout
import com.haki.ui.components.HakiLogo
import com.haki.ui.components.HakiNotice
import com.haki.ui.components.HakiPasswordField
import com.haki.ui.components.HakiTextField
import com.haki.ui.components.HakiTopBar
import com.haki.ui.components.onBlur
import com.haki.ui.theme.HakiTheme

@Composable
fun SignUpDestination(
    onBack: () -> Unit,
    onSignedUp: () -> Unit,
    viewModel: SignUpViewModel = viewModel(factory = SignUpViewModel.Factory),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(state.signedUp) {
        if (state.signedUp) {
            viewModel.onSignedUpHandled()
            onSignedUp()
        }
    }
    SignUpScreen(
        state = state,
        actions = SignUpActions(
            onBack = onBack,
            onNameChange = viewModel::onNameChange,
            onNameBlur = viewModel::onNameBlur,
            onEmailChange = viewModel::onEmailChange,
            onEmailBlur = viewModel::onEmailBlur,
            onPhoneChange = viewModel::onPhoneChange,
            onPhoneBlur = viewModel::onPhoneBlur,
            onDocumentChange = viewModel::onDocumentChange,
            onPasswordChange = viewModel::onPasswordChange,
            onPasswordBlur = viewModel::onPasswordBlur,
            onConfirmationChange = viewModel::onConfirmationChange,
            onConfirmationBlur = viewModel::onConfirmationBlur,
            onAcceptsDataChange = viewModel::onAcceptsDataChange,
            onAcceptsNotificationsChange = viewModel::onAcceptsNotificationsChange,
            onSubmit = viewModel::submit,
        ),
    )
}

/** Acciones de la pantalla agrupadas, para no pasar quince lambdas sueltas. */
class SignUpActions(
    val onBack: () -> Unit = {},
    val onNameChange: (String) -> Unit = {},
    val onNameBlur: () -> Unit = {},
    val onEmailChange: (String) -> Unit = {},
    val onEmailBlur: () -> Unit = {},
    val onPhoneChange: (String) -> Unit = {},
    val onPhoneBlur: () -> Unit = {},
    val onDocumentChange: (String) -> Unit = {},
    val onPasswordChange: (String) -> Unit = {},
    val onPasswordBlur: () -> Unit = {},
    val onConfirmationChange: (String) -> Unit = {},
    val onConfirmationBlur: () -> Unit = {},
    val onAcceptsDataChange: (Boolean) -> Unit = {},
    val onAcceptsNotificationsChange: (Boolean) -> Unit = {},
    val onSubmit: () -> Unit = {},
)

@Composable
fun SignUpScreen(
    state: SignUpUiState,
    actions: SignUpActions,
    modifier: Modifier = Modifier,
) {
    val spacing = HakiTheme.spacing
    val focusManager = LocalFocusManager.current
    val submit = {
        focusManager.clearFocus()
        actions.onSubmit()
    }
    val checks = state.passwordChecks
    HakiFormLayout(
        modifier = modifier,
        topBar = {
            HakiTopBar(
                title = stringResource(R.string.sign_up_title),
                subtitle = stringResource(R.string.sign_up_subtitle),
                onBack = actions.onBack,
            )
        },
        actionsGap = spacing.s8,
        primaryActions = {
            Column {
                AuthBannerArea(banner = state.banner, isOffline = state.isOffline, onRetry = submit)
                HakiButton(
                    text = stringResource(R.string.sign_up_submit),
                    onClick = submit,
                    enabled = state.canSubmit,
                    loading = state.submitting,
                )
            }
        },
        secondaryActions = {
            HakiFootnote(stringResource(R.string.sign_up_disclaimer))
        },
    ) {
        HakiLogo(width = HakiTheme.sizes.logoSignUp, areaHeight = HakiTheme.sizes.logoArea)
        HakiTextField(
            value = state.name,
            onValueChange = actions.onNameChange,
            label = stringResource(R.string.field_name),
            modifier = Modifier.onBlur(actions.onNameBlur),
            placeholder = stringResource(R.string.field_name_placeholder),
            errorMessage = state.nameError?.let { stringResource(it) },
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.Words,
                keyboardType = KeyboardType.Text,
                imeAction = ImeAction.Next,
            ),
            contentType = ContentType.PersonFirstName,
        )
        HakiTextField(
            value = state.email,
            onValueChange = actions.onEmailChange,
            label = stringResource(R.string.field_email),
            modifier = Modifier.onBlur(actions.onEmailBlur),
            placeholder = stringResource(R.string.field_email_placeholder),
            trailingIcon = R.drawable.ic_mail,
            errorMessage = state.emailError?.let { stringResource(it) },
            helperText = stringResource(R.string.field_email_sign_up_helper),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Next),
            contentType = ContentType.EmailAddress,
        )
        HakiPasswordField(
            value = state.password,
            onValueChange = actions.onPasswordChange,
            label = stringResource(R.string.field_password),
            modifier = Modifier.onBlur(actions.onPasswordBlur),
            placeholder = stringResource(R.string.field_password_placeholder),
            errorMessage = state.passwordError?.let { stringResource(it) },
            isNewPassword = true,
        )
        HakiPasswordField(
            value = state.confirmation,
            onValueChange = actions.onConfirmationChange,
            label = stringResource(R.string.field_confirm_password),
            modifier = Modifier.onBlur(actions.onConfirmationBlur),
            errorMessage = state.confirmationError?.let { stringResource(it) },
            isNewPassword = true,
        )
        PasswordRequirements(checks)
        HakiTextField(
            value = state.phone,
            onValueChange = actions.onPhoneChange,
            label = stringResource(R.string.field_phone_optional),
            modifier = Modifier.onBlur(actions.onPhoneBlur),
            placeholder = stringResource(R.string.field_phone_placeholder),
            trailingIcon = R.drawable.ic_phone,
            errorMessage = state.phoneError?.let { stringResource(it) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone, imeAction = ImeAction.Next),
            visualTransformation = PhoneVisualTransformation,
            contentType = ContentType.PhoneNumber,
        )
        HakiTextField(
            value = state.document,
            onValueChange = actions.onDocumentChange,
            label = stringResource(R.string.field_document),
            placeholder = stringResource(R.string.field_document_placeholder),
            trailingIcon = R.drawable.ic_id_card,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { focusManager.moveFocus(FocusDirection.Down) }),
        )
        HakiNotice(
            title = stringResource(R.string.sign_up_optional_notice_title),
            body = stringResource(R.string.sign_up_optional_notice_body),
        )
        HakiCheckRow(
            title = stringResource(R.string.consent_data_title),
            description = stringResource(R.string.consent_data_body),
            checked = state.acceptsData,
            onCheckedChange = actions.onAcceptsDataChange,
            errorMessage = state.consentError?.let { stringResource(it) },
        )
        HakiCheckRow(
            title = stringResource(R.string.consent_notifications_title),
            description = stringResource(R.string.consent_notifications_body),
            checked = state.acceptsNotifications,
            onCheckedChange = actions.onAcceptsNotificationsChange,
        )
    }
}

@Preview(name = "03 Crear cuenta", widthDp = 390, heightDp = 1300)
@Composable
internal fun SignUpScreenPreview() = HakiTheme {
    SignUpScreen(
        state = SignUpUiState(name = "María", email = "maria.r@gmail.com", phone = "3001234567", password = "haki2026", acceptsData = true),
        actions = SignUpActions(),
    )
}

@Preview(name = "03 Crear cuenta · errores", widthDp = 390, heightDp = 1300)
@Composable
internal fun SignUpScreenErrorPreview() = HakiTheme {
    SignUpScreen(
        state = SignUpUiState(
            name = "", email = "maria@correo", phone = "300", password = "haki", confirmation = "hak",
            nameError = R.string.error_name_required,
            emailError = R.string.error_email_invalid,
            phoneError = R.string.error_phone_invalid,
            passwordError = R.string.error_password_rules,
            confirmationError = R.string.error_password_mismatch,
            consentError = R.string.error_consent_required,
        ),
        actions = SignUpActions(),
    )
}
