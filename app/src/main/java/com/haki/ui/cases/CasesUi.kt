// Textos, filtros y fechas de Mis casos.
package com.haki.ui.cases

import androidx.annotation.StringRes
import com.haki.R
import com.haki.data.cases.CaseStatus
import com.haki.data.cases.SavedCase
import com.haki.data.petition.PetitionGoal
import java.text.Normalizer
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/** Título de la tarjeta según lo que se pidió ("Acta e inventario de mercancía"). */
@StringRes
fun PetitionGoal.caseTitle(): Int = when (effective) {
    PetitionGoal.ReturnGoods -> R.string.case_title_return
    PetitionGoal.Explain -> R.string.case_title_explain
    else -> R.string.case_title_record
}

/** Caso con sus textos resueltos, listo para buscar y mostrar. */
data class CaseListItem(val case: SavedCase, val title: String, val entity: String)

/** Casos en curso y respondidos. */
data class CaseSections(val open: List<CaseListItem>, val answered: List<CaseListItem>) {
    val isEmpty: Boolean get() = open.isEmpty() && answered.isEmpty()
}

/** Aplica el filtro y la búsqueda, sin importar tildes ni mayúsculas. */
fun sectionCases(items: List<CaseListItem>, filter: CasesFilter, query: String): CaseSections {
    val words = normalize(query).split(' ').filter(String::isNotBlank)
    val matching = items.filter { item ->
        val haystack = normalize("${item.case.number} ${item.title} ${item.entity}")
        words.all { it in haystack }
    }
    val open = matching.filter { it.case.status != CaseStatus.Answered }
    val answered = matching.filter { it.case.status == CaseStatus.Answered }
    return CaseSections(
        open = if (filter == CasesFilter.Answered) emptyList() else open,
        answered = if (filter == CasesFilter.Open) emptyList() else answered,
    )
}

/** "18 de septiembre" (sin año, como en la tarjeta del Figma). */
fun dayAndMonth(utcMillis: Long, locale: Locale): String =
    SimpleDateFormat(android.text.format.DateFormat.getBestDateTimePattern(locale, "dMMMM"), locale)
        .apply { timeZone = TimeZone.getTimeZone("UTC") }
        .format(Date(utcMillis))

/** "25 sep. 2026", como en Respuesta explicada. */
fun shortDate(utcMillis: Long, locale: Locale): String =
    SimpleDateFormat(android.text.format.DateFormat.getBestDateTimePattern(locale, "dMMMyyyy"), locale)
        .apply { timeZone = TimeZone.getTimeZone("UTC") }
        .format(Date(utcMillis))

private val Diacritics = Regex("\\p{Mn}+")

private fun normalize(value: String): String =
    Normalizer.normalize(value.lowercase(Locale.ROOT), Normalizer.Form.NFD).replace(Diacritics, "")
