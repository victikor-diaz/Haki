package com.haki.ui.cases

import android.content.ContentResolver
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.toRoute
import com.haki.R
import com.haki.data.petition.PetitionDraft
import com.haki.data.petition.FundamentalRight
import com.haki.data.petition.DocumentKind
import androidx.compose.ui.tooling.preview.Preview
import com.haki.ui.components.HakiNavCard
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import com.haki.data.cases.CaseStatus
import com.haki.data.cases.CasesRepository
import com.haki.data.cases.SavedCase
import com.haki.data.petition.PetitionRepository
import com.haki.data.petition.PetitionText
import com.haki.ui.components.HakiButton
import com.haki.ui.components.HakiButtonStyle
import com.haki.ui.components.HakiCard
import com.haki.ui.components.HakiCardShadow
import com.haki.ui.components.HakiCardTone
import com.haki.ui.components.HakiFormLayout
import com.haki.ui.components.HakiNotice
import com.haki.ui.components.HakiNoticeTone
import com.haki.ui.components.HakiSectionTitle
import com.haki.ui.components.HakiTag
import com.haki.ui.components.HakiTagTone
import com.haki.ui.components.HakiTextLink
import com.haki.ui.components.HakiTopBar
import com.haki.ui.components.appLocale
import com.haki.ui.components.displayCase
import com.haki.ui.hakiViewModelFactory
import com.haki.ui.navigation.CaseRoute
import com.haki.ui.petition.PDF_MIME
import com.haki.ui.petition.sharePdf
import com.haki.ui.rights.resolve
import com.haki.ui.theme.HakiTheme
import java.io.File
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Immutable
data class CaseUiState(
    val case: SavedCase? = null,
    /**
     * Caso vinculado: en una tutela, la petición de la que nace; en una petición, la tutela que se
     * hizo por ella (la más reciente).
     */
    val related: SavedCase? = null,
    /** PDF rehecho desde lo guardado; null mientras se prepara. */
    val pdf: File? = null,
    val pdfFailed: Boolean = false,
    @param:StringRes val message: Int? = null,
    val messageIsError: Boolean = false,
    /** El caso se borró: la pantalla se cierra. */
    val deleted: Boolean = false,
) {
    /** Peticiones hechas con Haki y ya generadas: tienen PDF para volver a descargar. */
    val hasDocument: Boolean get() = case != null && !case.isDraft && !case.external

    val isTutela: Boolean get() = case?.draft?.isTutela == true && !case.external

    /**
     * Petición generada, sin respuesta y sin tutela todavía: se ofrece presentar una con sus datos.
     * Si la respuesta llegó pero fue evasiva, la tutela se empieza desde "Nueva tutela".
     */
    val canStartTutela: Boolean get() = hasDocument && !isTutela && related == null && case?.response == null
}

/** Detalle de un caso: volver a descargar el documento, ver o borrar la respuesta, borrar el caso. */
class CaseViewModel(
    savedState: SavedStateHandle,
    private val cases: CasesRepository,
    private val petitions: PetitionRepository,
) : ViewModel() {

    private val number = savedState.toRoute<CaseRoute>().caseNumber
    private val local = MutableStateFlow(CaseUiState())

    val uiState: StateFlow<CaseUiState> =
        combine(cases.cases.map { list -> list.firstOrNull { it.number == number } to relatedCase(list) }, local) { found, local ->
            local.copy(case = found.first, related = found.second)
        }.stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5_000),
            CaseUiState(case = cases.case(number), related = relatedCase(cases.cases.value)),
        )

    private fun relatedCase(list: List<SavedCase>): SavedCase? {
        val case = list.firstOrNull { it.number == number } ?: return null
        return if (case.draft.isTutela) {
            case.draft.sourcePetition?.let { petition -> list.firstOrNull { it.number == petition } }
        } else {
            list.filter { it.draft.isTutela && it.draft.sourcePetition == number }.maxByOrNull { it.createdAtMillis }
        }
    }

    /** Prepara el PDF una sola vez por pantalla, en el idioma de la app. */
    fun preparePdf(locale: Locale) {
        val state = local.value
        if (state.pdf != null || state.pdfFailed) return
        val case = cases.case(number) ?: return
        if (case.isDraft || case.external) return
        viewModelScope.launch {
            petitions.document(number, locale)
                .onSuccess { pdf -> local.update { it.copy(pdf = pdf) } }
                .onFailure { local.update { it.copy(pdfFailed = true) } }
        }
    }

    fun saveTo(target: Uri, resolver: ContentResolver) {
        val pdf = local.value.pdf ?: return
        viewModelScope.launch {
            val ok = withContext(Dispatchers.IO) {
                runCatching {
                    resolver.openOutputStream(target)?.use { out -> pdf.inputStream().use { it.copyTo(out) } } != null
                }.getOrDefault(false)
            }
            local.update {
                it.copy(
                    message = if (ok) R.string.document_download_done else R.string.document_download_failed,
                    messageIsError = !ok,
                )
            }
        }
    }

    fun deleteResponse() {
        val case = cases.case(number) ?: return
        cases.removeResponse(number)
        if (case.external) local.update { it.copy(deleted = true) }
        else local.update { it.copy(message = R.string.case_response_deleted, messageIsError = false) }
    }

    fun deleteCase() {
        cases.delete(number)
        local.update { it.copy(deleted = true) }
    }

    companion object {
        val Factory = hakiViewModelFactory { container, savedState ->
            CaseViewModel(savedState, container.casesRepository, container.petitionRepository)
        }
    }
}

