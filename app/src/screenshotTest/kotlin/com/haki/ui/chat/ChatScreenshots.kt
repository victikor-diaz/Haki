package com.haki.ui.chat

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import com.android.tools.screenshot.PreviewTest
import com.haki.R
import com.haki.ui.components.HakiBottomBar
import com.haki.ui.components.HakiBottomBarItem
import com.haki.ui.theme.HakiTheme

// Capturas del flujo 4c. Generar: ./gradlew :app:updateDebugScreenshotTest

@Composable
private fun WithBottomBar(content: @Composable () -> Unit) = HakiTheme {
    Column(Modifier.fillMaxSize().background(HakiTheme.colors.background)) {
        Box(Modifier.weight(1f)) { content() }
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
}

@PreviewTest
@Preview(name = "10_ChatVacio", widthDp = 390, heightDp = 844)
@Composable
fun ChatVacioScreenshot() = WithBottomBar { ChatEmptyPreview() }

@PreviewTest
@Preview(name = "10_ChatVacio_200", widthDp = 390, heightDp = 844, fontScale = 2f)
@Composable
fun ChatVacio200Screenshot() = WithBottomBar { ChatEmptyPreview() }

@PreviewTest
@Preview(name = "11_ChatRespuesta", widthDp = 390, heightDp = 1200)
@Composable
fun ChatRespuestaScreenshot() = ChatConversationPreview()

@PreviewTest
@Preview(name = "11_ChatSinConexion", widthDp = 390, heightDp = 844)
@Composable
fun ChatSinConexionScreenshot() = WithBottomBar { ChatOfflinePreview() }
