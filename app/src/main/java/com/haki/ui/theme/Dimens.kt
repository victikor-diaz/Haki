// Espacios, radios, formas, tamaños, sombras y tiempos del diseño.
package com.haki.ui.theme

import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Escala de espaciado del Figma (dp) más alias semánticos de uso frecuente. */
@Immutable
data class HakiSpacing(
    val s2: Dp = 2.dp,
    val s4: Dp = 4.dp,
    val s6: Dp = 6.dp,
    val s7: Dp = 7.dp,
    val s8: Dp = 8.dp,
    val s9: Dp = 9.dp,
    val s10: Dp = 10.dp,
    val s12: Dp = 12.dp,
    val s14: Dp = 14.dp,
    val s16: Dp = 16.dp,
    val s18: Dp = 18.dp,
    val s20: Dp = 20.dp,
    val s24: Dp = 24.dp,
) {
    /** Margen lateral de todas las pantallas. */
    val screenHorizontal: Dp get() = s20

    /** Separación habitual entre bloques de contenido. */
    val blockGap: Dp get() = s12

    /** Relleno de tarjeta estándar y de tarjeta destacada. */
    val cardPadding: Dp get() = s14
    val cardPaddingLarge: Dp get() = s18

    /** Relleno de los avisos. */
    val noticePadding: Dp get() = s12

    /** Entre etiqueta y entrada de un campo. */
    val fieldLabelGap: Dp get() = s6

    /** Relleno de los chips (14 horizontal, 9 vertical). */
    val chipHorizontal: Dp get() = s14
    val chipVertical: Dp get() = s9

    /** Entre el logo, el saludo y el botón de perfil del encabezado de Inicio. */
    val homeHeaderGap: Dp get() = 19.dp

    /** Separación entre las secciones de una guía. */
    val guideSectionGap: Dp get() = s16

    /** Relleno horizontal de botones de 56 dp. */
    val buttonHorizontal: Dp get() = s18
}

/** Radios de esquina del Figma. */
@Immutable
data class HakiRadii(
    /** Casilla de selección. */
    val checkbox: Dp = 7.dp,
    /** Mini-acción ("Hablar con Haki", "Usar cámara"). */
    val small: Dp = 12.dp,
    /** Campo, aviso, botón de ícono, contenedor de ícono, pestaña de la barra inferior. */
    val medium: Dp = 14.dp,
    /** Botón, selector segmentado, ítem de ajuste. */
    val large: Dp = 16.dp,
    /** Tarjeta estándar, burbuja de chat, compositor. */
    val card: Dp = 18.dp,
    /** Chip (píldora). */
    val pill: Dp = 22.dp,
    /** Tarjeta destacada. */
    val cardLarge: Dp = 24.dp,
    /** Esquina "cola" de la burbuja enviada. */
    val bubbleTail: Dp = 5.dp,
)

/** Formas listas para usar, derivadas de [HakiRadii]. */
@Immutable
data class HakiShapes(
    val checkbox: Shape,
    val small: Shape,
    val medium: Shape,
    val large: Shape,
    val card: Shape,
    val pill: Shape,
    val cardLarge: Shape,
    val bubbleSent: Shape,
    val full: Shape = CircleShape,
) {
    companion object {
        fun from(r: HakiRadii) = HakiShapes(
            checkbox = RoundedCornerShape(r.checkbox),
            small = RoundedCornerShape(r.small),
            medium = RoundedCornerShape(r.medium),
            large = RoundedCornerShape(r.large),
            card = RoundedCornerShape(r.card),
            pill = RoundedCornerShape(r.pill),
            cardLarge = RoundedCornerShape(r.cardLarge),
            bubbleSent = RoundedCornerShape(
                topStart = r.card,
                topEnd = r.card,
                bottomEnd = r.bubbleTail,
                bottomStart = r.card,
            ),
        )
    }
}