private enum class PendingDelete { Response, Case }

@Composable
fun CaseDestination(
    onBack: () -> Unit,
    onResumeDraft: (String) -> Unit,
    onAddResponse: (String) -> Unit,
    onOpenExplanation: (String) -> Unit,
    onStartTutela: (String) -> Unit,
    onOpenCase: (String) -> Unit,
    viewModel: CaseViewModel = viewModel(factory = CaseViewModel.Factory),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val locale = appLocale()
    val shareTitle = stringResource(if (state.isTutela) R.string.document_share_chooser_tutela else R.string.document_share_chooser)
    var pendingDelete by rememberSaveable { mutableStateOf<PendingDelete?>(null) }

    LaunchedEffect(state.hasDocument, locale) { if (state.hasDocument) viewModel.preparePdf(locale) }
    LaunchedEffect(state.deleted) { if (state.deleted) onBack() }
    val saveAs = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument(PDF_MIME)) { uri ->
        if (uri != null) viewModel.saveTo(uri, context.contentResolver)
    }

    CaseScreen(
        state = state,
        onBack = onBack,
        onDownload = { state.case?.let { saveAs.launch("${it.number}.pdf") } },
        onShare = { state.pdf?.let { sharePdf(context, it, shareTitle) } },
        onMainAction = {
            val case = state.case ?: return@CaseScreen
            when (case.status) {
                CaseStatus.Draft -> onResumeDraft(case.number)
                CaseStatus.Open -> onAddResponse(case.number)
                CaseStatus.Answered -> onOpenExplanation(case.number)
            }
        },
        onDeleteResponse = { pendingDelete = PendingDelete.Response },
        onDeleteCase = { pendingDelete = PendingDelete.Case },
        onStartTutela = { state.case?.let { onStartTutela(it.number) } },
        onOpenRelated = { state.related?.let { onOpenCase(it.number) } },
    )

    val external = state.case?.external == true
    when (pendingDelete) {
        PendingDelete.Response -> ConfirmDeleteDialog(
            title = when {
                external -> R.string.case_delete_external_title
                state.isTutela -> R.string.case_delete_decision_title
                else -> R.string.case_delete_response_title
            },
            body = when {
                external -> R.string.case_delete_external_body
                state.isTutela -> R.string.case_delete_decision_body
                else -> R.string.case_delete_response_body
            },
            onConfirm = {
                pendingDelete = null
                viewModel.deleteResponse()
            },
            onDismiss = { pendingDelete = null },
        )
        PendingDelete.Case -> ConfirmDeleteDialog(
            title = R.string.case_delete_title,
            body = if (state.isTutela) R.string.case_delete_tutela_body else R.string.case_delete_body,
            onConfirm = {
                pendingDelete = null
                viewModel.deleteCase()
            },
            onDismiss = { pendingDelete = null },
        )
        null -> Unit
    }
}

