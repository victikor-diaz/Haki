// Colores de Haki.
package com.haki.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/** Paleta base tomada del Figma de Haki. No usar directamente en pantallas: usar [HakiColors]. */
internal object HakiPalette {
    val Cream = Color(0xFFFFF6F0)
    val White = Color(0xFFFFFFFF)
    val Ink = Color(0xFF2B1A24)
    val InkMuted = Color(0xFF5E4853)
    val Peach = Color(0xFFFCE3D3)
    val Sand = Color(0xFFEBD6C9)
    val Orange = Color(0xFFF28445)

    /** Naranja oscurecido para texto: 4.5:1 o más sobre Cream, Peach y White (decisión de accesibilidad). */
    val OrangeText = Color(0xFFB0480C)
    val Mint = Color(0xFFDDEFEA)
    val Forest = Color(0xFF14574C)
    val Pine = Color(0xFF2F6A59)
    val Butter = Color(0xFFFFF0C9)
    val Ochre = Color(0xFF674814)
    val Blush = Color(0xFFFBE3DF)
    val Brick = Color(0xFF8C2F24)
    val Rust = Color(0xFF9B3A31)
    val Shadow = Color(0xFF2B1A24)
}

/** Colores semánticos de Haki. Cada pantalla y componente toma sus colores de aquí. */
@Immutable
data class HakiColors(
    val background: Color = HakiPalette.Cream,
    val surface: Color = HakiPalette.White,
    val ink: Color = HakiPalette.Ink,
    val inkMuted: Color = HakiPalette.InkMuted,
    val onInk: Color = HakiPalette.White,
    val peach: Color = HakiPalette.Peach,
    val outline: Color = HakiPalette.Sand,
    /** Relleno de acento: logo, barra de progreso, avatar. Nunca para texto. */
    val accent: Color = HakiPalette.Orange,
    /** Acento para texto: enlaces, "PASO X DE 4", etiqueta "HAKI", numeración. */
    val accentText: Color = HakiPalette.OrangeText,
    val successContainer: Color = HakiPalette.Mint,
    val onSuccess: Color = HakiPalette.Forest,
    /** Marca de requisito cumplido (lista de contraseña). */
    val successIcon: Color = HakiPalette.Pine,
    val warningContainer: Color = HakiPalette.Butter,
    val onWarning: Color = HakiPalette.Ochre,
    val errorContainer: Color = HakiPalette.Blush,
    val onError: Color = HakiPalette.Brick,
    /** Borde y mensaje de un campo inválido. */
    val errorField: Color = HakiPalette.Rust,
    /** Borde de un campo con foco: contraste suficiente frente al borde en reposo. */
    val focus: Color = HakiPalette.Ink,
    val shadow: Color = HakiPalette.Shadow.copy(alpha = 0.06f),
    /** Estados deshabilitados: tinta con opacidad, no un color nuevo. */
    val disabledContainer: Color = HakiPalette.Ink.copy(alpha = 0.12f),
    val disabledContent: Color = HakiPalette.Ink.copy(alpha = 0.38f),
    /** Capa al presionar sobre superficies claras y sobre tinta. */
    val pressedOverlay: Color = HakiPalette.Ink.copy(alpha = 0.08f),
    val pressedOverlayOnInk: Color = HakiPalette.White.copy(alpha = 0.12f),
)

internal val LocalHakiColors = staticCompositionLocalOf { HakiColors() }
