// 19 · Respuesta explicada: resumen, qué decidió la entidad y qué hacer ahora.
package com.haki.ui.cases

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.toRoute
import com.haki.R
import com.haki.data.cases.CaseResponse
import com.haki.data.cases.CasesRepository
import com.haki.data.cases.Decision
import com.haki.data.cases.Hint
import com.haki.data.cases.ResponseExplanation
import com.haki.data.text
import com.haki.ui.components.HakiCard
import com.haki.ui.components.HakiCardShadow
import com.haki.ui.components.HakiCardTone
import com.haki.ui.components.HakiCheckItem
import com.haki.ui.components.HakiNotice
import com.haki.ui.components.HakiNoticeTone
import com.haki.ui.components.HakiNumberedStep
import com.haki.ui.components.HakiSectionTitle
import com.haki.ui.components.HakiTag
import com.haki.ui.components.HakiTagTone
import com.haki.ui.components.HakiTopBar
import com.haki.ui.components.appLocale
import com.haki.ui.components.displayCase
import com.haki.ui.hakiViewModelFactory
import com.haki.ui.navigation.ResponseExplainedRoute
import com.haki.ui.rights.resolve
import com.haki.ui.theme.HakiTheme
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

/** Lee el caso guardado; nulo si ya no existe. */
class ResponseExplainedViewModel(savedState: SavedStateHandle, cases: CasesRepository) : ViewModel() {
    private val number = savedState.toRoute<ResponseExplainedRoute>().caseNumber
    val response: StateFlow<CaseResponse?> = cases.cases
        .map { list -> list.firstOrNull { it.number == number }?.response?.takeIf { it.explanation != null } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), cases.case(number)?.response)

    /** Decisión de un juzgado sobre una tutela: cambian el título y la etiqueta. */
    val isTutela: Boolean = cases.case(number)?.let { it.draft.isTutela && !it.external } == true

    companion object {
        val Factory = hakiViewModelFactory { container, savedState ->
            ResponseExplainedViewModel(savedState, container.casesRepository)
        }
    }
}

@Composable
fun ResponseExplainedDestination(
    onBack: () -> Unit,
    viewModel: ResponseExplainedViewModel = viewModel(factory = ResponseExplainedViewModel.Factory),
) {
    val response by viewModel.response.collectAsStateWithLifecycle()
    ResponseExplainedScreen(response = response, onBack = onBack, isTutela = viewModel.isTutela)
}

/** El botón de audífonos del Figma queda oculto hasta tener audio. */
@Composable
fun ResponseExplainedScreen(response: CaseResponse?, onBack: () -> Unit, modifier: Modifier = Modifier, isTutela: Boolean = false) {
    val spacing = HakiTheme.spacing
    val colors = HakiTheme.colors
    val locale = appLocale()
    Column(
        modifier
            .fillMaxSize()
            .background(colors.background),
    ) {
        HakiTopBar(
            title = stringResource(if (isTutela) R.string.explained_title_tutela else R.string.explained_title),
            subtitle = stringResource(R.string.explained_subtitle),
            onBack = onBack,
        )
        val explanation = response?.explanation
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(start = spacing.screenHorizontal, end = spacing.screenHorizontal, top = spacing.s4, bottom = spacing.s20),
            verticalArrangement = Arrangement.spacedBy(spacing.blockGap),
        ) {
            if (response == null || explanation == null) {
                HakiNotice(title = stringResource(R.string.case_not_found), tone = HakiNoticeTone.Error)
                return@Column
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Top) {
                HakiTag(
                    stringResource(if (isTutela) R.string.case_status_decided else R.string.explained_case_answered),
                    tone = HakiTagTone.Success,
                )
                Text(shortDate(response.receivedUtcMillis, locale), style = HakiTheme.typography.helper, color = colors.inkMuted)
            }
            HakiCard(tone = HakiCardTone.Success, large = true, shadow = HakiCardShadow.Wide) {
                Text(
                    stringResource(R.string.explained_summary_title).displayCase(),
                    modifier = Modifier.semantics { heading() },
                    style = HakiTheme.typography.cardHeading,
                    color = colors.onSuccess,
                )
                Text(explanation.summary.resolve(), style = HakiTheme.typography.bubble, color = colors.onSuccess)
            }
            if (explanation.decisions.isNotEmpty()) {
                HakiSectionTitle(stringResource(R.string.explained_decided))
                HakiCard {
                    explanation.decisions.forEach {
                        HakiCheckItem(title = it.title.resolve(), description = it.body.resolve(), checked = true, announceState = false)
                    }
                }
            }
            if (explanation.steps.isNotEmpty()) {
                HakiSectionTitle(stringResource(R.string.explained_next))
                HakiCard(tone = HakiCardTone.Peach) {
                    explanation.steps.forEachIndexed { index, step ->
                        HakiNumberedStep(index + 1, step.resolve(), accent = false, style = HakiTheme.typography.bubble)
                    }
                }
            }
            explanation.deadline?.let {
                HakiNotice(it.title.resolve(), body = it.body.resolve(), tone = HakiNoticeTone.Warning, icon = R.drawable.ic_calendar)
            }
            HakiNotice(
                title = stringResource(R.string.case_reading_alert_title),
                body = stringResource(R.string.case_reading_alert_body),
                tone = HakiNoticeTone.Error,
                icon = R.drawable.ic_alert_triangle,
                announce = false,
            )
        }
    }
}

@Preview(name = "19 Respuesta explicada", widthDp = 390, heightDp = 900, locale = "es")
@Composable
internal fun ResponseExplainedPreview() = HakiTheme {
    ResponseExplainedScreen(
        response = CaseResponse(
            receivedUtcMillis = 1_790_294_400_000L,
            text = "",
            attachments = emptyList(),
            explanation = ResponseExplanation(
                summary = text(R.string.explained_summary),
                decisions = listOf(
                    Decision(text(R.string.explained_decision1_title), text(R.string.explained_decision1_body)),
                    Decision(text(R.string.explained_decision2_title), text(R.string.explained_decision2_body)),
                ),
                steps = listOf(text(R.string.explained_step1), text(R.string.explained_step2), text(R.string.explained_step3)),
                deadline = Hint(text(R.string.explained_deadline_title), text(R.string.explained_deadline_body)),
            ),
        ),
        onBack = {},
    )
}
