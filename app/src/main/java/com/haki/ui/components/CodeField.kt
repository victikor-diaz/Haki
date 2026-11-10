package com.haki.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.autofill.ContentType
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.contentType
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import com.haki.R
import com.haki.ui.theme.HakiTheme

/**
 * Código de verificación: casillas de 52 dp con radio 14 y 8 de separación, dígito en negrita 22.
 *
 * Es un solo campo de texto (no seis): pegar el código, borrar y el autocompletado de SMS funcionan
 * como en cualquier campo, y TalkBack lo lee como una sola entrada. La casilla activa toma el borde
 * de foco; con [isError] todas pasan a óxido, como en el Figma.
 */
@Composable
fun HakiCodeField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    length: Int = 6,
    isError: Boolean = false,
    errorDescription: String? = null,
    enabled: Boolean = true,
    onDone: () -> Unit = {},
) {
    val interactionSource = remember { MutableInteractionSource() }
    val focused by interactionSource.collectIsFocusedAsState()
    val description = pluralStringResource(R.plurals.cd_code_field, length, length)

    BasicTextField(
        value = value,
        onValueChange = { input -> onValueChange(input.filter(Char::isDigit).take(length)) },
        modifier = modifier
            .fillMaxWidth()
            .semantics {
                contentDescription = description
                contentType = ContentType.SmsOtpCode
                if (isError) error(errorDescription.orEmpty())
            },
        enabled = enabled,
        singleLine = true,
        // El texto real queda invisible; las casillas lo dibujan.
        textStyle = TextStyle(color = Color.Transparent),
        cursorBrush = SolidColor(Color.Transparent),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword, imeAction = ImeAction.Done),
        keyboardActions = KeyboardActions(onDone = { onDone() }),
        interactionSource = interactionSource,
        decorationBox = { innerTextField ->
            Box {
                Row(horizontalArrangement = Arrangement.spacedBy(HakiTheme.spacing.s8)) {
                    repeat(length) { index ->
                        CodeDigit(
                            digit = value.getOrNull(index),
                            active = focused && index == value.length.coerceAtMost(length - 1),
                            isError = isError,
                            enabled = enabled,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
                // Mantiene el campo real en el árbol (foco, teclado, selección) sin mostrarlo.
                Box(Modifier.matchParentSize(), contentAlignment = Alignment.Center) { innerTextField() }
            }
        },
    )
}

@Composable
private fun CodeDigit(
    digit: Char?,
    active: Boolean,
    isError: Boolean,
    enabled: Boolean,
    modifier: Modifier = Modifier,
) {
    val colors = HakiTheme.colors
    val sizes = HakiTheme.sizes
    val shape = HakiTheme.shapes.medium
    val border by animateColorAsState(
        targetValue = when {
            isError -> colors.errorField
            active -> colors.focus
            else -> colors.outline
        },
        animationSpec = tween(HakiTheme.motion.fastMillis),
        label = "codeDigitBorder",
    )
    Column(
        modifier = modifier
            .heightIn(min = sizes.otpBoxHeight)
            .background(if (enabled) colors.surface else colors.background, shape)
            .border(if (active) sizes.fieldFocusBorder else sizes.border, border, shape),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            text = digit?.toString().orEmpty(),
            style = HakiTheme.typography.otpDigit,
            color = if (enabled) colors.ink else colors.disabledContent,
        )
    }
}

@Preview(name = "Código", widthDp = 390)
@Composable
internal fun CodeFieldPreview() = HakiPreview {
    Column(verticalArrangement = Arrangement.spacedBy(HakiTheme.spacing.s12)) {
        HakiCodeField(value = "482", onValueChange = {})
        HakiCodeField(value = "482195", onValueChange = {}, isError = true)
    }
}
