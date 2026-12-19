// Chat con la IA; la conversación se guarda en users/{uid}/messages para retomarla.
package com.haki.data.chat

import android.util.Log
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.Query
import com.google.firebase.functions.FirebaseFunctionsException
import com.haki.data.LocalizedText
import com.haki.data.ai.AiLimitReachedException
import com.haki.data.ai.AiMessage
import com.haki.data.ai.HakiAi
import com.haki.data.firebase.FirebaseBackend
import com.haki.data.network.NetworkMonitor
import java.io.IOException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/** Respuesta de la IA (ver `HakiPrompts.CHAT`); también es como se guarda el detalle en Firestore. */
@Serializable
internal data class HakiReplyDto(
    val text: String,
    val card: StepsCardDto? = null,
    val urgency: HintDto? = null,
    val source: HintDto? = null,
    val followUp: String? = null,
    val offersPetition: Boolean = false,
    val offersTutela: Boolean = false,
)

@Serializable
internal data class StepsCardDto(val title: String, val steps: List<String>)

@Serializable
internal data class HintDto(val title: String, val body: String)

class FirebaseChatRepository(
    private val backend: FirebaseBackend,
    private val ai: HakiAi,
    private val network: NetworkMonitor,
    private val scope: CoroutineScope,
    /** Idioma de la app (no el del teléfono): Haki responde en el mismo idioma de la pantalla. */
    private val locale: () -> String,
) : ChatRepository {

    private val state = MutableStateFlow<List<ChatMessage>>(emptyList())
    override val messages: StateFlow<List<ChatMessage>> = state.asStateFlow()
    private val pending = MutableStateFlow(false)
    override val waiting: StateFlow<Boolean> = pending.asStateFlow()
    private var nextId = 1L
    private var uid: String? = null

    init {
        scope.launch {
            backend.uid.collect { newUid ->
                val previous = uid
                uid = newUid
                // Cambio de cuenta: la conversación anterior no es de esta persona.
                if (previous != null && previous != newUid) state.value = emptyList()
                if (newUid != null && newUid != previous) load(newUid)
            }
        }
    }

    override suspend fun send(text: String): SendResult {
        val message = ChatMessage.FromUser(nextId++, text.trim())
        state.update { it + message }
        save(message)
        return deliver(message.id)
    }

    override suspend fun retry(messageId: Long): SendResult {
        setFailed(messageId, false)
        return deliver(messageId)
    }

    override fun clear() {
        state.value = emptyList()
        val uid = uid ?: return
        backend.userCollection(uid, MESSAGES).get().addOnSuccessListener { snapshot ->
            snapshot.documents.forEach { it.reference.delete() }
        }
    }

    /** Corre en el ámbito de la app: la respuesta llega aunque la persona cambie de pestaña. */
    private suspend fun deliver(messageId: Long): SendResult = scope.async {
        pending.value = true
        try {
            deliverNow(messageId)
        } finally {
            pending.value = false
        }
    }.await()

    /** Le pasa los últimos mensajes a la IA y guarda su respuesta. */
    private suspend fun deliverNow(messageId: Long): SendResult {
        if (!network.isOnline.first()) {
            setFailed(messageId, true)
            return SendResult.Offline
        }
        return try {
            backend.ensureSignedIn()
            val history = state.value.takeWhile { it.id <= messageId }.takeLast(MAX_HISTORY).map { it.toAiMessage() }
            val response = ai.reply(history, locale())
            val reply = json.decodeFromJsonElement(HakiReplyDto.serializer(), response)
            val message = ChatMessage.FromHaki(nextId++, LocalizedText.Plain(reply.text), reply.toDetails())
            state.update { it + message }
            save(message, reply)
            SendResult.Sent
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "No se pudo responder el mensaje $messageId", e)
            setFailed(messageId, true, limitReached = e is AiLimitReachedException)
            if (e.isNetworkError()) SendResult.Offline else SendResult.Failed
        }
    }

    /** Une lo guardado con lo que se escribió antes de tener sesión (el primer mensaje del invitado). */
    private suspend fun load(uid: String) {
        val stored = runCatching {
            backend.userCollection(uid, MESSAGES).orderBy(FIELD_ID, Query.Direction.ASCENDING).get().await()
                .documents.mapNotNull { doc ->
                    val id = doc.getLong(FIELD_ID) ?: return@mapNotNull null
                    val text = doc.getString("text").orEmpty()
                    when (doc.getString("role")) {
                        ROLE_USER -> ChatMessage.FromUser(id, text, failed = doc.getBoolean("failed") == true)
                        else -> {
                            val reply = doc.getString("details")?.let {
                                runCatching { json.decodeFromString(HakiReplyDto.serializer(), it) }.getOrNull()
                            }
                            ChatMessage.FromHaki(id, LocalizedText.Plain(text), reply?.toDetails())
                        }
                    }
                }
        }.getOrDefault(emptyList())
        if (stored.isEmpty()) {
            state.value.forEach { save(it) }
            return
        }
        val offset = stored.maxOf { it.id }
        val pending = state.value.map { it.withId(it.id + offset) }
        state.value = stored + pending
        nextId = (state.value.maxOfOrNull { it.id } ?: 0) + 1
        pending.forEach { save(it) }
    }

    /** Guarda un mensaje en Firestore. */
    private fun save(message: ChatMessage, reply: HakiReplyDto? = null) {
        val uid = uid ?: return
        val data = when (message) {
            is ChatMessage.FromUser -> mapOf("role" to ROLE_USER, "text" to message.text, "failed" to message.failed)
            is ChatMessage.FromHaki -> mapOf(
                "role" to ROLE_HAKI,
                "text" to (message.text as? LocalizedText.Plain)?.value.orEmpty(),
                "details" to reply?.let { json.encodeToString(HakiReplyDto.serializer(), it) },
            )
        }
        backend.userCollection(uid, MESSAGES).document(message.id.toString())
            .set(data + mapOf(FIELD_ID to message.id, "createdAt" to FieldValue.serverTimestamp()))
    }

    /** Marca o desmarca un mensaje como no enviado. */
    private fun setFailed(messageId: Long, failed: Boolean, limitReached: Boolean = false) {
        state.update { list ->
            list.map {
                if (it is ChatMessage.FromUser && it.id == messageId) it.copy(failed = failed, limitReached = limitReached) else it
            }
        }
        uid?.let { backend.userCollection(it, MESSAGES).document(messageId.toString()).update("failed", failed) }
    }

    private companion object {
        const val TAG = "HakiChat"
        const val MESSAGES = "messages"
        const val FIELD_ID = "id"
        const val ROLE_USER = "user"
        const val ROLE_HAKI = "haki"
        const val MAX_HISTORY = 20
        val json = Json { ignoreUnknownKeys = true }
    }
}

