// 17 · Mis casos: en curso, borradores y respondidos, con búsqueda y filtros.
package com.haki.ui.cases

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Arrangement
import com.haki.data.petition.FundamentalRight
import com.haki.data.petition.DocumentKind
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.haki.R
import com.haki.data.cases.CaseResponse
import com.haki.data.cases.CaseStatus
import com.haki.data.cases.ResponseExplanation
import com.haki.data.cases.SavedCase
import com.haki.data.petition.PetitionDraft
import com.haki.data.petition.PetitionGoal
import com.haki.data.petition.PetitionText
import com.haki.data.text
import com.haki.ui.components.HakiButton
import com.haki.ui.components.HakiButtonStyle
import com.haki.ui.components.HakiCard
import com.haki.ui.components.HakiCardShadow
import com.haki.ui.components.HakiCardTone
import com.haki.ui.components.HakiChipGroup
import com.haki.ui.components.HakiEmptyState
import com.haki.ui.components.HakiFilterChip
import com.haki.ui.components.HakiIcon
import com.haki.ui.components.HakiNavCard
import com.haki.ui.components.HakiSectionTitle
import com.haki.ui.components.HakiTag
import com.haki.ui.components.HakiTagTone
import com.haki.ui.components.HakiTextField
import com.haki.ui.components.HakiTopBar
import com.haki.ui.components.HakiTopBarAction
import com.haki.ui.components.appLocale
import com.haki.ui.theme.HakiTheme

@Composable
fun CasesDestination(
    onOpenCase: (SavedCase) -> Unit,
    onAddResponse: (String) -> Unit,
    onReviewResponse: () -> Unit,
    onTalkToHaki: () -> Unit,
    onNewPetition: () -> Unit,
    onNewTutela: () -> Unit,
    viewModel: CasesViewModel = viewModel(factory = CasesViewModel.Factory),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    CasesScreen(
        state = state,
        onToggleSearch = viewModel::toggleSearch,
        onQuery = viewModel::onQuery,
        onFilter = viewModel::onFilter,
        onOpenCase = onOpenCase,
        onAddResponse = onAddResponse,
        onTalkToHaki = onTalkToHaki,
        onReviewResponse = onReviewResponse,
        onNewPetition = onNewPetition,
        onNewTutela = onNewTutela,
    )
}

