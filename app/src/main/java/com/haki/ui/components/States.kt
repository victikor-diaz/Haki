package com.haki.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import com.haki.R
import com.haki.ui.theme.HakiTheme

// Estados de carga, vacío, error y sin conexión. El Figma no los dibuja: se arman con las mismas
// piezas (avisos, texto atenuado, colores del tema) para no introducir un estilo nuevo.

/** Cargando: indicador en tinta y texto atenuado, anunciado por TalkBack. */
@Composable
fun HakiLoadingState(modifier: Modifier = Modifier, message: String = stringResource(R.string.state_loading)) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = HakiTheme.spacing.s24)
            .semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(HakiTheme.spacing.s12),
    ) {
        CircularProgressIndicator(
            modifier = Modifier.size(HakiTheme.sizes.iconLarge),
            color = HakiTheme.colors.ink,
            trackColor = HakiTheme.colors.outline,
            strokeWidth = HakiTheme.sizes.progressStroke,
        )
        Text(message, style = HakiTheme.typography.description, color = HakiTheme.colors.inkMuted)
    }
}

/** Vacío: frase atenuada, como "Tus mensajes aparecerán aquí…" del chat. */
@Composable
fun HakiEmptyState(message: String, modifier: Modifier = Modifier) {
    Text(
        text = message,
        modifier = modifier.fillMaxWidth(),
        style = HakiTheme.typography.description,
        color = HakiTheme.colors.inkMuted,
        textAlign = TextAlign.Start,
    )
}

/** Error al cargar, con reintento. */
@Composable
fun HakiErrorState(onRetry: () -> Unit, modifier: Modifier = Modifier) {
    HakiNotice(
        title = stringResource(R.string.state_error_title),
        body = stringResource(R.string.state_error_body),
        modifier = modifier,
        tone = HakiNoticeTone.Error,
        actionLabel = stringResource(R.string.state_retry),
        onAction = onRetry,
    )
}

/** Sin conexión: aviso de advertencia; el contenido ya cargado sigue visible debajo. */
@Composable
fun HakiOfflineNotice(modifier: Modifier = Modifier, onRetry: (() -> Unit)? = null) {
    HakiNotice(
        title = stringResource(R.string.state_offline_title),
        body = stringResource(R.string.state_offline_body),
        modifier = modifier,
        tone = HakiNoticeTone.Warning,
        icon = R.drawable.ic_wifi_off,
        announce = true,
        actionLabel = onRetry?.let { stringResource(R.string.state_retry) },
        onAction = onRetry,
    )
}

@Preview(name = "Estados", widthDp = 390)
@Composable
internal fun StatesPreview() = HakiPreview {
    Column(verticalArrangement = Arrangement.spacedBy(HakiTheme.spacing.s12)) {
        HakiLoadingState()
        HakiEmptyState(stringResource(R.string.chat_empty))
        HakiErrorState(onRetry = {})
        HakiOfflineNotice(onRetry = {})
    }
}
