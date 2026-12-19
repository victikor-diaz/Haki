// Modelo de las guías de derechos y las normas que citan.
package com.haki.data.rights

import androidx.compose.runtime.Immutable
import com.haki.data.LocalizedText

/** Filtros de Tus derechos ("Todos" no es una categoría: es la ausencia de filtro). */
enum class GuideCategory { Police, Work, PublicSpace }

/** Símbolo de la tarjeta. La UI lo traduce a un ícono; los datos no dependen de los recursos gráficos. */
enum class GuideSymbol { Package, Shield, MapPin, File, BadgeAlert, Clock, IdCard, ShieldCheck, Globe, Book }

/** Normas que citan las guías, con el enlace a su texto oficial vigente. */
enum class Law(val url: String) {
    Constitution("http://www.secretariasenado.gov.co/senado/basedoc/constitucion_politica_1991.html"),
    PoliceCode("http://www.secretariasenado.gov.co/senado/basedoc/ley_1801_2016.html"),
    LaborCode("http://www.secretariasenado.gov.co/senado/basedoc/codigo_sustantivo_trabajo.html"),
    Vendors("http://www.secretariasenado.gov.co/senado/basedoc/ley_1988_2019.html"),
    VendorsDecree("https://www.funcionpublica.gov.co/eva/gestornormativo/norma.php?i=186927"),
    Petition("http://www.secretariasenado.gov.co/senado/basedoc/ley_1755_2015.html"),
    TutelaDecree("http://www.secretariasenado.gov.co/senado/basedoc/decreto_2591_1991.html"),
}

/** Una norma citada y los artículos que la guía usa ("arts. 23 y 74"). */
@Immutable
data class SourceLink(val law: Law, val articles: String)

/** Datos de la tarjeta de una guía. */
@Immutable
data class GuideSummary(
    val id: String,
    val symbol: GuideSymbol,
    val title: LocalizedText,
    val summary: LocalizedText,
    val categories: Set<GuideCategory>,
)

/** Situación de Inicio ("Me decomisaron mercancía") que lleva a una guía. */
@Immutable
data class Situation(
    val symbol: GuideSymbol,
    val title: LocalizedText,
    val summary: LocalizedText,
    val guideId: String,
)

@Immutable
data class GuideItem(val title: LocalizedText, val description: LocalizedText)

/** Bloques de una guía, en el orden del Figma. */
@Immutable
sealed interface GuideSection {
    val title: LocalizedText

    data class Checklist(override val title: LocalizedText, val items: List<GuideItem>) : GuideSection
    data class Steps(override val title: LocalizedText, val steps: List<LocalizedText>) : GuideSection
    data class LegalBasis(
        override val title: LocalizedText,
        val noticeTitle: LocalizedText,
        val noticeBody: LocalizedText,
    ) : GuideSection
    /** Fuentes oficiales: cada norma abre su texto vigente para quien quiera revisarla. */
    data class Sources(override val title: LocalizedText, val links: List<SourceLink>) : GuideSection
    data class Help(
        override val title: LocalizedText,
        val intro: LocalizedText,
        val items: List<GuideItem>,
    ) : GuideSection
}

/** Guía completa, con sus bloques. */
@Immutable
data class Guide(
    val summary: GuideSummary,
    val readMinutes: Int,
    val keyPoint: LocalizedText,
    val sections: List<GuideSection>,
)
