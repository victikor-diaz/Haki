package com.haki.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.haki.R

/** Títulos. En el diseño siempre van en mayúsculas; Compose no transforma el texto, lo hace el componente de título. */
val BigShouldersDisplay = FontFamily(
    Font(R.font.big_shoulders_display_extrabold, FontWeight.ExtraBold),
)

/** Texto de lectura. */
val AtkinsonHyperlegible = FontFamily(
    Font(R.font.atkinson_hyperlegible_regular, FontWeight.Normal),
    Font(R.font.atkinson_hyperlegible_bold, FontWeight.Bold),
)

private val BaseStyle = TextStyle(
    platformStyle = PlatformTextStyle(includeFontPadding = false),
    lineHeightStyle = LineHeightStyle(
        alignment = LineHeightStyle.Alignment.Center,
        trim = LineHeightStyle.Trim.None,
    ),
)

/** Interlineado relativo al tamaño (em), para que escale bien con el tamaño de texto del usuario. */
private fun display(size: Int, lineHeight: TextUnit = TextUnit.Unspecified) = BaseStyle.copy(
    fontFamily = BigShouldersDisplay,
    fontWeight = FontWeight.ExtraBold,
    fontSize = size.sp,
    lineHeight = lineHeight,
)

private fun text(size: Int, bold: Boolean = false, lineHeight: TextUnit = TextUnit.Unspecified) = BaseStyle.copy(
    fontFamily = AtkinsonHyperlegible,
    fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal,
    fontSize = size.sp,
    lineHeight = lineHeight,
)

/**
 * Escala tipográfica de Haki, extraída del Figma.
 * `Unspecified` en interlineado equivale al "normal" del diseño (métricas propias de la fuente).
 */
@Immutable
data class HakiTypography(
    // Big Shoulders Display ExtraBold, mayúsculas
    /** 46 / 0.92 — titular de Bienvenida. */
    val displayHero: TextStyle = display(46, 0.92.em),
    /** 34 / 0.95 — título de pantalla sin subtítulo. */
    val titleScreen: TextStyle = display(34, 0.95.em),
    /** 31 / 0.95 — título de pantalla con subtítulo y tarjeta destacada ("¿Te pasó algo?"). */
    val titleScreenWithSubtitle: TextStyle = display(31, 0.95.em),
    /** 33 / 0.98 — pregunta de cada paso de la petición. */
    val stepQuestion: TextStyle = display(33, 0.98.em),
    /** 27 / 0.95 — títulos largos ("Crea una contraseña nueva", "Tu petición está lista"). */
    val titleLong: TextStyle = display(27, 0.95.em),
    /** 24 — títulos de sección. */
    val section: TextStyle = display(24),
    /** 22 — título dentro de tarjeta ("Qué puedes hacer", "En resumen", "Vista previa"; 21–23 en Figma). */
    val cardHeading: TextStyle = display(22),

    // Atkinson Hyperlegible
    /** 18 / 1.35 — texto introductorio. */
    val lead: TextStyle = text(18, lineHeight = 1.35.em),
    /** 18 Bold / 1.25 — saludo, título de caso, frase clave de una guía. */
    val leadStrong: TextStyle = text(18, bold = true, lineHeight = 1.25.em),
    /** 16 Bold — título de una confirmación ("Tu contraseña fue actualizada"). */
    val confirmationTitle: TextStyle = text(16, bold = true),
    /** 17 Bold — título de tarjeta de navegación. */
    val cardTitle: TextStyle = text(17, bold = true),
    /** 16 / 1.35 — cuerpo, valor de campo, placeholder. */
    val body: TextStyle = text(16, lineHeight = 1.35.em),
    /** 16 Bold — etiqueta de botón. */
    val button: TextStyle = text(16, bold = true),
    /** 15 / 1.35 — burbuja de chat, párrafos dentro de tarjetas. */
    val bubble: TextStyle = text(15, lineHeight = 1.35.em),
    /** 15 Bold — título de opción con casilla. */
    val option: TextStyle = text(15, bold = true),
    /** 14 — subtítulo de barra superior. */
    val subtitle: TextStyle = text(14),
    /** 14 / 1.35 — descripción de tarjeta. */
    val description: TextStyle = text(14, lineHeight = 1.35.em),
    /** 14 Bold — chips, enlaces, título de aviso, mini-acciones. */
    val label: TextStyle = text(14, bold = true),
    /** 13 / 1.3 — cuerpo de aviso, descripción de opción, ayuda. */
    val helper: TextStyle = text(13, lineHeight = 1.3.em),
    /** 13 / 1.35 — notas al pie bajo el botón principal (privacidad, aviso legal). */
    val footnote: TextStyle = text(13, lineHeight = 1.35.em),
    /** 13 Bold — etiqueta de campo. */
    val fieldLabel: TextStyle = text(13, bold = true),
    /** 12 / 1.35 — nota bajo un texto redactado ("Redactado en primera persona…"). */
    val caption: TextStyle = text(12, lineHeight = 1.35.em),
    /** 12 — etiqueta de la barra inferior (regular inactiva, bold activa). */
    val navLabel: TextStyle = text(12),
    val navLabelSelected: TextStyle = text(12, bold = true),
    /** Con texto muy grande, la etiqueta de la barra inferior puede reducirse hasta 1.3× su tamaño base. */
    val navLabelMinScale: Float = 1.3f,
    /** 12 Bold — "PASO X DE 4", "HAKI". */
    val overline: TextStyle = text(12, bold = true),
    /** 28 — glifo decorativo de la tarjeta de carga ("▧"). */
    val glyph: TextStyle = text(28),
    /** 22 Bold — dígito del código de verificación. */
    val otpDigit: TextStyle = text(22, bold = true),
)

internal val LocalHakiTypography = staticCompositionLocalOf { HakiTypography() }
