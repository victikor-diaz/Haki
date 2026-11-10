package com.haki.ui.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp

// Catálogo de tokens solo para desarrollo (no se usa en la app). Los nombres mostrados son
// identificadores técnicos, no textos de interfaz, por eso no van en strings.xml.

@Preview(name = "Colores", widthDp = 390, heightDp = 640)
@Composable
internal fun ColorsPreview() = HakiTheme {
    val c = HakiTheme.colors
    Catalog {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Swatch("background", c.background, c.ink)
            Swatch("surface", c.surface, c.ink)
            Swatch("ink", c.ink, c.onInk)
            Swatch("inkMuted", c.inkMuted, c.onInk)
            Swatch("peach", c.peach, c.ink)
            Swatch("outline", c.outline, c.ink)
            Swatch("accent", c.accent, c.ink)
            Swatch("accentText", c.background, c.accentText)
            Swatch("success", c.successContainer, c.onSuccess)
            Swatch("warning", c.warningContainer, c.onWarning)
            Swatch("error", c.errorContainer, c.onError)
            Swatch("errorField", c.surface, c.errorField)
        }
    }
}

@Preview(name = "Tipografía", widthDp = 390, heightDp = 1100)
@Composable
internal fun TypographyPreview() = HakiTheme {
    val t = HakiTheme.typography
    Catalog {
        Sample("DISPLAYHERO 46", t.displayHero)
        Sample("TITLESCREEN 34", t.titleScreen)
        Sample("STEPQUESTION 33", t.stepQuestion)
        Sample("TITLESCREENWITHSUBTITLE 31", t.titleScreenWithSubtitle)
        Sample("TITLELONG 27 · ÑÁÉÍÓÚ", t.titleLong)
        Sample("SECTION 24", t.section)
        Sample("CARDHEADING 22", t.cardHeading)
        Sample("lead 18", t.lead)
        Sample("leadStrong 18", t.leadStrong)
        Sample("cardTitle 17", t.cardTitle)
        Sample("body 16 · ñ á é í ó ú ¿¡", t.body)
        Sample("button 16", t.button)
        Sample("bubble 15", t.bubble)
        Sample("option 15", t.option)
        Sample("subtitle 14", t.subtitle)
        Sample("description 14", t.description)
        Sample("label 14", t.label, HakiTheme.colors.accentText)
        Sample("helper 13", t.helper, HakiTheme.colors.inkMuted)
        Sample("fieldLabel 13", t.fieldLabel)
        Sample("navLabel 12", t.navLabel)
        Sample("OVERLINE 12", t.overline, HakiTheme.colors.accentText)
        Sample("otpDigit 22", t.otpDigit)
    }
}

@Preview(name = "Tipografía al 200 %", widthDp = 390, heightDp = 900, fontScale = 2f)
@Composable
internal fun TypographyLargePreview() = HakiTheme {
    val t = HakiTheme.typography
    Catalog {
        Sample("TITLESCREENWITHSUBTITLE", t.titleScreenWithSubtitle)
        Sample("SECTION", t.section)
        Sample("body: Orientación legal clara para quienes trabajan en el centro.", t.body)
        Sample("helper: Puedes cambiarlo cuando quieras.", t.helper)
    }
}

@Preview(name = "Radios y sombra", widthDp = 390, heightDp = 420)
@Composable
internal fun ShapesPreview() = HakiTheme {
    val s = HakiTheme.shapes
    Catalog {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            ShapeBox("7", s.checkbox)
            ShapeBox("12", s.small)
            ShapeBox("14", s.medium)
            ShapeBox("16", s.large)
            ShapeBox("18", s.card)
            ShapeBox("22", s.pill)
            ShapeBox("24", s.cardLarge)
            ShapeBox("tail", s.bubbleSent)
        }
        Box(
            Modifier
                .padding(top = 8.dp)
                .hakiCardShadow(s.cardLarge)
                .background(HakiTheme.colors.peach, s.cardLarge)
                .size(width = 350.dp, height = 96.dp),
        )
    }
}

@Composable
private fun Catalog(content: @Composable () -> Unit) {
    Column(
        Modifier
            .background(HakiTheme.colors.background)
            .verticalScroll(rememberScrollState())
            .padding(HakiTheme.spacing.screenHorizontal),
        verticalArrangement = Arrangement.spacedBy(HakiTheme.spacing.blockGap),
    ) { content() }
}

@Composable
private fun Swatch(name: String, fill: Color, text: Color) {
    Box(
        Modifier
            .width(110.dp)
            .background(fill, HakiTheme.shapes.medium)
            .border(1.dp, HakiTheme.colors.outline, HakiTheme.shapes.medium)
            .padding(12.dp),
    ) { Text(name, style = HakiTheme.typography.label, color = text) }
}

@Composable
private fun Sample(text: String, style: TextStyle, color: Color = HakiTheme.colors.ink) {
    Text(text, style = style, color = color)
}

@Composable
private fun ShapeBox(name: String, shape: Shape) {
    Box(
        Modifier
            .size(72.dp)
            .background(HakiTheme.colors.surface, shape)
            .border(1.dp, HakiTheme.colors.outline, shape)
            .padding(8.dp),
    ) { Text(name, style = HakiTheme.typography.label, color = HakiTheme.colors.ink) }
}
