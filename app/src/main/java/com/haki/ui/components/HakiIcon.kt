package com.haki.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import com.haki.R
import com.haki.ui.theme.HakiTheme

/**
 * Ícono de línea (Lucide) del Figma. `contentDescription = null` cuando es decorativo,
 * es decir, cuando un texto al lado ya dice lo mismo.
 */
@Composable
fun HakiIcon(
    @DrawableRes icon: Int,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    size: Dp = HakiTheme.sizes.iconField,
    tint: Color = HakiTheme.colors.ink,
) {
    Icon(
        painter = painterResource(icon),
        contentDescription = contentDescription,
        modifier = modifier.size(size),
        tint = tint,
    )
}

/**
 * Avatar de Haki: 40 dp en el saludo inicial, 34 dp junto a cada respuesta.
 * Es decorativo por defecto porque la burbuja ya dice "HAKI".
 */
@Composable
fun HakiAvatar(
    modifier: Modifier = Modifier,
    compact: Boolean = true,
    contentDescription: String? = null,
) {
    val sizes = HakiTheme.sizes
    Image(
        painter = painterResource(R.drawable.ic_haki_avatar),
        contentDescription = contentDescription,
        modifier = modifier.size(if (compact) sizes.avatarChatCompact else sizes.avatarChat),
    )
}
