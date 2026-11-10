package com.haki.ui.petition

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.haki.R
import com.haki.data.petition.DocumentKind
import com.haki.data.petition.GeneratedPetition
import com.haki.data.petition.PetitionDraft
import com.haki.ui.components.HakiButton
import com.haki.ui.components.HakiButtonStyle
import com.haki.ui.components.HakiCard
import com.haki.ui.components.HakiCardShadow
import com.haki.ui.components.HakiCardTone
import com.haki.ui.components.HakiCheckOption
import com.haki.ui.components.HakiFootnote
import com.haki.ui.components.HakiFormLayout
import com.haki.ui.components.HakiIcon
import com.haki.ui.components.HakiNotice
import com.haki.ui.components.HakiNoticeTone
import com.haki.ui.components.HakiSectionTitle
import com.haki.ui.components.HakiTag
import com.haki.ui.components.HakiTagTone
import com.haki.ui.components.HakiTopBar
import com.haki.ui.components.displayCase
import com.haki.ui.theme.HakiTheme
import java.io.File

@Composable
fun DocumentReadyDestination(
    onCaseSaved: () -> Unit,
    onSignUp: () -> Unit,
    onSignIn: () -> Unit,
    viewModel: DocumentReadyViewModel = viewModel(factory = DocumentReadyViewModel.Factory),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val tutela = state.generated?.draft?.isTutela == true
    val shareTitle = stringResource(if (tutela) R.string.document_share_chooser_tutela else R.string.document_share_chooser)
    LaunchedEffect(state.caseSaved) {
        if (state.caseSaved) {
            viewModel.onCaseSavedHandled()
            onCaseSaved()
        }
    }
    val saveAs = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument(PDF_MIME)) { uri ->
        if (uri != null) viewModel.saveTo(uri, context.contentResolver)
    }

    DocumentReadyScreen(
        state = state,
        onDownload = { state.generated?.let { saveAs.launch("${it.number}.pdf") } },
        onShare = { state.generated?.pdf?.let { sharePdf(context, it, shareTitle) } },
        onFiling = viewModel::onFiling,
        onSaveCase = viewModel::saveCase,
    )

    if (state.showAccountPrompt) {
        AccountPromptDialog(
            onSignUp = {
                viewModel.dismissAccountPrompt()
                onSignUp()
            },
            onSignIn = {
                viewModel.dismissAccountPrompt()
                onSignIn()
            },
            onDismiss = viewModel::dismissAccountPrompt,
        )
    }
}

/**
 * 16 · Documento listo. Sin botón Volver, como en el Figma; atrás del sistema vuelve al chat.
 * La tutela cambia los textos: se radica ante un juez y los plazos son los del Decreto 2591 de 1991.
 */
