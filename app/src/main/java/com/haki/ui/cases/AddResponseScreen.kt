// 18 · Agregar respuesta: fotos, PDF o texto de lo que contestó la entidad.
package com.haki.ui.cases

import android.content.Context
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.tooling.preview.Preview
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.haki.R
import com.haki.ui.components.HakiButton
import com.haki.ui.components.HakiCard
import com.haki.ui.components.HakiCardShadow
import com.haki.ui.components.HakiCardTone
import com.haki.ui.components.HakiFormLayout
import com.haki.ui.components.HakiIcon
import com.haki.ui.components.HakiIconButton
import com.haki.ui.components.HakiMiniButton
import com.haki.ui.components.HakiNotice
import com.haki.ui.components.HakiNoticeTone
import com.haki.ui.components.HakiOfflineNotice
import com.haki.ui.components.HakiSectionTitle
import com.haki.ui.components.HakiSelectField
import com.haki.ui.components.HakiTextField
import com.haki.ui.components.HakiTopBar
import com.haki.ui.components.HakiTopBarAction
import com.haki.ui.components.appLocale
import com.haki.ui.petition.HakiDateDialog
import com.haki.ui.theme.HakiTheme
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.TimeZone

@Composable
fun AddResponseDestination(
    onBack: () -> Unit,
    onExplained: (String) -> Unit,
    viewModel: AddResponseViewModel = viewModel(factory = AddResponseViewModel.Factory),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    LaunchedEffect(state.explained) {
        if (state.explained) {
            viewModel.onExplainedHandled()
            state.caseNumber?.let(onExplained)
        }
    }
    // La cámara escribe en un archivo de la caché compartido por FileProvider; no requiere permisos.
    var pendingPhoto by rememberSaveable { mutableStateOf<String?>(null) }
    val camera = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { saved ->
        val uri = pendingPhoto
        if (saved && uri != null) viewModel.onAttachment(uri)
        pendingPhoto = null
    }
    val document = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) viewModel.onAttachment(uri.toString())
    }

    AddResponseScreen(
        state = state,
        onBack = onBack,
        onCamera = {
            val uri = newPhotoUri(context)
            pendingPhoto = uri.toString()
            camera.launch(uri)
        },
        onFile = { document.launch(arrayOf("image/*", "application/pdf")) },
        onRemoveAttachment = viewModel::onRemoveAttachment,
        onText = viewModel::onText,
        onDate = viewModel::onDate,
        onAnalyze = viewModel::analyze,
    )
}

/** Archivo temporal donde la cámara guarda la foto. */
private fun newPhotoUri(context: Context): Uri {
    val folder = File(context.cacheDir, "responses").apply { mkdirs() }
    val file = File(folder, "respuesta-${System.currentTimeMillis()}.jpg")
    return FileProvider.getUriForFile(context, "${context.packageName}.files", file)
}

