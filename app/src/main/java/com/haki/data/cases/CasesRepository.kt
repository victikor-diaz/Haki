// Casos guardados en Mis casos y la explicación de sus respuestas.
package com.haki.data.cases

import androidx.compose.runtime.Immutable
import com.haki.R
import com.haki.data.LocalizedText
import com.haki.data.network.NetworkMonitor
import com.haki.data.petition.PetitionDraft
import com.haki.data.text
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update

/** Punto que decidió la entidad. */
@Immutable
data class Decision(val title: LocalizedText, val body: LocalizedText)

/** Aviso con título y texto, por ejemplo un plazo. */
@Immutable
data class Hint(val title: LocalizedText, val body: LocalizedText)

/** Explicación de una respuesta, en el orden del Figma (Respuesta explicada). */
@Immutable
data class ResponseExplanation(
    val summary: LocalizedText,
    val decisions: List<Decision>,
    val steps: List<LocalizedText>,
    val deadline: Hint?,
)

/** Lo que la entidad respondió: fotos o PDF (URIs) y/o texto pegado. */
@Immutable
data class CaseResponse(
    val receivedUtcMillis: Long,
    val text: String,
    val attachments: List<String>,
    val explanation: ResponseExplanation? = null,
)

/** Borrador, en curso o respondido. */
enum class CaseStatus { Draft, Open, Answered }

/** Petición o tutela guardada, con su respuesta si ya llegó. */
@Immutable
data class SavedCase(
    val number: String,
    val draft: PetitionDraft,
    val createdAtMillis: Long,
    val isDraft: Boolean,
    val response: CaseResponse? = null,
    /** Respuesta a una petición que la persona hizo por fuera de Haki ([draft] va vacío). */
    val external: Boolean = false,
) {
    val status: CaseStatus
        get() = when {
            isDraft -> CaseStatus.Draft
            response?.explanation != null -> CaseStatus.Answered
            else -> CaseStatus.Open
        }
}

/** Resultado de pedirle a la IA que explique una respuesta. */
sealed interface ExplainResult {
    data object Explained : ExplainResult
    data object Offline : ExplainResult
    data object Failed : ExplainResult
    /** La IA llegó a su límite del día. */
    data object LimitReached : ExplainResult
}

/** Guardar, explicar y borrar casos. */
interface CasesRepository {
    val cases: StateFlow<List<SavedCase>>
    fun upsert(case: SavedCase)
    fun case(number: String): SavedCase?
    /** Guarda la respuesta del caso y pide su explicación en lenguaje sencillo. */
    suspend fun explain(number: String, response: CaseResponse): ExplainResult
    /** Borra el caso: petición, borrador o respuesta de una petición hecha por fuera de Haki. */
    fun delete(number: String)
    /** Quita la respuesta y su explicación; la petición vuelve a quedar "en curso". */
    fun removeResponse(number: String)
    fun clear()
}

/** El análisis simulado devuelve la explicación del Figma. */
class FakeCasesRepository(
    private val network: NetworkMonitor,
    private val latencyMillis: Long = 1_500,
) : CasesRepository {

    private val state = MutableStateFlow<List<SavedCase>>(emptyList())
    override val cases: StateFlow<List<SavedCase>> = state.asStateFlow()

    override fun upsert(case: SavedCase) = state.update { list ->
        list.filterNot { it.number == case.number } + case
    }

    override fun case(number: String): SavedCase? = state.value.firstOrNull { it.number == number }

    override suspend fun explain(number: String, response: CaseResponse): ExplainResult {
        val case = case(number) ?: return ExplainResult.Failed
        if (!network.isOnline.first()) return ExplainResult.Offline
        delay(latencyMillis)
        upsert(case.copy(response = response.copy(explanation = SampleExplanation)))
        return ExplainResult.Explained
    }

    override fun delete(number: String) = state.update { list -> list.filterNot { it.number == number } }

    override fun removeResponse(number: String) {
        val case = case(number) ?: return
        if (case.external) delete(number) else upsert(case.copy(response = null))
    }

    override fun clear() {
        state.value = emptyList()
    }

    private companion object {
        val SampleExplanation = ResponseExplanation(
            summary = text(R.string.explained_summary),
            decisions = listOf(
                Decision(text(R.string.explained_decision1_title), text(R.string.explained_decision1_body)),
                Decision(text(R.string.explained_decision2_title), text(R.string.explained_decision2_body)),
            ),
            steps = listOf(text(R.string.explained_step1), text(R.string.explained_step2), text(R.string.explained_step3)),
            deadline = Hint(text(R.string.explained_deadline_title), text(R.string.explained_deadline_body)),
        )
    }
}
