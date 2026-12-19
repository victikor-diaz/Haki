// 02 · Acceso: correo y contraseña, o usar Haki sin cuenta.
package com.haki.ui.auth

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.autofill.ContentType
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.haki.R
import com.haki.ui.components.HakiButton
import com.haki.ui.components.HakiButtonStyle
import com.haki.ui.components.HakiFormLayout
import com.haki.ui.components.HakiLogo
import com.haki.ui.components.HakiPasswordField
import com.haki.ui.components.HakiTextField
import com.haki.ui.components.HakiTextLink
import com.haki.ui.components.HakiTopBar
import com.haki.ui.components.onBlur
import com.haki.ui.theme.HakiTheme

/** [onForgotPassword] recibe el correo ya escrito, para no pedirlo dos veces. */
@Composable
fun SignInDestination(
    onBack: () -> Unit,
    onForgotPassword: (email: String) -> Unit,
    onSignedIn: () -> Unit,
    onContinueAsGuest: () -> Unit,
    viewModel: SignInViewModel = viewModel(factory = SignInViewModel.Factory),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(state.signedIn) {
        if (state.signedIn) {
            viewModel.onSignedInHandled()
            onSignedIn()
        }
    }
    SignInScreen(
        state = state,
        onBack = onBack,
        onEmailChange = viewModel::onEmailChange,
        onEmailBlur = viewModel::onEmailBlur,
        onPasswordChange = viewModel::onPasswordChange,
        onForgotPassword = { onForgotPassword(state.email) },
        onSubmit = viewModel::submit,
        onContinueAsGuest = {
            viewModel.continueAsGuest()
            onContinueAsGuest()
        },
    )
}

@Composable
fun SignInScreen(
    state: SignInUiState,
    onBack: () -> Unit,
    onEmailChange: (String) -> Unit,
    onEmailBlur: () -> Unit,
    onPasswordChange: (String) -> Unit,
    onForgotPassword: () -> Unit,
    onSubmit: () -> Unit,
    onContinueAsGuest: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = HakiTheme.spacing
    val focusManager = LocalFocusManager.current
    val submit = {
        focusManager.clearFocus()
        onSubmit()
    }
    HakiFormLayout(
        modifier = modifier,
        topBar = {
            HakiTopBar(
                title = stringResource(R.string.sign_in_title),
                subtitle = stringResource(R.string.sign_in_subtitle),
                onBack = onBack,
            )
        },
        contentTopPadding = spacing.s8,
        contentGap = spacing.s14,
        bottomPadding = spacing.s24,
        actionsGap = spacing.s12,
        primaryActions = {
            Column {
                AuthBannerArea(banner = state.banner, isOffline = state.isOffline, onRetry = submit)
                HakiButton(
                    text = stringResource(R.string.action_continue),
                    onClick = submit,
                    icon = R.drawable.ic_arrow_right,
                    enabled = state.canSubmit,
                    loading = state.submitting,
                )
            }
        },
        secondaryActions = {
            HorizontalDivider(thickness = HakiTheme.sizes.divider, color = HakiTheme.colors.outline)
            HakiButton(
                text = stringResource(R.string.sign_in_guest),
                onClick = onContinueAsGuest,
                style = HakiButtonStyle.Soft,
            )
        },
    ) {
        HakiLogo(width = HakiTheme.sizes.logoSignIn, areaHeight = HakiTheme.sizes.logoAreaSignIn)
        Text(
            text = stringResource(R.string.sign_in_intro),
            style = HakiTheme.typography.body,
            color = HakiTheme.colors.inkMuted,
        )
        HakiTextField(
            value = state.email,
            onValueChange = onEmailChange,
            label = stringResource(R.string.field_email),
            modifier = Modifier.onBlur(onEmailBlur),
            placeholder = stringResource(R.string.field_email_placeholder),
            trailingIcon = R.drawable.ic_mail,
            errorMessage = state.emailError?.let { stringResource(it) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Next),
            contentType = ContentType.EmailAddress + ContentType.Username,
        )
        HakiPasswordField(
            value = state.password,
            onValueChange = onPasswordChange,
            label = stringResource(R.string.field_password),
            placeholder = stringResource(R.string.field_password_placeholder),
            errorMessage = state.passwordError?.let { stringResource(it) },
            imeAction = ImeAction.Done,
            keyboardActions = KeyboardActions(onDone = { if (state.canSubmit) submit() }),
        )
        HakiTextLink(text = stringResource(R.string.sign_in_forgot), onClick = onForgotPassword)
    }
}

@Preview(name = "02 Acceso", widthDp = 390, heightDp = 844)
@Composable
internal fun SignInScreenPreview() = HakiTheme {
    SignInScreen(
        state = SignInUiState(),
        onBack = {}, onEmailChange = {}, onEmailBlur = {},
        onPasswordChange = {}, onForgotPassword = {}, onSubmit = {}, onContinueAsGuest = {},
    )
}

@Preview(name = "02 Acceso · errores", widthDp = 390, heightDp = 844)
@Composable
internal fun SignInScreenErrorPreview() = HakiTheme {
    SignInScreen(
        state = SignInUiState(
            email = "maria@correo",
            password = "incorrecta1",
            emailError = R.string.error_email_invalid,
            banner = AuthBanner.Error(R.string.sign_in_failed_title, R.string.sign_in_failed_body),
        ),
        onBack = {}, onEmailChange = {}, onEmailBlur = {},
        onPasswordChange = {}, onForgotPassword = {}, onSubmit = {}, onContinueAsGuest = {},
    )
}
