package com.haki.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.shadow.Shadow
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp

/** Sombra suave de tarjeta destacada del Figma (y = 6, desenfoque 9 o 18, tinta al 6 %). */
@Composable
fun Modifier.hakiCardShadow(shape: Shape, large: Boolean = false): Modifier {
    val elevation = HakiTheme.elevation
    return dropShadow(
        shape = shape,
        shadow = Shadow(
            radius = if (large) elevation.cardShadowBlurLarge else elevation.cardShadowBlur,
            color = HakiTheme.colors.shadow,
            offset = DpOffset(0.dp, elevation.cardShadowOffsetY),
        ),
    )
}
