package com.haki.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.autofill.ContentType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.contentType
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.tooling.preview.Preview
import com.haki.R
import com.haki.ui.theme.HakiTheme

/**
 * Campo del Figma: etiqueta negrita 13 arriba, caja blanca de 50 dp con borde arena y radio 14.
 *
 * La etiqueta y el mensaje de error se dibujan dentro de la decoración del campo, así TalkBack
 * los lee junto con el valor y tocar la etiqueta enfoca el campo.
 * Con foco el borde pasa a tinta y con error a óxido, ambos más gruesos (no solo cambia el color).
 */
@Composable
fun HakiTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    placeholder: String? = null,
    @DrawableRes trailingIcon: Int? = null,
    trailingAction: (@Composable () -> Unit)? = null,
    errorMessage: String? = null,
    helperText: String? = null,
    enabled: Boolean = true,
    singleLine: Boolean = true,
    minLines: Int = 1,
    keyboardOptions: KeyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    contentType: ContentType? = null,
) {
    val colors = HakiTheme.colors
    val typography = HakiTheme.typography
    val interactionSource = remember { MutableInteractionSource() }
    val focused by interactionSource.collectIsFocusedAsState()
    val isError = errorMessage != null

    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier
            .fillMaxWidth()
            .semantics {
                if (isError) error(errorMessage.orEmpty())
                if (contentType != null) this.contentType = contentType
            },
        enabled = enabled,
        textStyle = typography.body.copy(color = if (enabled) colors.ink else colors.disabledContent),
        keyboardOptions = keyboardOptions,
        keyboardActions = keyboardActions,
        singleLine = singleLine,
        minLines = minLines,
        visualTransformation = visualTransformation,
        interactionSource = interactionSource,
        cursorBrush = SolidColor(colors.ink),
        decorationBox = { innerTextField ->
            FieldFrame(
                label = label,
                focused = focused,
                isError = isError,
                enabled = enabled,
                multiline = !singleLine,
                errorMessage = errorMessage,
                helperText = helperText,
                trailing = when {
                    trailingAction != null -> trailingAction
                    trailingIcon != null -> {
                        { HakiIcon(trailingIcon, null, tint = colors.inkMuted) }
                    }
                    else -> null
                },
            ) {
                Box(Modifier.fillMaxWidth()) {
                    if (value.isEmpty() && placeholder != null) {
                        Text(placeholder, style = typography.body, color = colors.inkMuted)
                    }
                    innerTextField()
                }
            }
        },
    )
}

/** Contraseña con botón para mostrarla u ocultarla (ojo / ojo tachado, como en el Figma). */
@Composable
fun HakiPasswordField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    placeholder: String? = null,
    errorMessage: String? = null,
    imeAction: ImeAction = ImeAction.Next,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    isNewPassword: Boolean = false,
) {
    var visible by rememberSaveable { mutableStateOf(false) }
    HakiTextField(
        value = value,
        onValueChange = onValueChange,
        label = label,
        modifier = modifier,
        placeholder = placeholder,
        errorMessage = errorMessage,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = imeAction),
        keyboardActions = keyboardActions,
        visualTransformation = if (visible) VisualTransformation.None else PasswordVisualTransformation(),
        contentType = if (isNewPassword) ContentType.NewPassword else ContentType.Password,
        trailingAction = {
            val description = stringResource(if (visible) R.string.cd_hide_password else R.string.cd_show_password)
            // 24 dp a la vista para no agrandar el campo de 50 dp; Compose extiende el toque a 48 dp.
            Box(
                modifier = Modifier
                    .size(HakiTheme.sizes.iconLarge)
                    .hakiClickable(
                        onClick = { visible = !visible },
                        shape = HakiTheme.shapes.full,
                        scaleOnPress = false,
                    )
                    .semantics { contentDescription = description },
                contentAlignment = Alignment.Center,
            ) {
                // Igual que el Figma: ojo cuando está oculta, ojo tachado cuando se ve.
                HakiIcon(
                    icon = if (visible) R.drawable.ic_eye_off else R.drawable.ic_eye,
                    contentDescription = null,
                    tint = HakiTheme.colors.inkMuted,
                )
            }
        },
    )
}

