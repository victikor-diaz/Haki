// 18 · Agregar respuesta: reúne los archivos y pide la explicación a la IA.
package com.haki.ui.cases

import androidx.compose.runtime.Immutable
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.haki.data.cases.CaseResponse
import com.haki.data.cases.CasesRepository
import com.haki.data.cases.ExplainResult
import com.haki.data.cases.SavedCase
import com.haki.data.network.NetworkMonitor
import com.haki.data.petition.PetitionDraft
import com.haki.data.petition.PetitionPdfGenerator
import com.haki.ui.hakiViewModelFactory
import com.haki.ui.navigation.AddResponseRoute
import java.util.Calendar
import java.util.Date
import java.util.TimeZone
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@Immutable
data class AddResponseUiState(
    /** Nulo hasta analizar una respuesta sin petición en Haki. */
    val caseNumber: String?,
    /** Es una tutela: lo que llega es un auto o un fallo del juzgado, no la respuesta de una entidad. */
    val isTutela: Boolean = false,
    val attachments: List<String> = emptyList(),
    val text: String = "",
    /** Hoy por defecto, a medianoche UTC (como el selector de fecha). */
    val receivedUtcMillis: Long = todayUtc(),
    val analyzing: Boolean = false,
    val failed: Boolean = false,
    val limitReached: Boolean = false,
    val isOffline: Boolean = false,
    val explained: Boolean = false,
) {
    val canAnalyze: Boolean get() = (attachments.isNotEmpty() || text.isNotBlank()) && !analyzing
}

/** Lo subido se conserva si el análisis falla. */
class AddResponseViewModel(
    savedState: SavedStateHandle,
    private val cases: CasesRepository,
    network: NetworkMonitor,
) : ViewModel() {

    private val state = MutableStateFlow(
        savedState.toRoute<AddResponseRoute>().caseNumber.let { number ->
            AddResponseUiState(number, isTutela = number?.let(cases::case)?.draft?.isTutela == true)
        },
    )
    val uiState: StateFlow<AddResponseUiState> = state.asStateFlow()

    init {
        viewModelScope.launch {
            network.isOnline.collect { online -> state.update { it.copy(isOffline = !online) } }
        }
    }

    fun onAttachment(uri: String) = state.update {
        it.copy(attachments = (it.attachments + uri).distinct().take(MAX_ATTACHMENTS), failed = false)
    }

    fun onRemoveAttachment(index: Int) = state.update {
        it.copy(attachments = it.attachments.filterIndexed { i, _ -> i != index })
    }

    fun onText(text: String) = state.update { it.copy(text = text, failed = false) }
    fun onDate(utcMillis: Long) = state.update { it.copy(receivedUtcMillis = utcMillis) }

    fun analyze() {
        val current = state.value
        if (!current.canAnalyze) return
        // Sin caso: la respuesta es de una petición hecha por fuera de Haki y se guarda como caso propio.
        val number = current.caseNumber ?: newExternalCase()
        state.update { it.copy(caseNumber = number, analyzing = true, failed = false, limitReached = false) }
        viewModelScope.launch {
            val result = cases.explain(
                number,
                CaseResponse(current.receivedUtcMillis, current.text.trim(), current.attachments),
            )
            state.update {
                it.copy(
                    analyzing = false,
                    explained = result == ExplainResult.Explained,
                    failed = result == ExplainResult.Failed,
                    limitReached = result == ExplainResult.LimitReached,
                    isOffline = it.isOffline || result == ExplainResult.Offline,
                )
            }
        }
    }

    fun onExplainedHandled() = state.update { it.copy(explained = false) }

    /** Crea el caso de una petición hecha por fuera de Haki. */
    private fun newExternalCase(): String {
        val now = System.currentTimeMillis()
        val number = PetitionPdfGenerator.responseNumberFor(Date(now))
        cases.upsert(SavedCase(number, PetitionDraft(), createdAtMillis = now, isDraft = false, external = true))
        return number
    }

    companion object {
        const val MAX_ATTACHMENTS = 5

        val Factory = hakiViewModelFactory { container, savedState ->
            AddResponseViewModel(savedState, container.casesRepository, container.networkMonitor)
        }
    }
}

/** Hoy a medianoche UTC, como lo usa el selector de fecha. */
private fun todayUtc(): Long {
    val local = Calendar.getInstance()
    return Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
        clear()
        set(local.get(Calendar.YEAR), local.get(Calendar.MONTH), local.get(Calendar.DAY_OF_MONTH))
    }.timeInMillis
}
