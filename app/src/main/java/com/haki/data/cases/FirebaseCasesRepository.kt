// Casos en Firestore (users/{uid}/cases), con copia en el teléfono para verlos sin conexión.
package com.haki.data.cases

import android.content.ContentResolver
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Log
import com.google.firebase.firestore.ListenerRegistration
import com.haki.data.LocalizedText
import com.haki.data.ai.AiAttachment
import com.haki.data.ai.AiLimitReachedException
import com.haki.data.ai.HakiAi
import com.haki.data.chat.HintDto
import com.haki.data.chat.isNetworkError
import com.haki.data.firebase.FirebaseBackend
import com.haki.data.network.NetworkMonitor
import com.haki.data.petition.PetitionDraft
import java.io.ByteArrayOutputStream
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/** Caso tal como se guarda en Firestore. */
@Serializable
private data class CaseDocument(
    val number: String,
    val draft: PetitionDraft,
    val createdAtMillis: Long,
    val isDraft: Boolean,
    val response: ResponseDocument? = null,
    val external: Boolean = false,
)

/** Respuesta de la entidad tal como se guarda en Firestore. */
@Serializable
private data class ResponseDocument(
    val receivedUtcMillis: Long,
    val text: String,
    val attachments: List<String>,
    val explanation: ExplanationDto? = null,
)

/** Respuesta de la IA (ver `HakiPrompts.EXPLAIN`); también es como se guarda en Firestore. */
@Serializable
private data class ExplanationDto(
    val summary: String,
    val decisions: List<HintDto>,
    val steps: List<String>,
    val deadline: HintDto? = null,
)

/** La IA explica cada respuesta y también lee las fotos y los PDF adjuntos. */
class FirebaseCasesRepository(
    private val backend: FirebaseBackend,
    private val ai: HakiAi,
    private val network: NetworkMonitor,
    private val contentResolver: ContentResolver,
    private val scope: CoroutineScope,
    /** Idioma de la app: la explicación sale en el idioma de la pantalla. */
    private val locale: () -> String,
    private val io: CoroutineDispatcher = Dispatchers.IO,
) : CasesRepository {

    private val state = MutableStateFlow<List<SavedCase>>(emptyList())
    override val cases: StateFlow<List<SavedCase>> = state.asStateFlow()
    private var uid: String? = null
    private var listener: ListenerRegistration? = null

    init {
        scope.launch {
            backend.uid.collect { newUid ->
                if (newUid == uid) return@collect
                val previous = uid
                uid = newUid
                listener?.remove()
                listener = null
                // Los casos guardados antes de tener sesión (invitado sin conexión) pasan a la cuenta.
                val unsynced = if (previous == null) state.value else emptyList()
                state.value = unsynced
                if (newUid != null) {
                    unsynced.forEach(::write)
                    listen(newUid)
                }
            }
        }
    }

    override fun upsert(case: SavedCase) {
        state.update { list -> list.filterNot { it.number == case.number } + case }
        write(case)
    }

    override fun case(number: String): SavedCase? = state.value.firstOrNull { it.number == number }

    // En el ámbito de la app: si la persona sale de la pantalla, la explicación igual se guarda.
    override suspend fun explain(number: String, response: CaseResponse): ExplainResult =
        scope.async { explainNow(number, response) }.await()

    /** Guarda la respuesta, se la pasa a la IA y guarda la explicación. */
    private suspend fun explainNow(number: String, response: CaseResponse): ExplainResult {
        val case = case(number) ?: return ExplainResult.Failed
        if (!network.isOnline.first()) return ExplainResult.Offline
        // La respuesta queda guardada aunque la explicación falle, para reintentar sin volver a subirla.
        upsert(case.copy(response = response))
        return try {
            backend.ensureSignedIn()
            val attachments = withContext(io) { response.attachments.mapNotNull(::readAttachment) }
            val result = ai.explain(case.aiContext(), response.text, attachments, locale())
            val explanation = json.decodeFromJsonElement(ExplanationDto.serializer(), result)
            upsert(case.copy(response = response.copy(explanation = explanation.toModel())))
            ExplainResult.Explained
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w("HakiCases", "No se pudo explicar la respuesta del caso $number", e)
            when {
                e is AiLimitReachedException -> ExplainResult.LimitReached
                e.isNetworkError() -> ExplainResult.Offline
                else -> ExplainResult.Failed
            }
        }
    }

    override fun delete(number: String) {
        state.update { list -> list.filterNot { it.number == number } }
        val uid = uid ?: return
        backend.userCollection(uid, CASES).document(number).delete()
    }

    // Una respuesta externa no tiene petición: quitarla es borrar el caso.
    override fun removeResponse(number: String) {
        val case = case(number) ?: return
        if (case.external) delete(number) else upsert(case.copy(response = null))
    }

    override fun clear() {
        state.value = emptyList()
        val uid = uid ?: return
        backend.userCollection(uid, CASES).get().addOnSuccessListener { snapshot ->
            snapshot.documents.forEach { it.reference.delete() }
        }
    }

    /** Escucha los casos de la cuenta, ordenados por fecha. */
    private fun listen(uid: String) {
        listener = backend.userCollection(uid, CASES).addSnapshotListener { snapshot, error ->
            if (error != null || snapshot == null) return@addSnapshotListener
            state.value = snapshot.documents
                .mapNotNull { doc ->
                    doc.getString(FIELD_DATA)?.let {
                        runCatching { json.decodeFromString(CaseDocument.serializer(), it).toModel() }.getOrNull()
                    }
                }
                .sortedBy { it.createdAtMillis }
        }
    }

    /** Guarda el caso en Firestore. */
    private fun write(case: SavedCase) {
        val uid = uid ?: return
        backend.userCollection(uid, CASES).document(case.number).set(
            mapOf(
                "number" to case.number,
                "createdAtMillis" to case.createdAtMillis,
                "status" to case.status.name,
                FIELD_DATA to json.encodeToString(CaseDocument.serializer(), case.toDocument()),
            ),
        )
    }

    /** Foto (reducida a JPEG) o PDF para que la IA la lea. Lo que no se pueda leer se omite. */
    private fun readAttachment(uri: String): AiAttachment? = runCatching {
        val parsed = Uri.parse(uri)
        val type = contentResolver.getType(parsed).orEmpty()
        when {
            type == PDF -> {
                val bytes = contentResolver.openInputStream(parsed)!!.use { it.readBytes() }
                if (bytes.size > MAX_PDF_BYTES) return null
                AiAttachment(PDF, bytes)
            }
            type.startsWith("image/") -> {
                val bitmap = contentResolver.openInputStream(parsed)!!.use { BitmapFactory.decodeStream(it) }
                val scale = MAX_IMAGE_SIDE.toFloat() / maxOf(bitmap.width, bitmap.height)
                val scaled = if (scale < 1f) {
                    Bitmap.createScaledBitmap(bitmap, (bitmap.width * scale).toInt(), (bitmap.height * scale).toInt(), true)
                } else {
                    bitmap
                }
                val out = ByteArrayOutputStream()
                scaled.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, out)
                AiAttachment("image/jpeg", out.toByteArray())
            }
            else -> null
        }
    }.getOrNull()

    private companion object {
        const val CASES = "cases"
        const val FIELD_DATA = "data"
        const val PDF = "application/pdf"
        const val MAX_IMAGE_SIDE = 1600
        const val JPEG_QUALITY = 80
        const val MAX_PDF_BYTES = 4_000_000
        val json = Json { ignoreUnknownKeys = true }
    }
}

