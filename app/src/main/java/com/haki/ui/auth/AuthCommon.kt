package com.haki.ui.auth

import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import com.haki.R
import com.haki.data.auth.AuthResult
import com.haki.ui.components.HakiNotice
import com.haki.ui.components.HakiNoticeTone
import com.haki.ui.components.HakiOfflineNotice
import com.haki.ui.components.HakiRequirementList
import com.haki.ui.theme.HakiTheme

/** Aviso de error de un envío. Sin conexión tiene su propio aviso, con reintento. */
@Immutable
sealed interface AuthBanner {
    data object Offline : AuthBanner
    data class Error(@param:StringRes val title: Int, @param:StringRes val body: Int) : AuthBanner

    companion object {
        val Generic = Error(R.string.state_error_title, R.string.state_error_body)

        /** Traduce un resultado fallido al aviso que corresponde; [specific] cubre los errores propios de cada pantalla. */
        fun from(result: AuthResult, specific: (AuthResult) -> AuthBanner? = { null }): AuthBanner =
            when (result) {
                AuthResult.Offline -> Offline
                else -> specific(result) ?: Generic
            }
    }
}

/**
 * Muestra "Sin conexión" si el teléfono está desconectado (aunque nada haya fallado aún), o el aviso
 * del último envío fallido. Aparece y desaparece con un movimiento corto.
 * La separación [gap] va dentro del aviso para no dejar un hueco cuando no hay nada que mostrar.
 */
@Composable
fun AuthBannerArea(
    banner: AuthBanner?,
    isOffline: Boolean,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
    gap: Dp = HakiTheme.spacing.blockGap,
) {
    val motion = HakiTheme.motion
    val shown = if (isOffline) AuthBanner.Offline else banner
    // Conserva el último aviso mientras se anima su salida.
    // Guardado fuera del sistema de estado: solo se lee durante la salida y no debe recomponer.
    val lastShown = remember { arrayOfNulls<AuthBanner>(1) }
    if (shown != null) lastShown[0] = shown
    AnimatedVisibility(
        visible = shown != null,
        modifier = modifier,
        enter = fadeIn(tween(motion.mediumMillis)) + expandVertically(tween(motion.mediumMillis)),
        exit = fadeOut(tween(motion.fastMillis)) + shrinkVertically(tween(motion.mediumMillis)),
    ) {
        when (val current = lastShown[0]) {
            AuthBanner.Offline -> HakiOfflineNotice(Modifier.padding(bottom = gap), onRetry = onRetry)
            is AuthBanner.Error -> HakiNotice(
                title = stringResource(current.title),
                modifier = Modifier.padding(bottom = gap),
                body = stringResource(current.body),
                tone = HakiNoticeTone.Error,
            )
            null -> Unit
        }
    }
}

/** Lista "Tu contraseña debe tener:" conectada a las reglas de [AuthValidation]. */
@Composable
fun PasswordRequirements(checks: PasswordChecks, modifier: Modifier = Modifier) {
    HakiRequirementList(
        title = stringResource(R.string.password_requirements_title),
        requirements = listOf(
            stringResource(R.string.password_requirement_length) to checks.length,
            stringResource(R.string.password_requirement_mix) to checks.letterAndNumber,
            stringResource(R.string.password_requirement_match) to checks.match,
        ),
        modifier = modifier,
    )
}