@Composable
fun AddResponseScreen(
    state: AddResponseUiState,
    onBack: () -> Unit,
    onCamera: () -> Unit,
    onFile: () -> Unit,
    onRemoveAttachment: (Int) -> Unit,
    onText: (String) -> Unit,
    onDate: (Long) -> Unit,
    onAnalyze: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = HakiTheme.spacing
    val colors = HakiTheme.colors
    val locale = appLocale()
    var showDate by rememberSaveable { mutableStateOf(false) }
    val full = state.attachments.size >= AddResponseViewModel.MAX_ATTACHMENTS

    HakiFormLayout(
        modifier = modifier,
        topBar = {
            HakiTopBar(
                title = stringResource(if (state.isTutela) R.string.add_decision_title else R.string.add_response_title),
                subtitle = state.caseNumber?.let { stringResource(R.string.add_response_subtitle, it) }
                    ?: stringResource(R.string.add_response_subtitle_external),
                onBack = onBack,
                action = HakiTopBarAction(R.drawable.ic_x_circle, stringResource(R.string.cd_close), onBack),
            )
        },
        contentTopPadding = spacing.s8,
        bottomPadding = spacing.s18,
        primaryActions = {
            if (state.isOffline) HakiOfflineNotice(onRetry = onAnalyze)
            if (state.failed) {
                HakiNotice(
                    title = stringResource(R.string.add_response_failed_title),
                    body = stringResource(R.string.add_response_failed_body),
                    tone = HakiNoticeTone.Error,
                )
            }
            if (state.limitReached) {
                HakiNotice(
                    title = stringResource(R.string.add_response_limit_title),
                    body = stringResource(R.string.add_response_limit_body),
                    tone = HakiNoticeTone.Warning,
                    announce = true,
                )
            }
            HakiButton(
                text = stringResource(R.string.add_response_understand),
                onClick = onAnalyze,
                icon = R.drawable.ic_sparkles,
                enabled = state.canAnalyze,
                loading = state.analyzing,
            )
        },
    ) {
        Text(
            stringResource(if (state.isTutela) R.string.add_decision_intro else R.string.add_response_intro),
            style = HakiTheme.typography.body,
            color = colors.ink,
        )
        HakiSectionTitle(stringResource(R.string.add_response_file_section))
        HakiCard(tone = HakiCardTone.Peach, large = true, shadow = HakiCardShadow.Soft) {
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(spacing.s10)) {
                Text(
                    stringResource(R.string.add_response_upload_glyph),
                    modifier = Modifier.clearAndSetSemantics {},
                    style = HakiTheme.typography.glyph,
                    color = colors.accent,
                )
                Text(stringResource(R.string.add_response_upload_title), style = HakiTheme.typography.confirmationTitle, color = colors.ink)
                Row(horizontalArrangement = Arrangement.spacedBy(spacing.s8)) {
                    HakiMiniButton(text = stringResource(R.string.add_response_camera), onClick = onCamera, enabled = !full)
                    HakiMiniButton(text = stringResource(R.string.add_response_file), onClick = onFile, secondary = true, enabled = !full)
                }
            }
        }
        state.attachments.forEachIndexed { index, _ ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(spacing.s10), verticalAlignment = Alignment.CenterVertically) {
                HakiIcon(R.drawable.ic_file, null, tint = colors.inkMuted)
                Text(
                    stringResource(R.string.add_response_page, index + 1),
                    modifier = Modifier.weight(1f),
                    style = HakiTheme.typography.description,
                    color = colors.ink,
                )
                HakiIconButton(
                    icon = R.drawable.ic_x_circle,
                    contentDescription = stringResource(R.string.cd_remove_page, index + 1),
                    onClick = { onRemoveAttachment(index) },
                )
            }
        }
        HakiSectionTitle(stringResource(R.string.add_response_text_section), trailing = stringResource(R.string.petition_optional))
        HakiTextField(
            value = state.text,
            onValueChange = onText,
            label = stringResource(if (state.isTutela) R.string.field_decision_text else R.string.field_response_text),
            placeholder = stringResource(R.string.field_response_text_placeholder),
            singleLine = false,
            minLines = 3,
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Default),
        )
        HakiSelectField(
            value = SimpleDateFormat("dd/MM/yyyy", locale).apply { timeZone = TimeZone.getTimeZone("UTC") }.format(Date(state.receivedUtcMillis)),
            label = stringResource(if (state.isTutela) R.string.field_decision_date else R.string.field_response_date),
            icon = R.drawable.ic_calendar,
            onClick = { showDate = true },
        )
        HakiNotice(
            title = stringResource(R.string.add_response_check_title),
            body = stringResource(R.string.add_response_check_body),
            icon = R.drawable.ic_eye,
        )
        val ready = when {
            state.attachments.isNotEmpty() ->
                pluralStringResource(R.plurals.add_response_pages_ready, state.attachments.size, state.attachments.size)
            state.text.isNotBlank() -> stringResource(R.string.add_response_text_ready)
            else -> null
        }
        if (ready != null) Text(ready, style = HakiTheme.typography.fieldLabel, color = colors.onSuccess)
    }

    if (showDate) {
        HakiDateDialog(
            initialUtcMillis = state.receivedUtcMillis,
            onConfirm = {
                onDate(it)
                showDate = false
            },
            onDismiss = { showDate = false },
        )
    }
}

@Preview(name = "18 Agregar respuesta", widthDp = 390, heightDp = 900)
@Composable
internal fun AddResponsePreview() = HakiTheme {
    AddResponseScreen(
        state = AddResponseUiState("HAK-260925", attachments = listOf("content://preview/1"), receivedUtcMillis = 1_790_294_400_000L),
        onBack = {}, onCamera = {}, onFile = {}, onRemoveAttachment = {}, onText = {}, onDate = {}, onAnalyze = {},
    )
}
