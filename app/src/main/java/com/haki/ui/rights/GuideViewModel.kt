// 09 · Guía de derecho: carga la guía por su id.
package com.haki.ui.rights

import androidx.compose.runtime.Immutable
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.haki.data.rights.Guide
import com.haki.data.rights.RightsRepository
import com.haki.ui.hakiViewModelFactory
import com.haki.ui.navigation.GuideRoute
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

@Immutable
sealed interface GuideUiState {
    data object Loading : GuideUiState
    data object NotFound : GuideUiState
    data class Content(val guide: Guide) : GuideUiState
}

class GuideViewModel(
    savedState: SavedStateHandle,
    private val rights: RightsRepository,
) : ViewModel() {

    private val guideId = savedState.toRoute<GuideRoute>().guideId
    private val state = MutableStateFlow<GuideUiState>(GuideUiState.Loading)
    val uiState: StateFlow<GuideUiState> = state.asStateFlow()

    init {
        load()
    }

    fun retry() = load()

    private fun load() {
        state.value = GuideUiState.Loading
        viewModelScope.launch {
            state.value = runCatching { rights.guide(guideId) }.getOrNull()
                ?.let(GuideUiState::Content)
                ?: GuideUiState.NotFound
        }
    }

    companion object {
        val Factory = hakiViewModelFactory { container, savedState ->
            GuideViewModel(savedState, container.rightsRepository)
        }
    }
}
