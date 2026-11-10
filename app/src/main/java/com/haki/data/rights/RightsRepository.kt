package com.haki.data.rights

import com.haki.R
import com.haki.data.text
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

/** Biblioteca de guías. Hoy es contenido incluido en la app; después puede venir de Room o del backend. */
interface RightsRepository {
    /** Guías en orden de "Lo más consultado". */
    val guides: Flow<List<GuideSummary>>
    val frequentSituations: Flow<List<Situation>>
    suspend fun guide(id: String): Guide?
}

/**
 * Guías de Tus derechos. El contenido se basa solo en la Constitución Política de 1991, la Ley 1801
 * de 2016, el Código Sustantivo del Trabajo, la Ley 1988 de 2019 y el Decreto 801 de 2022 (más la
 * Ley 1755 de 2015 en la guía de petición y el Decreto 2591 de 1991 en la de tutela). Pendiente de
 * validación legal: ver strings.xml.
 */
class FakeRightsRepository(private val latencyMillis: Long = 300) : RightsRepository {

    override val guides: Flow<List<GuideSummary>> = flow {
        delay(latencyMillis)
        emit(Catalog.map { it.summary })
    }

    override val frequentSituations: Flow<List<Situation>> = flow {
        delay(latencyMillis)
        emit(Situations)
    }

    override suspend fun guide(id: String): Guide? {
        delay(latencyMillis)
        return Catalog.firstOrNull { it.summary.id == id }
    }