/** Detalle de un caso de Mis casos (petición, tutela o respuesta de una petición hecha por fuera). */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CaseScreen(
    state: CaseUiState,
    onBack: () -> Unit,
    onDownload: () -> Unit,
    onShare: () -> Unit,
    onMainAction: () -> Unit,
    onDeleteResponse: () -> Unit,
    onDeleteCase: () -> Unit,
    modifier: Modifier = Modifier,
    onStartTutela: () -> Unit = {},
    onOpenRelated: () -> Unit = {},
) {
    val spacing = HakiTheme.spacing
    val colors = HakiTheme.colors
    val resources = LocalResources.current
    val locale = appLocale()
    val case = state.case
    val texts = remember(case, resources, locale) {
        case?.let {
            if (it.external) {
                resources.getString(R.string.case_title_external) to resources.getString(R.string.case_entity_external)
            } else {
                val text = PetitionText(resources, locale)
                text.caseTitle(it.draft, it.draft.goal.caseTitle()) to text.caseEntity(it.draft)
            }
        }
    }

    val tutela = state.isTutela
    HakiFormLayout(
        modifier = modifier,
        topBar = { HakiTopBar(title = stringResource(R.string.case_detail_title), subtitle = case?.number, onBack = onBack) },
        contentTopPadding = spacing.s8,
        bottomPadding = spacing.s18,
        primaryActions = {
            if (case != null) {
                HakiButton(
                    text = stringResource(
                        when (case.status) {
                            CaseStatus.Draft -> if (tutela) R.string.case_resume_tutela else R.string.case_resume_draft
                            CaseStatus.Open -> if (tutela) R.string.case_add_decision else R.string.case_add_response
                            CaseStatus.Answered -> if (tutela) R.string.case_view_decision else R.string.case_view_explanation
                        },
                    ),
                    onClick = onMainAction,
                )
            }
        },
        secondaryActions = if (case == null) null else {
            {
                if (case.response != null) {
                    HakiButton(
                        text = stringResource(if (tutela) R.string.case_delete_decision else R.string.case_delete_response),
                        onClick = onDeleteResponse,
                        style = HakiButtonStyle.Secondary,
                        icon = R.drawable.ic_trash_2,
                    )
                }
                if (!case.external) {
                    HakiButton(
                        text = stringResource(
                            when {
                                case.isDraft -> R.string.case_delete_draft
                                tutela -> R.string.case_delete_tutela
                                else -> R.string.case_delete_petition
                            },
                        ),
                        onClick = onDeleteCase,
                        style = HakiButtonStyle.Secondary,
                        icon = R.drawable.ic_trash_2,
                    )
                }
            }
        },
    ) {
        if (case == null || texts == null) {
            HakiNotice(title = stringResource(R.string.case_not_found), tone = HakiNoticeTone.Error)
            return@HakiFormLayout
        }
        HakiCard(large = true, shadow = HakiCardShadow.Soft) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(spacing.s6), verticalArrangement = Arrangement.spacedBy(spacing.s6)) {
                when (case.status) {
                    CaseStatus.Draft -> HakiTag(stringResource(R.string.case_draft))
                    CaseStatus.Open -> HakiTag(stringResource(if (tutela) R.string.case_status_open_tutela else R.string.case_status_open))
                    CaseStatus.Answered -> HakiTag(
                        stringResource(if (tutela) R.string.case_status_decided else R.string.case_status_answered),
                        tone = HakiTagTone.Success,
                    )
                }
                if (tutela) HakiTag(stringResource(R.string.case_kind_tutela))
            }
            Text(texts.first, style = HakiTheme.typography.leadStrong, color = colors.ink)
            Text(
                text = buildAnnotatedString {
                    append(texts.second)
                    append('\n')
                    withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append(case.number) }
                    append('\n')
                    append(stringResource(R.string.case_created_on, shortDate(case.createdAtMillis, locale)))
                },
                style = HakiTheme.typography.description,
                color = colors.inkMuted,
            )
        }

        if (state.hasDocument) {
            HakiSectionTitle(stringResource(R.string.case_document_title))
            Text(
                stringResource(if (tutela) R.string.case_document_body_tutela else R.string.case_document_body),
                style = HakiTheme.typography.description,
                color = colors.inkMuted,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(spacing.s10)) {
                HakiButton(
                    text = stringResource(R.string.petition_download_pdf),
                    onClick = onDownload,
                    modifier = Modifier.weight(1f),
                    icon = R.drawable.ic_download,
                    dense = true,
                    enabled = state.pdf != null,
                    loading = state.pdf == null && !state.pdfFailed,
                )
                HakiButton(
                    text = stringResource(R.string.petition_share),
                    onClick = onShare,
                    modifier = Modifier.weight(1f),
                    style = HakiButtonStyle.Secondary,
                    icon = R.drawable.ic_share_2,
                    dense = true,
                    enabled = state.pdf != null,
                )
            }
            if (state.pdfFailed) {
                HakiNotice(title = stringResource(R.string.case_document_failed), tone = HakiNoticeTone.Error)
            }
        }

        state.message?.let {
            HakiNotice(
                title = stringResource(it),
                tone = if (state.messageIsError) HakiNoticeTone.Error else HakiNoticeTone.Success,
                announce = true,
            )
        }

        // Mientras el juzgado decide: los plazos que corren para la persona.
        if (tutela && case.status == CaseStatus.Open) {
            HakiNotice(
                title = stringResource(R.string.case_tutela_deadline_title),
                body = stringResource(R.string.case_tutela_deadline_body),
                tone = HakiNoticeTone.Success,
                icon = R.drawable.ic_calendar,
            )
        }

        RelatedCase(state, onStartTutela = onStartTutela, onOpenRelated = onOpenRelated)

        case.response?.let { response ->
            HakiSectionTitle(stringResource(if (tutela) R.string.case_decision_title else R.string.case_response_title))
            HakiCard(tone = if (response.explanation != null) HakiCardTone.Success else HakiCardTone.Surface) {
                val ink = if (response.explanation != null) colors.onSuccess else colors.ink
                Text(
                    stringResource(R.string.case_received_on, dayAndMonth(response.receivedUtcMillis, locale)),
                    style = HakiTheme.typography.description,
                    color = ink,
                )
                Text(
                    response.explanation?.summary?.resolve() ?: stringResource(R.string.case_response_pending),
                    style = HakiTheme.typography.body,
                    color = ink,
                )
            }
        }
    }
}

