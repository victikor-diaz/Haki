// Mensajes del chat y contrato de la conversación con Haki.
package com.haki.data.chat

import androidx.compose.runtime.Immutable
import com.haki.R
import com.haki.data.LocalizedText
import com.haki.data.network.NetworkMonitor
import com.haki.data.text
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update

/** Tarjeta de pasos de una respuesta ("Qué puedes hacer", "Anota esto"). */
@Immutable
data class StepsCard(val title: LocalizedText, val steps: List<LocalizedText>)

/** Aviso corto dentro de una respuesta: urgencia (mantequilla) o fuente/contexto (durazno). */
@Immutable
data class ReplyHint(val title: LocalizedText, val body: LocalizedText)

/** Partes opcionales de una respuesta de Haki, en el orden del Figma. */
@Immutable
data class ReplyDetails(
    val card: StepsCard? = null,
    val urgency: ReplyHint? = null,
    val source: ReplyHint? = null,
    /** Pregunta de seguimiento, resaltada como chip tinta. */
    val followUp: LocalizedText? = null,
    val offersPetition: Boolean = false,
    /** Botón "Preparar acción de tutela" (derecho fundamental vulnerado, petición sin respuesta…). */
    val offersTutela: Boolean = false,
)

/** Mensaje de la persona o de Haki. */
@Immutable
sealed interface ChatMessage {
    val id: Long

    /** [limitReached]: no falló la conexión, la IA llegó a su límite del día. */
    data class FromUser(
        override val id: Long,
        val text: String,
        val failed: Boolean = false,
        val limitReached: Boolean = false,
    ) : ChatMessage
    data class FromHaki(override val id: Long, val text: LocalizedText, val details: ReplyDetails? = null) : ChatMessage
}

/** Resultado de enviar un mensaje. */
sealed interface SendResult {
    data object Sent : SendResult
    data object Offline : SendResult
    data object Failed : SendResult
}

/** Enviar, reintentar y borrar la conversación. */
interface ChatRepository {
    val messages: StateFlow<List<ChatMessage>>
    /** Haki está preparando una respuesta. Sigue aunque la persona salga del chat. */
    val waiting: StateFlow<Boolean>
    suspend fun send(text: String): SendResult
    /** Reintenta un mensaje que no se pudo enviar. */
    suspend fun retry(messageId: Long): SendResult
    fun clear()
}

/** Respuestas de ejemplo con los textos del Figma, para trabajar sin backend. */
class FakeChatRepository(
    private val network: NetworkMonitor,
    private val latencyMillis: Long = 1_200,
) : ChatRepository {

    private val state = MutableStateFlow<List<ChatMessage>>(emptyList())
    override val messages: StateFlow<List<ChatMessage>> = state.asStateFlow()
    private val pending = MutableStateFlow(false)
    override val waiting: StateFlow<Boolean> = pending.asStateFlow()
    private var nextId = 1L
    private var repliesSent = 0

    override suspend fun send(text: String): SendResult {
        val message = ChatMessage.FromUser(nextId++, text.trim())
        state.update { it + message }
        return deliver(message.id)
    }

    override suspend fun retry(messageId: Long): SendResult {
        state.update { list ->
            list.map { if (it is ChatMessage.FromUser && it.id == messageId) it.copy(failed = false, limitReached = false) else it }
        }
        return deliver(messageId)
    }

    override fun clear() {
        state.value = emptyList()
        repliesSent = 0
    }

    /** Responde con el guion; sin conexión marca el mensaje como no enviado. */
    private suspend fun deliver(messageId: Long): SendResult {
        if (!network.isOnline.first()) {
            markFailed(messageId)
            return SendResult.Offline
        }
        pending.value = true
        delay(latencyMillis)
        pending.value = false
        val reply = if (repliesSent == 0) FirstReply else FollowUpReply
        repliesSent++
        state.update { it + ChatMessage.FromHaki(nextId++, reply.first, reply.second) }
        return SendResult.Sent
    }

    private fun markFailed(messageId: Long) = state.update { list ->
        list.map { if (it is ChatMessage.FromUser && it.id == messageId) it.copy(failed = true) else it }
    }

    private companion object {
        val FirstReply = text(R.string.chat_sample_reply) to ReplyDetails(
            card = StepsCard(
                title = text(R.string.chat_card_what_to_do),
                steps = listOf(text(R.string.chat_what_to_do_1), text(R.string.chat_what_to_do_2), text(R.string.chat_what_to_do_3)),
            ),
            urgency = ReplyHint(text(R.string.chat_urgency_title), text(R.string.chat_urgency_body)),
            source = ReplyHint(text(R.string.chat_source_title), text(R.string.chat_source_body)),
            followUp = text(R.string.chat_suggestion_number),
            offersPetition = true,
        )

        val FollowUpReply = text(R.string.chat_reply_2) to ReplyDetails(
            card = StepsCard(
                title = text(R.string.chat_card_write_down),
                steps = listOf(text(R.string.chat_write_down_1), text(R.string.chat_write_down_2), text(R.string.chat_write_down_3)),
            ),
            urgency = ReplyHint(text(R.string.chat_document_title), text(R.string.chat_document_body)),
            source = ReplyHint(text(R.string.chat_before_title), text(R.string.chat_before_body)),
            followUp = text(R.string.chat_suggestion_number),
            offersPetition = true,
        )
    }
}
