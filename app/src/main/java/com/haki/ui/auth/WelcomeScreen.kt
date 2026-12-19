// 01 · Bienvenida: usar Haki sin cuenta, iniciar sesión o registrarse.
package com.haki.ui.auth

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewmodel.compose.viewModel
import com.haki.R
import com.haki.data.session.SessionRepository
import com.haki.ui.hakiViewModelFactory
import com.haki.ui.components.HakiButton
import com.haki.ui.components.HakiButtonStyle
import com.haki.ui.components.HakiFormLayout
import com.haki.ui.components.HakiLogo
import com.haki.ui.components.HakiNotice
import com.haki.ui.components.displayCase
import com.haki.ui.theme.HakiTheme

/** Solo registra el modo invitado; Bienvenida no tiene más estado. */
class WelcomeViewModel(private val session: SessionRepository) : ViewModel() {
    fun continueAsGuest() = session.continueAsGuest()

    companion object {
        val Factory = hakiViewModelFactory { container, _ -> WelcomeViewModel(container.sessionRepository) }
    }
}

@Composable
fun WelcomeDestination(
    onContinueAsGuest: () -> Unit,
    onSignIn: () -> Unit,
    onSignUp: () -> Unit,
    viewModel: WelcomeViewModel = viewModel(factory = WelcomeViewModel.Factory),
) {
    WelcomeScreen(
        onContinueAsGuest = {
            viewModel.continueAsGuest()
            onContinueAsGuest()
        },
        onSignIn = onSignIn,
        onSignUp = onSignUp,
    )
}

/** Entrar sin registrarse va primero: el modo invitado no se esconde. */
@Composable
fun WelcomeScreen(
    onContinueAsGuest: () -> Unit,
    onSignIn: () -> Unit,
    onSignUp: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = HakiTheme.spacing
    val sizes = HakiTheme.sizes
    HakiFormLayout(
        modifier = modifier,
        contentTopPadding = spacing.s18,
        contentGap = spacing.s18,
        bottomPadding = spacing.s24,
        actionsGap = spacing.s12,
        primaryActions = {
            HakiButton(
                text = stringResource(R.string.welcome_guest),
                onClick = onContinueAsGuest,
                icon = R.drawable.ic_arrow_right,
            )
            HakiButton(
                text = stringResource(R.string.welcome_sign_in),
                onClick = onSignIn,
                style = HakiButtonStyle.Secondary,
            )
            HakiButton(
                text = stringResource(R.string.welcome_sign_up),
                onClick = onSignUp,
                style = HakiButtonStyle.Secondary,
            )
        },
    ) {
        HakiLogo(width = sizes.logoWelcome, areaHeight = sizes.logoAreaWelcome, alignStart = true)
        Column(verticalArrangement = Arrangement.spacedBy(spacing.s10)) {
            Text(
                text = stringResource(R.string.welcome_title).displayCase(),
                modifier = Modifier
                    .fillMaxWidth()
                    .semantics { heading() },
                style = HakiTheme.typography.displayHero,
                color = HakiTheme.colors.ink,
            )
            Text(
                text = stringResource(R.string.welcome_lead),
                style = HakiTheme.typography.lead,
                color = HakiTheme.colors.ink,
            )
        }
        HakiNotice(
            title = stringResource(R.string.welcome_notice_title),
            body = stringResource(R.string.welcome_notice_body),
        )
    }
}

@Preview(name = "01 Bienvenida", widthDp = 390, heightDp = 844, showBackground = true)
@Composable
internal fun WelcomeScreenPreview() = HakiTheme {
    WelcomeScreen(onContinueAsGuest = {}, onSignIn = {}, onSignUp = {})
}
