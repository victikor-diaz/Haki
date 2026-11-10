package com.haki.ui.rights

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.haki.R
import com.haki.data.rights.FakeRightsRepository
import com.haki.data.petition.DocumentKind
import com.haki.data.rights.Guide
import com.haki.data.rights.GuideCategory
import com.haki.data.rights.GuideItem
import com.haki.data.rights.GuideSection
import com.haki.data.rights.GuideSummary
import com.haki.data.rights.GuideSymbol
import com.haki.data.rights.SourceLink
import com.haki.data.text
import com.haki.ui.components.HakiButton
import com.haki.ui.components.HakiButtonStyle
import com.haki.ui.components.HakiCard
import com.haki.ui.components.HakiCardShadow
import com.haki.ui.components.HakiCardTone
import com.haki.ui.components.HakiCheckItem
import com.haki.ui.components.HakiLoadingState
import com.haki.ui.components.HakiNavCard
import com.haki.ui.components.HakiNotice
import com.haki.ui.components.HakiNoticeTone
import com.haki.ui.components.HakiNumberedStep
import com.haki.ui.components.HakiTopBar
import com.haki.ui.components.displayCase
import com.haki.ui.theme.HakiTheme

@Composable
fun GuideDestination(
    onBack: () -> Unit,
    onConsultHaki: () -> Unit,
    onPrepare: (DocumentKind) -> Unit,
    viewModel: GuideViewModel = viewModel(factory = GuideViewModel.Factory),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    GuideScreen(state = state, onBack = onBack, onConsultHaki = onConsultHaki, onPrepare = onPrepare)
}

/** 09 · Guía de derecho. Pantalla completa (sin barra inferior), con scroll. */
@Composable
fun GuideScreen(
    state: GuideUiState,
    onBack: () -> Unit,
    onConsultHaki: () -> Unit,
    modifier: Modifier = Modifier,
    onPrepare: (DocumentKind) -> Unit = {},
) {
    val spacing = HakiTheme.spacing
    Column(
        modifier
            .fillMaxSize()
            .background(HakiTheme.colors.background),
    ) {
        when (state) {
            GuideUiState.Loading -> {
                HakiTopBar(title = "", onBack = onBack)
                HakiLoadingState()
            }
            GuideUiState.NotFound -> {
                HakiTopBar(title = "", onBack = onBack)
                HakiNotice(
                    title = stringResource(R.string.guide_not_found_title),
                    body = stringResource(R.string.guide_not_found_body),
                    modifier = Modifier.padding(horizontal = spacing.screenHorizontal),
                    tone = HakiNoticeTone.Error,
                )
            }
            is GuideUiState.Content -> GuideContent(state.guide, onBack, onConsultHaki, onPrepare)
        }
    }
}

@Composable
private fun GuideContent(guide: Guide, onBack: () -> Unit, onConsultHaki: () -> Unit, onPrepare: (DocumentKind) -> Unit) {
    // Las guías de petición y de tutela llevan directo a redactar el documento.
    val prepare = when (guide.summary.id) {
        FakeRightsRepository.PETITION -> DocumentKind.Petition to R.string.guide_prepare_petition
        FakeRightsRepository.TUTELA -> DocumentKind.Tutela to R.string.guide_prepare_tutela
        else -> null
    }
    val spacing = HakiTheme.spacing
    val colors = HakiTheme.colors
    HakiTopBar(
        title = guide.summary.title.resolve(),
        subtitle = pluralStringResource(R.plurals.guide_read_time, guide.readMinutes, guide.readMinutes),
        onBack = onBack,
    )
    val navBar = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    LazyColumn(
        contentPadding = PaddingValues(
            start = spacing.screenHorizontal,
            end = spacing.screenHorizontal,
            top = spacing.s6,
            bottom = spacing.s24 + navBar,
        ),
        verticalArrangement = Arrangement.spacedBy(spacing.guideSectionGap),
    ) {
        item(key = "key", contentType = "key") {
            HakiCard(tone = HakiCardTone.Peach, large = true, shadow = HakiCardShadow.Soft) {
                Text(guide.keyPoint.resolve(), style = HakiTheme.typography.leadStrong, color = colors.ink)
            }
        }
        items(guide.sections, key = { it.title.hashCode() }, contentType = { it::class }) { section ->
            GuideSectionCard(section)
        }
        prepare?.let { (kind, label) ->
            item(key = "prepare", contentType = "action") {
                HakiButton(
                    text = stringResource(label),
                    onClick = { onPrepare(kind) },
                    icon = if (kind == DocumentKind.Tutela) R.drawable.ic_shield_check else R.drawable.ic_file_plus,
                )
            }
        }
        item(key = "consult", contentType = "action") {
            HakiButton(
                text = stringResource(R.string.guide_consult_haki),
                onClick = onConsultHaki,
                style = if (prepare != null) HakiButtonStyle.Secondary else HakiButtonStyle.Primary,
                icon = R.drawable.ic_message_circle,
            )
        }
    }
}

