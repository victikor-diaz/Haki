package com.haki.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.tooling.preview.Preview
import com.haki.R
import com.haki.ui.theme.HakiColors
import com.haki.ui.theme.HakiTheme

/** Variantes de botón del Figma. */
enum class HakiButtonStyle {
    /** Tinta con texto blanco: la acción principal de la pantalla. */
    Primary,

    /** Blanco con borde arena: acciones alternativas ("Iniciar sesión", "Compartir"). */
    Secondary,

    /** Durazno sin borde: salida suave ("Usar Haki sin cuenta", "Volver a iniciar sesión"). */
    Soft,
}

@Immutable
private data class ButtonColors(val container: Color, val content: Color, val border: Color, val ripple: Color)

private fun HakiColors.forButton(style: HakiButtonStyle, enabled: Boolean): ButtonColors = when {
    !enabled -> ButtonColors(disabledContainer, disabledContent, Color.Transparent, ink)
    style == HakiButtonStyle.Primary -> ButtonColors(ink, onInk, ink, onInk)
    style == HakiButtonStyle.Secondary -> ButtonColors(surface, ink, outline, ink)
    else -> ButtonColors(peach, ink, peach, ink)
}

/**
 * Botón de 56 dp de alto y radio 16. Crece en alto si el texto se agranda (no se corta al 200 %).
 * Con [loading] se bloquea y muestra un indicador en lugar del ícono; TalkBack lo anuncia.
 * [dense] reduce el relleno lateral (12) para pares de botones lado a lado ("Descargar PDF" / "Compartir").
 */
@Composable
fun HakiButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    style: HakiButtonStyle = HakiButtonStyle.Primary,
    @DrawableRes icon: Int? = null,
    enabled: Boolean = true,
    loading: Boolean = false,
    dense: Boolean = false,
) {
    val sizes = HakiTheme.sizes
    val spacing = HakiTheme.spacing
    val shape = HakiTheme.shapes.large
    val colors = HakiTheme.colors.forButton(style, enabled)
    val loadingLabel = stringResource(R.string.state_loading)
    val fade = HakiTheme.motion.fastMillis

    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = sizes.buttonHeight)
            .hakiClickable(
                onClick = onClick,
                shape = shape,
                enabled = enabled && !loading,
                rippleColor = colors.ripple,
            )
            .background(colors.container, shape)
            .border(sizes.border, colors.border, shape)
            .semantics { if (loading) stateDescription = loadingLabel }
            .padding(horizontal = if (dense) spacing.s12 else spacing.buttonHorizontal, vertical = spacing.s8),
        horizontalArrangement = Arrangement.spacedBy(spacing.s10, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AnimatedContent(
            targetState = loading,
            transitionSpec = {
                fadeIn(tween(fade)) togetherWith fadeOut(tween(fade))
            },
            label = "buttonLeading",
        ) { isLoading ->
            when {
                isLoading -> CircularProgressIndicator(
                    modifier = Modifier.size(sizes.progressIndicator),
                    color = colors.content,
                    strokeWidth = sizes.progressStroke,
                )
                icon != null -> HakiIcon(icon, null, size = sizes.iconButtonGlyph, tint = colors.content)
            }
        }
        Text(
            text = text,
            style = HakiTheme.typography.button,
            color = colors.content,
            textAlign = TextAlign.Center,
        )
    }
}

/**
 * Mini-acción de la tarjeta destacada de Inicio: píldora tinta (radio 12) con texto 14 y flecha.
 * Toda la fila recibe el toque y mide al menos 48 dp.
 */
@Composable
fun HakiQuickAction(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = HakiTheme.colors
    val spacing = HakiTheme.spacing
    Row(
        modifier = modifier
            .heightIn(min = HakiTheme.sizes.minTouchTarget)
            .hakiClickable(onClick = onClick, shape = HakiTheme.shapes.small),
        horizontalArrangement = Arrangement.spacedBy(spacing.s8),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = text,
            modifier = Modifier
                .background(colors.ink, HakiTheme.shapes.small)
                .padding(horizontal = spacing.s12, vertical = spacing.s8),
            style = HakiTheme.typography.label,
            color = colors.onInk,
        )
        HakiIcon(R.drawable.ic_arrow_right, null, size = HakiTheme.sizes.iconField)
    }
}

/**
 * Mini-botón (radio 12, texto 14): "Usar cámara" (tinta) y "Subir archivo" ([secondary], blanco con
 * borde). Se ve pequeño pero su área táctil llega a 48 dp.
 */
@Composable
fun HakiMiniButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    secondary: Boolean = false,
    enabled: Boolean = true,
) {
    val colors = HakiTheme.colors
    val shape = HakiTheme.shapes.small
    val container = when {
        !enabled -> colors.disabledContainer
        secondary -> colors.surface
        else -> colors.ink
    }
    val content = when {
        !enabled -> colors.disabledContent
        secondary -> colors.ink
        else -> colors.onInk
    }
    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .hakiClickable(onClick = onClick, shape = shape, enabled = enabled, rippleColor = if (secondary) colors.ink else colors.onInk),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            modifier = Modifier
                .background(container, shape)
                .border(HakiTheme.sizes.border, if (secondary && enabled) colors.outline else container, shape)
                .padding(horizontal = HakiTheme.spacing.s12, vertical = HakiTheme.spacing.s8),
            style = HakiTheme.typography.label,
            color = content,
        )
    }
}

