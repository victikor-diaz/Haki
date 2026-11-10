package com.haki.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import com.haki.R
import com.haki.ui.theme.HakiTheme

@Immutable
data class HakiSegment(@param:DrawableRes val icon: Int, val label: String)

/**
 * Selector segmentado de Recuperar acceso: caja blanca con borde arena, radio 16, 48 de alto.
 * La opción activa es una píldora durazno (radio 14) con texto tinta; la inactiva, texto atenuado.
 * Cada opción recibe el toque en toda su mitad (incluido el relleno), así el área supera 48 dp.
 */
@Composable
fun HakiSegmentedControl(
    segments: List<HakiSegment>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val colors = HakiTheme.colors
    val spacing = HakiTheme.spacing
    val outer = HakiTheme.shapes.large
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = HakiTheme.sizes.segmentedHeight)
            .background(colors.surface, outer)
            .border(HakiTheme.sizes.border, colors.outline, outer)
            .selectableGroup(),
    ) {
        segments.forEachIndexed { index, segment ->
            val selected = index == selectedIndex
            // Relleno exterior de 4 y separación de 4 entre opciones, repartida a cada lado.
            val start = if (index == 0) spacing.s4 else spacing.s2
            val end = if (index == segments.lastIndex) spacing.s4 else spacing.s2
            val container by animateColorAsState(
                if (selected) colors.peach else colors.surface,
                tween(HakiTheme.motion.mediumMillis),
                label = "segment",
            )
            Box(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = HakiTheme.sizes.segmentedHeight)
                    .clip(outer)
                    .selectable(
                        selected = selected,
                        enabled = enabled,
                        role = Role.Tab,
                        indication = ripple(),
                        interactionSource = null,
                        onClick = { onSelect(index) },
                    )
                    .padding(start = start, end = end, top = spacing.s4, bottom = spacing.s4),
                contentAlignment = Alignment.Center,
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = HakiTheme.sizes.segmentedHeight - spacing.s8)
                        .background(container, HakiTheme.shapes.medium)
                        .padding(horizontal = spacing.s8, vertical = spacing.s4),
                    horizontalArrangement = Arrangement.spacedBy(spacing.s7, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    val content = if (selected) colors.ink else colors.inkMuted
                    HakiIcon(segment.icon, null, size = HakiTheme.sizes.iconSmall, tint = content)
                    Text(
                        text = segment.label,
                        style = HakiTheme.typography.label,
                        color = content,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }
    }
}

@Preview(name = "Selector segmentado", widthDp = 390)
@Composable
internal fun SegmentedControlPreview() = HakiPreview {
    HakiSegmentedControl(
        segments = listOf(
            HakiSegment(R.drawable.ic_phone, stringResource(R.string.recover_channel_phone)),
            HakiSegment(R.drawable.ic_mail, stringResource(R.string.recover_channel_email)),
        ),
        selectedIndex = 0,
        onSelect = {},
    )
}