/** Tarjeta blanca de sección: título 24 y el contenido según el tipo de bloque. */
@Composable
private fun GuideSectionCard(section: GuideSection) {
    val colors = HakiTheme.colors
    HakiCard(gap = HakiTheme.spacing.blockGap) {
        Text(
            text = section.title.resolve().displayCase(),
            modifier = Modifier.semantics { heading() },
            style = HakiTheme.typography.section,
            color = colors.ink,
        )
        when (section) {
            is GuideSection.Checklist -> section.items.forEach { GuideCheck(it) }
            is GuideSection.Steps -> section.steps.forEachIndexed { index, step ->
                HakiNumberedStep(number = index + 1, text = step.resolve())
            }
            is GuideSection.LegalBasis -> HakiNotice(
                title = section.noticeTitle.resolve(),
                body = section.noticeBody.resolve(),
                announce = false,
            )
            is GuideSection.Sources -> {
                Text(stringResource(R.string.guide_sources_intro), style = HakiTheme.typography.description, color = colors.inkMuted)
                section.links.forEach { SourceRow(it) }
                Text(stringResource(R.string.guide_sources_checked), style = HakiTheme.typography.caption, color = colors.inkMuted)
            }
            is GuideSection.Help -> {
                Text(section.intro.resolve(), style = HakiTheme.typography.bubble, color = colors.ink)
                section.items.forEach { GuideCheck(it) }
                LegalAidMapButton()
            }
        }
    }
}

/**
 * Abre la búsqueda "consultorio jurídico gratuito" en Google Maps (app o navegador), que ordena los
 * resultados por cercanía con la ubicación del teléfono. No pide permisos de ubicación a Haki ni
 * necesita una clave de Maps, y la lista se mantiene al día sola.
 */
@Composable
private fun LegalAidMapButton() {
    val open = rememberOpenLink()
    val url = stringResource(R.string.guide_help_map_url)
    HakiButton(
        text = stringResource(R.string.guide_help_map),
        onClick = { open(url) },
        style = HakiButtonStyle.Secondary,
        icon = R.drawable.ic_map_pin,
    )
}

/** Norma citada: nombre, artículos y enlace al texto oficial. */
@Composable
private fun SourceRow(link: SourceLink) {
    val open = rememberOpenLink()
    val name = stringResource(link.law.label())
    HakiNavCard(
        icon = R.drawable.ic_book_open,
        title = name,
        description = link.articles,
        onClick = { open(link.law.url) },
    )
}

/** Ítem con check: es una lista de lectura, no una opción; TalkBack no anuncia "seleccionado". */
@Composable
private fun GuideCheck(item: GuideItem) {
    HakiCheckItem(
        title = item.title.resolve(),
        description = item.description.resolve(),
        checked = true,
        announceState = false,
    )
}

private val PreviewGuide = Guide(
    summary = GuideSummary(
        "decomiso", GuideSymbol.Package, text(R.string.guide_seizure_title), text(R.string.guide_seizure_summary),
        setOf(GuideCategory.Police),
    ),
    readMinutes = 6,
    keyPoint = text(R.string.guide_seizure_key),
    sections = listOf(
        GuideSection.Checklist(
            text(R.string.guide_section_deliver),
            listOf(
                GuideItem(text(R.string.guide_seizure_item1_title), text(R.string.guide_seizure_item1_body)),
                GuideItem(text(R.string.guide_seizure_item2_title), text(R.string.guide_seizure_item2_body)),
            ),
        ),
        GuideSection.Steps(
            text(R.string.guide_section_steps),
            listOf(text(R.string.guide_seizure_step1), text(R.string.guide_seizure_step2), text(R.string.guide_seizure_step3)),
        ),
        GuideSection.LegalBasis(text(R.string.guide_section_legal), text(R.string.guide_legal_notice_title), text(R.string.guide_seizure_legal)),
        GuideSection.Help(
            text(R.string.guide_section_help),
            text(R.string.guide_help_intro),
            listOf(
                GuideItem(text(R.string.guide_help_lawyer_title), text(R.string.guide_help_lawyer_body)),
                GuideItem(text(R.string.guide_help_office_title), text(R.string.guide_help_office_body)),
            ),
        ),
    ),
)

@Preview(name = "09 Guía", widthDp = 390, heightDp = 1205)
@Composable
internal fun GuideScreenPreview() = HakiTheme {
    GuideScreen(GuideUiState.Content(PreviewGuide), onBack = {}, onConsultHaki = {})
}

@Preview(name = "09 Guía · no encontrada", widthDp = 390, heightDp = 400)
@Composable
internal fun GuideScreenNotFoundPreview() = HakiTheme {
    GuideScreen(GuideUiState.NotFound, onBack = {}, onConsultHaki = {})
}
