// Capturas de Mis casos, respuestas y Perfil. Actualizar: ./gradlew :app:updateDebugScreenshotTest
package com.haki.ui.cases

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
import com.haki.ui.profile.ProfileGuestPreview
import com.haki.ui.profile.ProfileUserPreview
import com.haki.ui.theme.HakiTheme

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
            selected = 3,
            onSelect = {},
        )
    }
}

@PreviewTest
@Preview(name = "17_MisCasos", widthDp = 390, heightDp = 844, locale = "es")
@Composable
fun MisCasosScreenshot() = WithBottomBar { CasesScreenPreview() }

@PreviewTest
@Preview(name = "17_MisCasos_vacio", widthDp = 390, heightDp = 844, locale = "es")
@Composable
fun MisCasosVacioScreenshot() = WithBottomBar { CasesScreenEmptyPreview() }

@PreviewTest
@Preview(name = "18_AgregarRespuesta", widthDp = 390, heightDp = 900)
@Composable
fun AgregarRespuestaScreenshot() = AddResponsePreview()

@PreviewTest
@Preview(name = "19_RespuestaExplicada", widthDp = 390, heightDp = 900, locale = "es")
@Composable
fun RespuestaExplicadaScreenshot() = ResponseExplainedPreview()

@PreviewTest
@Preview(name = "19_RespuestaExplicada_200", widthDp = 390, heightDp = 844, locale = "es", fontScale = 2f)
@Composable
fun RespuestaExplicada200Screenshot() = ResponseExplainedPreview()

@PreviewTest
@Preview(name = "20_PerfilInvitado", widthDp = 390, heightDp = 931)
@Composable
fun PerfilInvitadoScreenshot() = ProfileGuestPreview()

@PreviewTest
@Preview(name = "20_PerfilCuenta", widthDp = 390, heightDp = 931)
@Composable
fun PerfilCuentaScreenshot() = ProfileUserPreview()

@PreviewTest
@Preview(name = "20_Caso_peticion_tutela", widthDp = 390, heightDp = 1000, locale = "es")
@Composable
fun CasoPeticionTutelaScreenshot() = CasePetitionPreview()

@PreviewTest
@Preview(name = "20_Caso_tutela", widthDp = 390, heightDp = 1100, locale = "es")
@Composable
fun CasoTutelaScreenshot() = CaseTutelaPreview()