/** Conversión de mensajes entre la app, la IA y Firestore. */
private fun ChatMessage.toAiMessage(): AiMessage = when (this) {
    is ChatMessage.FromUser -> AiMessage(fromUser = true, text = text)
    is ChatMessage.FromHaki -> AiMessage(fromUser = false, text = (text as? LocalizedText.Plain)?.value.orEmpty())
}

private fun ChatMessage.withId(id: Long): ChatMessage = when (this) {
    is ChatMessage.FromUser -> copy(id = id)
    is ChatMessage.FromHaki -> copy(id = id)
}

private fun HakiReplyDto.toDetails() = ReplyDetails(
    card = card?.let { StepsCard(LocalizedText.Plain(it.title), it.steps.map(LocalizedText::Plain)) },
    urgency = urgency?.let { ReplyHint(LocalizedText.Plain(it.title), LocalizedText.Plain(it.body)) },
    source = source?.let { ReplyHint(LocalizedText.Plain(it.title), LocalizedText.Plain(it.body)) },
    followUp = followUp?.let(LocalizedText::Plain),
    offersPetition = offersPetition,
    offersTutela = offersTutela,
)

/** Sin internet o servicio caído: la UI lo muestra como "Sin conexión" en lugar de un error. */
internal fun Exception.isNetworkError(): Boolean =
    generateSequence<Throwable>(this) { it.cause }.any {
        it is FirebaseNetworkException || it is IOException ||
            (it is FirebaseFunctionsException && it.code == FirebaseFunctionsException.Code.UNAVAILABLE)
    }
