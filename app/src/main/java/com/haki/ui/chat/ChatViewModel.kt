package com.haki.ui.chat

import androidx.compose.runtime.Immutable
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.haki.data.chat.ChatMessage
import com.haki.data.chat.ChatRepository
import com.haki.data.network.NetworkMonitor
import com.haki.ui.hakiViewModelFactory
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@Immutable
data class ChatUiState(
    val messages: List<ChatMessage> = emptyList(),
    val draft: String = "",
    /** Haki está preparando una respuesta. */
    val waiting: Boolean = false,
    val isOffline: Boolean = false,
    val dictationUnavailable: Boolean = false,
) {
    val isEmpty: Boolean get() = messages.isEmpty()
    val canSend: Boolean get() = draft.isNotBlank() && !waiting
}

/**
 * 10 y 11 · Chat. Una sola pestaña: vacía muestra el saludo y las sugerencias; con mensajes, la
 * conversación ("Tu situación"). El borrador sobrevive al cierre de la app en segundo plano.
 */
class ChatViewModel(
    private val chat: ChatRepository,
    network: NetworkMonitor,
    private val savedState: SavedStateHandle,
) : ViewModel() {

    private val local = MutableStateFlow(
        LocalState(draft = savedState[KEY_DRAFT] ?: ""),
    )

    val uiState: StateFlow<ChatUiState> = combine(chat.messages, chat.waiting, local, network.isOnline) { messages, waiting, local, online ->
        ChatUiState(
            messages = messages,
            draft = local.draft,
            waiting = waiting,
            isOffline = !online,
            dictationUnavailable = local.dictationUnavailable,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ChatUiState(draft = local.value.draft))

    fun onDraftChange(text: String) {
        savedState[KEY_DRAFT] = text
        local.update { it.copy(draft = text, dictationUnavailable = false) }
    }

    /** El dictado agrega lo dicho al borrador para que la persona lo revise antes de enviar. */
    fun onDictated(text: String) {
        val current = local.value.draft
        onDraftChange(if (current.isBlank()) text else "${current.trimEnd()} $text")
    }

    fun onDictationUnavailable() = local.update { it.copy(dictationUnavailable = true) }

    fun send() = sendText(local.value.draft, clearDraft = true)

    /** Sugerencias del chat vacío ("Me quitaron mercancía"): se envían como mensaje. */
    fun sendSuggestion(text: String) = sendText(text, clearDraft = false)

    fun retry(messageId: Long) {
        if (chat.waiting.value) return
        viewModelScope.launch { chat.retry(messageId) }
    }

    fun clearConversation() {
        chat.clear()
        onDraftChange("")
    }

    private fun sendText(text: String, clearDraft: Boolean) {
        if (text.isBlank() || chat.waiting.value) return
        if (clearDraft) onDraftChange("")
        // Si falla, el repositorio marca el mensaje y la UI ofrece reintentarlo junto a él.
        viewModelScope.launch { chat.send(text) }
    }

    private data class LocalState(
        val draft: String = "",
        val dictationUnavailable: Boolean = false,
    )

    companion object {
        private const val KEY_DRAFT = "draft"

        val Factory = hakiViewModelFactory { container, savedState ->
            ChatViewModel(container.chatRepository, container.networkMonitor, savedState)
        }
    }
}