@Composable
fun CasesScreen(
    state: CasesUiState,
    onToggleSearch: () -> Unit,
    onQuery: (String) -> Unit,
    onFilter: (CasesFilter) -> Unit,
    onOpenCase: (SavedCase) -> Unit,
    onAddResponse: (String) -> Unit,
    onTalkToHaki: () -> Unit,
    modifier: Modifier = Modifier,
    onReviewResponse: () -> Unit = {},
    onNewPetition: () -> Unit = {},
    onNewTutela: () -> Unit = {},
) {
    val spacing = HakiTheme.spacing
    val motion = HakiTheme.motion
    val focusManager = LocalFocusManager.current
    val resources = LocalResources.current
    val locale = appLocale()
    val items = remember(state.cases, resources, locale) {
        val text = PetitionText(resources, locale)
        state.cases.map { case ->
            if (case.external) {
                CaseListItem(case, resources.getString(R.string.case_title_external), resources.getString(R.string.case_entity_external))
            } else {
                CaseListItem(case, text.caseTitle(case.draft, case.draft.goal.caseTitle()), text.caseEntity(case.draft))
            }
        }
    }
    val sections = remember(items, state.filter, state.query) { sectionCases(items, state.filter, state.query) }
    // "Explicar respuestas" lleva al caso enviado más reciente que aún no tiene respuesta.
    val pendingResponse = items.firstOrNull { it.case.status == CaseStatus.Open }

    Column(modifier.fillMaxSize()) {
        HakiTopBar(
            title = stringResource(R.string.cases_title),
            subtitle = stringResource(R.string.cases_subtitle),
            action = HakiTopBarAction(R.drawable.ic_search, stringResource(R.string.cd_search_cases), onToggleSearch),
        )
        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(start = spacing.screenHorizontal, end = spacing.screenHorizontal, top = spacing.s6, bottom = spacing.s12),
            verticalArrangement = Arrangement.spacedBy(spacing.blockGap),
        ) {
            item(key = "search", contentType = "search") {
                AnimatedVisibility(
                    visible = state.searchVisible,
                    enter = fadeIn(tween(motion.mediumMillis)) + expandVertically(tween(motion.mediumMillis)),
                    exit = fadeOut(tween(motion.fastMillis)) + shrinkVertically(tween(motion.mediumMillis)),
                ) {
                    HakiTextField(
                        value = state.query,
                        onValueChange = onQuery,
                        label = stringResource(R.string.cases_search_label),
                        placeholder = stringResource(R.string.cases_search_placeholder),
                        trailingIcon = R.drawable.ic_search,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(onSearch = { focusManager.clearFocus() }),
                    )
                }
            }
            item(key = "filters", contentType = "filters") {
                HakiChipGroup(selectable = true) {
                    CasesFilter.entries.forEach { filter ->
                        HakiFilterChip(
                            text = stringResource(
                                when (filter) {
                                    CasesFilter.All -> R.string.cases_filter_all
                                    CasesFilter.Open -> R.string.cases_filter_open
                                    CasesFilter.Answered -> R.string.cases_filter_answered
                                },
                            ),
                            selected = state.filter == filter,
                            onClick = { onFilter(filter) },
                        )
                    }
                }
            }
            when {
                state.cases.isEmpty() -> item(key = "empty", contentType = "empty") {
                    Column(verticalArrangement = Arrangement.spacedBy(spacing.blockGap)) {
                        HakiEmptyState(stringResource(if (state.isGuest) R.string.cases_empty_guest else R.string.cases_empty))
                        HakiButton(
                            text = stringResource(R.string.home_talk_to_haki),
                            onClick = onTalkToHaki,
                            style = HakiButtonStyle.Secondary,
                            icon = R.drawable.ic_message_circle,
                        )
                    }
                }
                sections.isEmpty -> item(key = "noResults", contentType = "empty") {
                    HakiEmptyState(stringResource(R.string.cases_no_results))
                }
                else -> {
                    caseSection(R.string.cases_from_chat, sections.open, "open") { item ->
                        OpenCaseCard(item, onClick = { onOpenCase(item.case) })
                    }
                    caseSection(R.string.cases_answered, sections.answered, "answered") { item ->
                        AnsweredCaseCard(item, locale = locale, onClick = { onOpenCase(item.case) })
                    }
                }
            }
            // Petición o tutela escrita desde cero, sin pasar por el chat.
            item(key = "new", contentType = "review") {
                HakiNavCard(
                    icon = R.drawable.ic_file_plus,
                    title = stringResource(R.string.cases_new_petition_title),
                    description = stringResource(R.string.cases_new_petition_body),
                    onClick = onNewPetition,
                )
            }
            item(key = "newTutela", contentType = "review") {
                HakiNavCard(
                    icon = R.drawable.ic_shield_check,
                    title = stringResource(R.string.cases_new_tutela_title),
                    description = stringResource(R.string.cases_new_tutela_body),
                    onClick = onNewTutela,
                )
            }
            // Siempre disponible: también sirve para respuestas de peticiones hechas por fuera de Haki.
            item(key = "review", contentType = "review") {
                HakiNavCard(
                    icon = R.drawable.ic_file_check,
                    title = stringResource(R.string.review_response_title),
                    description = stringResource(R.string.review_response_body),
                    onClick = onReviewResponse,
                )
            }
            if (pendingResponse != null && state.filter != CasesFilter.Answered) {
                item(key = "explain", contentType = "action") {
                    HakiButton(text = stringResource(R.string.cases_explain), onClick = { onAddResponse(pendingResponse.case.number) })
                }
            }
        }
    }
}

/** Sección de la lista con su título y sus casos. */
private fun LazyListScope.caseSection(
    title: Int,
    items: List<CaseListItem>,
    key: String,
    card: @Composable (CaseListItem) -> Unit,
) {
    if (items.isEmpty()) return
    item(key = "title-$key", contentType = "title") {
        HakiSectionTitle(
            title = stringResource(title),
            trailing = pluralStringResource(R.plurals.cases_count, items.size, items.size),
        )
    }
    items(items, key = { it.case.number }, contentType = { key }) { card(it) }
}

