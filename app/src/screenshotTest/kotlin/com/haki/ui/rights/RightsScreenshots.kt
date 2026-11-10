package com.haki.ui.rights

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
import com.haki.ui.home.HomeScreenLoadingPreview
import com.haki.ui.home.HomeScreenPreview
import com.haki.ui.theme.HakiTheme

// Capturas del flujo 4b (390 × 844, con barra inferior como en el Figma).
// Generar: ./gradlew :app:updateDebugScreenshotTest

@Composable
private fun WithBottomBar(selected: Int, content: @Composable () -> Unit) = HakiTheme {
    Column(Modifier.fillMaxSize().background(HakiTheme.colors.background)) {
        Box(Modifier.weight(1f)) { content() }
        HakiBottomBar(
            items = listOf(
                HakiBottomBarItem(0, R.drawable.ic_home, stringResource(R.string.nav_home)),
                HakiBottomBarItem(1, R.drawable.ic_book_open, stringResource(R.string.nav_rights)),
                HakiBottomBarItem(2, R.drawable.ic_message_circle, stringResource(R.string.nav_chat)),
                HakiBottomBarItem(3, R.drawable.ic_folder, stringResource(R.string.nav_cases)),
            ),
            selected = selected,
            onSelect = {},
        )
    }
}

@PreviewTest
@Preview(name = "07_Inicio", widthDp = 390, heightDp = 844, locale = "es")
@Composable
fun InicioScreenshot() = WithBottomBar(0) { HomeScreenPreview() }

@PreviewTest
@Preview(name = "07_Inicio_cargando", widthDp = 390, heightDp = 844, locale = "es")
@Composable
fun InicioCargandoScreenshot() = WithBottomBar(0) { HomeScreenLoadingPreview() }

@PreviewTest
@Preview(name = "07_Inicio_200", widthDp = 390, heightDp = 844, locale = "es", fontScale = 2f)
@Composable
fun Inicio200Screenshot() = WithBottomBar(0) { HomeScreenPreview() }

@PreviewTest
@Preview(name = "08_Derechos", widthDp = 390, heightDp = 844)
@Composable
fun DerechosScreenshot() = WithBottomBar(1) { RightsScreenPreview() }

@PreviewTest
@Preview(name = "08_Derechos_vacio", widthDp = 390, heightDp = 844)
@Composable
fun DerechosVacioScreenshot() = WithBottomBar(1) { RightsScreenEmptyPreview() }

@PreviewTest
@Preview(name = "08_Derechos_200", widthDp = 390, heightDp = 844, fontScale = 2f)
@Composable
fun Derechos200Screenshot() = WithBottomBar(1) { RightsScreenPreview() }

@PreviewTest
@Preview(name = "09_Guia", widthDp = 390, heightDp = 1205)
@Composable
fun GuiaScreenshot() = GuideScreenPreview()

@PreviewTest
@Preview(name = "09_Guia_noEncontrada", widthDp = 390, heightDp = 400)
@Composable
fun GuiaNoEncontradaScreenshot() = GuideScreenNotFoundPreview()