@Composable
fun DocumentReadyScreen(
    state: DocumentReadyUiState,
    onDownload: () -> Unit,
    onShare: () -> Unit,
    onFiling: (FilingMethod) -> Unit,
    onSaveCase: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = HakiTheme.spacing
    val colors = HakiTheme.colors
    val tutela = state.generated?.draft?.isTutela == true
    HakiFormLayout(
        modifier = modifier,
        topBar = { HakiTopBar(title = stringResource(R.string.document_ready_title)) },
        contentTopPadding = spacing.s8,
        bottomPadding = spacing.s18,
        actionsGap = spacing.s12,
        primaryActions = { HakiButton(text = stringResource(R.string.document_save_case), onClick = onSaveCase) },
        secondaryActions = {
            HakiFootnote(stringResource(if (tutela) R.string.document_disclaimer_tutela else R.string.document_disclaimer))
        },
    ) {
        HakiCard(tone = HakiCardTone.Success, large = true, shadow = HakiCardShadow.Soft) {
            Row(horizontalArrangement = Arrangement.spacedBy(spacing.s12), verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(HakiTheme.sizes.successBadge)
                        .background(colors.onSuccess, HakiTheme.shapes.full),
                    contentAlignment = Alignment.Center,
                ) {
                    HakiIcon(R.drawable.ic_check_circle, null, size = HakiTheme.sizes.iconLarge, tint = colors.onInk)
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(spacing.s2)) {
                    Text(
                        stringResource(if (tutela) R.string.document_ready_heading_tutela else R.string.document_ready_heading).displayCase(),
                        modifier = Modifier.semantics { heading() },
                        style = HakiTheme.typography.titleLong,
                        color = colors.onSuccess,
                    )
                    Text(
                        stringResource(if (tutela) R.string.document_ready_body_tutela else R.string.document_ready_body),
                        style = HakiTheme.typography.description,
                        color = colors.onSuccess,
                    )
                }
            }
            state.generated?.let {
                HakiTag(stringResource(R.string.document_internal_number, it.number), tone = HakiTagTone.Success)
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(spacing.s10)) {
            HakiButton(
                text = stringResource(R.string.petition_download_pdf),
                onClick = onDownload,
                modifier = Modifier.weight(1f),
                icon = R.drawable.ic_download,
                dense = true,
                enabled = state.generated != null,
            )
            HakiButton(
                text = stringResource(R.string.petition_share),
                onClick = onShare,
                modifier = Modifier.weight(1f),
                style = HakiButtonStyle.Secondary,
                icon = R.drawable.ic_share_2,
                dense = true,
                enabled = state.generated != null,
            )
        }
        state.downloadMessage?.let {
            HakiNotice(
                title = stringResource(it),
                tone = if (state.downloadFailed) HakiNoticeTone.Error else HakiNoticeTone.Success,
                announce = true,
            )
        }
        HakiSectionTitle(stringResource(R.string.document_how_to_file))
        Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(spacing.s12)) {
            HakiCheckOption(
                title = stringResource(R.string.document_online_title),
                description = stringResource(if (tutela) R.string.document_online_body_tutela else R.string.document_online_body),
                checked = state.filing == FilingMethod.Online,
                onCheckedChange = { onFiling(FilingMethod.Online) },
                singleChoice = true,
            )
            HakiCheckOption(
                title = stringResource(R.string.document_in_person_title),
                description = stringResource(if (tutela) R.string.document_in_person_body_tutela else R.string.document_in_person_body),
                checked = state.filing == FilingMethod.InPerson,
                onCheckedChange = { onFiling(FilingMethod.InPerson) },
                singleChoice = true,
            )
        }
        HakiNotice(
            title = stringResource(if (tutela) R.string.tutela_response_time_title else R.string.petition_response_time_title),
            body = stringResource(if (tutela) R.string.tutela_response_time_body else R.string.petition_response_time_body),
            tone = HakiNoticeTone.Success,
            icon = R.drawable.ic_calendar,
        )
        if (tutela) {
            HakiNotice(
                title = stringResource(R.string.tutela_sign_title),
                body = stringResource(R.string.tutela_sign_body),
                icon = R.drawable.ic_shield_check,
            )
        }
    }
}

internal const val PDF_MIME = "application/pdf"

/** Abre el selector del sistema para compartir el PDF. */
internal fun sharePdf(context: Context, pdf: File, title: String) {
    val uri = FileProvider.getUriForFile(context, "${context.packageName}.files", pdf)
    val send = Intent(Intent.ACTION_SEND)
        .setType(PDF_MIME)
        .putExtra(Intent.EXTRA_STREAM, uri)
        .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    try {
        context.startActivity(Intent.createChooser(send, title))
    } catch (_: ActivityNotFoundException) {
        // Sin apps para compartir: el PDF sigue disponible con "Descargar PDF".
    }
}

@Preview(name = "16 Documento listo", widthDp = 390, heightDp = 900)
@Composable
internal fun DocumentReadyPreview() = HakiTheme {
    DocumentReadyScreen(
        state = DocumentReadyUiState(generated = GeneratedPetition("HAK-260925", File("preview.pdf"), PetitionDraft())),
        onDownload = {}, onShare = {}, onFiling = {}, onSaveCase = {},
    )
}

@Preview(name = "16 Documento listo · tutela", widthDp = 390, heightDp = 1100)
@Composable
internal fun DocumentReadyTutelaPreview() = HakiTheme {
    DocumentReadyScreen(
        state = DocumentReadyUiState(
            generated = GeneratedPetition("TUT-261009-1015", File("preview.pdf"), PetitionDraft(kind = DocumentKind.Tutela)),
        ),
        onDownload = {}, onShare = {}, onFiling = {}, onSaveCase = {},
    )
}
