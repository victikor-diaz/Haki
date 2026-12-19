// 16 · Documento listo: copia el PDF y guarda el caso.
package com.haki.ui.petition

import android.content.ContentResolver
import android.net.Uri
import androidx.annotation.StringRes
import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.haki.R
import com.haki.data.petition.GeneratedPetition
import com.haki.data.petition.PetitionRepository
import com.haki.data.session.Session
import com.haki.data.session.SessionRepository
import com.haki.ui.hakiViewModelFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Cómo piensa radicar la persona; solo orienta, no cambia el documento. */
enum class FilingMethod { Online, InPerson }

@Immutable
data class DocumentReadyUiState(
    val generated: GeneratedPetition? = null,
    val isGuest: Boolean = true,
    val filing: FilingMethod = FilingMethod.Online,
    @param:StringRes val downloadMessage: Int? = null,
    val downloadFailed: Boolean = false,
    val showAccountPrompt: Boolean = false,
    /** Caso guardado: la pantalla lleva a Mis casos. */
    val caseSaved: Boolean = false,
)

class DocumentReadyViewModel(
    private val petitions: PetitionRepository,
    session: SessionRepository,
) : ViewModel() {

    private val local = MutableStateFlow(DocumentReadyUiState())

    val uiState: StateFlow<DocumentReadyUiState> =
        combine(petitions.lastGenerated, session.session, local) { generated, session, local ->
            local.copy(generated = generated, isGuest = session !is Session.User)
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), DocumentReadyUiState())

    fun onFiling(method: FilingMethod) = local.update { it.copy(filing = method) }

    /** Copia el PDF al lugar que la persona eligió en el selector de archivos del sistema. */
    fun saveTo(target: Uri, resolver: ContentResolver) {
        val pdf = uiState.value.generated?.pdf ?: return
        viewModelScope.launch {
            val ok = withContext(Dispatchers.IO) {
                runCatching {
                    resolver.openOutputStream(target)?.use { out -> pdf.inputStream().use { it.copyTo(out) } } != null
                }.getOrDefault(false)
            }
            local.update {
                it.copy(
                    downloadMessage = if (ok) R.string.document_download_done else R.string.document_download_failed,
                    downloadFailed = !ok,
                )
            }
        }
    }

    /** Invitado: explica la cuenta sin bloquear. Con cuenta: guarda el caso. */
    fun saveCase() {
        val state = uiState.value
        val generated = state.generated ?: return
        if (state.isGuest) return local.update { it.copy(showAccountPrompt = true) }
        petitions.saveCase(generated)
        local.update { it.copy(caseSaved = true) }
    }

    fun dismissAccountPrompt() = local.update { it.copy(showAccountPrompt = false) }
    fun onCaseSavedHandled() = local.update { it.copy(caseSaved = false) }

    companion object {
        val Factory = hakiViewModelFactory { container, _ ->
            DocumentReadyViewModel(container.petitionRepository, container.sessionRepository)
        }
    }
}
