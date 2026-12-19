// Aplicación: crea una sola vez el contenedor de dependencias.
package com.haki

import android.app.Application
import com.haki.data.AppContainer

class HakiApplication : Application() {
    val container: AppContainer by lazy { AppContainer(this) }
}
