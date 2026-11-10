package com.haki.ui.chat

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Intent
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.haki.R
import com.haki.data.chat.ChatMessage
import com.haki.data.chat.ReplyDetails
import com.haki.data.chat.ReplyHint
import com.haki.data.chat.StepsCard
import com.haki.data.text
import com.haki.ui.components.HakiBotMessage
import com.haki.ui.components.HakiButton
import com.haki.ui.components.HakiButtonStyle
import com.haki.ui.components.HakiCard
import com.haki.ui.components.HakiChipGroup
import com.haki.ui.components.HakiComposer
import com.haki.ui.components.HakiNotice
import com.haki.ui.components.HakiNoticeTone
import com.haki.ui.components.HakiNumberedStep
import com.haki.ui.components.HakiOfflineNotice
import com.haki.ui.components.HakiSectionTitle
import com.haki.ui.components.HakiSentBubble
import com.haki.ui.components.HakiSuggestionChip
import com.haki.ui.components.HakiTextLink
import com.haki.ui.components.HakiTopBar
import com.haki.ui.components.HakiTopBarAction
import com.haki.ui.components.HakiTypingIndicator
import com.haki.ui.components.appLocale
import com.haki.ui.components.displayCase
import com.haki.ui.rights.resolve
import com.haki.ui.theme.HakiTheme

@Composable
fun ChatDestination(
    onBack: () -> Unit,
    onPreparePetition: () -> Unit,
    onPrepareTutela: () -> Unit,
    viewModel: ChatViewModel = viewModel(factory = ChatViewModel.Factory),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val dictation = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        val spoken = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()
        if (result.resultCode == Activity.RESULT_OK && !spoken.isNullOrBlank()) viewModel.onDictated(spoken)
    }
    val prompt = stringResource(R.string.chat_dictation_prompt)
    val language = appLocale().toLanguageTag()

    ChatScreen(
        state = state,
        actions = ChatActions(
            onBack = onBack,
            onDraftChange = viewModel::onDraftChange,
            onSend = viewModel::send,
            onSuggestion = viewModel::sendSuggestion,
            onVoice = {
                val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
                    .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                    .putExtra(RecognizerIntent.EXTRA_LANGUAGE, language)
                    .putExtra(RecognizerIntent.EXTRA_PROMPT, prompt)
                try {
                    dictation.launch(intent)
                } catch (_: ActivityNotFoundException) {
                    viewModel.onDictationUnavailable()
                }
            },
            onRetry = viewModel::retry,
            onDelete = viewModel::clearConversation,
            onPreparePetition = onPreparePetition,
            onPrepareTutela = onPrepareTutela,
        ),
    )
}

class ChatActions(
    val onBack: () -> Unit = {},
    val onDraftChange: (String) -> Unit = {},
    val onSend: () -> Unit = {},
    val onSuggestion: (String) -> Unit = {},
    val onVoice: () -> Unit = {},
    val onRetry: (Long) -> Unit = {},
    val onDelete: () -> Unit = {},
    val onPreparePetition: () -> Unit = {},
    val onPrepareTutela: () -> Unit = {},
)

/** 10 · Chat vacío y 11 · Chat con respuesta. El compositor queda siempre abajo. */
@Composable
fun ChatScreen(
    state: ChatUiState,
    actions: ChatActions,
    modifier: Modifier = Modifier,
) {
    val spacing = HakiTheme.spacing
    val composerFocus = remember { FocusRequester() }
    val focusComposer: () -> Unit = { composerFocus.requestFocus() }
    var confirmDelete by rememberSaveable { mutableStateOf(false) }

    Column(
        modifier
            .fillMaxSize()
            .background(HakiTheme.colors.background),
    ) {
        if (state.isEmpty) {
            HakiTopBar(title = stringResource(R.string.chat_title), subtitle = stringResource(R.string.chat_subtitle))
        } else {
            HakiTopBar(
                title = stringResource(R.string.chat_title_active),
                subtitle = stringResource(R.string.chat_subtitle_active),
                onBack = actions.onBack,
                action = HakiTopBarAction(R.drawable.ic_trash_2, stringResource(R.string.chat_delete)) {
                    confirmDelete = true
                },
            )
        }
        AnimatedVisibility(
            visible = state.isOffline,
            enter = fadeIn(tween(HakiTheme.motion.mediumMillis)) + expandVertically(),
            exit = fadeOut(tween(HakiTheme.motion.fastMillis)) + shrinkVertically(),
        ) {
            HakiOfflineNotice(Modifier.padding(start = spacing.screenHorizontal, end = spacing.screenHorizontal, bottom = spacing.s8))
        }
        if (state.isEmpty) {
            EmptyChat(
                onSuggestion = actions.onSuggestion,
                onOtherProblem = focusComposer,
                modifier = Modifier.weight(1f),
            )
        } else {
            Conversation(
                state = state,
                onRetry = actions.onRetry,
                onFollowUp = focusComposer,
                onPreparePetition = actions.onPreparePetition,
                onPrepareTutela = actions.onPrepareTutela,
                modifier = Modifier.weight(1f),
            )
        }
        Column(
            modifier = Modifier.padding(start = spacing.screenHorizontal, end = spacing.screenHorizontal, bottom = spacing.s12),
            verticalArrangement = Arrangement.spacedBy(spacing.s8),
        ) {
            if (state.dictationUnavailable) {
                HakiNotice(
                    title = stringResource(R.string.chat_dictation_unavailable),
                    tone = HakiNoticeTone.Warning,
                    icon = R.drawable.ic_mic,
                    announce = true,
                )
            }
            HakiComposer(
                value = state.draft,
                onValueChange = actions.onDraftChange,
                onSend = actions.onSend,
                onVoice = actions.onVoice,
                enabled = !state.waiting,
                focusRequester = composerFocus,
            )
        }
    }

    if (confirmDelete) {
        DeleteChatDialog(
            onConfirm = {
                confirmDelete = false
                actions.onDelete()
            },
            onDismiss = { confirmDelete = false },
        )
    }
}

