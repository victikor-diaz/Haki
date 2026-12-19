// 20 · Perfil y ajustes: foto, tamaño de texto, historial y cerrar sesión.
package com.haki.ui.profile

import android.net.Uri
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.ImageBitmap
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.haki.data.cases.CasesRepository
import com.haki.data.chat.ChatRepository
import com.haki.data.petition.PetitionRepository
import com.haki.data.profile.ProfilePhotoRepository
import com.haki.data.session.Session
import com.haki.data.session.SessionRepository
import com.haki.data.settings.SettingsRepository
import com.haki.ui.hakiViewModelFactory
import com.haki.ui.theme.HakiTextSize
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@Immutable
data class ProfileUiState(
    val session: Session = Session.Guest,
    val textSize: HakiTextSize = HakiTextSize.Medium,
    val historyCleared: Boolean = false,
    val signedOut: Boolean = false,
    val photo: ImageBitmap? = null,
    val photoFailed: Boolean = false,
    /** La foto elegida se está recortando y guardando. */
    val photoSaving: Boolean = false,
) {
    val isGuest: Boolean get() = session !is Session.User
}

class ProfileViewModel(
    private val session: SessionRepository,
    private val settings: SettingsRepository,
    private val chat: ChatRepository,
    private val cases: CasesRepository,
    private val petitions: PetitionRepository,
    private val photos: ProfilePhotoRepository,
) : ViewModel() {

    private val local = MutableStateFlow(Local())

    val uiState: StateFlow<ProfileUiState> =
        combine(session.session, settings.textSize, photos.photo, local) { session, size, photo, local ->
            ProfileUiState(session, size, local.historyCleared, local.signedOut, photo, local.photoFailed, local.photoSaving)
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ProfileUiState())

    /** Se aplica al instante en toda la app: el tema lee este ajuste. */
    fun onTextSize(size: HakiTextSize) = settings.setTextSize(size)

    /** Borra conversaciones, casos y borradores de este teléfono. */
    fun clearHistory() {
        chat.clear()
        cases.clear()
        petitions.clear()
        local.update { it.copy(historyCleared = true) }
    }

    fun onPhotoPicked(uri: Uri) {
        local.update { it.copy(photoFailed = false, photoSaving = true) }
        viewModelScope.launch {
            val saved = photos.setPhoto(uri)
            local.update { it.copy(photoFailed = !saved, photoSaving = false) }
        }
    }

    fun removePhoto() {
        photos.removePhoto()
        local.update { it.copy(photoFailed = false, photoSaving = true) }
    }

    fun signOut() {
        session.signOut()
        local.update { it.copy(signedOut = true) }
    }

    fun onSignedOutHandled() = local.update { it.copy(signedOut = false) }

    private data class Local(
        val historyCleared: Boolean = false,
        val signedOut: Boolean = false,
        val photoFailed: Boolean = false,
        val photoSaving: Boolean = false,
    )

    companion object {
        val Factory = hakiViewModelFactory { container, _ ->
            ProfileViewModel(
                container.sessionRepository,
                container.settingsRepository,
                container.chatRepository,
                container.casesRepository,
                container.petitionRepository,
                container.profilePhotoRepository,
            )
        }
    }
}
