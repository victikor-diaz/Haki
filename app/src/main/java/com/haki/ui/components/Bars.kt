package com.haki.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.isTraversalGroup
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.traversalIndex
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.max
import com.haki.R
import com.haki.ui.theme.HakiTheme

/** Acción a la derecha del encabezado (por ejemplo "Cerrar" en la petición). */
@Immutable
data class HakiTopBarAction(
    @param:DrawableRes val icon: Int,
    val contentDescription: String,
    val onClick: () -> Unit,
)

/**
 * Encabezado de pantalla: botón Volver opcional, título en Big Shoulders (34, o 31 con subtítulo;
 * 27 con [longTitle], como "Crea una contraseña nueva"), subtítulo opcional y una acción. Respeta la barra de estado (edge-to-edge).
 *
 * Alturas del Figma: 64 con título solo, 68 con subtítulo, 52 sin botones. Los botones ocupan 48 dp
 * de alto (área táctil), por eso el relleno vertical es 8 y el título suma 2 arriba y abajo.
 */
@Composable
fun HakiTopBar(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    onBack: (() -> Unit)? = null,
    action: HakiTopBarAction? = null,
    longTitle: Boolean = false,
    windowInsets: WindowInsets = WindowInsets.statusBars,
) {
    val spacing = HakiTheme.spacing
    val colors = HakiTheme.colors
    val typography = HakiTheme.typography
    Row(
        modifier = modifier
            .fillMaxWidth()
            .windowInsetsPadding(windowInsets)
            .padding(horizontal = spacing.screenHorizontal, vertical = spacing.s8)
            .semantics { isTraversalGroup = true },
        horizontalArrangement = Arrangement.spacedBy(spacing.s12),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (onBack != null) {
            HakiIconButton(
                icon = R.drawable.ic_arrow_left,
                contentDescription = stringResource(R.string.cd_back),
                onClick = onBack,
            )
        }
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(vertical = spacing.s2),
            verticalArrangement = Arrangement.spacedBy(spacing.s2),
        ) {
            Text(
                text = title.displayCase(),
                modifier = Modifier.semantics { heading() },
                style = when {
                    longTitle -> typography.titleLong
                    subtitle == null -> typography.titleScreen
                    else -> typography.titleScreenWithSubtitle
                },
                color = colors.ink,
            )
            if (subtitle != null) {
                Text(subtitle, style = typography.subtitle, color = colors.inkMuted)
            }
        }
        if (action != null) {
            HakiIconButton(
                icon = action.icon,
                contentDescription = action.contentDescription,
                onClick = action.onClick,
                // La acción se lee después del título aunque esté a la derecha del botón Volver.
                modifier = Modifier.semantics { traversalIndex = 1f },
                soft = true,
            )
        }
    }
}

/** Destino de la barra inferior. */
@Immutable
data class HakiBottomBarItem<T>(
    val key: T,
    @param:DrawableRes val icon: Int,
    val label: String,
)

/**
 * Barra inferior: blanca con línea arena arriba, 4 destinos de 78 × 56 dp, el activo en durazno.
 * Respeta la barra de navegación del sistema: usa su alto si supera el relleno del Figma (18).
 */
