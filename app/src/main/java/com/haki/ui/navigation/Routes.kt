package com.haki.ui.navigation

import com.haki.data.petition.DocumentKind
import kotlinx.serialization.Serializable

// Destinos con tipos seguros (Navigation Compose + kotlinx.serialization).

@Serializable
data object WelcomeRoute

@Serializable
data object SignInRoute

@Serializable
data object SignUpRoute

/** [email]: el que la persona ya había escrito en Acceso (puede ir vacío). */
@Serializable
data class RecoverRoute(val email: String = "")

/** Contenedor principal con barra inferior; dentro viven las cuatro pestañas. */
@Serializable
data object MainRoute

/** Guía de un derecho. Se abre encima de la barra inferior, como en el Figma. */
@Serializable
data class GuideRoute(val guideId: String)

/**
 * Nueva petición o tutela, pasos 1 a 4 (una sola pantalla con el paso en su estado).
 * [resumeNumber]: borrador de Mis casos que se retoma (trae su propio [kind]).
 * [fromCase]: petición de Haki sin respuesta con la que se precarga una tutela.
 */
@Serializable
data class PetitionRoute(
    val resumeNumber: String? = null,
    val kind: DocumentKind = DocumentKind.Petition,
    val fromCase: String? = null,
)

/** Documento listo; reemplaza al flujo de petición en la pila. */
@Serializable
data object DocumentReadyRoute

/** Perfil y ajustes. */
@Serializable
data object ProfileRoute

/**
 * Agregar la respuesta de la entidad. Sin [caseNumber] es una respuesta a una petición hecha por
 * fuera de Haki: al analizarla se crea su caso.
 */
@Serializable
data class AddResponseRoute(val caseNumber: String? = null)

/** Detalle de un caso de Mis casos: documento, respuesta y borrar. */
@Serializable
data class CaseRoute(val caseNumber: String)

/** Respuesta explicada de un caso. */
@Serializable
data class ResponseExplainedRoute(val caseNumber: String)

// Pestañas de la barra inferior.

@Serializable
data object HomeTab

@Serializable
data object RightsTab

@Serializable
data object ChatTab

@Serializable
data object CasesTab
