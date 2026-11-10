package com.haki.ui.rights

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.haki.R
import com.haki.data.rights.GuideCategory
import com.haki.data.rights.GuideSummary
import com.haki.data.rights.GuideSymbol
import com.haki.data.text
import com.haki.ui.components.HakiChipGroup
import com.haki.ui.components.HakiEmptyState
import com.haki.ui.components.HakiErrorState
import com.haki.ui.components.HakiFilterChip
import com.haki.ui.components.HakiLoadingState
import com.haki.ui.components.HakiNavCard
import com.haki.ui.components.HakiSectionTitle
import com.haki.ui.components.HakiTextField
import com.haki.ui.components.HakiTopBar
import com.haki.ui.theme.HakiTheme

@Composable
fun RightsDestination(
    onOpenGuide: (String) -> Unit,
    viewModel: RightsViewModel = viewModel(factory = RightsViewModel.Factory),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    RightsScreen(
        state = state,
        onQueryChange = viewModel::onQueryChange,
        onCategoryChange = viewModel::onCategoryChange,
        onOpenGuide = onOpenGuide,
        onRetry = viewModel::retry,
    )
}

/** 08 · Tus derechos. Una sola lista perezosa: buscador, filtros, título y guías. */
@Composable
fun RightsScreen(
    state: RightsUiState,
    onQueryChange: (String) -> Unit,
    onCategoryChange: (GuideCategory?) -> Unit,
    onOpenGuide: (String) -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = HakiTheme.spacing
    val focusManager = LocalFocusManager.current
    val resources = LocalResources.current
    // Los textos se resuelven una vez por idioma; la búsqueda solo recalcula al escribir o filtrar.
    val items = remember(state.guides, resources) {
        state.guides?.map { GuideListItem(it, it.title.resolve(resources), it.summary.resolve(resources)) }
    }
    val visible = remember(items, state.query, state.category) {
        items?.let { filterGuides(it, state.query, state.category) }
    }

    Column(modifier.fillMaxSize()) {
        HakiTopBar(
            title = stringResource(R.string.rights_title),
            subtitle = stringResource(R.string.rights_subtitle),
        )
        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(
                start = spacing.screenHorizontal,
                end = spacing.screenHorizontal,
                top = spacing.s6,
                bottom = spacing.s12,
            ),
            verticalArrangement = Arrangement.spacedBy(spacing.blockGap),
        ) {
            item(key = "search", contentType = "search") {
                HakiTextField(
                    value = state.query,
                    onValueChange = onQueryChange,
                    label = stringResource(R.string.rights_search_label),
                    placeholder = stringResource(R.string.rights_search_placeholder),
                    trailingIcon = R.drawable.ic_search,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text, imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { focusManager.clearFocus() }),
                )
            }
            item(key = "filters", contentType = "filters") {
                HakiChipGroup(selectable = true) {
                    RightsFilters.forEach { category ->
                        HakiFilterChip(
                            text = stringResource(category.label()),
                            selected = state.category == category,
                            onClick = { onCategoryChange(category) },
                        )
                    }
                }
            }
            // Asesoría gratis: abre el mapa de consultorios jurídicos cercanos.
            item(key = "legal-aid", contentType = "legal-aid") {
                val open = rememberOpenLink()
                val url = stringResource(R.string.guide_help_map_url)
                HakiNavCard(
                    icon = R.drawable.ic_map_pin,
                    title = stringResource(R.string.rights_legal_aid_title),
                    description = stringResource(R.string.rights_legal_aid_body),
                    onClick = { open(url) },
                )
            }
            item(key = "title", contentType = "title") {
                HakiSectionTitle(
                    title = stringResource(R.string.rights_most_viewed),
                    trailing = visible?.let { pluralStringResource(R.plurals.rights_guides_count, it.size, it.size) },
                )
            }
            when {
                state.loadFailed -> item(key = "error") { HakiErrorState(onRetry = onRetry) }
                visible == null -> item(key = "loading") { HakiLoadingState() }
                visible.isEmpty() -> item(key = "empty") { HakiEmptyState(stringResource(R.string.rights_empty)) }
                else -> itemsIndexed(visible, key = { _, item -> item.summary.id }, contentType = { _, _ -> "guide" }) { index, item ->
                    HakiNavCard(
                        icon = item.summary.symbol.icon(),
                        title = item.title,
                        description = item.description,
                        onClick = { onOpenGuide(item.summary.id) },
                        // La primera guía va destacada, como en el Figma.
                        large = index == 0,
                        modifier = Modifier.animateItem(),
                    )
                }
            }
        }
    }
}

private val PreviewGuides = listOf(
    GuideSummary("decomiso", GuideSymbol.Package, text(R.string.guide_seizure_title), text(R.string.guide_seizure_summary), setOf(GuideCategory.Police, GuideCategory.PublicSpace)),
    GuideSummary("procedimiento", GuideSymbol.Shield, text(R.string.guide_procedure_title), text(R.string.guide_procedure_summary), setOf(GuideCategory.Police)),
    GuideSummary("espacio-publico", GuideSymbol.MapPin, text(R.string.guide_public_space_title), text(R.string.guide_public_space_summary), setOf(GuideCategory.PublicSpace)),
    GuideSummary("peticion", GuideSymbol.File, text(R.string.guide_petition_title), text(R.string.guide_petition_summary), GuideCategory.entries.toSet()),
)

@Preview(name = "08 Tus derechos", widthDp = 390, heightDp = 760)
@Composable
internal fun RightsScreenPreview() = HakiTheme {
    RightsScreen(RightsUiState(guides = PreviewGuides), onQueryChange = {}, onCategoryChange = {}, onOpenGuide = {}, onRetry = {})
}

@Preview(name = "08 Tus derechos · sin resultados", widthDp = 390, heightDp = 760)
@Composable
internal fun RightsScreenEmptyPreview() = HakiTheme {
    RightsScreen(
        RightsUiState(guides = PreviewGuides, query = "arriendo", category = GuideCategory.Work),
        onQueryChange = {}, onCategoryChange = {}, onOpenGuide = {}, onRetry = {},
    )
}