@Composable
fun <T> HakiBottomBar(
    items: List<HakiBottomBarItem<T>>,
    selected: T,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = HakiTheme.colors
    val spacing = HakiTheme.spacing
    val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    Column(modifier.fillMaxWidth().background(colors.surface)) {
        HorizontalDivider(thickness = HakiTheme.sizes.divider, color = colors.outline)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .selectableGroup()
                .padding(
                    start = spacing.s12,
                    end = spacing.s12,
                    top = spacing.s10,
                    bottom = max(spacing.s18, navBarBottom + spacing.s8),
                ),
        ) {
            items.forEach { item ->
                BottomBarItem(
                    item = item,
                    selected = item.key == selected,
                    onClick = { onSelect(item.key) },
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun <T> BottomBarItem(
    item: HakiBottomBarItem<T>,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = HakiTheme.colors
    val sizes = HakiTheme.sizes
    val spacing = HakiTheme.spacing
    val shape = HakiTheme.shapes.medium
    val container by animateColorAsState(
        if (selected) colors.peach else colors.surface,
        tween(HakiTheme.motion.mediumMillis),
        label = "navItem",
    )
    // Cada destino ocupa 1/4 del ancho; el relleno lateral deja la píldora en ~78 dp como en el Figma.
    Box(modifier.padding(horizontal = spacing.s6), contentAlignment = Alignment.Center) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = sizes.bottomBarItemHeight)
                .clip(shape)
                .selectable(
                    selected = selected,
                    onClick = onClick,
                    role = Role.Tab,
                    interactionSource = null,
                    indication = ripple(),
                )
                .background(container, shape)
                .padding(vertical = spacing.s4),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(spacing.s4, Alignment.CenterVertically),
        ) {
            HakiIcon(
                item.icon, null,
                size = sizes.iconNav,
                tint = if (selected) colors.ink else colors.inkMuted,
            )
            // Una sola línea: con texto grande la etiqueta se reduce lo justo para no partir palabras.
            val labelStyle = if (selected) HakiTheme.typography.navLabelSelected else HakiTheme.typography.navLabel
            BasicText(
                text = item.label,
                style = labelStyle.copy(color = if (selected) colors.ink else colors.inkMuted, textAlign = TextAlign.Center),
                maxLines = 1,
                autoSize = TextAutoSize.StepBased(
                    // Los sp ya incluyen el tamaño de texto del usuario; el mínimo se fija en dp.
                    minFontSize = with(LocalDensity.current) {
                        (labelStyle.fontSize.value * HakiTheme.typography.navLabelMinScale).dp.toSp()
                    },
                    maxFontSize = labelStyle.fontSize,
                ),
            )
        }
    }
}

/**
 * Progreso de la petición: 4 segmentos de 5 dp, "PASO X DE 4" y la pregunta del paso.
 * TalkBack lee "Paso 1 de 4" y la pregunta como encabezado.
 */
@Composable
fun HakiStepProgress(
    current: Int,
    question: String,
    modifier: Modifier = Modifier,
    total: Int = 4,
) {
    val colors = HakiTheme.colors
    val spacing = HakiTheme.spacing
    val stepLabel = stringResource(R.string.step_progress, current, total)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = spacing.screenHorizontal, end = spacing.screenHorizontal, top = spacing.s6, bottom = spacing.s10),
        verticalArrangement = Arrangement.spacedBy(spacing.s10),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(spacing.s6)) {
            repeat(total) { index ->
                val reached = index < current
                val color by animateColorAsState(
                    if (reached) colors.accent else colors.outline,
                    tween(HakiTheme.motion.mediumMillis),
                    label = "step$index",
                )
                Box(
                    Modifier
                        .weight(1f)
                        .height(HakiTheme.sizes.progressHeight)
                        .background(color, HakiTheme.shapes.full),
                )
            }
        }
        Text(stepLabel.displayCase(), style = HakiTheme.typography.overline, color = colors.accentText)
        Text(
            text = question.displayCase(),
            modifier = Modifier.semantics { heading() },
            style = HakiTheme.typography.stepQuestion,
            color = colors.ink,
        )
    }
}

@Preview(name = "Barras superiores", widthDp = 390)
@Composable
internal fun TopBarsPreview() = HakiPreview(padded = false) {
    Column {
        HakiTopBar(
            title = stringResource(R.string.sign_in_title),
            subtitle = stringResource(R.string.sign_in_subtitle),
            onBack = {},
        )
        HakiTopBar(
            title = stringResource(R.string.petition_title),
            onBack = {},
            action = HakiTopBarAction(R.drawable.ic_x_circle, stringResource(R.string.cd_close)) {},
        )
        HakiTopBar(title = stringResource(R.string.chat_title), subtitle = stringResource(R.string.chat_subtitle))
        HakiStepProgress(current = 1, question = stringResource(R.string.petition_step1_question))
    }
}

@Preview(name = "Barra inferior", widthDp = 390)
@Composable
internal fun BottomBarPreview() = HakiPreview(padded = false) {
    HakiBottomBar(
        items = listOf(
            HakiBottomBarItem(0, R.drawable.ic_home, stringResource(R.string.nav_home)),
            HakiBottomBarItem(1, R.drawable.ic_book_open, stringResource(R.string.nav_rights)),
            HakiBottomBarItem(2, R.drawable.ic_message_circle, stringResource(R.string.nav_chat)),
            HakiBottomBarItem(3, R.drawable.ic_folder, stringResource(R.string.nav_cases)),
        ),
        selected = 2,
        onSelect = {},
    )
}

@Preview(name = "Barras al 200 %", widthDp = 390, fontScale = 2f)
@Composable
internal fun BarsLargeTextPreview() = HakiPreview(padded = false) {
    Column {
        HakiTopBar(
            title = stringResource(R.string.petition_title),
            onBack = {},
            action = HakiTopBarAction(R.drawable.ic_x_circle, stringResource(R.string.cd_close)) {},
        )
        HakiBottomBar(
            items = listOf(
                HakiBottomBarItem(0, R.drawable.ic_home, stringResource(R.string.nav_home)),
                HakiBottomBarItem(1, R.drawable.ic_book_open, stringResource(R.string.nav_rights)),
                HakiBottomBarItem(2, R.drawable.ic_message_circle, stringResource(R.string.nav_chat)),
                HakiBottomBarItem(3, R.drawable.ic_folder, stringResource(R.string.nav_cases)),
            ),
            selected = 0,
            onSelect = {},
        )
    }
}
