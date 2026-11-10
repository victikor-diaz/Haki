package com.haki.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.intl.Locale
import androidx.compose.ui.text.toUpperCase
import com.haki.data.appLocale
import com.haki.ui.theme.HakiTheme

/**
 * Clic con el feedback de Haki: escala mínima al presionar y onda recortada a [shape].
 * Va ANTES de background/border en la cadena, para que fondo y borde también se escalen
 * y la onda se dibuje encima de ellos. La escala se lee en la fase de dibujo, sin recomponer.
 */
@Composable
internal fun Modifier.hakiClickable(
    onClick: () -> Unit,
    shape: Shape,
    enabled: Boolean = true,
    role: Role? = Role.Button,
    onClickLabel: String? = null,
    rippleColor: Color = HakiTheme.colors.ink,
    scaleOnPress: Boolean = true,
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() },
): Modifier {
    val motion = HakiTheme.motion
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && scaleOnPress && enabled) motion.pressedScale else 1f,
        animationSpec = tween(motion.fastMillis),
        label = "pressScale",
    )
    return this
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
        .clip(shape)
        .clickable(
            interactionSource = interactionSource,
            indication = ripple(color = rippleColor),
            enabled = enabled,
            role = role,
            onClickLabel = onClickLabel,
            onClick = onClick,
        )
}

/** Los títulos en Big Shoulders van en mayúsculas, según el idioma activo (no según el sistema). */
internal fun String.displayCase(): String = toUpperCase(Locale.current)

/** Idioma de los textos de la app (ver `R.string.app_locale`); cambia con la configuración. */
@Composable
fun appLocale(): java.util.Locale {
    val context = LocalContext.current
    return remember(LocalConfiguration.current) { context.appLocale() }
}
