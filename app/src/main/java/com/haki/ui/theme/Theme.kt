package com.haki.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density

/**
 * Tamaño de texto elegido en Perfil y ajustes. Se multiplica por el tamaño de letra del sistema,
 * así ambos ajustes se respetan. El diseño solo muestra "Mediano" (valor por defecto).
 */
enum class HakiTextSize(val scale: Float) {
    Small(0.9f),
    Medium(1f),
    Large(1.15f),
    ExtraLarge(1.3f),
}

/**
 * Tema de Haki. Solo existe versión clara: el diseño no define modo oscuro.
 *
 * Los componentes leen los tokens con `HakiTheme.colors`, `HakiTheme.typography`, etc.
 * MaterialTheme se configura con los mismos valores para que los componentes de Material 3
 * que se reutilicen (ripple, selección de texto, diálogos) hereden la identidad de Haki.
 */
@Composable
fun HakiTheme(
    textSize: HakiTextSize = HakiTextSize.Medium,
    content: @Composable () -> Unit,
) {
    val colors = remember { HakiColors() }
    val typography = remember { HakiTypography() }
    val radii = remember { HakiRadii() }
    val shapes = remember(radii) { HakiShapes.from(radii) }
    val systemDensity = LocalDensity.current
    val density = remember(systemDensity, textSize) {
        Density(
            density = systemDensity.density,
            fontScale = systemDensity.fontScale * textSize.scale,
        )
    }

    CompositionLocalProvider(
        LocalDensity provides density,
        LocalHakiColors provides colors,
        LocalHakiTypography provides typography,
        LocalHakiSpacing provides HakiSpacing(),
        LocalHakiRadii provides radii,
        LocalHakiShapes provides shapes,
        LocalHakiSizes provides HakiSizes(),
        LocalHakiElevation provides HakiElevation(),
        LocalHakiMotion provides HakiMotion(),
    ) {
        MaterialTheme(
            colorScheme = remember(colors) { colors.toMaterialColorScheme() },
            typography = remember(typography) { typography.toMaterialTypography() },
            content = content,
        )
    }
}

/** Acceso a los tokens desde cualquier composable. */
object HakiTheme {
    val colors: HakiColors
        @Composable @ReadOnlyComposable get() = LocalHakiColors.current
    val typography: HakiTypography
        @Composable @ReadOnlyComposable get() = LocalHakiTypography.current
    val spacing: HakiSpacing
        @Composable @ReadOnlyComposable get() = LocalHakiSpacing.current
    val radii: HakiRadii
        @Composable @ReadOnlyComposable get() = LocalHakiRadii.current
    val shapes: HakiShapes
        @Composable @ReadOnlyComposable get() = LocalHakiShapes.current
    val sizes: HakiSizes
        @Composable @ReadOnlyComposable get() = LocalHakiSizes.current
    val elevation: HakiElevation
        @Composable @ReadOnlyComposable get() = LocalHakiElevation.current
    val motion: HakiMotion
        @Composable @ReadOnlyComposable get() = LocalHakiMotion.current
}

private fun HakiColors.toMaterialColorScheme(): ColorScheme = lightColorScheme(
    primary = ink,
    onPrimary = onInk,
    primaryContainer = peach,
    onPrimaryContainer = ink,
    secondary = accentText,
    onSecondary = onInk,
    secondaryContainer = peach,
    onSecondaryContainer = ink,
    tertiary = onSuccess,
    onTertiary = onInk,
    tertiaryContainer = successContainer,
    onTertiaryContainer = onSuccess,
    background = background,
    onBackground = ink,
    surface = surface,
    onSurface = ink,
    surfaceVariant = background,
    onSurfaceVariant = inkMuted,
    surfaceContainerLowest = surface,
    surfaceContainerLow = surface,
    surfaceContainer = surface,
    surfaceContainerHigh = surface,
    surfaceContainerHighest = surface,
    outline = outline,
    outlineVariant = outline,
    error = errorField,
    onError = onInk,
    errorContainer = errorContainer,
    onErrorContainer = onError,
    scrim = ink.copy(alpha = 0.32f),
)

private fun HakiTypography.toMaterialTypography() = Typography(
    displayLarge = displayHero,
    displayMedium = titleScreen,
    displaySmall = stepQuestion,
    headlineLarge = titleScreenWithSubtitle,
    headlineMedium = titleLong,
    headlineSmall = section,
    titleLarge = cardHeading,
    titleMedium = cardTitle,
    titleSmall = option,
    bodyLarge = body,
    bodyMedium = description,
    bodySmall = helper,
    labelLarge = button,
    labelMedium = label,
    labelSmall = overline,
)
