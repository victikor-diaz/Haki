// Crea cada ViewModel con las dependencias de AppContainer y su SavedStateHandle.
package com.haki.ui

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.haki.HakiApplication
import com.haki.data.AppContainer

inline fun <reified VM : ViewModel> hakiViewModelFactory(
    crossinline create: (container: AppContainer, savedState: SavedStateHandle) -> VM,
): ViewModelProvider.Factory = viewModelFactory {
    initializer {
        val app = this[APPLICATION_KEY] as HakiApplication
        create(app.container, createSavedStateHandle())
    }
}