/** Botón cuadrado de 44 dp del encabezado ("Volver", "Cerrar"). El área táctil llega a 48 dp. */
@Composable
fun HakiIconButton(
    @DrawableRes icon: Int,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    soft: Boolean = false,
) {
    val colors = HakiTheme.colors
    val shape = HakiTheme.shapes.medium
    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .size(HakiTheme.sizes.iconButton)
            .hakiClickable(onClick = onClick, shape = shape)
            .background(if (soft) colors.peach else colors.surface, shape)
            .semantics { this.contentDescription = contentDescription },
        contentAlignment = Alignment.Center,
    ) {
        HakiIcon(icon, null, size = HakiTheme.sizes.iconLarge)
    }
}

/** Estilos de enlace de texto del Figma. */
enum class HakiLinkStyle {
    /** Tinta, negrita 15, subrayado: "¿Olvidaste tu contraseña? Recuperar acceso". */
    Underlined,

    /** Naranja de texto, negrita 14: "Crear cuenta o iniciar sesión →". */
    Accent,
}

/** Enlace de texto con área táctil de 48 dp aunque el texto sea más bajo. */
@Composable
fun HakiTextLink(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    style: HakiLinkStyle = HakiLinkStyle.Underlined,
    textAlign: TextAlign = TextAlign.Center,
    wrapContent: Boolean = false,
) {
    val typography = HakiTheme.typography
    val colors = HakiTheme.colors
    Box(
        modifier = modifier
            .sizeIn(minHeight = HakiTheme.sizes.minTouchTarget)
            .hakiClickable(onClick = onClick, shape = HakiTheme.shapes.small, role = Role.Button, scaleOnPress = false),
        contentAlignment = Alignment.CenterStart,
    ) {
        Text(
            text = text,
            // Dentro de una fila ([wrapContent]) mide lo que su texto; suelto ocupa el ancho para centrarse.
            modifier = if (wrapContent) Modifier else Modifier.fillMaxWidth(),
            style = when (style) {
                HakiLinkStyle.Underlined -> typography.option.copy(textDecoration = TextDecoration.Underline)
                HakiLinkStyle.Accent -> typography.label
            },
            color = if (style == HakiLinkStyle.Underlined) colors.ink else colors.accentText,
            textAlign = textAlign,
        )
    }
}

@Preview(name = "Botones", widthDp = 390)
@Composable
internal fun ButtonsPreview() = HakiPreview {
    Column(verticalArrangement = Arrangement.spacedBy(HakiTheme.spacing.s12)) {
        HakiButton(stringResource(R.string.welcome_guest), {}, icon = R.drawable.ic_arrow_right)
        HakiButton(stringResource(R.string.welcome_sign_in), {}, style = HakiButtonStyle.Secondary)
        HakiButton(stringResource(R.string.sign_in_guest), {}, style = HakiButtonStyle.Soft)
        HakiButton(stringResource(R.string.action_continue), {}, icon = R.drawable.ic_arrow_right, loading = true)
        HakiButton(stringResource(R.string.action_continue), {}, enabled = false)
        Row(horizontalArrangement = Arrangement.spacedBy(HakiTheme.spacing.s10)) {
            HakiButton(
                stringResource(R.string.petition_download_pdf), {},
                modifier = Modifier.weight(1f), icon = R.drawable.ic_download, dense = true,
            )
            HakiButton(
                stringResource(R.string.petition_share), {},
                modifier = Modifier.weight(1f), style = HakiButtonStyle.Secondary, icon = R.drawable.ic_share_2, dense = true,
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(HakiTheme.spacing.s12)) {
            HakiIconButton(R.drawable.ic_arrow_left, stringResource(R.string.cd_back), {})
            HakiIconButton(R.drawable.ic_x_circle, stringResource(R.string.cd_close), {}, soft = true)
        }
        HakiTextLink(stringResource(R.string.sign_in_forgot), {})
        HakiTextLink(stringResource(R.string.welcome_sign_up), {}, style = HakiLinkStyle.Accent, textAlign = TextAlign.Start)
    }
}

@Preview(name = "Botones al 200 %", widthDp = 390, fontScale = 2f)
@Composable
internal fun ButtonsLargeTextPreview() = HakiPreview {
    Column(verticalArrangement = Arrangement.spacedBy(HakiTheme.spacing.s12)) {
        HakiButton(stringResource(R.string.chat_prepare_petition), {}, icon = R.drawable.ic_file_plus)
        HakiButton(stringResource(R.string.sign_in_guest), {}, style = HakiButtonStyle.Soft)
    }
}
