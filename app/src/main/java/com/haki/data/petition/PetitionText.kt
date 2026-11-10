package com.haki.data.petition

import android.content.res.Resources
import com.haki.R
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/**
 * Redacta los textos de la petición a partir de las respuestas, sin agregar datos: el relato del
 * paso 3, la vista previa del paso 4 y las partes del PDF. Usa los recursos del idioma activo.
 */
class PetitionText(private val res: Resources, private val locale: Locale) {

    fun entityName(entity: Entity): String = res.getString(
        when (entity) {
            Entity.Government -> R.string.entity_government
            Entity.Police -> R.string.entity_police
            Entity.LocalMayor -> R.string.entity_local_mayor
        },
    )

    private fun entityShort(entity: Entity): String = res.getString(
        when (entity) {
            Entity.Government -> R.string.entity_government_short
            Entity.Police -> R.string.entity_police_short
            Entity.LocalMayor -> R.string.entity_local_mayor_short
        },
    )

    fun authorityLabel(authority: Authority): String = res.getString(
        when (authority) {
            Authority.Police -> R.string.authority_police
            Authority.LocalMayor -> R.string.authority_local_mayor
            Authority.District -> R.string.authority_district
            Authority.Other -> R.string.authority_other
        },
    )

    private fun authorityPhrase(authority: Authority?): String = res.getString(
        when (authority) {
            Authority.Police -> R.string.authority_police_phrase
            Authority.LocalMayor -> R.string.authority_local_mayor_phrase
            Authority.District -> R.string.authority_district_phrase
            Authority.Other, null -> R.string.authority_other_phrase
        },
    )

    /** "copia del acta e inventario del procedimiento". */
    fun request(goal: PetitionGoal): String = res.getString(
        when (goal.effective) {
            PetitionGoal.ReturnGoods -> R.string.request_return
            PetitionGoal.Explain -> R.string.request_explain
            else -> R.string.request_record
        },
    )

    private fun requestShort(goal: PetitionGoal): String = res.getString(
        when (goal.effective) {
            PetitionGoal.ReturnGoods -> R.string.request_return_short
            PetitionGoal.Explain -> R.string.request_explain_short
            else -> R.string.request_record_short
        },
    )

    /** "24 de septiembre de 2026". */
    fun date(utcMillis: Long): String = SimpleDateFormat(longDatePattern(), locale)
        .apply { timeZone = TimeZone.getTimeZone("UTC") }
        .format(Date(utcMillis))

    /**
     * Fecha de un instante real (cuando se generó el documento) en la zona del teléfono. [date] es
     * para fechas del selector, que llegan a medianoche UTC: con ella, un documento hecho a las 8 p. m.
     * en Colombia salía con la fecha del día siguiente.
     */
    fun localDate(millis: Long): String = SimpleDateFormat(longDatePattern(), locale).format(Date(millis))

    /** "24/09/2026", como el campo del Figma. */
    fun shortDate(utcMillis: Long): String = SimpleDateFormat("dd/MM/yyyy", locale)
        .apply { timeZone = TimeZone.getTimeZone("UTC") }
        .format(Date(utcMillis))