/**
 * Chat vacío: saludo, sugerencias y aviso de privacidad arriba; la frase "Tus mensajes aparecerán
 * aquí" centrada en el espacio libre, como en el Figma. Con texto grande todo hace scroll.
 */
@Composable
private fun EmptyChat(onSuggestion: (String) -> Unit, onOtherProblem: () -> Unit, modifier: Modifier = Modifier) {
    val spacing = HakiTheme.spacing
    val suggestions = listOf(
        stringResource(R.string.chat_suggestion_seized),
        stringResource(R.string.chat_suggestion_no_record),
        stringResource(R.string.chat_suggestion_ticket),
    )
    BoxWithConstraints(modifier.fillMaxWidth()) {
        val minHeight = maxHeight
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .heightIn(min = minHeight)
                .padding(start = spacing.screenHorizontal, end = spacing.screenHorizontal, top = spacing.s10, bottom = spacing.s14),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(spacing.s14)) {
                HakiBotMessage(stringResource(R.string.chat_greeting), intro = true)
                HakiSectionTitle(stringResource(R.string.chat_start_here))
                HakiChipGroup {
                    suggestions.forEach { text -> HakiSuggestionChip(text = text, onClick = { onSuggestion(text) }) }
                    // "Otro problema" no tiene un relato listo: abre el teclado para escribirlo.
                    HakiSuggestionChip(text = stringResource(R.string.chat_suggestion_other), onClick = onOtherProblem)
                }
                HakiNotice(
                    title = stringResource(R.string.chat_privacy_title),
                    body = stringResource(R.string.chat_privacy_body),
                    icon = R.drawable.ic_lock,
                )
            }
            Text(
                text = stringResource(R.string.chat_empty),
                modifier = Modifier.padding(top = spacing.s14),
                style = HakiTheme.typography.description,
                color = HakiTheme.colors.inkMuted,
            )
            Spacer(Modifier)
        }
    }
}

@Composable
private fun Conversation(
    state: ChatUiState,
    onRetry: (Long) -> Unit,
    onFollowUp: () -> Unit,
    onPreparePetition: () -> Unit,
    onPrepareTutela: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = HakiTheme.spacing
    val listState = rememberLazyListState()
    val itemCount = state.messages.size + if (state.waiting) 1 else 0
    // Al llegar un mensaje se muestra su comienzo: las respuestas largas se leen desde arriba.
    LaunchedEffect(itemCount) {
        if (itemCount > 0) listState.animateScrollToItem(itemCount - 1)
    }
    LazyColumn(
        modifier = modifier,
        state = listState,
        contentPadding = PaddingValues(
            start = spacing.screenHorizontal,
            end = spacing.screenHorizontal,
            top = spacing.s6,
            bottom = spacing.s16,
        ),
        verticalArrangement = Arrangement.spacedBy(spacing.s10),
    ) {
        items(state.messages, key = { it.id }, contentType = { it::class }) { message ->
            when (message) {
                is ChatMessage.FromUser -> UserMessage(message, onRetry = { onRetry(message.id) })
                is ChatMessage.FromHaki -> HakiReply(message, onFollowUp, onPreparePetition, onPrepareTutela)
            }
        }
        if (state.waiting) {
            item(key = "typing", contentType = "typing") { HakiTypingIndicator() }
        }
    }
}

@Composable
private fun UserMessage(message: ChatMessage.FromUser, onRetry: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(HakiTheme.spacing.s8)) {
        HakiSentBubble(message.text)
        if (message.failed) {
            HakiNotice(
                title = stringResource(if (message.limitReached) R.string.chat_limit_title else R.string.chat_send_failed_title),
                body = stringResource(if (message.limitReached) R.string.chat_limit_body else R.string.chat_send_failed_body),
                tone = HakiNoticeTone.Error,
                actionLabel = stringResource(R.string.state_retry),
                onAction = onRetry,
            )
        }
    }
}

