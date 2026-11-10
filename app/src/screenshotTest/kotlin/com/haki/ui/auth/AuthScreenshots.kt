package com.haki.ui.auth

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.android.tools.screenshot.PreviewTest
import com.haki.ui.components.CodeFieldPreview
import com.haki.ui.components.SegmentedControlPreview

// Capturas del flujo de acceso (4a) para compararlas con el Figma (390 × 844).
// Generar: ./gradlew :app:updateDebugScreenshotTest

@PreviewTest
@Preview(name = "01_Bienvenida", widthDp = 390, heightDp = 844)
@Composable
fun BienvenidaScreenshot() = WelcomeScreenPreview()

@PreviewTest
@Preview(name = "01_Bienvenida_200", widthDp = 390, heightDp = 844, fontScale = 2f)
@Composable
fun Bienvenida200Screenshot() = WelcomeScreenPreview()

@PreviewTest
@Preview(name = "02_Acceso", widthDp = 390, heightDp = 844)
@Composable
fun AccesoScreenshot() = SignInScreenPreview()

@PreviewTest
@Preview(name = "02_Acceso_errores", widthDp = 390, heightDp = 844)
@Composable
fun AccesoErroresScreenshot() = SignInScreenErrorPreview()

@PreviewTest
@Preview(name = "02_Acceso_200", widthDp = 390, heightDp = 844, fontScale = 2f)
@Composable
fun Acceso200Screenshot() = SignInScreenPreview()

@PreviewTest
@Preview(name = "03_CrearCuenta", widthDp = 390, heightDp = 1300)
@Composable
fun CrearCuentaScreenshot() = SignUpScreenPreview()

@PreviewTest
@Preview(name = "03_CrearCuenta_errores", widthDp = 390, heightDp = 1300)
@Composable
fun CrearCuentaErroresScreenshot() = SignUpScreenErrorPreview()

@PreviewTest
@Preview(name = "04_Recuperar", widthDp = 390, heightDp = 844)
@Composable
fun RecuperarScreenshot() = RecoverScreenPreview()

@PreviewTest
@Preview(name = "04_Recuperar_sinConexion", widthDp = 390, heightDp = 844)
@Composable
fun RecuperarSinConexionScreenshot() = RecoverScreenOfflinePreview()

@PreviewTest
@Preview(name = "04_Recuperar_enviado", widthDp = 390, heightDp = 1000)
@Composable
fun RecuperarEnviadoScreenshot() = RecoverScreenSentPreview()

@PreviewTest
@Preview(name = "04_Recuperar_enviado_200", widthDp = 390, heightDp = 844, fontScale = 2f)
@Composable
fun RecuperarEnviado200Screenshot() = RecoverScreenSentPreview()

@PreviewTest
@Preview(name = "04_Recuperar_200", widthDp = 390, heightDp = 844, fontScale = 2f)
@Composable
fun Recuperar200Screenshot() = RecoverScreenPreview()

@PreviewTest
@Preview(name = "Componente_Codigo", widthDp = 390)
@Composable
fun ComponenteCodigoScreenshot() = CodeFieldPreview()

@PreviewTest
@Preview(name = "Componente_Segmentado", widthDp = 390)
@Composable
fun ComponenteSegmentadoScreenshot() = SegmentedControlPreview()
