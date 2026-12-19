// 04 · Recuperar acceso: pide el correo y confirma el envío del enlace.
package com.haki.ui.auth

import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.autofill.ContentType
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.haki.R
import com.haki.ui.components.HakiButton
import com.haki.ui.components.HakiFootnote
import com.haki.ui.components.HakiFormLayout
import com.haki.ui.components.HakiLogo
import com.haki.ui.components.HakiNotice
import com.haki.ui.components.HakiNoticeTone
import com.haki.ui.components.HakiNumberedStep
import com.haki.ui.components.HakiSectionTitle
import com.haki.ui.components.HakiSuccessCard
import com.haki.ui.components.HakiTextField
import com.haki.ui.components.HakiTextLink
import com.haki.ui.components.HakiTopBar
import com.haki.ui.components.onBlur
import com.haki.ui.theme.HakiTheme
import java.util.Locale

@Composable
fun RecoverDestination(
    onBack: () -> Unit,
    onBackToSignIn: () -> Unit,
    viewModel: RecoverViewModel = viewModel(factory = RecoverViewModel.Factory),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    RecoverScreen(
        state = state,
        actions = RecoverActions(
            onBack = onBack,
            onEmailChange = viewModel::onEmailChange,
            onBlur = viewModel::onBlur,
            onSubmit = viewModel::submit,
            onResend = viewModel::resend,
            onUseAnotherEmail = viewModel::useAnotherEmail,
            onBackToSignIn = onBackToSignIn,
        ),
    )
}

class RecoverActions(
    val onBack: () -> Unit = {},
    val onEmailChange: (String) -> Unit = {},
    val onBlur: () -> Unit = {},
    val onSubmit: () -> Unit = {},
    val onResend: () -> Unit = {},
    val onUseAnotherEmail: () -> Unit = {},
    val onBackToSignIn: () -> Unit = {},
)

@Composable
fun RecoverScreen(
    state: RecoverUiState,
    actions: RecoverActions,
    modifier: Modifier = Modifier,
) {
    val focusManager = LocalFocusManager.current
    val fadeMillis = HakiTheme.motion.fastMillis
    val submit = {
        focusManager.clearFocus()
        actions.onSubmit()
    }
    val sentTo = state.sentTo
    HakiFormLayout(
        modifier = modifier,
        topBar = {
            HakiTopBar(
                title = stringResource(R.string.recover_title),
                subtitle = stringResource(R.string.recover_subtitle),
                onBack = actions.onBack,
            )
        },
        primaryActions = {
            Column {
                AuthBannerArea(
                    banner = state.banner,
                    isOffline = state.isOffline,
                    onRetry = if (sentTo == null) submit else actions.onResend,
                )
                if (sentTo == null) {
                    HakiButton(
                        text = stringResource(R.string.recover_submit),
                        onClick = submit,
                        icon = R.drawable.ic_mail,
                        enabled = state.canSubmit,
                        loading = state.submitting,
                    )
                } else {
                    HakiButton(
                        text = stringResource(R.string.recover_back_to_sign_in),
                        onClick = actions.onBackToSignIn,
                        icon = R.drawable.ic_arrow_right,
                    )
                }
            }
        },
        secondaryActions = {
            HakiFootnote(
                stringResource(if (sentTo == null) R.string.recover_privacy else R.string.recover_warning),
                icon = R.drawable.ic_shield_check,
            )
        },
    ) {
        HakiLogo(width = HakiTheme.sizes.logoRecover, areaHeight = HakiTheme.sizes.logoArea)
        AnimatedContent(
            targetState = sentTo,
            transitionSpec = { fadeIn(tween(fadeMillis)) togetherWith fadeOut(tween(fadeMillis)) },
            contentKey = { it != null },
            label = "recoverStep",
        ) { sent ->
            Column(verticalArrangement = Arrangement.spacedBy(HakiTheme.spacing.s12)) {
                if (sent == null) {
                    EmailStep(state, actions, submit)
                } else {
                    SentStep(state, sent, actions)
                }
            }
        }
    }
}