/** Respuesta de Haki con sus partes opcionales, en el orden del Figma. */
@Composable
private fun HakiReply(
    message: ChatMessage.FromHaki,
    onFollowUp: () -> Unit,
    onPreparePetition: () -> Unit,
    onPrepareTutela: () -> Unit,
) {
    val details = message.details
    Column(verticalArrangement = Arrangement.spacedBy(HakiTheme.spacing.s10)) {
        HakiBotMessage(message.text.resolve())
        if (details == null) return@Column
        details.card?.let { card ->
            HakiCard {
                Text(
                    text = card.title.resolve().displayCase(),
                    modifier = Modifier.semantics { heading() },
                    style = HakiTheme.typography.cardHeading,
                    color = HakiTheme.colors.ink,
                )
                card.steps.forEachIndexed { index, step ->
                    HakiNumberedStep(number = index + 1, text = step.resolve(), accent = false)
                }
            }
        }
        details.urgency?.let {
            HakiNotice(it.title.resolve(), body = it.body.resolve(), tone = HakiNoticeTone.Warning, icon = R.drawable.ic_clock)
        }
        details.source?.let {
            HakiNotice(it.title.resolve(), body = it.body.resolve(), icon = R.drawable.ic_book_open)
        }
        details.followUp?.let {
            HakiSuggestionChip(text = it.resolve(), onClick = onFollowUp, emphasized = true)
        }
        if (details.offersPetition) {
            HakiButton(
                text = stringResource(R.string.chat_prepare_petition),
                onClick = onPreparePetition,
                icon = R.drawable.ic_file_plus,
            )
        }
        // Si Haki ofrece las dos, la petición va primero y la tutela queda como alternativa.
        if (details.offersTutela) {
            HakiButton(
                text = stringResource(R.string.chat_prepare_tutela),
                onClick = onPrepareTutela,
                style = if (details.offersPetition) HakiButtonStyle.Secondary else HakiButtonStyle.Primary,
                icon = R.drawable.ic_shield_check,
            )
        }
    }
}

@Composable
private fun DeleteChatDialog(onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = HakiTheme.colors.surface,
        shape = HakiTheme.shapes.cardLarge,
        title = {
            Text(
                stringResource(R.string.chat_delete_title).displayCase(),
                style = HakiTheme.typography.cardHeading,
                color = HakiTheme.colors.ink,
            )
        },
        text = {
            Text(stringResource(R.string.chat_delete_body), style = HakiTheme.typography.body, color = HakiTheme.colors.inkMuted)
        },
        confirmButton = {
            HakiTextLink(text = stringResource(R.string.chat_delete_confirm), onClick = onConfirm, wrapContent = true)
        },
        dismissButton = {
            HakiTextLink(text = stringResource(R.string.action_cancel), onClick = onDismiss, wrapContent = true)
        },
    )
}

private val PreviewConversation = listOf(
    ChatMessage.FromUser(1, "Hoy la policía me quitó los dulces que vendía en la Jiménez y no me dieron ningún papel."),
    ChatMessage.FromHaki(
        2,
        text(R.string.chat_sample_reply),
        ReplyDetails(
            card = StepsCard(
                text(R.string.chat_card_what_to_do),
                listOf(text(R.string.chat_what_to_do_1), text(R.string.chat_what_to_do_2), text(R.string.chat_what_to_do_3)),
            ),
            urgency = ReplyHint(text(R.string.chat_urgency_title), text(R.string.chat_urgency_body)),
            source = ReplyHint(text(R.string.chat_source_title), text(R.string.chat_source_body)),
            followUp = text(R.string.chat_suggestion_number),
            offersPetition = true,
        ),
    ),
)

@Preview(name = "10 Chat vacío", widthDp = 390, heightDp = 760)
@Composable
internal fun ChatEmptyPreview() = HakiTheme {
    ChatScreen(ChatUiState(), ChatActions())
}

@Preview(name = "11 Chat con respuesta", widthDp = 390, heightDp = 1200)
@Composable
internal fun ChatConversationPreview() = HakiTheme {
    ChatScreen(ChatUiState(messages = PreviewConversation), ChatActions())
}

@Preview(name = "11 Chat · sin conexión", widthDp = 390, heightDp = 760)
@Composable
internal fun ChatOfflinePreview() = HakiTheme {
    ChatScreen(
        ChatUiState(
            messages = listOf(ChatMessage.FromUser(1, "Me quitaron la mercancía en la Jiménez.", failed = true)),
            isOffline = true,
        ),
        ChatActions(),
    )
}
