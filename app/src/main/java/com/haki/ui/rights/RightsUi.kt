package com.haki.ui.rights

import android.content.res.Resources
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import android.widget.Toast
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.res.stringResource
import com.haki.R
import com.haki.data.LocalizedText
import com.haki.data.rights.GuideCategory
import com.haki.data.rights.GuideSummary
import com.haki.data.rights.GuideSymbol
import com.haki.data.rights.Law
import java.text.Normalizer
import java.util.Locale

@Composable
@ReadOnlyComposable
fun LocalizedText.resolve(): String = when (this) {
    is LocalizedText.Resource -> stringResource(id)
    is LocalizedText.Plain -> value
}

/** Fuera de composición (listas que se recuerdan y filtran). */
fun LocalizedText.resolve(resources: Resources): String = when (this) {
    is LocalizedText.Resource -> resources.getString(id)
    is LocalizedText.Plain -> value
}

@DrawableRes
fun GuideSymbol.icon(): Int = when (this) {
    GuideSymbol.Package -> R.drawable.ic_package
    GuideSymbol.Shield -> R.drawable.ic_shield
    GuideSymbol.MapPin -> R.drawable.ic_map_pin
    GuideSymbol.File -> R.drawable.ic_file
    GuideSymbol.BadgeAlert -> R.drawable.ic_badge_alert
    GuideSymbol.Clock -> R.drawable.ic_clock
    GuideSymbol.IdCard -> R.drawable.ic_id_card
    GuideSymbol.ShieldCheck -> R.drawable.ic_shield_check
    GuideSymbol.Globe -> R.drawable.ic_globe
    GuideSymbol.Book -> R.drawable.ic_book_open
}

@StringRes
fun Law.label(): Int = when (this) {
    Law.Constitution -> R.string.law_constitution
    Law.PoliceCode -> R.string.law_police_code
    Law.LaborCode -> R.string.law_labor_code
    Law.Vendors -> R.string.law_vendors
    Law.VendorsDecree -> R.string.law_vendors_decree
    Law.Petition -> R.string.law_petition
    Law.TutelaDecree -> R.string.law_tutela_decree
}

/**
 * Abre un enlace (texto oficial de una norma o el mapa de consultorios) en el navegador o la app
 * que lo maneje. Si el teléfono no puede abrirlo, avisa con [errorMessage].
 */
@Composable
fun rememberOpenLink(): (String) -> Unit {
    val uriHandler = LocalUriHandler.current
    val context = LocalContext.current
    val error = stringResource(R.string.guide_help_map_error)
    return remember(uriHandler, context, error) {
        { url -> runCatching { uriHandler.openUri(url) }.onFailure { Toast.makeText(context, error, Toast.LENGTH_LONG).show() } }
    }
}

/** Filtros en el orden del Figma; `null` es "Todos". */
val RightsFilters: List<GuideCategory?> = listOf(null, GuideCategory.Police, GuideCategory.Work, GuideCategory.PublicSpace)

@StringRes
fun GuideCategory?.label(): Int = when (this) {
    null -> R.string.rights_filter_all
    GuideCategory.Police -> R.string.rights_filter_police
    GuideCategory.Work -> R.string.rights_filter_work
    GuideCategory.PublicSpace -> R.string.rights_filter_public_space
}

/** Guía con sus textos ya resueltos en el idioma activo, lista para buscar y mostrar. */
data class GuideListItem(val summary: GuideSummary, val title: String, val description: String)

/**
 * Aplica categoría y búsqueda. La búsqueda ignora mayúsculas y tildes ("policia" encuentra "Policía")
 * y exige que cada palabra aparezca en el título o la descripción.
 */
fun filterGuides(items: List<GuideListItem>, query: String, category: GuideCategory?): List<GuideListItem> {
    val words = normalize(query).split(' ').filter(String::isNotBlank)
    return items.filter { item ->
        val inCategory = category == null || category in item.summary.categories
        val haystack = normalize(item.title + " " + item.description)
        inCategory && words.all { it in haystack }
    }
}

private val Diacritics = Regex("\\p{Mn}+")

private fun normalize(value: String): String =
    Normalizer.normalize(value.lowercase(Locale.ROOT), Normalizer.Form.NFD).replace(Diacritics, "")
