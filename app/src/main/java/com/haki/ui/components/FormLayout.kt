package com.haki.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import com.haki.ui.theme.HakiTheme

/**
 * Estructura de las pantallas de acceso: encabezado arriba, contenido con scroll en el medio y
 * acciones fijas abajo.
 *
 * - Las acciones respetan la barra de navegación y suben con el teclado (imePadding), así el botón
 *   principal nunca queda tapado.
 * - Con el teclado abierto se ocultan las acciones secundarias (enlace de invitado, notas al pie)
 *   para dejar espacio al formulario; vuelven al cerrarlo.
 * - Sin [topBar], el contenido respeta la barra de estado (Bienvenida).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HakiFormLayout(
    modifier: Modifier = Modifier,
    topBar: (@Composable () -> Unit)? = null,
    contentTopPadding: Dp = HakiTheme.spacing.s4,
    contentGap: Dp = HakiTheme.spacing.s12,
    bottomPadding: Dp = HakiTheme.spacing.s20,
    actionsGap: Dp = HakiTheme.spacing.s10,
    secondaryActions: (@Composable ColumnScope.() -> Unit)? = null,
    scrollState: ScrollState = rememberScrollState(),
    primaryActions: @Composable ColumnScope.() -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    val spacing = HakiTheme.spacing
    val motion = HakiTheme.motion
    val imeVisible = WindowInsets.isImeVisible
    // Con texto grande las acciones secundarias pasan al final del contenido con scroll: fijas abajo
    // ocuparían media pantalla. El botón principal sigue fijo.
    val secondaryInContent = secondaryActions != null && LocalDensity.current.fontScale >= LARGE_TEXT_SCALE
    Column(
        modifier
            .fillMaxSize()
            .background(HakiTheme.colors.background),
    ) {
        if (topBar != null) topBar()
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .then(if (topBar == null) Modifier.statusBarsPadding() else Modifier)
                .verticalScroll(scrollState)
                .padding(start = spacing.screenHorizontal, end = spacing.screenHorizontal, top = contentTopPadding),
            verticalArrangement = Arrangement.spacedBy(contentGap),
        ) {
            content()
            if (secondaryInContent) {
                Column(
                    modifier = Modifier.padding(top = spacing.blockGap, bottom = bottomPadding),
                    verticalArrangement = Arrangement.spacedBy(actionsGap),
                ) { secondaryActions?.invoke(this) }
            }
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.navigationBars.union(WindowInsets.ime))
                .padding(
                    start = spacing.screenHorizontal,
                    end = spacing.screenHorizontal,
                    top = spacing.blockGap,
                    bottom = if (imeVisible) spacing.s12 else bottomPadding,
                ),
            verticalArrangement = Arrangement.spacedBy(actionsGap),
        ) {
            primaryActions()
            if (secondaryActions != null && !secondaryInContent) {
                AnimatedVisibility(
                    visible = !imeVisible,
                    enter = fadeIn(tween(motion.mediumMillis)) + expandVertically(tween(motion.mediumMillis)),
                    exit = fadeOut(tween(motion.fastMillis)) + shrinkVertically(tween(motion.mediumMillis)),
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(actionsGap)) { secondaryActions() }
                }
            }
        }
    }
}

/** Escala de texto (sistema × ajuste de Haki) a partir de la cual se considera texto grande. */
private const val LARGE_TEXT_SCALE = 1.5f

/** Nota al pie atenuada (13), con ícono opcional: avisos de privacidad bajo el botón principal. */
@Composable
fun HakiFootnote(
    text: String,
    modifier: Modifier = Modifier,
    @DrawableRes icon: Int? = null,
    textAlign: TextAlign = TextAlign.Start,
) {
    val colors = HakiTheme.colors
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(HakiTheme.spacing.s8),
        verticalAlignment = Alignment.Top,
    ) {
        if (icon != null) HakiIcon(icon, null, size = HakiTheme.sizes.iconSmall, tint = colors.inkMuted)
        Text(
            text = text,
            modifier = Modifier.weight(1f),
            style = HakiTheme.typography.footnote,
            color = colors.inkMuted,
            textAlign = textAlign,
        )
    }
}

/**
 * Llama a [onBlur] cuando el elemento pierde el foco después de haberlo tenido.
 * Se usa para validar un campo cuando la persona termina de escribirlo, no mientras escribe.
 */
@Composable
fun Modifier.onBlur(onBlur: () -> Unit): Modifier {
    // Se recuerda entre recomposiciones: escribir recompone y no debe olvidar que el campo tenía foco.
    val hadFocus = remember { booleanArrayOf(false) }
    return onFocusChanged { state ->
        if (hadFocus[0] && !state.isFocused) onBlur()
        hadFocus[0] = state.isFocused
    }
}