    companion object {
        const val SEIZURE = "decomiso"
        const val PROCEDURE = "procedimiento"
        const val PUBLIC_SPACE = "espacio-publico"
        const val PETITION = "peticion"
        const val WORK = "trabajo"
        const val FINES = "comparendos"
        const val TRANSFER = "traslado"
        const val HOURS = "jornada"
        const val DISMISSAL = "despido"
        const val MATERNITY = "maternidad"
        const val TUTELA = "tutela"
        const val EQUALITY = "igualdad"

        /** "Dónde pedir ayuda" es igual en todas las guías; la pantalla agrega el botón del mapa. */
        private val HelpSection = GuideSection.Help(
            title = text(R.string.guide_section_help),
            intro = text(R.string.guide_help_intro),
            items = listOf(
                GuideItem(text(R.string.guide_help_lawyer_title), text(R.string.guide_help_lawyer_body)),
                GuideItem(text(R.string.guide_help_office_title), text(R.string.guide_help_office_body)),
            ),
        )

        private val All = GuideCategory.entries.toSet()

        /** Arma una guía. [sources] son las normas citadas en [legal], con su texto oficial. */
        private fun guide(
            id: String,
            symbol: GuideSymbol,
            title: Int,
            summary: Int,
            categories: Set<GuideCategory>,
            readMinutes: Int,
            key: Int,
            items: List<Pair<Int, Int>>,
            steps: List<Int>,
            legal: Int,
            sources: List<SourceLink>,
            itemsTitle: Int = R.string.guide_section_rights,
        ) = Guide(
            summary = GuideSummary(id, symbol, text(title), text(summary), categories),
            readMinutes = readMinutes,
            keyPoint = text(key),
            sections = listOf(
                GuideSection.Checklist(
                    title = text(itemsTitle),
                    items = items.map { (t, body) -> GuideItem(text(t), text(body)) },
                ),
                GuideSection.Steps(text(R.string.guide_section_steps), steps.map(::text)),
                GuideSection.LegalBasis(
                    title = text(R.string.guide_section_legal),
                    noticeTitle = text(R.string.guide_legal_notice_title),
                    noticeBody = text(legal),
                ),
                GuideSection.Sources(text(R.string.guide_section_sources), sources),
                HelpSection,
            ),
        )

        private fun src(law: Law, articles: String) = SourceLink(law, articles)

        private val Catalog = listOf(
            guide(
                id = SEIZURE, symbol = GuideSymbol.Package,
                title = R.string.guide_seizure_title, summary = R.string.guide_seizure_summary,
                categories = setOf(GuideCategory.Police, GuideCategory.PublicSpace), readMinutes = 6,
                key = R.string.guide_seizure_key,
                items = listOf(
                    R.string.guide_seizure_item1_title to R.string.guide_seizure_item1_body,
                    R.string.guide_seizure_item2_title to R.string.guide_seizure_item2_body,
                ),
                steps = listOf(R.string.guide_seizure_step1, R.string.guide_seizure_step2, R.string.guide_seizure_step3, R.string.guide_seizure_step4),
                legal = R.string.guide_seizure_legal,
                sources = listOf(src(Law.Constitution, "arts. 29 y 58"), src(Law.PoliceCode, "arts. 140 y 222"), src(Law.Vendors, "art. 1")),
                itemsTitle = R.string.guide_section_deliver,
            ),
            guide(
                id = PROCEDURE, symbol = GuideSymbol.Shield,
                title = R.string.guide_procedure_title, summary = R.string.guide_procedure_summary,
                categories = setOf(GuideCategory.Police), readMinutes = 5,
                key = R.string.guide_procedure_key,
                items = listOf(
                    R.string.guide_procedure_item1_title to R.string.guide_procedure_item1_body,
                    R.string.guide_procedure_item2_title to R.string.guide_procedure_item2_body,
                ),
                steps = listOf(R.string.guide_procedure_step1, R.string.guide_procedure_step2, R.string.guide_procedure_step3, R.string.guide_procedure_step4),
                legal = R.string.guide_procedure_legal,
                sources = listOf(src(Law.Constitution, "arts. 13 y 29"), src(Law.PoliceCode, "arts. 8 y 222")),
                itemsTitle = R.string.guide_section_deliver,
            ),
            guide(
                id = FINES, symbol = GuideSymbol.BadgeAlert,
                title = R.string.guide_fines_title, summary = R.string.guide_fines_summary,
                categories = setOf(GuideCategory.Police, GuideCategory.PublicSpace), readMinutes = 5,
                key = R.string.guide_fines_key,
                items = listOf(
                    R.string.guide_fines_item1_title to R.string.guide_fines_item1_body,
                    R.string.guide_fines_item2_title to R.string.guide_fines_item2_body,
                ),
                steps = listOf(R.string.guide_fines_step1, R.string.guide_fines_step2, R.string.guide_fines_step3),
                legal = R.string.guide_fines_legal,
                sources = listOf(src(Law.PoliceCode, "arts. 175, 180 y 183")),
            ),
            guide(
                id = TRANSFER, symbol = GuideSymbol.ShieldCheck,
                title = R.string.guide_transfer_title, summary = R.string.guide_transfer_summary,
                categories = setOf(GuideCategory.Police), readMinutes = 4,
                key = R.string.guide_transfer_key,
                items = listOf(
                    R.string.guide_transfer_item1_title to R.string.guide_transfer_item1_body,
                    R.string.guide_transfer_item2_title to R.string.guide_transfer_item2_body,
                ),
                steps = listOf(R.string.guide_transfer_step1, R.string.guide_transfer_step2, R.string.guide_transfer_step3),
                legal = R.string.guide_transfer_legal,
                sources = listOf(src(Law.PoliceCode, "art. 155"), src(Law.Constitution, "art. 28")),
            ),
            guide(
                id = PUBLIC_SPACE, symbol = GuideSymbol.MapPin,
                title = R.string.guide_public_space_title, summary = R.string.guide_public_space_summary,
                categories = setOf(GuideCategory.PublicSpace), readMinutes = 5,
                key = R.string.guide_public_space_key,
                items = listOf(
                    R.string.guide_public_space_item1_title to R.string.guide_public_space_item1_body,
                    R.string.guide_public_space_item2_title to R.string.guide_public_space_item2_body,
                ),
                steps = listOf(R.string.guide_public_space_step1, R.string.guide_public_space_step2, R.string.guide_public_space_step3, R.string.guide_public_space_step4),
                legal = R.string.guide_public_space_legal,
                sources = listOf(
                    src(Law.Constitution, "arts. 25 y 82"),
                    src(Law.PoliceCode, "art. 140"),
                    src(Law.Vendors, "arts. 1, 3, 4, 7 y 8"),
                    src(Law.VendorsDecree, "texto completo"),
                ),
            ),
            guide(
                id = PETITION, symbol = GuideSymbol.File,
                title = R.string.guide_petition_title, summary = R.string.guide_petition_summary,
                categories = All, readMinutes = 6,
                key = R.string.guide_petition_key,
                items = listOf(
                    R.string.guide_petition_item1_title to R.string.guide_petition_item1_body,
                    R.string.guide_petition_item2_title to R.string.guide_petition_item2_body,
                ),
                steps = listOf(R.string.guide_petition_step1, R.string.guide_petition_step2, R.string.guide_petition_step3),
                legal = R.string.guide_petition_legal,
                sources = listOf(src(Law.Constitution, "arts. 23 y 74"), src(Law.Petition, "arts. 14 y 32")),
            ),
            guide(
                id = TUTELA, symbol = GuideSymbol.Book,
                title = R.string.guide_tutela_title, summary = R.string.guide_tutela_summary,
                categories = All, readMinutes = 4,
                key = R.string.guide_tutela_key,
                items = listOf(
                    R.string.guide_tutela_item1_title to R.string.guide_tutela_item1_body,
                    R.string.guide_tutela_item2_title to R.string.guide_tutela_item2_body,
                ),
                steps = listOf(R.string.guide_tutela_step1, R.string.guide_tutela_step2, R.string.guide_tutela_step3, R.string.guide_tutela_step4),
                legal = R.string.guide_tutela_legal,
                sources = listOf(src(Law.Constitution, "art. 86"), src(Law.TutelaDecree, "arts. 6, 7, 10, 14, 29, 31, 37 y 52")),
            ),
            guide(
                id = WORK, symbol = GuideSymbol.File,
                title = R.string.guide_work_title, summary = R.string.guide_work_summary,
                categories = setOf(GuideCategory.Work), readMinutes = 5,
                key = R.string.guide_work_key,
                items = listOf(
                    R.string.guide_work_item1_title to R.string.guide_work_item1_body,
                    R.string.guide_work_item2_title to R.string.guide_work_item2_body,
                ),
                steps = listOf(R.string.guide_work_step1, R.string.guide_work_step2, R.string.guide_work_step3),
                legal = R.string.guide_work_legal,
                sources = listOf(src(Law.Constitution, "arts. 25 y 53"), src(Law.LaborCode, "arts. 23, 24, 145, 186, 249 y 306")),
            ),
            guide(
                id = HOURS, symbol = GuideSymbol.Clock,
                title = R.string.guide_hours_title, summary = R.string.guide_hours_summary,
                categories = setOf(GuideCategory.Work), readMinutes = 4,
                key = R.string.guide_hours_key,
                items = listOf(
                    R.string.guide_hours_item1_title to R.string.guide_hours_item1_body,
                    R.string.guide_hours_item2_title to R.string.guide_hours_item2_body,
                ),
                steps = listOf(R.string.guide_hours_step1, R.string.guide_hours_step2, R.string.guide_hours_step3),
                legal = R.string.guide_hours_legal,
                sources = listOf(src(Law.LaborCode, "arts. 160, 161, 168 y 179")),
            ),
            guide(
                id = DISMISSAL, symbol = GuideSymbol.BadgeAlert,
                title = R.string.guide_dismissal_title, summary = R.string.guide_dismissal_summary,
                categories = setOf(GuideCategory.Work), readMinutes = 5,
                key = R.string.guide_dismissal_key,
                items = listOf(
                    R.string.guide_dismissal_item1_title to R.string.guide_dismissal_item1_body,
                    R.string.guide_dismissal_item2_title to R.string.guide_dismissal_item2_body,
                ),
                steps = listOf(R.string.guide_dismissal_step1, R.string.guide_dismissal_step2, R.string.guide_dismissal_step3),
                legal = R.string.guide_dismissal_legal,
                sources = listOf(src(Law.LaborCode, "arts. 57, 64, 65, 249 y 306"), src(Law.Constitution, "art. 53")),
            ),
            guide(
                id = MATERNITY, symbol = GuideSymbol.ShieldCheck,
                title = R.string.guide_maternity_title, summary = R.string.guide_maternity_summary,
                categories = setOf(GuideCategory.Work), readMinutes = 4,
                key = R.string.guide_maternity_key,
                items = listOf(
                    R.string.guide_maternity_item1_title to R.string.guide_maternity_item1_body,
                    R.string.guide_maternity_item2_title to R.string.guide_maternity_item2_body,
                ),
                steps = listOf(R.string.guide_maternity_step1, R.string.guide_maternity_step2, R.string.guide_maternity_step3),
                legal = R.string.guide_maternity_legal,
                sources = listOf(src(Law.LaborCode, "arts. 236 y 239"), src(Law.Constitution, "arts. 43 y 53")),
            ),
            guide(
                id = EQUALITY, symbol = GuideSymbol.Globe,
                title = R.string.guide_equality_title, summary = R.string.guide_equality_summary,
                categories = All, readMinutes = 3,
                key = R.string.guide_equality_key,
                items = listOf(
                    R.string.guide_equality_item1_title to R.string.guide_equality_item1_body,
                    R.string.guide_equality_item2_title to R.string.guide_equality_item2_body,
                ),
                steps = listOf(R.string.guide_equality_step1, R.string.guide_equality_step2, R.string.guide_equality_step3),
                legal = R.string.guide_equality_legal,
                sources = listOf(src(Law.Constitution, "arts. 13 y 100"), src(Law.PoliceCode, "art. 8")),
            ),
        )

        private val Situations = listOf(
            Situation(
                symbol = GuideSymbol.Package,
                title = text(R.string.situation_seized_title),
                summary = text(R.string.situation_seized_summary),
                guideId = SEIZURE,
            ),
            Situation(
                symbol = GuideSymbol.BadgeAlert,
                title = text(R.string.situation_removed_title),
                summary = text(R.string.situation_removed_summary),
                guideId = PROCEDURE,
            ),
        )
    }
}
