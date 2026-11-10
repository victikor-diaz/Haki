package com.haki.data.petition

import androidx.compose.runtime.Immutable
import kotlinx.serialization.Serializable
import java.io.File

/**
 * Documento que se redacta. Los dos comparten borrador, casos, PDF y respuestas:
 * - [Petition]: derecho de petición (art. 23 C.P. y Ley 1755 de 2015) ante una entidad o empresa.
 * - [Tutela]: acción de tutela (art. 86 C.P. y Decreto 2591 de 1991) ante un juez, contra quien
 *   vulnera un derecho fundamental. Puede nacer de una petición sin respuesta ([PetitionDraft.sourcePetition]).
 */
enum class DocumentKind { Petition, Tutela }

/**
 * Derechos fundamentales que la tutela pide proteger. Cada uno agrega su párrafo con la norma en
 * DERECHOS VULNERADOS; el orden del enum es el del documento.
 */
enum class FundamentalRight {
    Petition, DueProcess, JusticeAccess, Equality, Work, MinimumLiving, Health, SocialSecurity, Children, HabeasData, Life,
}

/**
 * Qué pide la persona (paso 1). "No sé" usa la opción recomendada para redactar. [Free] es la
 * petición libre: la persona escribe destinatario, hechos y peticiones (modelo Tax Express).
 */
enum class PetitionGoal {
    Record, ReturnGoods, Explain, NotSure, Free;

    val effective: PetitionGoal get() = if (this == NotSure) Record else this
}

/** Temas de los FUNDAMENTOS JURÍDICOS que se agregan después del derecho de petición. */
enum class LegalTopic { Police, Vendors, Work, Children, Data, Migrants }

/** Documento de identidad del peticionario (opcional: si falta, la línea queda para llenarla a mano). */
enum class IdType { CC, CE, PPT, Passport }

/** Autoridad que intervino (paso 2). Lista provisional. */
enum class Authority { Police, LocalMayor, District, Other }

/** Entidad a la que se dirige la petición. Lista provisional. */
enum class Entity { Government, Police, LocalMayor }

enum class ReplyChannel { Email, WhatsApp, Address }

/**
 * Respuestas de los cuatro pasos. Fecha en milisegundos UTC a medianoche (como la entrega el
 * selector de fecha); hora y minuto opcionales ("Hora aproximada").
 */
@Immutable
@Serializable
data class PetitionDraft(
    val goal: PetitionGoal = PetitionGoal.Record,
    val entity: Entity = Entity.Government,
    val dateUtcMillis: Long? = null,
    val hour: Int? = null,
    val minute: Int? = null,
    val place: String = "",
    val authority: Authority? = null,
    val goods: String = "",
    val noRecord: Boolean = false,
    /** 0 = sin testigos. */
    val witnesses: Int = 0,
    val photos: List<String> = emptyList(),
    val name: String = "",
    val phone: String = "",
    val channel: ReplyChannel = ReplyChannel.Email,
    val email: String = "",
    val whatsapp: String = "",
    val address: String = "",
    val authorized: Boolean = false,
    // Identificación y representación (opcionales, para todas las peticiones).
    val idType: IdType = IdType.CC,
    val idNumber: String = "",
    val idCity: String = "",
    /** "mi hija menor de edad V.M.L.": se agrega "y en representación de …". */
    val onBehalfOf: String = "",
    // Petición libre.
    val entityText: String = "",
    val privateEntity: Boolean = false,
    /** "información sobre cupo de taxi": va en el ASUNTO. */
    val subject: String = "",
    val customFacts: List<String> = listOf(""),
    val customRequests: List<String> = listOf(""),
    val topics: Set<LegalTopic> = emptySet(),
    /** Anexos que la persona adjunta por su cuenta ("Copia del registro civil…"). En la tutela, las pruebas. */
    val annexNotes: List<String> = emptyList(),
    // Acción de tutela. Reusa entityText (accionado), privateEntity, customFacts (hechos),
    // customRequests (órdenes que se piden al juez) y annexNotes (pruebas).
    val kind: DocumentKind = DocumentKind.Petition,
    val rights: Set<FundamentalRight> = emptySet(),
    /** Juez o tribunal; vacío: "Juez de tutela (reparto)", la oficina de reparto lo asigna. */
    val court: String = "",
    /** Dirección o correo de notificaciones del accionado (opcional). */
    val entityContact: String = "",
    /** Medida provisional (art. 7 del Decreto 2591 de 1991); vacía si no se pide. */
    val provisionalMeasure: String = "",
    /** Juramento del art. 37 del Decreto 2591 de 1991: no hay otra tutela por los mismos hechos. */
    val sworn: Boolean = false,
    /** Número de la petición de Haki que no respondieron y de la que nace esta tutela. */
    val sourcePetition: String? = null,
) {
    val isTutela: Boolean get() = kind == DocumentKind.Tutela

    /** Petición libre (la tutela tiene su propio flujo aunque también se escribe a mano). */
    val isFree: Boolean get() = !isTutela && goal == PetitionGoal.Free

    /** Hechos y peticiones escritos (sin renglones vacíos). */
    val facts: List<String> get() = customFacts.map(String::trim).filter(String::isNotEmpty)
    val requests: List<String> get() = customRequests.map(String::trim).filter(String::isNotEmpty)
    val annexes: List<String> get() = annexNotes.map(String::trim).filter(String::isNotEmpty)

    /** Derechos elegidos, en el orden del documento. */
    val orderedRights: List<FundamentalRight> get() = FundamentalRight.entries.filter { it in rights }

    /** Temas de fundamentos: los elegidos en la libre; policía y vendedores en las guiadas. */
    val legalTopics: Set<LegalTopic>
        get() = if (isFree) topics else setOf(LegalTopic.Police, LegalTopic.Vendors)

    companion object {
        const val MAX_WITNESSES = 10
        const val MAX_PHOTOS = 3
        const val MAX_ITEMS = 10
    }
}

@Immutable
data class GeneratedPetition(val number: String, val pdf: File, val draft: PetitionDraft)
