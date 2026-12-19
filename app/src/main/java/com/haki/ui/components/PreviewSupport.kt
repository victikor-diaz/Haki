// Fondo y margen para las vistas previas de componentes.
package com.haki.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.haki.ui.theme.HakiTheme

@Composable
internal fun HakiPreview(padded: Boolean = true, content: @Composable () -> Unit) = HakiTheme {
    Box(
        Modifier
            .background(HakiTheme.colors.background)
            .then(if (padded) Modifier.padding(HakiTheme.spacing.screenHorizontal) else Modifier),
    ) { content() }
}
