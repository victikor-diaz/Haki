package com.haki.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.tooling.preview.Preview
import com.haki.R
import com.haki.ui.theme.HakiTheme

/** Mensaje de la persona: burbuja tinta alineada a la derecha, máx. 292 dp, con "cola" abajo a la derecha. */
@Composable
fun HakiSentBubble(text: String, modifier: Modifier = Modifier) {
    val youSaid = stringResource(R.string.cd_you_said)
    Box(modifier.fillMaxWidth(), contentAlignment = Alignment.CenterEnd) {
        Text(
            text = text,
            modifier = Modifier
                .widthIn(max = HakiTheme.sizes.sentBubbleMaxWidth)
                .background(HakiTheme.colors.ink, HakiTheme.shapes.bubbleSent)
                .padding(HakiTheme.spacing.s12)
                .semantics { contentDescription = "$youSaid: $text" },
            style = HakiTheme.typography.bubble,
            color = HakiTheme.colors.onInk,
        )
    }
}

/**
 * Mensaje de Haki: avatar + tarjeta durazno con la etiqueta "HAKI".
 * [intro] es el saludo del chat vacío (avatar 40, texto 16); las respuestas usan avatar 34 y texto 15.
 */
@Composable
fun HakiBotMessage(
    text: String,
    modifier: Modifier = Modifier,
    intro: Boolean = false,
) {
    val colors = HakiTheme.colors
    val spacing = HakiTheme.spacing
    val typography = HakiTheme.typography
    Row(
        modifier = modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) {},
        horizontalArrangement = Arrangement.spacedBy(if (intro) spacing.s10 else spacing.s8),
    ) {
        HakiAvatar(compact = !intro)
        Column(
            modifier = Modifier
                .weight(1f)
                .background(colors.peach, HakiTheme.shapes.card)
                .padding(spacing.cardPadding),
            verticalArrangement = Arrangement.spacedBy(spacing.s10),
        ) {
            Text(
                stringResource(R.string.haki_label),
                style = if (intro) typography.fieldLabel else typography.overline,
                color = colors.accentText,
            )
            Text(text, style = if (intro) typography.body else typography.bubble, color = colors.ink)
        }
    }
}

/** Estado "Haki está escribiendo…": misma forma que una respuesta, con pulso suave. */
@Composable
fun HakiTypingIndicator(modifier: Modifier = Modifier) {
    val colors = HakiTheme.colors
    val spacing = HakiTheme.spacing
    val pulse = rememberInfiniteTransition(label = "typing")
    val alpha = pulse.animateFloat(
        initialValue = 0.45f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(durationMillis = 700), RepeatMode.Reverse),
        label = "typingAlpha",
    )
    Row(
        modifier = modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
        horizontalArrangement = Arrangement.spacedBy(spacing.s8),
    ) {
        HakiAvatar()
        Text(
            text = stringResource(R.string.state_haki_typing),
            modifier = Modifier
                .background(colors.peach, HakiTheme.shapes.card)
                .padding(spacing.cardPadding)
                .graphicsLayer { this.alpha = alpha.value },
            style = HakiTheme.typography.bubble,
            color = colors.inkMuted,
        )
    }
}

/**
 * Compositor: caja blanca de 56 dp con botón tinta de 44 dp.
 * Vacío muestra el micrófono (como en el Figma); con texto, el mismo botón pasa a "Enviar".
 * El teclado ofrece la acción Enviar.
 */
@Composable
fun HakiComposer(
    value: String,
    onValueChange: (String) -> Unit,
    onSend: () -> Unit,
    onVoice: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    focusRequester: FocusRequester? = null,
) {
    val colors = HakiTheme.colors
    val sizes = HakiTheme.sizes
    val spacing = HakiTheme.spacing
    val typography = HakiTheme.typography
    val shape = HakiTheme.shapes.card
    val canSend = value.isNotBlank() && enabled
    val placeholder = stringResource(R.string.chat_composer_placeholder)
    val fade = HakiTheme.motion.fastMillis

    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = sizes.composerMinHeight)
            .background(colors.surface, shape)
            .border(sizes.border, colors.outline, shape)
            .padding(start = spacing.s16, end = spacing.s8, top = spacing.s6, bottom = spacing.s6),
        horizontalArrangement = Arrangement.spacedBy(spacing.s8),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            modifier = Modifier
                .weight(1f)
                .then(if (focusRequester != null) Modifier.focusRequester(focusRequester) else Modifier)
                .semantics { contentDescription = placeholder },
            enabled = enabled,
            textStyle = typography.body.copy(color = colors.ink),
            maxLines = 5,
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.Sentences,
                imeAction = ImeAction.Send,
            ),
            keyboardActions = KeyboardActions(onSend = { if (canSend) onSend() }),
            cursorBrush = SolidColor(colors.ink),
            decorationBox = { inner ->
                Box {
                    if (value.isEmpty()) Text(placeholder, style = typography.body, color = colors.inkMuted)
                    inner()
                }
            },
        )
        AnimatedContent(
            targetState = canSend,
            transitionSpec = {
                (fadeIn(tween(fade)) + scaleIn(initialScale = 0.9f)).togetherWith(fadeOut(tween(fade)))
            },
            label = "composerAction",
        ) { send ->
            val description = stringResource(if (send) R.string.cd_send else R.string.cd_voice_note)
            Box(
                modifier = Modifier
                    .size(sizes.iconButton)
                    .hakiClickable(
                        onClick = if (send) onSend else onVoice,
                        shape = HakiTheme.shapes.medium,
                        enabled = enabled,
                        rippleColor = colors.onInk,
                    )
                    .background(if (enabled) colors.ink else colors.disabledContainer, HakiTheme.shapes.medium)
                    .semantics { contentDescription = description },
                contentAlignment = Alignment.Center,
            ) {
                HakiIcon(
                    icon = if (send) R.drawable.ic_arrow_right else R.drawable.ic_mic,
                    contentDescription = null,
                    size = sizes.iconLarge,
                    tint = if (enabled) colors.onInk else colors.disabledContent,
                )
            }
        }
    }
}

@Preview(name = "Chat", widthDp = 390)
@Composable
internal fun ChatPreview() = HakiPreview {
    Column(verticalArrangement = Arrangement.spacedBy(HakiTheme.spacing.s10)) {
        HakiBotMessage(stringResource(R.string.chat_greeting), intro = true)
        HakiSentBubble(stringResource(R.string.chat_sample_sent))
        HakiBotMessage(stringResource(R.string.chat_sample_reply))
        HakiTypingIndicator()
        HakiComposer(value = "", onValueChange = {}, onSend = {}, onVoice = {})
        HakiComposer(value = stringResource(R.string.chat_suggestion_seized), onValueChange = {}, onSend = {}, onVoice = {})
    }
}

@Preview(name = "Chat al 200 %", widthDp = 390, fontScale = 2f)
@Composable
internal fun ChatLargeTextPreview() = HakiPreview {
    Column(verticalArrangement = Arrangement.spacedBy(HakiTheme.spacing.s10)) {
        HakiSentBubble(stringResource(R.string.chat_sample_sent))
        HakiBotMessage(stringResource(R.string.chat_sample_reply))
        HakiComposer(value = "", onValueChange = {}, onSend = {}, onVoice = {})
    }
}
