package com.haki.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import com.haki.R
import com.haki.ui.theme.HakiColors
import com.haki.ui.theme.HakiTheme
import com.haki.ui.theme.hakiCardShadow

/** Rellenos de tarjeta del Figma. */
enum class HakiCardTone { Surface, Peach, Success, Error }

/** Sombra de tarjeta: ninguna, suave (desenfoque 9) o amplia (desenfoque 18, tarjetas de éxito). */
enum class HakiCardShadow { None, Soft, Wide }

@Immutable
internal data class ToneColors(val container: Color, val border: Color, val content: Color)

internal fun HakiColors.forCard(tone: HakiCardTone) = when (tone) {
    HakiCardTone.Surface -> ToneColors(surface, outline, ink)
    HakiCardTone.Peach -> ToneColors(peach, peach, ink)
    HakiCardTone.Success -> ToneColors(successContainer, successContainer, onSuccess)
    HakiCardTone.Error -> ToneColors(errorContainer, errorContainer, ink)
}

/**
 * Tarjeta base. Estándar: radio 18, relleno 14. Destacada ([large]): radio 24, relleno 18.
 * Si recibe [onClick] es pulsable y TalkBack la lee como un solo elemento.
 */
@Composable
fun HakiCard(
    modifier: Modifier = Modifier,
    tone: HakiCardTone = HakiCardTone.Surface,
    large: Boolean = false,
    shadow: HakiCardShadow = HakiCardShadow.None,
    onClick: (() -> Unit)? = null,
    onClickLabel: String? = null,
    gap: Dp = HakiTheme.spacing.s10,
    content: @Composable ColumnScope.() -> Unit,
) {
    val shapes = HakiTheme.shapes
    val spacing = HakiTheme.spacing
    val colors = HakiTheme.colors.forCard(tone)
    val shape = if (large) shapes.cardLarge else shapes.card

    Column(
        modifier = modifier
            .fillMaxWidth()
            .then(
                if (shadow != HakiCardShadow.None) {
                    Modifier.hakiCardShadow(shape, large = shadow == HakiCardShadow.Wide)
                } else {
                    Modifier
                },
            )
            .then(
                if (onClick != null) {
                    Modifier
                        .hakiClickable(onClick = onClick, shape = shape, onClickLabel = onClickLabel)
                        .semantics(mergeDescendants = true) {}
                } else {
                    Modifier
                },
            )
            .background(colors.container, shape)
            .border(HakiTheme.sizes.border, colors.border, shape)
            .padding(if (large) spacing.cardPaddingLarge else spacing.cardPadding),
        verticalArrangement = Arrangement.spacedBy(gap),
        content = content,
    )
}

/**
 * Tarjeta de navegación: símbolo en caja durazno, título, descripción y flecha.
 * Se usa en Inicio, Tus derechos y Mis casos.
 */
@Composable
fun HakiNavCard(
    @DrawableRes icon: Int,
    title: String,
    description: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    large: Boolean = false,
) {
    val colors = HakiTheme.colors
    val sizes = HakiTheme.sizes
    val spacing = HakiTheme.spacing
    HakiCard(modifier = modifier, large = large, onClick = onClick) {
        Row(horizontalArrangement = Arrangement.spacedBy(spacing.s12)) {
            Box(
                modifier = Modifier
                    .size(sizes.symbolBox)
                    .background(colors.peach, HakiTheme.shapes.medium),
                contentAlignment = Alignment.Center,
            ) {
                HakiIcon(icon, null, size = sizes.iconNav)
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(spacing.s4)) {
                Text(title, style = HakiTheme.typography.cardTitle, color = colors.ink)
                Text(description, style = HakiTheme.typography.description, color = colors.inkMuted)
            }
            HakiIcon(R.drawable.ic_chevron_right, null, size = sizes.iconSmall, tint = colors.inkMuted)
        }
    }
}

/** Casilla de 24 dp y radio 7. Marcada: tinta con check blanco. Solo visual; la tarjeta maneja el toque. */
@Composable
fun HakiCheckbox(checked: Boolean, modifier: Modifier = Modifier) {
    val colors = HakiTheme.colors
    val sizes = HakiTheme.sizes
    val shape = HakiTheme.shapes.checkbox
    Box(
        modifier = modifier
            .size(sizes.checkbox)
            .background(if (checked) colors.ink else colors.surface, shape)
            .border(sizes.checkboxBorder, if (checked) colors.ink else colors.outline, shape),
        contentAlignment = Alignment.Center,
    ) {
        if (checked) HakiIcon(R.drawable.ic_check_circle, null, size = sizes.iconCheck, tint = colors.onInk)
    }
}