/**
 * Campo que abre un selector (fecha, hora, autoridad) en lugar del teclado.
 * Se ve igual que [HakiTextField] y se anuncia como botón con su etiqueta y valor.
 */
@Composable
fun HakiSelectField(
    value: String?,
    label: String,
    @DrawableRes icon: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String? = null,
    errorMessage: String? = null,
    enabled: Boolean = true,
) {
    val colors = HakiTheme.colors
    val typography = HakiTheme.typography
    val interactionSource = remember { MutableInteractionSource() }
    val focused by interactionSource.collectIsFocusedAsState()
    Box(
        modifier
            .fillMaxWidth()
            .clickable(
                interactionSource = interactionSource,
                // La onda se dibuja solo sobre la caja (ver FieldFrame), no sobre la etiqueta.
                indication = null,
                enabled = enabled,
                role = Role.DropdownList,
                onClick = onClick,
            )
            .semantics { if (errorMessage != null) error(errorMessage) },
    ) {
        FieldFrame(
            label = label,
            focused = focused,
            isError = errorMessage != null,
            enabled = enabled,
            multiline = false,
            errorMessage = errorMessage,
            helperText = null,
            trailing = { HakiIcon(icon, null, tint = colors.inkMuted) },
            pressInteraction = interactionSource,
        ) {
            Text(
                text = value ?: placeholder.orEmpty(),
                style = typography.body,
                color = if (value == null) colors.inkMuted else colors.ink,
            )
        }
    }
}

@Composable
private fun FieldFrame(
    label: String,
    focused: Boolean,
    isError: Boolean,
    enabled: Boolean,
    multiline: Boolean,
    errorMessage: String?,
    helperText: String?,
    trailing: (@Composable () -> Unit)?,
    pressInteraction: MutableInteractionSource? = null,
    input: @Composable () -> Unit,
) {
    val colors = HakiTheme.colors
    val sizes = HakiTheme.sizes
    val spacing = HakiTheme.spacing
    val motion = HakiTheme.motion
    val shape = HakiTheme.shapes.medium

    val borderColor by animateColorAsState(
        targetValue = when {
            isError -> colors.errorField
            focused -> colors.focus
            else -> colors.outline
        },
        animationSpec = tween(motion.fastMillis),
        label = "fieldBorder",
    )
    val borderWidth by animateDpAsState(
        targetValue = if (isError || focused) sizes.fieldFocusBorder else sizes.border,
        animationSpec = tween(motion.fastMillis),
        label = "fieldBorderWidth",
    )

    Column(verticalArrangement = Arrangement.spacedBy(spacing.fieldLabelGap)) {
        Text(label, style = HakiTheme.typography.fieldLabel, color = if (enabled) colors.ink else colors.disabledContent)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = if (multiline) sizes.fieldMultilineMinHeight else sizes.fieldMinHeight)
                .clip(shape)
                .then(if (pressInteraction != null) Modifier.indication(pressInteraction, ripple()) else Modifier)
                .background(if (enabled) colors.surface else colors.background, shape)
                .border(borderWidth, borderColor, shape)
                .padding(horizontal = spacing.s14, vertical = spacing.s12),
            horizontalArrangement = Arrangement.spacedBy(spacing.s8),
            verticalAlignment = if (multiline) Alignment.Top else Alignment.CenterVertically,
        ) {
            Box(Modifier.weight(1f)) { input() }
            trailing?.invoke()
        }
        AnimatedVisibility(
            visible = errorMessage != null,
            enter = fadeIn(tween(motion.fastMillis)) + expandVertically(tween(motion.mediumMillis)),
            exit = fadeOut(tween(motion.fastMillis)) + shrinkVertically(tween(motion.mediumMillis)),
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(spacing.s6)) {
                HakiIcon(
                    R.drawable.ic_circle_alert, null,
                    size = sizes.iconRequirement,
                    tint = colors.errorField,
                )
                Text(errorMessage.orEmpty(), style = HakiTheme.typography.helper, color = colors.errorField)
            }
        }
        if (helperText != null && errorMessage == null) {
            Text(helperText, style = HakiTheme.typography.helper, color = colors.inkMuted)
        }
    }
}

