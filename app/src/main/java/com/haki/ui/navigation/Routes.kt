// Rutas de navegación y sus argumentos.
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

/** Petición o tutela, pasos 1 a 4: retoma [resumeNumber] o precarga una tutela con [fromCase]. */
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

/** Agregar una respuesta; sin [caseNumber] es de una petición hecha por fuera de Haki. */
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
