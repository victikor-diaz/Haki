// 07 · Inicio: nombre, foto, situaciones frecuentes y última consulta.
package com.haki.ui.home

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.ImageBitmap
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.haki.data.chat.ChatMessage
import com.haki.data.chat.ChatRepository
import com.haki.data.profile.ProfilePhotoRepository
import com.haki.data.rights.RightsRepository
import com.haki.data.rights.Situation
import com.haki.data.session.Session
import com.haki.data.session.SessionRepository
import com.haki.ui.hakiViewModelFactory
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@Immutable
data class HomeUiState(
    /** Nombre para el saludo; nulo en modo invitado o si la persona no lo dio. */
    val name: String? = null,
    /** Nulo mientras carga. */
    val situations: List<Situation>? = null,
    val loadFailed: Boolean = false,
    /** Foto de perfil para el botón de Perfil; nula sin foto. */
    val photo: ImageBitmap? = null,
    /** Último mensaje que la persona le escribió a Haki, para retomar la conversación. */
    val lastQuestion: String? = null,
)

class HomeViewModel(
    private val rights: RightsRepository,
    session: SessionRepository,
    photos: ProfilePhotoRepository,
    chat: ChatRepository,
) : ViewModel() {

    private val state = MutableStateFlow(HomeUiState())
    val uiState: StateFlow<HomeUiState> = state.asStateFlow()
    private var loading: Job? = null

    init {
        viewModelScope.launch {
            session.session.collect { current ->
                // Solo el primer nombre: el saludo cabe en una línea junto al logo.
                val name = (current as? Session.User)?.name?.trim()?.substringBefore(' ')?.takeIf(String::isNotBlank)
                state.update { it.copy(name = name) }
            }
        }
        viewModelScope.launch {
            photos.photo.collect { photo -> state.update { it.copy(photo = photo) } }
        }
        viewModelScope.launch {
            chat.messages.collect { messages ->
                val last = messages.lastOrNull { it is ChatMessage.FromUser } as ChatMessage.FromUser?
                state.update { it.copy(lastQuestion = last?.text) }
            }
        }
        load()
    }

    fun retry() = load()

    private fun load() {
        loading?.cancel()
        state.update { it.copy(loadFailed = false) }
        loading = viewModelScope.launch {
            rights.frequentSituations
                .catch { state.update { it.copy(loadFailed = true) } }
                .collect { list -> state.update { it.copy(situations = list) } }
        }
    }

    companion object {
        val Factory = hakiViewModelFactory { container, _ ->
            HomeViewModel(
                container.rightsRepository,
                container.sessionRepository,
                container.profilePhotoRepository,
                container.chatRepository,
            )
        }
    }
}
