// Filtros y búsqueda de Mis casos.
package com.haki.ui.cases

import com.haki.data.LocalizedText
import com.haki.data.cases.CaseResponse
import com.haki.data.cases.ResponseExplanation
import com.haki.data.cases.SavedCase
import com.haki.data.petition.PetitionDraft
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CaseSectionsTest {

    private val explanation = ResponseExplanation(LocalizedText.Plain("Resumen"), emptyList(), emptyList(), null)

    private fun item(number: String, title: String, isDraft: Boolean = false, answered: Boolean = false) = CaseListItem(
        SavedCase(
            number = number,
            draft = PetitionDraft(),
            createdAtMillis = 0,
            isDraft = isDraft,
            response = if (answered) CaseResponse(0, "texto", emptyList(), explanation) else null,
        ),
        title = title,
        entity = "Secretaría Distrital de Gobierno",
    )

    private val items = listOf(
        item("HAK-260925", "Acta e inventario de mercancía"),
        item("HAK-260920", "Devolución de mercancía", isDraft = true),
        item("HAK-260910", "Solicitud de explicación del procedimiento", answered = true),
    )

    @Test
    fun all_splitsOpenAndDraftsFromAnswered() {
        val sections = sectionCases(items, CasesFilter.All, "")
        assertEquals(listOf("HAK-260925", "HAK-260920"), sections.open.map { it.case.number })
        assertEquals(listOf("HAK-260910"), sections.answered.map { it.case.number })
    }

    @Test
    fun filters_hideTheOtherSection() {
        assertTrue(sectionCases(items, CasesFilter.Open, "").answered.isEmpty())
        assertTrue(sectionCases(items, CasesFilter.Answered, "").open.isEmpty())
    }

    @Test
    fun search_matchesNumberTitleOrEntityWithoutAccents() {
        assertEquals(listOf("HAK-260910"), sectionCases(items, CasesFilter.All, "explicacion").answered.map { it.case.number })
        assertEquals(1, sectionCases(items, CasesFilter.All, "260925").open.size)
        assertEquals(3, sectionCases(items, CasesFilter.All, "secretaria").let { it.open.size + it.answered.size })
        assertTrue(sectionCases(items, CasesFilter.All, "arriendo").isEmpty)
    }
}