/**
 * Vínculo entre una petición y su tutela: desde la tutela se vuelve a la petición; desde la
 * petición se abre su tutela o, si no la tiene, se ofrece presentarla con sus datos.
 */
@Composable
private fun RelatedCase(state: CaseUiState, onStartTutela: () -> Unit, onOpenRelated: () -> Unit) {
    val related = state.related
    when {
        related != null && state.isTutela -> HakiNavCard(
            icon = R.drawable.ic_file,
            title = stringResource(R.string.case_related_petition_title),
            description = stringResource(R.string.case_related_petition_body, related.number),
            onClick = onOpenRelated,
        )
        related != null -> HakiNavCard(
            icon = R.drawable.ic_shield_check,
            title = stringResource(R.string.case_related_tutela_title),
            description = stringResource(R.string.case_related_tutela_body, related.number),
            onClick = onOpenRelated,
        )
        state.canStartTutela -> HakiNavCard(
            icon = R.drawable.ic_shield_check,
            title = stringResource(R.string.case_start_tutela_title),
            description = stringResource(R.string.case_start_tutela_body),
            onClick = onStartTutela,
        )
    }
}

@Composable
private fun ConfirmDeleteDialog(@StringRes title: Int, @StringRes body: Int, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = HakiTheme.colors.surface,
        shape = HakiTheme.shapes.cardLarge,
        title = {
            Text(stringResource(title).displayCase(), style = HakiTheme.typography.cardHeading, color = HakiTheme.colors.ink)
        },
        text = { Text(stringResource(body), style = HakiTheme.typography.body, color = HakiTheme.colors.inkMuted) },
        confirmButton = { HakiTextLink(text = stringResource(R.string.case_delete_confirm), onClick = onConfirm, wrapContent = true) },
        dismissButton = { HakiTextLink(text = stringResource(R.string.action_cancel), onClick = onDismiss, wrapContent = true) },
    )
}

private val PreviewPetitionCase = SavedCase(
    number = "HAK-260924-1015",
    draft = PetitionDraft(entityText = "Secretaría Distrital de Gobierno", name = "María R."),
    createdAtMillis = 1_790_000_000_000,
    isDraft = false,
)

@Preview(name = "Caso · petición sin respuesta", widthDp = 390, heightDp = 1000, locale = "es")
@Composable
internal fun CasePetitionPreview() = HakiTheme {
    CaseScreen(
        state = CaseUiState(case = PreviewPetitionCase),
        onBack = {}, onDownload = {}, onShare = {}, onMainAction = {}, onDeleteResponse = {}, onDeleteCase = {},
    )
}

@Preview(name = "Caso · tutela en trámite", widthDp = 390, heightDp = 1100, locale = "es")
@Composable
internal fun CaseTutelaPreview() = HakiTheme {
    CaseScreen(
        state = CaseUiState(
            case = SavedCase(
                number = "TUT-261009-1015",
                draft = PetitionDraft(
                    kind = DocumentKind.Tutela,
                    entityText = "Secretaría Distrital de Gobierno",
                    rights = setOf(FundamentalRight.Petition),
                    sourcePetition = PreviewPetitionCase.number,
                ),
                createdAtMillis = 1_791_500_000_000,
                isDraft = false,
            ),
            related = PreviewPetitionCase,
        ),
        onBack = {}, onDownload = {}, onShare = {}, onMainAction = {}, onDeleteResponse = {}, onDeleteCase = {},
    )
}
