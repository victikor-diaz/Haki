// Única actividad: aplica el tema y arranca la navegación.
package com.haki

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.haki.data.session.Session
import com.haki.ui.navigation.HakiNavHost
import com.haki.ui.theme.HakiTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        // Fondo claro siempre: íconos oscuros en barras de estado y navegación.
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
        )
        super.onCreate(savedInstanceState)
        val container = (application as HakiApplication).container
        val settings = container.settingsRepository
        // Con sesión guardada (cuenta o invitado) se entra directo a Inicio, sin pasar por Bienvenida.
        val signedIn = container.sessionRepository.session.value != Session.None
        setContent {
            // El tamaño elegido en Perfil y ajustes se aplica al instante en toda la app.
            val textSize by settings.textSize.collectAsStateWithLifecycle()
            HakiTheme(textSize = textSize) {
                HakiNavHost(startInApp = signedIn)
            }
        }
    }
}