/** Caso en curso o borrador: tarjeta destacada blanca con entidad y número interno. */
@Composable
private fun OpenCaseCard(item: CaseListItem, onClick: () -> Unit) {
    val colors = HakiTheme.colors
    HakiCard(large = true, shadow = HakiCardShadow.Soft, onClick = onClick) {
        CaseTags(item.case)
        Text(item.title, style = HakiTheme.typography.leadStrong, color = colors.ink)
        Text(
            text = buildAnnotatedString {
                append(item.entity)
                append('\n')
                withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append(item.case.number) }
            },
            style = HakiTheme.typography.description,
            color = colors.inkMuted,
        )
    }
}

/** Caso respondido: tarjeta menta con etiqueta, título y fecha de la respuesta. */
@Composable
private fun AnsweredCaseCard(item: CaseListItem, locale: java.util.Locale, onClick: () -> Unit) {
    val colors = HakiTheme.colors
    HakiCard(tone = HakiCardTone.Success, onClick = onClick) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Top) {
            HakiTag(
                stringResource(if (item.case.draft.isTutela) R.string.case_status_decided else R.string.case_status_answered),
                tone = HakiTagTone.Success,
                modifier = Modifier.weight(1f, fill = false),
            )
            HakiIcon(R.drawable.ic_chevron_right, null, tint = colors.onSuccess)
        }
        Text(item.title, style = HakiTheme.typography.cardTitle, color = colors.onSuccess)
        item.case.response?.let {
            Text(
                stringResource(R.string.case_received_on, dayAndMonth(it.receivedUtcMillis, locale)),
                style = HakiTheme.typography.description,
                color = colors.onSuccess,
            )
        }
    }
}

/** Etiquetas de borrador y tutela; con letra grande saltan a la línea siguiente. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun CaseTags(case: SavedCase) {
    val tutela = case.draft.isTutela && !case.external
    if (!case.isDraft && !tutela) return
    FlowRow(horizontalArrangement = Arrangement.spacedBy(HakiTheme.spacing.s6), verticalArrangement = Arrangement.spacedBy(HakiTheme.spacing.s6)) {
        if (case.isDraft) HakiTag(stringResource(R.string.case_draft))
        if (tutela) HakiTag(stringResource(R.string.case_kind_tutela))
    }
}

private val PreviewCases = listOf(
    SavedCase("HAK-260925", PetitionDraft(goal = PetitionGoal.Record), createdAtMillis = 2, isDraft = false),
    SavedCase(
        "TUT-261009",
        PetitionDraft(
            kind = DocumentKind.Tutela,
            entityText = "Secretaría Distrital de Gobierno",
            rights = setOf(FundamentalRight.Petition),
        ),
        createdAtMillis = 3,
        isDraft = false,
    ),
    SavedCase(
        "HAK-260910",
        PetitionDraft(goal = PetitionGoal.Explain),
        createdAtMillis = 1,
        isDraft = false,
        response = CaseResponse(
            receivedUtcMillis = 1_789_689_600_000L,
            text = "",
            attachments = emptyList(),
            explanation = ResponseExplanation(text(R.string.explained_summary), emptyList(), emptyList(), null),
        ),
    ),
)

@Preview(name = "17 Mis casos", widthDp = 390, heightDp = 760, locale = "es")
@Composable
internal fun CasesScreenPreview() = HakiTheme {
    CasesScreen(
        CasesUiState(cases = PreviewCases, isGuest = false),
        onToggleSearch = {}, onQuery = {}, onFilter = {}, onOpenCase = {}, onAddResponse = {}, onTalkToHaki = {},
    )
}

@Preview(name = "17 Mis casos · vacío", widthDp = 390, heightDp = 760, locale = "es")
@Composable
internal fun CasesScreenEmptyPreview() = HakiTheme {
    CasesScreen(
        CasesUiState(),
        onToggleSearch = {}, onQuery = {}, onFilter = {}, onOpenCase = {}, onAddResponse = {}, onTalkToHaki = {},
    )
}
