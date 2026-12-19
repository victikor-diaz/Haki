// Íconos de línea y avatar de Haki.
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

/** Ícono de Lucide; va sin descripción si el texto de al lado ya lo dice. */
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

/** Avatar: 40 dp en el saludo y 34 dp en cada respuesta. */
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