/** Primer paso: el correo de la cuenta. */
@Composable
private fun EmailStep(state: RecoverUiState, actions: RecoverActions, submit: () -> Unit) {
    Text(
        text = stringResource(R.string.recover_intro),
        style = HakiTheme.typography.body,
        color = HakiTheme.colors.inkMuted,
    )
    HakiTextField(
        value = state.email,
        onValueChange = actions.onEmailChange,
        label = stringResource(R.string.recover_field_email),
        modifier = Modifier.onBlur(actions.onBlur),
        placeholder = stringResource(R.string.field_email_placeholder),
        trailingIcon = R.drawable.ic_mail,
        errorMessage = state.error?.let { stringResource(it) },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Done),
        keyboardActions = KeyboardActions(onDone = { if (state.canSubmit) submit() }),
        contentType = ContentType.EmailAddress,
    )
    HakiNotice(
        title = stringResource(R.string.recover_help_title),
        body = stringResource(R.string.recover_help_body),
    )
}

/** Después del envío: qué sigue, reenviar y volver a Acceso. */
@Composable
private fun SentStep(state: RecoverUiState, sentTo: String, actions: RecoverActions) {
    val colors = HakiTheme.colors
    val motion = HakiTheme.motion
    HakiSuccessCard(
        title = stringResource(R.string.recover_sent_title),
        body = stringResource(R.string.recover_sent_body, sentTo),
    )
    AnimatedVisibility(
        visible = state.resent,
        enter = fadeIn(tween(motion.mediumMillis)) + expandVertically(tween(motion.mediumMillis)),
        exit = fadeOut(tween(motion.fastMillis)) + shrinkVertically(tween(motion.mediumMillis)),
    ) {
        HakiNotice(title = stringResource(R.string.recover_resent), tone = HakiNoticeTone.Success, announce = true)
    }
    HakiSectionTitle(stringResource(R.string.recover_next_title))
    listOf(R.string.recover_next_1, R.string.recover_next_2, R.string.recover_next_3).forEachIndexed { index, step ->
        HakiNumberedStep(number = index + 1, text = stringResource(step))
    }
    // Firebase no dice si el correo tiene cuenta: si no la tiene, el enlace nunca llega.
    HakiNotice(
        title = stringResource(R.string.recover_not_arriving_title),
        body = stringResource(R.string.recover_not_arriving_body),
    )
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(HakiTheme.spacing.s7),
    ) {
        if (state.secondsUntilResend > 0) {
            Text(
                text = boldArgument(R.string.recover_resend_in, formatSeconds(state.secondsUntilResend), colors.ink),
                style = HakiTheme.typography.description,
                color = colors.inkMuted,
                textAlign = TextAlign.Center,
            )
        } else {
            HakiTextLink(text = stringResource(R.string.recover_resend), onClick = actions.onResend)
        }
        HakiTextLink(text = stringResource(R.string.recover_change_email), onClick = actions.onUseAnotherEmail)
    }
}

/** Texto de un recurso con su argumento en negrita y otro color, como en el Figma. */
@Composable
private fun boldArgument(@StringRes res: Int, argument: String, color: Color): AnnotatedString {
    val full = stringResource(res, argument)
    val start = full.indexOf(argument)
    return buildAnnotatedString {
        append(full)
        if (start >= 0) addStyle(SpanStyle(fontWeight = FontWeight.Bold, color = color), start, start + argument.length)
    }
}

/** "00:42", para la cuenta regresiva del reenvío. */
private fun formatSeconds(seconds: Int): String =
    String.format(Locale.ROOT, "%02d:%02d", seconds / 60, seconds % 60)

@Preview(name = "04 Recuperar acceso", widthDp = 390, heightDp = 844)
@Composable
internal fun RecoverScreenPreview() = HakiTheme {
    RecoverScreen(state = RecoverUiState(email = "maria.r@gmail.com"), actions = RecoverActions())
}

@Preview(name = "04 Recuperar acceso · sin conexión", widthDp = 390, heightDp = 844)
@Composable
internal fun RecoverScreenOfflinePreview() = HakiTheme {
    RecoverScreen(
        state = RecoverUiState(email = "tucorreo@", isOffline = true, error = R.string.error_email_invalid),
        actions = RecoverActions(),
    )
}

@Preview(name = "04 Recuperar acceso · enlace enviado", widthDp = 390, heightDp = 1000)
@Composable
internal fun RecoverScreenSentPreview() = HakiTheme {
    RecoverScreen(
        state = RecoverUiState(email = "maria.r@gmail.com", sentTo = "maria.r@gmail.com", secondsUntilResend = 42),
        actions = RecoverActions(),
    )
}