/** Fila casilla + título + descripción. Sin interacción: listas de lectura ("Qué decidió"). */
@Composable
fun HakiCheckItem(
    title: String,
    checked: Boolean,
    modifier: Modifier = Modifier,
    description: String? = null,
    announceState: Boolean = true,
) {
    val colors = HakiTheme.colors
    val selectedLabel = stringResource(if (checked) R.string.cd_selected else R.string.cd_not_selected)
    Row(
        modifier = modifier.semantics(mergeDescendants = true) {
            // Dentro de una opción pulsable el estado ya lo anuncia toggleable/selectable.
            if (announceState) stateDescription = selectedLabel
        },
        horizontalArrangement = Arrangement.spacedBy(HakiTheme.spacing.s10),
        verticalAlignment = if (description == null) Alignment.CenterVertically else Alignment.Top,
    ) {
        HakiCheckbox(checked)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(HakiTheme.spacing.s2)) {
            Text(title, style = HakiTheme.typography.option, color = colors.ink)
            if (description != null) {
                Text(description, style = HakiTheme.typography.helper, color = colors.inkMuted)
            }
        }
    }
}

/**
 * Opción en tarjeta. [singleChoice] = elección única (radio, paso 1); si no, casilla independiente.
 * La opción marcada se resalta con [checkedTone] y, si es [large], con tarjeta destacada.
 */
@Composable
fun HakiCheckOption(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    description: String? = null,
    singleChoice: Boolean = false,
    checkedTone: HakiCardTone = HakiCardTone.Surface,
    large: Boolean = false,
) {
    val shapes = HakiTheme.shapes
    val shape = if (large) shapes.cardLarge else shapes.card
    val interactionSource = remember { MutableInteractionSource() }
    val toggle = if (singleChoice) {
        Modifier.selectable(
            selected = checked,
            interactionSource = interactionSource,
            indication = ripple(),
            role = Role.RadioButton,
            onClick = { onCheckedChange(true) },
        )
    } else {
        Modifier.toggleable(
            value = checked,
            interactionSource = interactionSource,
            indication = ripple(),
            role = Role.Checkbox,
            onValueChange = onCheckedChange,
        )
    }
    HakiCard(
        modifier = modifier
            .then(if (large && checked) Modifier.hakiCardShadow(shape) else Modifier)
            .clip(shape)
            .then(toggle),
        tone = if (checked) checkedTone else HakiCardTone.Surface,
        large = large,
    ) {
        HakiCheckItem(title = title, checked = checked, description = description, announceState = false)
    }
}

/**
 * Casilla suelta, sin tarjeta (consentimientos de Crear cuenta). Toda la fila recibe el toque y
 * mide al menos 48 dp. Con [errorMessage] muestra el motivo debajo, igual que un campo inválido.
 */
@Composable
fun HakiCheckRow(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    description: String? = null,
    errorMessage: String? = null,
    enabled: Boolean = true,
) {
    val spacing = HakiTheme.spacing
    Column(modifier, verticalArrangement = Arrangement.spacedBy(spacing.s6)) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = HakiTheme.sizes.minTouchTarget)
                .clip(HakiTheme.shapes.small)
                .toggleable(
                    value = checked,
                    enabled = enabled,
                    role = Role.Checkbox,
                    onValueChange = onCheckedChange,
                )
                .semantics { if (errorMessage != null) error(errorMessage) },
            contentAlignment = Alignment.CenterStart,
        ) {
            HakiCheckItem(title = title, checked = checked, description = description, announceState = false)
        }
        if (errorMessage != null) {
            Row(horizontalArrangement = Arrangement.spacedBy(spacing.s6)) {
                HakiIcon(
                    R.drawable.ic_circle_alert, null,
                    size = HakiTheme.sizes.iconRequirement,
                    tint = HakiTheme.colors.errorField,
                )
                Text(errorMessage, style = HakiTheme.typography.helper, color = HakiTheme.colors.errorField)
            }
        }
    }
}

