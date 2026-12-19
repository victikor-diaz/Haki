// 17 · Mis casos: lista, filtro y búsqueda.
package com.haki.ui.cases

import androidx.compose.runtime.Immutable
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.haki.data.cases.CasesRepository
import com.haki.data.cases.SavedCase
import com.haki.data.session.Session
import com.haki.data.session.SessionRepository
import com.haki.ui.hakiViewModelFactory
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update

/** Filtros de Mis casos, en el orden del Figma. */
enum class CasesFilter { All, Open, Answered }

@Immutable
data class CasesUiState(
    val cases: List<SavedCase> = emptyList(),
    val isGuest: Boolean = true,
    val filter: CasesFilter = CasesFilter.All,
    val searchVisible: Boolean = false,
    val query: String = "",
)

/** El filtro y la búsqueda sobreviven al cierre de la app en segundo plano. */
class CasesViewModel(
    cases: CasesRepository,
    session: SessionRepository,
    private val savedState: SavedStateHandle,
) : ViewModel() {

    private val local = MutableStateFlow(
        Local(
            filter = savedState.get<String>(KEY_FILTER)?.let(CasesFilter::valueOf) ?: CasesFilter.All,
            searchVisible = savedState[KEY_SEARCH_VISIBLE] ?: false,
            query = savedState[KEY_QUERY] ?: "",
        ),
    )

    val uiState: StateFlow<CasesUiState> = combine(cases.cases, session.session, local) { list, session, local ->
        CasesUiState(
            cases = list.sortedByDescending { it.createdAtMillis },
            isGuest = session !is Session.User,
            filter = local.filter,
            searchVisible = local.searchVisible,
            query = local.query,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), CasesUiState())

    fun onFilter(filter: CasesFilter) {
        savedState[KEY_FILTER] = filter.name
        local.update { it.copy(filter = filter) }
    }

    /** El botón de búsqueda muestra u oculta el campo; al ocultarlo se borra la búsqueda. */
    fun toggleSearch() {
        val visible = !local.value.searchVisible
        savedState[KEY_SEARCH_VISIBLE] = visible
        if (!visible) onQuery("")
        local.update { it.copy(searchVisible = visible) }
    }

    fun onQuery(query: String) {
        savedState[KEY_QUERY] = query
        local.update { it.copy(query = query) }
    }

    private data class Local(val filter: CasesFilter, val searchVisible: Boolean, val query: String)

    companion object {
        private const val KEY_FILTER = "filter"
        private const val KEY_SEARCH_VISIBLE = "searchVisible"
        private const val KEY_QUERY = "query"

        val Factory = hakiViewModelFactory { container, savedState ->
            CasesViewModel(container.casesRepository, container.sessionRepository, savedState)
        }
    }
}