/** Lista "Tu contraseña debe tener:" del Figma. Cada requisito cambia de color al cumplirse. */
@Composable
fun HakiRequirementList(
    title: String,
    requirements: List<Pair<String, Boolean>>,
    modifier: Modifier = Modifier,
) {
    val colors = HakiTheme.colors
    val spacing = HakiTheme.spacing
    val shape = HakiTheme.shapes.medium
    val met = stringResource(R.string.cd_requirement_met)
    val pending = stringResource(R.string.cd_requirement_pending)
    Column(
        modifier
            .fillMaxWidth()
            .background(colors.surface, shape)
            .border(HakiTheme.sizes.border, colors.outline, shape)
            .padding(spacing.noticePadding),
        verticalArrangement = Arrangement.spacedBy(spacing.s6),
    ) {
        Text(title, style = HakiTheme.typography.fieldLabel, color = colors.ink)
        requirements.forEach { (text, ok) ->
            Row(
                modifier = Modifier.semantics(mergeDescendants = true) {
                    contentDescription = "$text, ${if (ok) met else pending}"
                },
                horizontalArrangement = Arrangement.spacedBy(spacing.s8),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                HakiIcon(
                    icon = if (ok) R.drawable.ic_check_circle else R.drawable.ic_circle,
                    contentDescription = null,
                    size = HakiTheme.sizes.iconRequirement,
                    tint = if (ok) colors.successIcon else colors.inkMuted,
                )
                Text(text, style = HakiTheme.typography.helper, color = colors.inkMuted)
            }
        }
    }
}

@Preview(name = "Campos", widthDp = 390)
@Composable
internal fun FieldsPreview() = HakiPreview {
    Column(verticalArrangement = Arrangement.spacedBy(HakiTheme.spacing.s14)) {
        HakiTextField(
            value = "", onValueChange = {},
            label = stringResource(R.string.field_phone),
            placeholder = stringResource(R.string.field_phone_placeholder),
            trailingIcon = R.drawable.ic_user_round,
        )
        HakiTextField(
            value = "tucorreo@", onValueChange = {},
            label = stringResource(R.string.field_email),
            trailingIcon = R.drawable.ic_mail,
            errorMessage = stringResource(R.string.error_email_invalid),
        )
        HakiPasswordField(
            value = "secreta123", onValueChange = {},
            label = stringResource(R.string.field_password),
        )
        HakiSelectField(
            value = "24/09/2026",
            label = stringResource(R.string.field_date),
            icon = R.drawable.ic_calendar,
            onClick = {},
        )
        HakiTextField(
            value = "", onValueChange = {},
            label = stringResource(R.string.rights_search_label),
            placeholder = stringResource(R.string.rights_search_placeholder),
            trailingIcon = R.drawable.ic_search,
            enabled = false,
        )
        HakiRequirementList(
            title = stringResource(R.string.password_requirements_title),
            requirements = listOf(
                stringResource(R.string.password_requirement_length) to true,
                stringResource(R.string.password_requirement_mix) to true,
                stringResource(R.string.password_requirement_match) to false,
            ),
        )
    }
}

@Preview(name = "Campo al 200 %", widthDp = 390, fontScale = 2f)
@Composable
internal fun FieldsLargeTextPreview() = HakiPreview {
    HakiTextField(
        value = "", onValueChange = {},
        label = stringResource(R.string.field_email),
        placeholder = stringResource(R.string.field_email_placeholder),
        trailingIcon = R.drawable.ic_mail,
        errorMessage = stringResource(R.string.error_email_invalid),
    )
}
