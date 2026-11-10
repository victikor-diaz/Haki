package com.haki.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.tooling.preview.Preview
import com.haki.R
import com.haki.ui.theme.HakiTheme

/**
 * Logo de Haki dentro de su "área reservada" del Figma: un bloque de alto fijo con el logo centrado
 * (o alineado a la izquierda en Bienvenida). El alto del logo sale de su proporción original.
 */
@Composable
fun HakiLogo(
    width: Dp,
    areaHeight: Dp,
    modifier: Modifier = Modifier,
    alignStart: Boolean = false,
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(areaHeight)
            .then(if (alignStart) Modifier.padding(horizontal = HakiTheme.spacing.s10) else Modifier),
        contentAlignment = if (alignStart) Alignment.CenterStart else Alignment.Center,
    ) {
        Image(
            painter = painterResource(R.drawable.haki_logo),
            contentDescription = stringResource(R.string.cd_haki_logo),
            modifier = Modifier
                .width(width)
                .aspectRatio(HakiTheme.sizes.logoAspectRatio),
        )
    }
}

@Preview(name = "Logo", widthDp = 390)
@Composable
internal fun LogoPreview() = HakiPreview {
    HakiLogo(width = HakiTheme.sizes.logoWelcome, areaHeight = HakiTheme.sizes.logoAreaWelcome, alignStart = true)
}
