package com.haki.data.petition

import com.haki.data.cases.CasesRepository
import com.haki.data.cases.SavedCase
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Date
import java.util.Locale

/**
 * Petición o tutela en curso y documentos generados. Los borradores y casos guardados viven en
 * [CasesRepository] (Mis casos).
 */
interface PetitionRepository {
    val draft: StateFlow<PetitionDraft>
    val lastGenerated: StateFlow<GeneratedPetition?>

    /** Empieza una petición nueva; [name] precarga "Nombre para la petición" si la cuenta lo tiene. */
    fun startNew(name: String?)
    /**
     * Empieza una acción de tutela. Con [fromCase] (una petición de Haki ya generada) la precarga
     * con la entidad, los hechos, la orden de responder y la petición como prueba.
     */
    fun startTutela(name: String?, fromCase: String? = null)
    /** Retoma un borrador guardado desde Mis casos. `false` si ya no existe. */
    fun resume(number: String): Boolean
    fun update(transform: (PetitionDraft) -> PetitionDraft)
    fun saveDraft()
    suspend fun generate(locale: Locale): Result<GeneratedPetition>
    fun saveCase(generated: GeneratedPetition)
    /** Vuelve a hacer el PDF de un caso guardado, con su número y fecha originales. */
    suspend fun document(number: String, locale: Locale): Result<File>
    fun clear()
}

class LocalPetitionRepository(
    private val cases: CasesRepository,
    private val generatePdf: (PetitionDraft, String, Locale, Long) -> File,
    /** Borrador de tutela a partir de una petición guardada (ver `PetitionText.tutelaFrom`). */
    private val tutelaFrom: (SavedCase) -> PetitionDraft = { PetitionDraft(kind = DocumentKind.Tutela, sourcePetition = it.number) },
    private val io: CoroutineDispatcher = Dispatchers.IO,
    private val now: () -> Date = ::Date,
) : PetitionRepository {

    private val draftState = MutableStateFlow(PetitionDraft())
    override val draft: StateFlow<PetitionDraft> = draftState.asStateFlow()
    private val generatedState = MutableStateFlow<GeneratedPetition?>(null)
    override val lastGenerated: StateFlow<GeneratedPetition?> = generatedState.asStateFlow()

    /** Número del borrador retomado, para no duplicarlo al guardarlo otra vez. */
    private var resumedNumber: String? = null

    override fun startNew(name: String?) {
        resumedNumber = null
        draftState.value = PetitionDraft(name = name.orEmpty())
    }

    override fun startTutela(name: String?, fromCase: String?) {
        resumedNumber = null
        val petition = fromCase?.let(cases::case)?.takeIf { !it.isDraft && !it.external && !it.draft.isTutela }
        draftState.value = petition?.let(tutelaFrom)
            ?: PetitionDraft(kind = DocumentKind.Tutela, name = name.orEmpty())
    }

    override fun resume(number: String): Boolean {
        val saved = cases.case(number)?.takeIf { it.isDraft } ?: return false
        resumedNumber = number
        draftState.value = saved.draft
        return true
    }

    override fun update(transform: (PetitionDraft) -> PetitionDraft) = draftState.update(transform)

    override fun saveDraft() {
        val number = resumedNumber ?: PetitionPdfGenerator.numberFor(now(), draftState.value.kind)
        resumedNumber = number
        cases.upsert(SavedCase(number, draftState.value, now().time, isDraft = true))
    }

    override suspend fun generate(locale: Locale): Result<GeneratedPetition> = withContext(io) {
        runCatching {
            val draft = draftState.value
            val number = resumedNumber ?: PetitionPdfGenerator.numberFor(now(), draft.kind)
            GeneratedPetition(number, generatePdf(draft, number, locale, now().time), draft)
        }.onSuccess { generatedState.value = it }
    }

    override fun saveCase(generated: GeneratedPetition) {
        // Un caso reemplaza al borrador del mismo número.
        cases.upsert(SavedCase(generated.number, generated.draft, now().time, isDraft = false))
    }

    override suspend fun document(number: String, locale: Locale): Result<File> = withContext(io) {
        runCatching {
            val saved = cases.case(number)?.takeIf { !it.isDraft && !it.external }
                ?: error("El caso $number no tiene documento")
            generatePdf(saved.draft, number, locale, saved.createdAtMillis)
        }
    }

    override fun clear() {
        startNew(null)
        generatedState.value = null
    }
}
