package com.haki.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.FlowRowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import com.haki.R
import com.haki.ui.theme.HakiTheme

/**
 * Fila de chips que salta de línea. Cada chip mide 40 dp a la vista pero ocupa 48 dp para el toque,
 * por eso la separación vertical es 0: el margen táctil ya deja los 8 dp del Figma entre filas.
 */
@Composable
fun HakiChipGroup(
    modifier: Modifier = Modifier,
    selectable: Boolean = false,
    content: @Composable FlowRowScope.() -> Unit,
) {
    FlowRow(
        modifier = modifier
            .fillMaxWidth()
            .then(if (selectable) Modifier.selectableGroup() else Modifier),
        horizontalArrangement = Arrangement.spacedBy(HakiTheme.spacing.s8),
        content = content,
    )
}

/** Filtro de selección única ("Todos", "Con la Policía"…). Seleccionado: tinta con texto blanco. */
@Composable
fun HakiFilterChip(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = HakiTheme.colors
    val motion = HakiTheme.motion
    val container by animateColorAsState(
        if (selected) colors.ink else colors.surface, tween(motion.fastMillis), label = "chipContainer",
    )
    val content by animateColorAsState(
        if (selected) colors.onInk else colors.ink, tween(motion.fastMillis), label = "chipContent",
    )
    ChipFrame(
        text = text,
        container = container,
        content = content,
        border = if (selected) colors.ink else colors.outline,
        modifier = modifier
            .minimumInteractiveComponentSize()
            .hakiClickable(
                onClick = onClick,
                shape = HakiTheme.shapes.pill,
                role = Role.RadioButton,
                rippleColor = if (selected) colors.onInk else colors.ink,
            )
            .semantics { this.selected = selected },
    )
}

/**
 * Chip de acción: situaciones sugeridas en el chat ("Me quitaron mercancía") y la pregunta de
 * seguimiento de Haki, que va resaltada en tinta ([emphasized]).
 */
@Composable
fun HakiSuggestionChip(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    emphasized: Boolean = false,
    enabled: Boolean = true,
) {
    val colors = HakiTheme.colors
    ChipFrame(
        text = text,
        container = when {
            !enabled -> colors.disabledContainer
            emphasized -> colors.ink
            else -> colors.surface
        },
        content = when {
            !enabled -> colors.disabledContent
            emphasized -> colors.onInk
            else -> colors.ink
        },
        border = when {
            !enabled -> Color.Transparent
            emphasized -> colors.ink
            else -> colors.outline
        },
        modifier = modifier
            .minimumInteractiveComponentSize()
            .hakiClickable(
                onClick = onClick,
                shape = HakiTheme.shapes.pill,
                enabled = enabled,
                rippleColor = if (emphasized) colors.onInk else colors.ink,
            ),
    )
}

/** Tonos de etiqueta de estado. */
enum class HakiTagTone {
    /** Blanco con borde arena ("Modo invitado"). */
    Neutral,

    /** Menta con texto verde ("Respondido", "Número interno · HAK-260925"). */
    Success,
}

/** Etiqueta de estado, no interactiva. Misma forma de píldora que los chips. */
@Composable
fun HakiTag(
    text: String,
    modifier: Modifier = Modifier,
    tone: HakiTagTone = HakiTagTone.Neutral,
) {
    val colors = HakiTheme.colors
    ChipFrame(
        text = text,
        container = if (tone == HakiTagTone.Success) colors.successContainer else colors.surface,
        content = if (tone == HakiTagTone.Success) colors.onSuccess else colors.ink,
        border = colors.outline,
        modifier = modifier,
    )
}

@Composable
private fun ChipFrame(
    text: String,
    container: Color,
    content: Color,
    border: Color,
    modifier: Modifier = Modifier,
) {
    val shape = HakiTheme.shapes.pill
    val spacing = HakiTheme.spacing
    Box(
        modifier = modifier
            .heightIn(min = HakiTheme.sizes.chipMinHeight)
            .background(container, shape)
            .border(HakiTheme.sizes.border, border, shape)
            .padding(horizontal = spacing.chipHorizontal, vertical = spacing.chipVertical),
        contentAlignment = Alignment.CenterStart,
    ) {
        Text(text, style = HakiTheme.typography.label, color = content)
    }
}

@Preview(name = "Chips", widthDp = 390)
@Composable
internal fun ChipsPreview() = HakiPreview {
    Column(verticalArrangement = Arrangement.spacedBy(HakiTheme.spacing.s12)) {
        HakiChipGroup(selectable = true) {
            HakiFilterChip(stringResource(R.string.rights_filter_all), selected = true, onClick = {})
            HakiFilterChip(stringResource(R.string.rights_filter_police), selected = false, onClick = {})
            HakiFilterChip(stringResource(R.string.rights_filter_work), selected = false, onClick = {})
            HakiFilterChip(stringResource(R.string.rights_filter_public_space), selected = false, onClick = {})
        }
        HakiChipGroup {
            HakiSuggestionChip(stringResource(R.string.chat_suggestion_seized), {})
            HakiSuggestionChip(stringResource(R.string.chat_suggestion_no_record), {})
            HakiSuggestionChip(stringResource(R.string.chat_suggestion_number), {}, emphasized = true)
            HakiSuggestionChip(stringResource(R.string.chat_suggestion_seized), {}, enabled = false)
        }
        HakiChipGroup {
            HakiTag(stringResource(R.string.profile_guest_mode))
            HakiTag(stringResource(R.string.case_status_answered), tone = HakiTagTone.Success)
        }
    }
}