/** Contexto de la petición para que la IA entienda a qué responde la entidad. */
private fun SavedCase.aiContext(): Map<String, Any?> =
    if (external) mapOf("madeOutsideHaki" to true) else draft.summary()

/** Resumen del borrador para la IA: tutela, petición libre o guiada. */
private fun PetitionDraft.summary(): Map<String, Any?> = if (isTutela) {
    // La respuesta de una tutela la da el juzgado (auto o fallo), no la entidad: la IA lo necesita.
    mapOf(
        "kind" to "acción de tutela",
        "defendant" to entityText,
        "privateDefendant" to privateEntity,
        "court" to court.ifBlank { "reparto" },
        "rights" to orderedRights.map { it.name },
        "facts" to facts,
        "requests" to requests,
        "provisionalMeasure" to provisionalMeasure.ifBlank { null },
    )
} else if (isFree) {
    mapOf(
        "entity" to entityText,
        "privateEntity" to privateEntity,
        "subject" to subject,
        "facts" to facts,
        "requests" to requests,
    )
} else mapOf(
    "goal" to goal.effective.name,
    "entity" to entity.name,
    "dateUtcMillis" to dateUtcMillis,
    "place" to place,
    "authority" to authority?.name,
    "goods" to goods,
)

private fun LocalizedText.plain(): String = (this as? LocalizedText.Plain)?.value.orEmpty()

/** Conversión entre lo que guarda Firestore y lo que usa la app. */
private fun ExplanationDto.toModel() = ResponseExplanation(
    summary = LocalizedText.Plain(summary),
    decisions = decisions.map { Decision(LocalizedText.Plain(it.title), LocalizedText.Plain(it.body)) },
    steps = steps.map(LocalizedText::Plain),
    deadline = deadline?.let { Hint(LocalizedText.Plain(it.title), LocalizedText.Plain(it.body)) },
)

private fun ResponseExplanation.toDto() = ExplanationDto(
    summary = summary.plain(),
    decisions = decisions.map { HintDto(it.title.plain(), it.body.plain()) },
    steps = steps.map { it.plain() },
    deadline = deadline?.let { HintDto(it.title.plain(), it.body.plain()) },
)

private fun SavedCase.toDocument() = CaseDocument(
    number = number,
    draft = draft,
    createdAtMillis = createdAtMillis,
    isDraft = isDraft,
    external = external,
    response = response?.let { ResponseDocument(it.receivedUtcMillis, it.text, it.attachments, it.explanation?.toDto()) },
)

private fun CaseDocument.toModel() = SavedCase(
    number = number,
    draft = draft,
    createdAtMillis = createdAtMillis,
    isDraft = isDraft,
    external = external,
    response = response?.let { CaseResponse(it.receivedUtcMillis, it.text, it.attachments, it.explanation?.toModel()) },
)