/** Tamaños de componentes del Figma, más el mínimo táctil de accesibilidad. */
@Immutable
data class HakiSizes(
    /** Área táctil mínima. Los elementos más pequeños en el diseño (chips 40, botón de ícono 44) la amplían sin cambiar su aspecto. */
    val minTouchTarget: Dp = 48.dp,
    val buttonHeight: Dp = 56.dp,
    val fieldMinHeight: Dp = 50.dp,
    val fieldMultilineMinHeight: Dp = 80.dp,
    val chipMinHeight: Dp = 40.dp,
    val iconButton: Dp = 44.dp,
    val composerMinHeight: Dp = 56.dp,
    val otpBoxHeight: Dp = 52.dp,
    val symbolBox: Dp = 42.dp,
    val checkbox: Dp = 24.dp,
    val avatarChat: Dp = 40.dp,
    val avatarChatCompact: Dp = 34.dp,
    val avatarProfile: Dp = 48.dp,
    /** Insignia de cámara sobre la foto de perfil. */
    val avatarBadge: Dp = 20.dp,
    val avatarBadgeIcon: Dp = 12.dp,
    /** Foto grande del encabezado de Perfil, con anillo blanco e insignia de cámara. */
    val avatarHero: Dp = 112.dp,
    val avatarHeroRing: Dp = 4.dp,
    val avatarHeroBadge: Dp = 36.dp,
    val avatarHeroBadgeIcon: Dp = 18.dp,
    /** Ícono redondo de cada opción del panel de foto. */
    val sheetOptionIcon: Dp = 40.dp,
    val sentBubbleMaxWidth: Dp = 292.dp,
    val progressHeight: Dp = 5.dp,
    val bottomBarItemWidth: Dp = 78.dp,
    val bottomBarItemHeight: Dp = 56.dp,
    val divider: Dp = 1.dp,
    val border: Dp = 1.dp,
    val checkboxBorder: Dp = 2.dp,
    /** Borde de un campo con foco o inválido: más grueso para que el cambio no dependa solo del color. */
    val fieldFocusBorder: Dp = 2.dp,
    val progressIndicator: Dp = 20.dp,
    val progressStroke: Dp = 2.dp,
    // Íconos
    val iconCheck: Dp = 15.dp,
    val iconRequirement: Dp = 17.dp,
    val iconSmall: Dp = 18.dp,
    val iconField: Dp = 20.dp,
    val iconButtonGlyph: Dp = 21.dp,
    val iconNav: Dp = 22.dp,
    val iconLarge: Dp = 24.dp,
    /** Círculo verde con check de "Tu petición está lista". */
    val successBadge: Dp = 48.dp,
    /** Círculo blanco con doble check de la tarjeta de éxito. */
    val successMark: Dp = 44.dp,
    /** Selector segmentado (Teléfono / Correo): 48 de alto, cada opción 40 dentro de un relleno de 4. */
    val segmentedHeight: Dp = 48.dp,
    // Logo. El Figma lo dibuja con un ancho distinto en cada pantalla, dentro de un área de alto fijo.
    /** Proporción del logo (ancho / alto) del archivo original de 1707 × 803. */
    val logoAspectRatio: Float = 1707f / 803f,
    val logoAreaWelcome: Dp = 143.dp,
    val logoWelcome: Dp = 165.dp,
    val logoAreaSignIn: Dp = 104.dp,
    val logoSignIn: Dp = 182.dp,
    /** Área del logo en Crear cuenta, Recuperar acceso, Código y Nueva contraseña. */
    val logoArea: Dp = 115.dp,
    val logoSignUp: Dp = 192.dp,
    val logoRecover: Dp = 204.dp,
    /** Encabezado de Inicio: 72 de alto, logo de 82 dentro de un área de 86 × 43. */
    val homeHeaderHeight: Dp = 72.dp,
    val logoHomeArea: Dp = 86.dp,
    val logoHomeAreaHeight: Dp = 43.dp,
    val logoHome: Dp = 82.dp,
)

/** Sombra suave de las tarjetas destacadas: y = 6, desenfoque 9 (18 en la tarjeta de éxito), tinta al 6 %. */
@Immutable
data class HakiElevation(
    val cardShadowOffsetY: Dp = 6.dp,
    val cardShadowBlur: Dp = 9.dp,
    val cardShadowBlurLarge: Dp = 18.dp,
)

/** Duraciones de movimiento: cortas y sutiles. */
@Immutable
data class HakiMotion(
    val fastMillis: Int = 120,
    val mediumMillis: Int = 220,
    /** Escala al presionar botones y tarjetas. */
    val pressedScale: Float = 0.98f,
)

internal val LocalHakiSpacing = staticCompositionLocalOf { HakiSpacing() }
internal val LocalHakiRadii = staticCompositionLocalOf { HakiRadii() }
internal val LocalHakiShapes = staticCompositionLocalOf { HakiShapes.from(HakiRadii()) }
internal val LocalHakiSizes = staticCompositionLocalOf { HakiSizes() }
internal val LocalHakiElevation = staticCompositionLocalOf { HakiElevation() }
internal val LocalHakiMotion = staticCompositionLocalOf { HakiMotion() }
