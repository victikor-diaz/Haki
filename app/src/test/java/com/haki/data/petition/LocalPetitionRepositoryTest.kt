// Petición y tutela: numeración, borradores, PDF y casos guardados.
package com.haki.data.petition

import com.haki.data.cases.CaseResponse
import com.haki.data.cases.FakeCasesRepository
import com.haki.data.cases.SavedCase
import com.haki.data.network.FixedNetworkMonitor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.util.Calendar
import java.util.Locale

class LocalPetitionRepositoryTest {

    private val day = Calendar.getInstance().apply { set(2026, Calendar.SEPTEMBER, 25, 10, 0) }.time

    private val cases = FakeCasesRepository(FixedNetworkMonitor(), latencyMillis = 0)

    private fun repository(
        tutelaFrom: (SavedCase) -> PetitionDraft = {
            PetitionDraft(kind = DocumentKind.Tutela, entityText = it.draft.entityText, sourcePetition = it.number)
        },
        generator: (PetitionDraft, String, Locale, Long) -> File = { _, n, _, _ -> File("$n.pdf") },
    ) = LocalPetitionRepository(cases, generator, tutelaFrom = tutelaFrom, io = Dispatchers.Unconfined, now = { day })

    @Test
    fun numberUsesDateAndTime() {
        assertEquals("HAK-260925-1000", PetitionPdfGenerator.numberFor(day))
    }

    @Test
    fun startNew_resetsDraftAndPrefillsName() {
        val repo = repository()
        repo.update { it.copy(place = "Av. Jiménez") }
        repo.startNew("María")
        assertEquals(PetitionDraft(name = "María"), repo.draft.value)
    }

    @Test
    fun generate_success_publishesDocumentWithCurrentDraft() = runBlocking {
        val repo = repository()
        repo.update { it.copy(name = "María R.") }
        val result = repo.generate(Locale.ROOT)
        assertTrue(result.isSuccess)
        assertEquals("HAK-260925-1000", repo.lastGenerated.value?.number)
        assertEquals("María R.", repo.lastGenerated.value?.draft?.name)
    }

    @Test
    fun generate_failure_keepsPreviousState() = runBlocking {
        val repo = repository { _, _, _, _ -> error("sin espacio") }
        assertTrue(repo.generate(Locale.ROOT).isFailure)
        assertNull(repo.lastGenerated.value)
    }

    @Test
    fun saveCase_replacesDraftWithSameNumber() = runBlocking {
        val repo = repository()
        repo.saveDraft()
        assertTrue(cases.cases.value.single().isDraft)

        val generated = repo.generate(Locale.ROOT).getOrThrow()
        repo.saveCase(generated)
        val saved = cases.cases.value.single()
        assertFalse(saved.isDraft)
        assertEquals("HAK-260925-1000", saved.number)
    }

    @Test
    fun document_regeneratesSavedCaseWithOriginalDate() = runBlocking {
        var usedDate = 0L
        val repo = repository { _, n, _, date -> usedDate = date; File("$n.pdf") }
        assertTrue(repo.document("HAK-260925-1000", Locale.ROOT).isFailure)

        repo.saveCase(repo.generate(Locale.ROOT).getOrThrow())
        usedDate = 0L
        assertEquals("HAK-260925-1000.pdf", repo.document("HAK-260925-1000", Locale.ROOT).getOrThrow().name)
        assertEquals(day.time, usedDate)
    }

    @Test
    fun deleteAndRemoveResponse() {
        val repo = repository()
        repo.saveDraft()
        val number = cases.cases.value.single().number
        cases.upsert(cases.case(number)!!.copy(isDraft = false, response = CaseResponse(1L, "respuesta", emptyList())))

        cases.removeResponse(number)
        assertNull(cases.case(number)?.response)
        cases.delete(number)
        assertTrue(cases.cases.value.isEmpty())
    }

    @Test
    fun resume_loadsDraftAndKeepsItsNumber() {
        val repo = repository()
        repo.update { it.copy(place = "Av. Jiménez") }
        repo.saveDraft()
        repo.startNew(null)

        assertTrue(repo.resume("HAK-260925-1000"))
        assertEquals("Av. Jiménez", repo.draft.value.place)
        repo.saveDraft()
        assertEquals(1, cases.cases.value.size)
        assertFalse(repo.resume("HAK-000000"))
    }

    @Test
    fun tutelaNumberHasItsOwnPrefix() {
        assertEquals("TUT-260925-1000", PetitionPdfGenerator.numberFor(day, DocumentKind.Tutela))
    }

    @Test
    fun startTutela_blank_prefillsNameAndClearsPetitionData() {
        val repo = repository()
        repo.update { it.copy(place = "Av. Jiménez") }
        repo.startTutela("María")
        assertEquals(PetitionDraft(kind = DocumentKind.Tutela, name = "María"), repo.draft.value)
    }

    @Test
    fun startTutela_fromGeneratedPetition_usesItsData() = runBlocking {
        val repo = repository()
        repo.update { it.copy(entityText = "Secretaría de Gobierno") }
        repo.saveCase(repo.generate(Locale.ROOT).getOrThrow())

        repo.startTutela("María", fromCase = "HAK-260925-1000")
        assertTrue(repo.draft.value.isTutela)
        assertEquals("Secretaría de Gobierno", repo.draft.value.entityText)
        assertEquals("HAK-260925-1000", repo.draft.value.sourcePetition)
    }

    @Test
    fun startTutela_fromDraftOrUnknownCase_startsBlank() {
        val repo = repository()
        repo.update { it.copy(entityText = "Secretaría de Gobierno") }
        repo.saveDraft()

        repo.startTutela(null, fromCase = "HAK-260925-1000")
        assertEquals(PetitionDraft(kind = DocumentKind.Tutela), repo.draft.value)
        repo.startTutela(null, fromCase = "HAK-000000")
        assertNull(repo.draft.value.sourcePetition)
    }

    @Test
    fun tutela_savesAndGeneratesWithTutelaNumber() = runBlocking {
        val repo = repository()
        repo.startTutela("María")
        repo.saveDraft()
        assertEquals("TUT-260925-1000", cases.cases.value.single().number)

        // Al generar la tutela que se retomó, el caso conserva su número y deja de ser borrador.
        assertTrue(repo.resume("TUT-260925-1000"))
        repo.saveCase(repo.generate(Locale.ROOT).getOrThrow())
        val saved = cases.cases.value.single()
        assertEquals("TUT-260925-1000", saved.number)
        assertFalse(saved.isDraft)
        assertTrue(saved.draft.isTutela)
    }
}
