// Capturas de la petición y la tutela. Actualizar: ./gradlew :app:updateDebugScreenshotTest
package com.haki.ui.petition

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.android.tools.screenshot.PreviewTest

@PreviewTest
@Preview(name = "12_Paso1", widthDp = 390, heightDp = 900, locale = "es")
@Composable
fun Paso1Screenshot() = PetitionStep1Preview()

@PreviewTest
@Preview(name = "13_Paso2", widthDp = 390, heightDp = 1000, locale = "es")
@Composable
fun Paso2Screenshot() = PetitionStep2Preview()

@PreviewTest
@Preview(name = "13_Paso2_errores", widthDp = 390, heightDp = 1000, locale = "es")
@Composable
fun Paso2ErroresScreenshot() = PetitionStep2EmptyPreview()

@PreviewTest
@Preview(name = "14_Paso3", widthDp = 390, heightDp = 844, locale = "es")
@Composable
fun Paso3Screenshot() = PetitionStep3Preview()

@PreviewTest
@Preview(name = "15_Paso4", widthDp = 390, heightDp = 900, locale = "es")
@Composable
fun Paso4Screenshot() = PetitionStep4Preview()

@PreviewTest
@Preview(name = "15_Paso4_200", widthDp = 390, heightDp = 844, locale = "es", fontScale = 2f)
@Composable
fun Paso4200Screenshot() = PetitionStep4Preview()

@PreviewTest
@Preview(name = "16_DocumentoListo", widthDp = 390, heightDp = 900)
@Composable
fun DocumentoListoScreenshot() = DocumentReadyPreview()

// Acción de tutela: los mismos cuatro pasos con su contenido.
@PreviewTest
@Preview(name = "T1_Tutela_paso1", widthDp = 390, heightDp = 1300, locale = "es")
@Composable
fun TutelaPaso1Screenshot() = TutelaStep1Preview()

@PreviewTest
@Preview(name = "T1_Tutela_paso1_errores", widthDp = 390, heightDp = 1300, locale = "es")
@Composable
fun TutelaPaso1ErroresScreenshot() = TutelaStep1ErrorsPreview()

@PreviewTest
@Preview(name = "T2_Tutela_paso2", widthDp = 390, heightDp = 1500, locale = "es")
@Composable
fun TutelaPaso2Screenshot() = TutelaStep2Preview()

@PreviewTest
@Preview(name = "T3_Tutela_paso3", widthDp = 390, heightDp = 1200, locale = "es")
@Composable
fun TutelaPaso3Screenshot() = TutelaStep3Preview()

@PreviewTest
@Preview(name = "T4_Tutela_paso4", widthDp = 390, heightDp = 1300, locale = "es")
@Composable
fun TutelaPaso4Screenshot() = TutelaStep4Preview()

@PreviewTest
@Preview(name = "T4_Tutela_paso4_200", widthDp = 390, heightDp = 844, locale = "es", fontScale = 2f)
@Composable
fun TutelaPaso4200Screenshot() = TutelaStep4Preview()

@PreviewTest
@Preview(name = "16_DocumentoListo_tutela", widthDp = 390, heightDp = 1100, locale = "es")
@Composable
fun DocumentoListoTutelaScreenshot() = DocumentReadyTutelaPreview()
