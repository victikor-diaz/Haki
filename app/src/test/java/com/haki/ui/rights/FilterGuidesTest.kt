// Búsqueda y categorías de las guías.
package com.haki.ui.rights

import com.haki.data.LocalizedText
import com.haki.data.rights.GuideCategory
import com.haki.data.rights.GuideSummary
import com.haki.data.rights.GuideSymbol
import org.junit.Assert.assertEquals
import org.junit.Test

class FilterGuidesTest {

    private fun item(id: String, title: String, description: String, vararg categories: GuideCategory) =
        GuideListItem(
            GuideSummary(id, GuideSymbol.File, LocalizedText.Plain(title), LocalizedText.Plain(description), categories.toSet()),
            title,
            description,
        )

    private val items = listOf(
        item("decomiso", "Si te decomisan mercancía", "Acta, inventario, devolución y recursos", GuideCategory.Police, GuideCategory.PublicSpace),
        item("procedimiento", "Durante un procedimiento", "Identificación y trato digno", GuideCategory.Police),
        item("peticion", "Presentar una petición", "Ley 1755 de 2015, paso a paso", *GuideCategory.entries.toTypedArray()),
    )

    private fun ids(query: String, category: GuideCategory? = null) = filterGuides(items, query, category).map { it.summary.id }

    @Test
    fun emptyQueryAndAll_returnsEverythingInOrder() {
        assertEquals(listOf("decomiso", "procedimiento", "peticion"), ids(""))
    }

    @Test
    fun search_ignoresCaseAndAccents() {
        assertEquals(listOf("decomiso"), ids("MERCANCIA"))
        assertEquals(listOf("peticion"), ids("peticion"))
    }

    @Test
    fun search_requiresEveryWord() {
        assertEquals(listOf("procedimiento"), ids("trato identificacion"))
        assertEquals(emptyList<String>(), ids("trato mercancía"))
    }

    @Test
    fun category_filtersBeforeSearch() {
        assertEquals(listOf("peticion"), ids("", GuideCategory.Work))
        assertEquals(listOf("decomiso", "procedimiento", "peticion"), ids("", GuideCategory.Police))
        assertEquals(emptyList<String>(), ids("trato", GuideCategory.PublicSpace))
    }
}
