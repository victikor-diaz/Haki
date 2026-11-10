package com.haki.ui.rights

import androidx.compose.runtime.Immutable
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.haki.data.rights.GuideCategory
import com.haki.data.rights.GuideSummary
import com.haki.data.rights.RightsRepository
import com.haki.ui.hakiViewModelFactory
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@Immutable
data class RightsUiState(
    /** Nulo mientras carga. */
    val guides: List<GuideSummary>? = null,
    val query: String = "",
    val category: GuideCategory? = null,
    val loadFailed: Boolean = false,
)

/**
 * 08 · Tus derechos. La búsqueda y el filtro se guardan en el SavedStateHandle: sobreviven a que el
 * sistema cierre la app en segundo plano (frecuente en teléfonos de gama baja).
 */
class RightsViewModel(
    private val rights: RightsRepository,
    private val savedState: SavedStateHandle,
) : ViewModel() {

    private val state = MutableStateFlow(
        RightsUiState(
            query = savedState[KEY_QUERY] ?: "",
            category = savedState.get<String>(KEY_CATEGORY)?.let(GuideCategory::valueOf),
        ),
    )
    val uiState: StateFlow<RightsUiState> = state.asStateFlow()
    private var loading: Job? = null

    init {
        load()
    }

    fun onQueryChange(query: String) {
        savedState[KEY_QUERY] = query
        state.update { it.copy(query = query) }
    }

    fun onCategoryChange(category: GuideCategory?) {
        savedState[KEY_CATEGORY] = category?.name
        state.update { it.copy(category = category) }
    }

    fun retry() = load()

    private fun load() {
        loading?.cancel()
        state.update { it.copy(loadFailed = false) }
        loading = viewModelScope.launch {
            rights.guides
                .catch { state.update { it.copy(loadFailed = true) } }
                .collect { list -> state.update { it.copy(guides = list) } }
        }
    }

    companion object {
        private const val KEY_QUERY = "query"
        private const val KEY_CATEGORY = "category"

        val Factory = hakiViewModelFactory { container, savedState ->
            RightsViewModel(container.rightsRepository, savedState)
        }
    }
}
