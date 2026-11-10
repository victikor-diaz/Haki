package com.haki.ui.petition

import com.haki.data.cases.CaseResponse
import com.haki.data.cases.SavedCase
import com.haki.data.petition.DocumentKind
import com.haki.data.petition.FundamentalRight
import com.haki.data.petition.PetitionDraft
import com.haki.ui.cases.CaseUiState
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Cuándo deja avanzar el asistente de la tutela y cuándo el detalle de un caso ofrece presentarla. */
class TutelaStateTest {

    private val tutela = PetitionDraft(kind = DocumentKind.Tutela)

    @Test
    fun step1_needsDefendantAndAtLeastOneRight() {
        assertFalse(PetitionUiState(step = 1, draft = tutela).canContinue)
        assertFalse(PetitionUiState(step = 1, draft = tutela.copy(entityText = "EPS Salud")).canContinue)
        assertFalse(PetitionUiState(step = 1, draft = tutela.copy(rights = setOf(FundamentalRight.Health))).canContinue)
        assertTrue(
            PetitionUiState(step = 1, draft = tutela.copy(entityText = "EPS Salud", rights = setOf(FundamentalRight.Health))).canContinue,
        )
    }

    @Test
    fun step2_needsFactsAndOrders_notPetitionFields() {
        assertFalse(PetitionUiState(step = 2, draft = tutela.copy(customFacts = listOf("Me negaron la cirugía."))).canContinue)
        assertTrue(
            PetitionUiState(
                step = 2,
                draft = tutela.copy(customFacts = listOf("Me negaron la cirugía."), customRequests = listOf("Que autorice la cirugía.")),
            ).canContinue,
        )
    }

    @Test
    fun step4_requiresSwornStatementOnlyForTutela() {
        val contact = PetitionDraft(name = "María R.", phone = "3001234567", email = "maria@email.com", authorized = true)
        assertTrue(PetitionUiState(step = 4, draft = contact).canContinue)
        assertFalse(PetitionUiState(step = 4, draft = contact.copy(kind = DocumentKind.Tutela)).canContinue)
        assertTrue(PetitionUiState(step = 4, draft = contact.copy(kind = DocumentKind.Tutela, sworn = true)).canContinue)
    }

    @Test
    fun caseOffersTutela_onlyForUnansweredGeneratedPetitionWithoutOne() {
        val petition = SavedCase(number = "HAK-260924-1015", draft = PetitionDraft(), createdAtMillis = 1L, isDraft = false)
        val tutelaCase = SavedCase(number = "TUT-261009-1015", draft = tutela.copy(sourcePetition = petition.number), createdAtMillis = 2L, isDraft = false)

        assertTrue(CaseUiState(case = petition).canStartTutela)
        assertFalse(CaseUiState(case = petition, related = tutelaCase).canStartTutela)
        assertFalse(CaseUiState(case = petition.copy(isDraft = true)).canStartTutela)
        assertFalse(CaseUiState(case = petition.copy(external = true)).canStartTutela)
        assertFalse(CaseUiState(case = petition.copy(response = CaseResponse(1L, "respuesta", emptyList()))).canStartTutela)
        assertFalse(CaseUiState(case = tutelaCase).canStartTutela)
        assertTrue(CaseUiState(case = tutelaCase).isTutela)
    }
}