    /** "4:30 p. m." en español. */
    fun time(hour: Int, minute: Int): String {
        val calendar = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
        }
        return SimpleDateFormat("h:mm a", locale).format(calendar.time)
    }

    /** Relato del paso 3, en primera persona. */
    fun facts(draft: PetitionDraft): String = factList(draft).joinToString(" ")

    /** Hechos del PDF, uno por numeral, como en el modelo de petición. */
    fun factList(draft: PetitionDraft): List<String> {
        val place = draft.place.trim()
        val date = draft.dateUtcMillis?.let(::date).orEmpty()
        val opening = if (draft.hour != null && draft.minute != null) {
            res.getString(R.string.facts_when_where_time, date, time(draft.hour, draft.minute), place)
        } else {
            res.getString(R.string.facts_when_where, date, place)
        }
        val phrase = authorityPhrase(draft.authority)
        val goods = draft.goods.trim().replaceFirstChar { it.lowercase(locale) }
        val action = if (goods.isNotEmpty()) {
            res.getString(R.string.facts_goods, phrase, goods)
        } else {
            res.getString(R.string.facts_no_goods, phrase)
        }
        return buildList {
            add("$opening $action")
            if (draft.noRecord) add(res.getString(R.string.facts_no_record))
            if (draft.witnesses > 0) add(res.getQuantityString(R.plurals.facts_witnesses, draft.witnesses, draft.witnesses))
        }
    }

    /** Peticiones del PDF ("Que se me EXPIDA…"), según lo que pide la persona. */
    fun requests(goal: PetitionGoal): List<String> = when (goal.effective) {
        PetitionGoal.ReturnGoods -> listOf(
            R.string.pdf_request_return_1, R.string.pdf_request_return_2, R.string.pdf_request_return_3,
        )
        PetitionGoal.Explain -> listOf(
            R.string.pdf_request_explain_1, R.string.pdf_request_explain_2, R.string.pdf_request_explain_3,
        )
        else -> listOf(R.string.pdf_request_record_1, R.string.pdf_request_record_2, R.string.pdf_request_record_3)
    }.map(res::getString)

    /**
     * "Petición a Secretaría de Gobierno · solicitud de acta e inventario · 1 anexo." o, en la
     * tutela, "Tutela contra EPS Salud Total · ante Juez de tutela (reparto) · 2 pruebas."
     */
    fun preview(draft: PetitionDraft): String {
        val count = draft.photos.size + draft.annexes.size
        if (draft.isTutela) {
            val evidence = if (count == 0) {
                res.getString(R.string.preview_tutela_no_evidence)
            } else {
                res.getQuantityString(R.plurals.preview_tutela_evidence, count, count)
            }
            return res.getString(R.string.preview_tutela_summary, addressee(draft), court(draft), evidence)
        }
        val pages = if (count == 0) {
            res.getString(R.string.preview_one_page)
        } else {
            res.getQuantityString(R.plurals.preview_annexes, count, count)
        }
        val entity = if (draft.isFree) addressee(draft) else entityShort(draft.entity)
        val request = if (draft.isFree) res.getString(R.string.request_free_short, draft.subject.trim()) else requestShort(draft.goal)
        return res.getString(R.string.preview_summary, entity, request, pages)
    }

    /**
     * Destinatario de la petición (la entidad escrita en la libre o la elegida de la lista). En la
     * tutela es el accionado: el documento va al juez, pero el caso se reconoce por la entidad.
     */
    fun addressee(draft: PetitionDraft): String =
        if (draft.isFree || draft.isTutela) draft.entityText.trim() else entityName(draft.entity)

    /** Segunda línea de la tarjeta en Mis casos: la entidad, o "Contra …" en la tutela. */
    fun caseEntity(draft: PetitionDraft): String = when {
        !draft.isTutela -> addressee(draft)
        draft.entityText.isBlank() -> res.getString(R.string.case_entity_tutela_blank)
        else -> res.getString(R.string.case_entity_tutela, addressee(draft))
    }

    /** Lo que se pide, en minúscula, para el ASUNTO ("información sobre cupo de taxi"). */
    fun subject(draft: PetitionDraft): String =
        if (draft.isFree) draft.subject.trim().replaceFirstChar { it.lowercase(locale) } else request(draft.goal)

    /** Título del caso en Mis casos ("Tutela por derecho de petición"). */
    fun caseTitle(draft: PetitionDraft, @androidx.annotation.StringRes guided: Int): String =
        when {
            draft.isTutela -> draft.orderedRights.firstOrNull()
                ?.let { res.getString(R.string.case_title_tutela_right, rightLabel(it).lowercase(locale)) }
                ?: res.getString(R.string.case_title_tutela)
            !draft.isFree -> res.getString(guided)
            draft.subject.isNotBlank() -> draft.subject.trim().replaceFirstChar { it.titlecase(locale) }
            else -> res.getString(R.string.case_title_free)
        }

    // ---------------------------------------------------------------- Acción de tutela

    /** Nombre corto del derecho, para el chip y el título del caso ("Derecho de petición"). */
    fun rightLabel(right: FundamentalRight): String = res.getString(RightTexts.getValue(right).label)

    /** Subtítulo en DERECHOS VULNERADOS ("Derecho de petición (art. 23 C.P.)"). */
    fun rightTitle(right: FundamentalRight): String = res.getString(RightTexts.getValue(right).title)

    /** Párrafo con la norma que protege el derecho. */
    fun rightBasis(right: FundamentalRight): String = res.getString(RightTexts.getValue(right).basis)

    /** "de petición (art. 23 C.P.), al debido proceso (art. 29 C.P.) y a la salud (art. 49 C.P.)". */
    fun rightsPhrase(draft: PetitionDraft): String =
        join(draft.orderedRights.map { res.getString(RightTexts.getValue(it).phrase) })

    /** Juez o tribunal al que va la tutela; si la persona no lo sabe, va a reparto. */
    fun court(draft: PetitionDraft): String = draft.court.trim().ifEmpty { res.getString(R.string.tutela_court_default) }

    /** Pretensiones: siempre "TUTELAR…" primero y después las órdenes que la persona pide. */
    fun tutelaRequests(draft: PetitionDraft): List<String> =
        listOf(res.getString(R.string.pdf_tutela_protect, rightsPhrase(draft))) + draft.requests

    /**
     * Tutela por una petición de Haki que no respondieron a tiempo: el accionado, los hechos de la
     * petición, la radicación y el silencio de la entidad, la orden de responder y la copia de la
     * petición como prueba. Todo queda editable. [filedMillis]: cuando se generó la petición (la
     * persona corrige la fecha si la radicó otro día).
     */
    fun tutelaFrom(petition: PetitionDraft, number: String, filedMillis: Long): PetitionDraft {
        val entity = addressee(petition)
        val filed = localDate(filedMillis)
        // El relato guiado necesita fecha y lugar (el paso 2 los exige); sin ellos solo quedan los
        // hechos de la radicación, en vez de un hecho a medias como "El , en , …".
        val earlier = when {
            petition.isFree -> petition.facts
            petition.dateUtcMillis != null && petition.place.isNotBlank() -> factList(petition)
            else -> emptyList()
        }
        val facts = earlier + listOf(
            res.getString(R.string.tutela_from_petition_fact_filed, filed, entity, subject(petition)),
            res.getString(R.string.tutela_from_petition_fact_no_answer),
        )
        return PetitionDraft(
            kind = DocumentKind.Tutela,
            rights = setOf(FundamentalRight.Petition),
            entityText = entity,
            privateEntity = petition.isFree && petition.privateEntity,
            customFacts = facts.takeLast(PetitionDraft.MAX_ITEMS),
            customRequests = listOf(res.getString(R.string.tutela_from_petition_request, entity, filed)),
            annexNotes = listOf(res.getString(R.string.tutela_from_petition_evidence, filed, number)),
            name = petition.name,
            phone = petition.phone,
            channel = petition.channel,
            email = petition.email,
            whatsapp = petition.whatsapp,
            address = petition.address,
            idType = petition.idType,
            idNumber = petition.idNumber,
            idCity = petition.idCity,
            onBehalfOf = petition.onBehalfOf,
            sourcePetition = number,
        )
    }

    /** "a, b y c", con el separador del idioma. */
    fun join(items: List<String>): String = when (items.size) {
        0 -> ""
        1 -> items.single()
        else -> items.dropLast(1).joinToString(", ") + res.getString(R.string.list_last_separator) + items.last()
    }

    fun idTypeName(type: IdType): String = res.getString(
        when (type) {
            IdType.CC -> R.string.id_type_cc
            IdType.CE -> R.string.id_type_ce
            IdType.PPT -> R.string.id_type_ppt
            IdType.Passport -> R.string.id_type_passport
        },
    )

    private fun idTypeShort(type: IdType): String = res.getString(
        when (type) {
            IdType.CC -> R.string.id_type_cc_short
            IdType.CE -> R.string.id_type_ce_short
            IdType.PPT -> R.string.id_type_ppt_short
            IdType.Passport -> R.string.id_type_passport_short
        },
    )

    /** "identificado(a) con cédula de ciudadanía No. 1.014.223.842 de Bogotá D.C., actuando en nombre propio". */
    fun identity(draft: PetitionDraft): String {
        val number = draft.idNumber.trim()
        val city = draft.idCity.trim()
        val id = when {
            number.isEmpty() -> res.getString(R.string.pdf_identity_blank)
            city.isEmpty() -> res.getString(R.string.pdf_identity, idTypeName(draft.idType), number)
            else -> res.getString(R.string.pdf_identity_city, idTypeName(draft.idType), number, city)
        }
        val behalf = draft.onBehalfOf.trim()
        val acting = if (behalf.isEmpty()) res.getString(R.string.pdf_acting_self) else res.getString(R.string.pdf_acting_behalf, behalf)
        return "$id, $acting"
    }

    /** Línea de firma: "C.C. No. 1.014.223.842 de Bogotá D.C." o la línea en blanco. */
    fun signatureId(draft: PetitionDraft): String {
        val number = draft.idNumber.trim()
        val city = draft.idCity.trim()
        return when {
            number.isEmpty() -> res.getString(R.string.pdf_signature_id)
            city.isEmpty() -> res.getString(R.string.pdf_signature_id_filled, idTypeShort(draft.idType), number)
            else -> res.getString(R.string.pdf_signature_id_city, idTypeShort(draft.idType), number, city)
        }
    }

    fun channelName(channel: ReplyChannel): String = res.getString(
        when (channel) {
            ReplyChannel.Email -> R.string.channel_email
            ReplyChannel.WhatsApp -> R.string.channel_whatsapp
            ReplyChannel.Address -> R.string.channel_address
        },
    )

    fun contact(draft: PetitionDraft): String = when (draft.channel) {
        ReplyChannel.Email -> draft.email.trim()
        ReplyChannel.WhatsApp -> formatPhone(draft.whatsapp)
        ReplyChannel.Address -> draft.address.trim()
    }

    fun formatPhone(digits: String): String =
        if (digits.length == 10) "${digits.take(3)} ${digits.substring(3, 6)} ${digits.takeLast(4)}" else digits

    private fun longDatePattern(): String =
        android.text.format.DateFormat.getBestDateTimePattern(locale, "dMMMMyyyy")

    private class RightText(val label: Int, val title: Int, val basis: Int, val phrase: Int)

    private companion object {
        val RightTexts = mapOf(
            FundamentalRight.Petition to RightText(R.string.right_petition, R.string.right_petition_title, R.string.right_petition_basis, R.string.right_petition_phrase),
            FundamentalRight.DueProcess to RightText(R.string.right_due_process, R.string.right_due_process_title, R.string.right_due_process_basis, R.string.right_due_process_phrase),
            FundamentalRight.JusticeAccess to RightText(R.string.right_justice, R.string.right_justice_title, R.string.right_justice_basis, R.string.right_justice_phrase),
            FundamentalRight.Equality to RightText(R.string.right_equality, R.string.right_equality_title, R.string.right_equality_basis, R.string.right_equality_phrase),
            FundamentalRight.Work to RightText(R.string.right_work, R.string.right_work_title, R.string.right_work_basis, R.string.right_work_phrase),
            FundamentalRight.MinimumLiving to RightText(R.string.right_minimum, R.string.right_minimum_title, R.string.right_minimum_basis, R.string.right_minimum_phrase),
            FundamentalRight.Health to RightText(R.string.right_health, R.string.right_health_title, R.string.right_health_basis, R.string.right_health_phrase),
            FundamentalRight.SocialSecurity to RightText(R.string.right_social_security, R.string.right_social_security_title, R.string.right_social_security_basis, R.string.right_social_security_phrase),
            FundamentalRight.Children to RightText(R.string.right_children, R.string.right_children_title, R.string.right_children_basis, R.string.right_children_phrase),
            FundamentalRight.HabeasData to RightText(R.string.right_data, R.string.right_data_title, R.string.right_data_basis, R.string.right_data_phrase),
            FundamentalRight.Life to RightText(R.string.right_life, R.string.right_life_title, R.string.right_life_basis, R.string.right_life_phrase),
        )
    }
}