/**
 * Confirmación de éxito: tarjeta menta con sombra amplia, círculo blanco con doble check, título,
 * texto y una acción opcional ("Volver a iniciar sesión"). Se anuncia sola al aparecer.
 */
@Composable
fun HakiSuccessCard(
    title: String,
    body: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
) {
    val colors = HakiTheme.colors
    val spacing = HakiTheme.spacing
    HakiCard(modifier = modifier, tone = HakiCardTone.Success, shadow = HakiCardShadow.Wide) {
        Row(
            modifier = Modifier.semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
            horizontalArrangement = Arrangement.spacedBy(spacing.s10),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(HakiTheme.sizes.successMark)
                    .background(colors.surface, HakiTheme.shapes.full),
                contentAlignment = Alignment.Center,
            ) {
                HakiIcon(R.drawable.ic_check_check, null, size = HakiTheme.sizes.iconLarge, tint = colors.onSuccess)
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(spacing.s2)) {
                Text(title, style = HakiTheme.typography.confirmationTitle, color = colors.ink)
                Text(body, style = HakiTheme.typography.helper, color = colors.inkMuted)
            }
        }
        if (actionLabel != null && onAction != null) {
            HakiButton(text = actionLabel, onClick = onAction, style = HakiButtonStyle.Soft)
        }
    }
}

/**
 * Paso numerado en cuerpo 16. En las guías el número va en negrita y naranja de texto ([accent]);
 * en las tarjetas del chat el Figma lo deja como texto normal.
 */
@Composable
fun HakiNumberedStep(
    number: Int,
    text: String,
    modifier: Modifier = Modifier,
    accent: Boolean = true,
    style: TextStyle = HakiTheme.typography.body,
) {
    val colors = HakiTheme.colors
    val annotated = remember(number, text, colors, accent) {
        buildAnnotatedString {
            if (accent) {
                withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = colors.accentText)) { append("$number. ") }
            } else {
                append("$number. ")
            }
            append(text)
        }
    }
    Text(annotated, modifier = modifier.fillMaxWidth(), style = style, color = colors.ink)
}

@Preview(name = "Tarjetas", widthDp = 390, heightDp = 1100)
@Composable
internal fun CardsPreview() = HakiPreview {
    Column(verticalArrangement = Arrangement.spacedBy(HakiTheme.spacing.s12)) {
        HakiNavCard(
            R.drawable.ic_package,
            stringResource(R.string.guide_seizure_title),
            stringResource(R.string.guide_seizure_summary),
            onClick = {},
            large = true,
        )
        HakiNavCard(
            R.drawable.ic_shield,
            stringResource(R.string.guide_procedure_title),
            stringResource(R.string.guide_procedure_summary),
            onClick = {},
        )
        HakiCheckOption(
            title = stringResource(R.string.petition_goal_record),
            description = stringResource(R.string.petition_goal_record_hint),
            checked = true, onCheckedChange = {},
            singleChoice = true, checkedTone = HakiCardTone.Peach, large = true,
        )
        HakiCheckOption(
            title = stringResource(R.string.petition_goal_return),
            checked = false, onCheckedChange = {}, singleChoice = true,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(HakiTheme.spacing.s10)) {
            HakiCheckOption(
                title = stringResource(R.string.chat_suggestion_no_record),
                checked = true, onCheckedChange = {},
                checkedTone = HakiCardTone.Error, modifier = Modifier.weight(1f),
            )
            HakiCheckOption(
                title = stringResource(R.string.petition_attach_photo),
                checked = false, onCheckedChange = {}, modifier = Modifier.weight(1f),
            )
        }
        HakiCard {
            Text(
                stringResource(R.string.petition_entity_title),
                style = HakiTheme.typography.cardTitle, color = HakiTheme.colors.ink,
            )
            Text(
                stringResource(R.string.petition_entity_body),
                style = HakiTheme.typography.description, color = HakiTheme.colors.inkMuted,
            )
        }
        HakiCard(tone = HakiCardTone.Success, large = true, shadow = HakiCardShadow.Wide) {
            Text(
                stringResource(R.string.petition_response_time_title).displayCase(),
                style = HakiTheme.typography.cardHeading, color = HakiTheme.colors.onSuccess,
            )
            Text(
                stringResource(R.string.petition_response_time_body),
                style = HakiTheme.typography.bubble, color = HakiTheme.colors.onSuccess,
            )
        }
    }
}
