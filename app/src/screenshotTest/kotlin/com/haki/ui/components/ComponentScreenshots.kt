package com.haki.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.android.tools.screenshot.PreviewTest

// Capturas de referencia de los componentes. Generar: ./gradlew :app:updateDebugScreenshotTest
// Validar contra la referencia: ./gradlew :app:validateDebugScreenshotTest

@PreviewTest
@Preview(name = "Botones", widthDp = 390)
@Composable
fun BotonesScreenshot() = ButtonsPreview()

@PreviewTest
@Preview(name = "Botones200", widthDp = 390, fontScale = 2f)
@Composable
fun Botones200Screenshot() = ButtonsLargeTextPreview()

@PreviewTest
@Preview(name = "Campos", widthDp = 390)
@Composable
fun CamposScreenshot() = FieldsPreview()

@PreviewTest
@Preview(name = "Campos200", widthDp = 390, fontScale = 2f)
@Composable
fun Campos200Screenshot() = FieldsLargeTextPreview()

@PreviewTest
@Preview(name = "Chips", widthDp = 390)
@Composable
fun ChipsScreenshot() = ChipsPreview()

@PreviewTest
@Preview(name = "Tarjetas", widthDp = 390, heightDp = 1100)
@Composable
fun TarjetasScreenshot() = CardsPreview()

@PreviewTest
@Preview(name = "Avisos", widthDp = 390)
@Composable
fun AvisosScreenshot() = NoticesPreview()

@PreviewTest
@Preview(name = "BarrasSuperiores", widthDp = 390)
@Composable
fun BarrasSuperioresScreenshot() = TopBarsPreview()

@PreviewTest
@Preview(name = "BarraInferior", widthDp = 390)
@Composable
fun BarraInferiorScreenshot() = BottomBarPreview()

@PreviewTest
@Preview(name = "Barras200", widthDp = 390, fontScale = 2f)
@Composable
fun Barras200Screenshot() = BarsLargeTextPreview()

@PreviewTest
@Preview(name = "Chat", widthDp = 390)
@Composable
fun ChatScreenshot() = ChatPreview()

@PreviewTest
@Preview(name = "Chat200", widthDp = 390, fontScale = 2f)
@Composable
fun Chat200Screenshot() = ChatLargeTextPreview()

@PreviewTest
@Preview(name = "Estados", widthDp = 390)
@Composable
fun EstadosScreenshot() = StatesPreview()
