// 12 a 15 · Nueva petición o tutela, en cuatro pasos.
package com.haki.ui.petition

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.autofill.ContentType
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.haki.R
import com.haki.data.petition.FundamentalRight
import com.haki.data.petition.DocumentKind
import com.haki.data.petition.Authority
import com.haki.data.petition.Entity
import com.haki.data.petition.IdType
import com.haki.data.petition.LegalTopic
import com.haki.data.petition.PetitionDraft
import com.haki.data.petition.PetitionGoal
import com.haki.data.petition.PetitionText
import com.haki.data.petition.ReplyChannel
import com.haki.ui.auth.PhoneVisualTransformation
import com.haki.ui.components.HakiButton
import com.haki.ui.components.HakiButtonStyle
import com.haki.ui.components.HakiCard
import com.haki.ui.components.HakiCardShadow
import com.haki.ui.components.HakiCardTone
import com.haki.ui.components.HakiCheckItem
import com.haki.ui.components.HakiCheckOption
import com.haki.ui.components.HakiCheckRow
import com.haki.ui.components.HakiChipGroup
import com.haki.ui.components.HakiFilterChip
import com.haki.ui.components.HakiFormLayout
import com.haki.ui.components.HakiIcon
import com.haki.ui.components.HakiIconButton
import com.haki.ui.components.HakiNotice
import com.haki.ui.components.HakiNoticeTone
import com.haki.ui.components.HakiSectionTitle
import com.haki.ui.components.HakiSelectField
import com.haki.ui.components.HakiStepProgress
import com.haki.ui.components.HakiTextField
import com.haki.ui.components.HakiTopBar
import com.haki.ui.components.HakiTopBarAction
import com.haki.ui.components.appLocale
import com.haki.ui.components.displayCase
import com.haki.ui.theme.HakiTheme

@Composable
fun PetitionDestination(
    onExit: () -> Unit,
    onGenerated: () -> Unit,
    onSignUp: () -> Unit,
    onSignIn: () -> Unit,
    viewModel: PetitionViewModel = viewModel(factory = PetitionViewModel.Factory),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val locale = appLocale()
    LaunchedEffect(state.generated) {
        if (state.generated) {
            viewModel.onGeneratedHandled()
            onGenerated()
        }
    }
    // Atrás del sistema: paso anterior; en el paso 1 sale del flujo (lo maneja la navegación).
    BackHandler(enabled = state.step > 1) { viewModel.back() }

    val photosLeft = PetitionDraft.MAX_PHOTOS - state.draft.photos.size
    val pickMany = rememberLauncherForActivityResult(
        ActivityResultContracts.PickMultipleVisualMedia(PetitionDraft.MAX_PHOTOS),
    ) { uris -> viewModel.onPhotosPicked(uris.map { it.toString() }) }
    val pickOne = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) viewModel.onPhotosPicked(listOf(uri.toString()))
    }
    val imagesOnly = PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)

    PetitionScreen(
        state = state,
        actions = PetitionActions(
            onBack = { if (!viewModel.back()) onExit() },
            onClose = onExit,
            onSaveDraft = viewModel::saveDraft,
            onNext = { viewModel.next(locale) },
            onGoal = viewModel::onGoal,
            onEntity = viewModel::onEntity,
            onEntityText = viewModel::onEntityText,
            onPrivateEntity = viewModel::onPrivateEntity,
            onSubject = viewModel::onSubject,
            onFact = viewModel::onFact,
            onAddFact = viewModel::onAddFact,
            onRemoveFact = viewModel::onRemoveFact,
            onRequest = viewModel::onRequest,
            onAddRequest = viewModel::onAddRequest,
            onRemoveRequest = viewModel::onRemoveRequest,
            onTopic = viewModel::onTopic,
            onAnnex = viewModel::onAnnex,
            onAddAnnex = viewModel::onAddAnnex,
            onRemoveAnnex = viewModel::onRemoveAnnex,
            onIdType = viewModel::onIdType,
            onIdNumber = viewModel::onIdNumber,
            onIdCity = viewModel::onIdCity,
            onBehalf = viewModel::onBehalf,
            onDate = viewModel::onDate,
            onTime = viewModel::onTime,
            onPlace = viewModel::onPlace,
            onAuthority = viewModel::onAuthority,
            onGoods = viewModel::onGoods,
            onNoRecord = viewModel::onNoRecord,
            onWitnessesChecked = viewModel::onWitnessesChecked,
            onWitnessCount = viewModel::onWitnessCount,
            onAttachPhoto = { if (photosLeft > 1) pickMany.launch(imagesOnly) else pickOne.launch(imagesOnly) },
            onRemovePhoto = viewModel::onRemovePhoto,
            onEditFacts = viewModel::editFacts,
            onName = viewModel::onName,
            onPhone = viewModel::onPhone,
            onChannel = viewModel::onChannel,
            onContact = viewModel::onContact,
            onAuthorized = viewModel::onAuthorized,
            onRight = viewModel::onRight,
            onCourt = viewModel::onCourt,
            onEntityContact = viewModel::onEntityContact,
            onProvisionalMeasure = viewModel::onProvisionalMeasure,
            onSworn = viewModel::onSworn,
            onEditParties = viewModel::editParties,
        ),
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

class PetitionActions(
    val onBack: () -> Unit = {},
    val onClose: () -> Unit = {},
    val onSaveDraft: () -> Unit = {},
    val onNext: () -> Unit = {},
    val onGoal: (PetitionGoal) -> Unit = {},
    val onEntity: (Entity) -> Unit = {},
    val onEntityText: (String) -> Unit = {},
    val onPrivateEntity: (Boolean) -> Unit = {},
    val onSubject: (String) -> Unit = {},
    val onFact: (Int, String) -> Unit = { _, _ -> },
    val onAddFact: () -> Unit = {},
    val onRemoveFact: (Int) -> Unit = {},
    val onRequest: (Int, String) -> Unit = { _, _ -> },
    val onAddRequest: () -> Unit = {},
    val onRemoveRequest: (Int) -> Unit = {},
    val onTopic: (LegalTopic) -> Unit = {},
    val onAnnex: (Int, String) -> Unit = { _, _ -> },
    val onAddAnnex: () -> Unit = {},
    val onRemoveAnnex: (Int) -> Unit = {},
    val onIdType: (IdType) -> Unit = {},
    val onIdNumber: (String) -> Unit = {},
    val onIdCity: (String) -> Unit = {},
    val onBehalf: (String) -> Unit = {},
    val onDate: (Long) -> Unit = {},
    val onTime: (Int, Int) -> Unit = { _, _ -> },
    val onPlace: (String) -> Unit = {},
    val onAuthority: (Authority) -> Unit = {},
    val onGoods: (String) -> Unit = {},
    val onNoRecord: (Boolean) -> Unit = {},
    val onWitnessesChecked: (Boolean) -> Unit = {},
    val onWitnessCount: (Int) -> Unit = {},
    val onAttachPhoto: () -> Unit = {},
    val onRemovePhoto: (Int) -> Unit = {},
    val onEditFacts: () -> Unit = {},
    val onName: (String) -> Unit = {},
    val onPhone: (String) -> Unit = {},
    val onChannel: (ReplyChannel) -> Unit = {},
    val onContact: (String) -> Unit = {},
    val onAuthorized: (Boolean) -> Unit = {},
    // Tutela
    val onRight: (FundamentalRight) -> Unit = {},
    val onCourt: (String) -> Unit = {},
    val onEntityContact: (String) -> Unit = {},
    val onProvisionalMeasure: (String) -> Unit = {},
    val onSworn: (Boolean) -> Unit = {},
    val onEditParties: () -> Unit = {},
)

@Composable
fun PetitionScreen(state: PetitionUiState, actions: PetitionActions, modifier: Modifier = Modifier) {
    val spacing = HakiTheme.spacing
    val motion = HakiTheme.motion
    val scroll = rememberScrollState()
    val resources = LocalResources.current
    val locale = appLocale()
    val text = remember(resources, locale) { PetitionText(resources, locale) }
    LaunchedEffect(state.step) { scroll.scrollTo(0) }

    val tutela = state.draft.isTutela
    val question = stringResource(
        when (state.step) {
            1 -> if (tutela) R.string.tutela_step1_question else R.string.petition_step1_question
            2 -> when {
                tutela -> R.string.tutela_step2_question
                state.draft.isFree -> R.string.petition_free_step2_question
                else -> R.string.petition_step2_question
            }
            3 -> R.string.petition_step3_question
            else -> if (tutela) R.string.tutela_step4_question else R.string.petition_step4_question
        },
    )
    HakiFormLayout(
        modifier = modifier,
        topBar = {
            Column {
                HakiTopBar(
                    title = stringResource(if (tutela) R.string.tutela_title else R.string.petition_title),
                    onBack = actions.onBack,
                    action = if (state.step == 1) {
                        HakiTopBarAction(R.drawable.ic_x_circle, stringResource(R.string.cd_close), actions.onClose)
                    } else {
                        HakiTopBarAction(R.drawable.ic_save, stringResource(R.string.cd_save_draft), actions.onSaveDraft)
                    },
                )
                HakiStepProgress(current = state.step, question = question)
            }
        },
        contentTopPadding = spacing.s2,
        contentGap = if (state.step == 3) spacing.s8 else spacing.s10,
        bottomPadding = spacing.s18,
        scrollState = scroll,
        primaryActions = {
            if (state.generateFailed) {
                HakiNotice(
                    title = stringResource(R.string.petition_generate_failed_title),
                    body = stringResource(R.string.petition_generate_failed_body),
                    tone = HakiNoticeTone.Error,
                )
            }
            HakiButton(
                text = stringResource(
                    when (state.step) {
                        1 -> R.string.action_continue
                        2 -> R.string.petition_review_answers
                        3 -> R.string.petition_confirm_facts
                        else -> if (tutela) R.string.tutela_generate else R.string.petition_generate
                    },
                ),
                onClick = actions.onNext,
                icon = if (state.step == 4) R.drawable.ic_file_check else R.drawable.ic_arrow_right,
                enabled = state.canContinue,
                loading = state.generating,
            )
        },
    ) {
        if (state.draftSaved) {
            HakiNotice(title = stringResource(R.string.petition_draft_saved), tone = HakiNoticeTone.Success, announce = true)
        }
        AnimatedContent(
            targetState = state.step,
            transitionSpec = {
                val direction = if (targetState > initialState) 1 else -1
                (fadeIn(tween(motion.mediumMillis)) + slideInHorizontally(tween(motion.mediumMillis)) { direction * it / 10 })
                    .togetherWith(fadeOut(tween(motion.fastMillis)))
            },
            label = "petitionStep",
        ) { step ->
            Column(verticalArrangement = Arrangement.spacedBy(if (step == 3) spacing.s8 else spacing.s10)) {
                when {
                    step == 4 -> StepContact(state, text, actions)
                    tutela -> when (step) {
                        1 -> TutelaStepParties(state, text, actions)
                        2 -> TutelaStepFacts(state, actions)
                        else -> TutelaStepReview(state, text, actions)
                    }
                    step == 1 -> StepGoal(state, text, actions)
                    step == 2 -> if (state.draft.isFree) StepFreeFacts(state, actions) else StepFacts(state, text, actions)
                    else -> if (state.draft.isFree) StepFreeReview(state, text, actions) else StepReview(state, text, actions)
                }
            }
        }
    }
}

/** Paso 1: qué pide la persona y a qué entidad. */
@Composable
private fun StepGoal(state: PetitionUiState, text: PetitionText, actions: PetitionActions) {
    val goals = listOf(
        Triple(PetitionGoal.Record, R.string.petition_goal_record, R.string.petition_goal_record_hint),
        Triple(PetitionGoal.ReturnGoods, R.string.petition_goal_return, null),
        Triple(PetitionGoal.Explain, R.string.petition_goal_explain, null),
        Triple(PetitionGoal.NotSure, R.string.petition_goal_not_sure, null),
        Triple(PetitionGoal.Free, R.string.petition_goal_free, R.string.petition_goal_free_hint),
    )
    Text(stringResource(R.string.petition_step1_intro), style = HakiTheme.typography.body, color = HakiTheme.colors.inkMuted)
    Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(HakiTheme.spacing.s10)) {
        goals.forEach { (goal, title, hint) ->
            val checked = state.draft.goal == goal
            HakiCheckOption(
                title = stringResource(title),
                description = hint?.let { stringResource(it) },
                checked = checked,
                onCheckedChange = { actions.onGoal(goal) },
                singleChoice = true,
                checkedTone = HakiCardTone.Peach,
                large = checked,
            )
        }
    }
    if (state.draft.isFree) {
        FreeAddressee(state, actions)
    } else {
        HakiSectionTitle(stringResource(R.string.petition_suggested_entity))
        HakiCard {
            Text(text.entityName(state.draft.entity), style = HakiTheme.typography.cardTitle, color = HakiTheme.colors.ink)
            Text(stringResource(R.string.petition_entity_body), style = HakiTheme.typography.description, color = HakiTheme.colors.inkMuted)
        }
    }
    if (state.isGuest) {
        HakiNotice(title = stringResource(R.string.petition_guest_title), body = stringResource(R.string.petition_guest_body))
    }
}

/** Paso 2: fecha, lugar, autoridad, mercancía, testigos y fotos. */
@Composable
private fun StepFacts(state: PetitionUiState, text: PetitionText, actions: PetitionActions) {
    val draft = state.draft
    val errors = state.errors
    val spacing = HakiTheme.spacing
    var showDate by rememberSaveable { mutableStateOf(false) }
    var showTime by rememberSaveable { mutableStateOf(false) }
    var showAuthority by rememberSaveable { mutableStateOf(false) }

    Row(horizontalArrangement = Arrangement.spacedBy(spacing.s10)) {
        HakiSelectField(
            value = draft.dateUtcMillis?.let(text::shortDate),
            label = stringResource(R.string.field_date),
            icon = R.drawable.ic_calendar,
            onClick = { showDate = true },
            modifier = Modifier.weight(1f),
            placeholder = stringResource(R.string.field_date_placeholder),
            errorMessage = errors.date?.let { stringResource(it) },
        )
        HakiSelectField(
            value = if (draft.hour != null && draft.minute != null) text.time(draft.hour, draft.minute) else null,
            label = stringResource(R.string.field_time),
            icon = R.drawable.ic_clock,
            onClick = { showTime = true },
            modifier = Modifier.weight(1f),
            placeholder = stringResource(R.string.field_time_placeholder),
        )
    }
    HakiTextField(
        value = draft.place,
        onValueChange = actions.onPlace,
        label = stringResource(R.string.field_place),
        placeholder = stringResource(R.string.field_place_placeholder),
        trailingIcon = R.drawable.ic_map_pin,
        errorMessage = errors.place?.let { stringResource(it) },
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Next),
        contentType = ContentType.AddressStreet,
    )
    HakiSelectField(
        value = draft.authority?.let(text::authorityLabel),
        label = stringResource(R.string.field_authority),
        icon = R.drawable.ic_chevron_down,
        onClick = { showAuthority = true },
        placeholder = stringResource(R.string.field_authority_placeholder),
        errorMessage = errors.authority?.let { stringResource(it) },
    )
    HakiTextField(
        value = draft.goods,
        onValueChange = actions.onGoods,
        label = stringResource(R.string.field_goods),
        placeholder = stringResource(R.string.field_goods_placeholder),
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Done),
    )
    // Las dos tarjetas comparten alto, como en el Figma, aunque el contador agrande la de testigos.
    Row(
        modifier = Modifier.height(IntrinsicSize.Min),
        horizontalArrangement = Arrangement.spacedBy(spacing.s10),
    ) {
        HakiCheckOption(
            title = stringResource(R.string.petition_no_record),
            checked = draft.noRecord,
            onCheckedChange = actions.onNoRecord,
            checkedTone = HakiCardTone.Error,
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight(),
        )
        WitnessCard(
            count = draft.witnesses,
            onCheckedChange = actions.onWitnessesChecked,
            onCountChange = actions.onWitnessCount,
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight(),
        )
    }
    HakiSectionTitle(stringResource(R.string.petition_evidence), trailing = stringResource(R.string.petition_optional))
    draft.photos.forEachIndexed { index, _ ->
        PhotoRow(index = index, onRemove = { actions.onRemovePhoto(index) })
    }
    HakiButton(
        text = stringResource(R.string.petition_attach_photo),
        onClick = actions.onAttachPhoto,
        style = HakiButtonStyle.Secondary,
        icon = R.drawable.ic_camera,
        enabled = draft.photos.size < PetitionDraft.MAX_PHOTOS,
    )

    if (showDate) {
        HakiDateDialog(
            initialUtcMillis = draft.dateUtcMillis,
            onConfirm = {
                actions.onDate(it)
                showDate = false
            },
            onDismiss = { showDate = false },
        )
    }
    if (showTime) {
        HakiTimeDialog(
            initialHour = draft.hour,
            initialMinute = draft.minute,
            onConfirm = { hour, minute ->
                actions.onTime(hour, minute)
                showTime = false
            },
            onDismiss = { showTime = false },
        )
    }
    if (showAuthority) {
        HakiChoiceDialog(
            title = stringResource(R.string.choose_authority_title),
            options = Authority.entries.map { it to text.authorityLabel(it) },
            selected = draft.authority,
            onSelect = {
                actions.onAuthority(it)
                showAuthority = false
            },
            onDismiss = { showAuthority = false },
        )
    }
}

/** "Sí hubo testigos": casilla que abre un contador de 1 a 10. */
@Composable
private fun WitnessCard(count: Int, onCheckedChange: (Boolean) -> Unit, onCountChange: (Int) -> Unit, modifier: Modifier = Modifier) {
    val checked = count > 0
    HakiCard(modifier = modifier) {
        Column(
            Modifier
                .clip(HakiTheme.shapes.small)
                .toggleable(value = checked, role = Role.Checkbox, onValueChange = onCheckedChange)
                .heightIn(min = HakiTheme.sizes.checkbox),
        ) {
            HakiCheckItem(
                title = stringResource(R.string.petition_witnesses),
                description = if (checked) pluralStringResource(R.plurals.petition_witness_count, count, count) else null,
                checked = checked,
                announceState = false,
            )
        }
        if (checked) {
            Row(horizontalArrangement = Arrangement.spacedBy(HakiTheme.spacing.s8), verticalAlignment = Alignment.CenterVertically) {
                HakiIconButton(
                    icon = R.drawable.ic_minus,
                    contentDescription = stringResource(R.string.cd_witness_less),
                    onClick = { onCountChange(count - 1) },
                    soft = true,
                )
                HakiIconButton(
                    icon = R.drawable.ic_plus,
                    contentDescription = stringResource(R.string.cd_witness_more),
                    onClick = { onCountChange(count + 1) },
                    soft = true,
                )
            }
        }
    }
}

/** Foto adjunta: no se muestra la imagen (evita cargar miniaturas en gama baja), solo "Anexo N". */
@Composable
internal fun PhotoRow(index: Int, onRemove: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(HakiTheme.spacing.s10),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        HakiIcon(R.drawable.ic_camera, null, tint = HakiTheme.colors.inkMuted)
        Text(
            text = stringResource(R.string.pdf_annex_title, index + 1),
            modifier = Modifier.weight(1f),
            style = HakiTheme.typography.description,
            color = HakiTheme.colors.ink,
        )
        HakiIconButton(
            icon = R.drawable.ic_x_circle,
            contentDescription = stringResource(R.string.cd_remove_photo, index + 1),
            onClick = onRemove,
        )
    }
}

/** Paso 3: revisar los hechos y la entidad. */
@Composable
private fun StepReview(state: PetitionUiState, text: PetitionText, actions: PetitionActions) {
    var showEntity by rememberSaveable { mutableStateOf(false) }
    val draft = state.draft
    HakiSectionTitle(stringResource(R.string.petition_facts), trailing = stringResource(R.string.petition_edit), onTrailingClick = actions.onEditFacts)
    HakiCard(large = true, shadow = HakiCardShadow.Soft) {
        Text(text.facts(draft), style = HakiTheme.typography.body, color = HakiTheme.colors.ink)
        Text(stringResource(R.string.petition_facts_note), style = HakiTheme.typography.caption, color = HakiTheme.colors.inkMuted)
    }
    HakiSectionTitle(stringResource(R.string.petition_entity), trailing = stringResource(R.string.petition_change), onTrailingClick = { showEntity = true })
    HakiCard {
        Text(text.entityName(draft.entity), style = HakiTheme.typography.cardTitle, color = HakiTheme.colors.ink)
        Text(
            stringResource(R.string.petition_request_line, text.request(draft.goal)),
            style = HakiTheme.typography.description,
            color = HakiTheme.colors.inkMuted,
        )
    }
    HakiNotice(title = stringResource(R.string.petition_last_word_title), body = stringResource(R.string.petition_last_word_body))

    if (showEntity) {
        HakiChoiceDialog(
            title = stringResource(R.string.choose_entity_title),
            options = Entity.entries.map { it to text.entityName(it) },
            selected = draft.entity,
            onSelect = {
                actions.onEntity(it)
                showEntity = false
            },
            onDismiss = { showEntity = false },
        )
    }
}

/** Paso 4: datos, canal de respuesta y autorización. */
@Composable
private fun StepContact(state: PetitionUiState, text: PetitionText, actions: PetitionActions) {
    val draft = state.draft
    val errors = state.errors
    if (draft.isTutela) {
        Text(stringResource(R.string.tutela_step4_intro), style = HakiTheme.typography.body, color = HakiTheme.colors.inkMuted)
    }
    HakiTextField(
        value = draft.name,
        onValueChange = actions.onName,
        label = stringResource(if (draft.isTutela) R.string.field_tutela_name else R.string.field_petition_name),
        placeholder = stringResource(R.string.field_petition_name_placeholder),
        errorMessage = errors.name?.let { stringResource(it) },
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Next),
        contentType = ContentType.PersonFullName,
    )
    HakiTextField(
        value = draft.phone,
        onValueChange = actions.onPhone,
        label = stringResource(R.string.field_phone_short),
        placeholder = stringResource(R.string.field_phone_placeholder),
        trailingIcon = R.drawable.ic_phone,
        errorMessage = errors.phone?.let { stringResource(it) },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone, imeAction = ImeAction.Next),
        visualTransformation = PhoneVisualTransformation,
        contentType = ContentType.PhoneNumber,
    )
    IdentitySection(state, text, actions)
    HakiSectionTitle(stringResource(if (draft.isTutela) R.string.tutela_notify_by else R.string.petition_reply_by))
    HakiChipGroup(selectable = true) {
        ReplyChannel.entries.forEach { channel ->
            HakiFilterChip(
                text = text.channelName(channel),
                selected = draft.channel == channel,
                onClick = { actions.onChannel(channel) },
            )
        }
    }
    val contactError = errors.contact?.let { stringResource(it) }
    when (draft.channel) {
        ReplyChannel.Email -> HakiTextField(
            value = draft.email,
            onValueChange = actions.onContact,
            label = stringResource(R.string.field_reply_email),
            placeholder = stringResource(R.string.field_email_placeholder),
            trailingIcon = R.drawable.ic_mail,
            errorMessage = contactError,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Done),
            contentType = ContentType.EmailAddress,
        )
        ReplyChannel.WhatsApp -> HakiTextField(
            value = draft.whatsapp,
            onValueChange = actions.onContact,
            label = stringResource(R.string.field_reply_whatsapp),
            placeholder = stringResource(R.string.field_phone_placeholder),
            trailingIcon = R.drawable.ic_phone,
            errorMessage = contactError,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone, imeAction = ImeAction.Done),
            visualTransformation = PhoneVisualTransformation,
            contentType = ContentType.PhoneNumber,
        )
        ReplyChannel.Address -> HakiTextField(
            value = draft.address,
            onValueChange = actions.onContact,
            label = stringResource(R.string.field_reply_address),
            placeholder = stringResource(R.string.field_reply_address_placeholder),
            trailingIcon = R.drawable.ic_map_pin,
            errorMessage = contactError,
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Done),
            contentType = ContentType.AddressStreet,
        )
    }
    HakiCard(tone = HakiCardTone.Peach) {
        Text(
            stringResource(R.string.petition_preview).displayCase(),
            modifier = Modifier.semantics { heading() },
            style = HakiTheme.typography.cardHeading,
            color = HakiTheme.colors.ink,
        )
        Text(text.preview(draft), style = HakiTheme.typography.description, color = HakiTheme.colors.inkMuted)
    }
    // Juramento del art. 37 del Decreto 2591 de 1991: lo declara la persona, no lo da Haki por hecho.
    if (draft.isTutela) {
        HakiCheckRow(
            title = stringResource(R.string.tutela_sworn_title),
            description = stringResource(R.string.tutela_sworn_body),
            checked = draft.sworn,
            onCheckedChange = actions.onSworn,
            errorMessage = errors.sworn?.let { stringResource(it) },
        )
    }
    HakiCheckRow(
        title = stringResource(R.string.petition_authorize_title),
        description = stringResource(R.string.petition_authorize_body),
        checked = draft.authorized,
        onCheckedChange = actions.onAuthorized,
        errorMessage = errors.authorize?.let { stringResource(it) },
    )
}

/** Petición libre, paso 1: a quién va dirigida y si es entidad pública o empresa privada. */
@Composable
private fun FreeAddressee(state: PetitionUiState, actions: PetitionActions) {
    HakiSectionTitle(stringResource(R.string.petition_free_addressee))
    HakiTextField(
        value = state.draft.entityText,
        onValueChange = actions.onEntityText,
        label = stringResource(R.string.field_free_entity),
        placeholder = stringResource(R.string.field_free_entity_placeholder),
        errorMessage = state.errors.entity?.let { stringResource(it) },
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Done),
    )
    HakiChipGroup(selectable = true) {
        HakiFilterChip(
            text = stringResource(R.string.petition_entity_public),
            selected = !state.draft.privateEntity,
            onClick = { actions.onPrivateEntity(false) },
        )
        HakiFilterChip(
            text = stringResource(R.string.petition_entity_private),
            selected = state.draft.privateEntity,
            onClick = { actions.onPrivateEntity(true) },
        )
    }
}

/** Petición libre, paso 2: asunto, hechos, peticiones, temas de los fundamentos y anexos. */
@Composable
private fun StepFreeFacts(state: PetitionUiState, actions: PetitionActions) {
    val draft = state.draft
    val errors = state.errors
    Text(stringResource(R.string.petition_free_intro), style = HakiTheme.typography.body, color = HakiTheme.colors.inkMuted)
    HakiTextField(
        value = draft.subject,
        onValueChange = actions.onSubject,
        label = stringResource(R.string.field_free_subject),
        placeholder = stringResource(R.string.field_free_subject_placeholder),
        helperText = stringResource(R.string.field_free_subject_helper),
        errorMessage = errors.subject?.let { stringResource(it) },
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Next),
    )
    HakiSectionTitle(stringResource(R.string.pdf_facts_title).lowercase().replaceFirstChar { it.uppercase() })
    ItemsEditor(
        items = draft.customFacts,
        label = R.string.field_free_fact,
        placeholder = stringResource(R.string.field_free_fact_placeholder),
        addText = stringResource(R.string.petition_free_add_fact),
        removeDescription = R.string.cd_remove_fact,
        onChange = actions.onFact,
        onAdd = actions.onAddFact,
        onRemove = actions.onRemoveFact,
        errorMessage = errors.facts?.let { stringResource(it) },
    )
    HakiSectionTitle(stringResource(R.string.pdf_request_title).lowercase().replaceFirstChar { it.uppercase() })
    ItemsEditor(
        items = draft.customRequests,
        label = R.string.field_free_request,
        placeholder = stringResource(R.string.field_free_request_placeholder),
        addText = stringResource(R.string.petition_free_add_request),
        removeDescription = R.string.cd_remove_request,
        onChange = actions.onRequest,
        onAdd = actions.onAddRequest,
        onRemove = actions.onRemoveRequest,
        errorMessage = errors.requests?.let { stringResource(it) },
    )
    HakiSectionTitle(stringResource(R.string.petition_free_topics), trailing = stringResource(R.string.petition_optional))
    Text(stringResource(R.string.petition_free_topics_body), style = HakiTheme.typography.description, color = HakiTheme.colors.inkMuted)
    HakiChipGroup {
        LegalTopic.entries.forEach { topic ->
            HakiFilterChip(text = stringResource(topic.label()), selected = topic in draft.topics, onClick = { actions.onTopic(topic) })
        }
    }
    HakiSectionTitle(stringResource(R.string.pdf_annexes_title).lowercase().replaceFirstChar { it.uppercase() }, trailing = stringResource(R.string.petition_optional))
    if (draft.annexNotes.isNotEmpty()) {
        ItemsEditor(
            items = draft.annexNotes,
            label = R.string.field_free_annex,
            placeholder = stringResource(R.string.field_free_annex_placeholder),
            addText = null,
            removeDescription = R.string.cd_remove_annex,
            onChange = actions.onAnnex,
            onAdd = {},
            onRemove = actions.onRemoveAnnex,
            removable = true,
        )
    }
    HakiButton(
        text = stringResource(R.string.petition_free_add_annex),
        onClick = actions.onAddAnnex,
        style = HakiButtonStyle.Secondary,
        icon = R.drawable.ic_file_plus,
        enabled = draft.annexNotes.size < PetitionDraft.MAX_ITEMS,
    )
    draft.photos.forEachIndexed { index, _ ->
        PhotoRow(index = index, onRemove = { actions.onRemovePhoto(index) })
    }
    HakiButton(
        text = stringResource(R.string.petition_attach_photo),
        onClick = actions.onAttachPhoto,
        style = HakiButtonStyle.Secondary,
        icon = R.drawable.ic_camera,
        enabled = draft.photos.size < PetitionDraft.MAX_PHOTOS,
    )
}

/** Lista de renglones numerados (hechos, peticiones, anexos) con agregar y quitar. */
@Composable
internal fun ItemsEditor(
    items: List<String>,
    label: Int,
    placeholder: String,
    addText: String?,
    removeDescription: Int,
    onChange: (Int, String) -> Unit,
    onAdd: () -> Unit,
    onRemove: (Int) -> Unit,
    errorMessage: String? = null,
    removable: Boolean = items.size > 1,
) {
    items.forEachIndexed { index, value ->
        HakiTextField(
            value = value,
            onValueChange = { onChange(index, it) },
            label = stringResource(label, index + 1),
            placeholder = placeholder,
            singleLine = false,
            minLines = 2,
            errorMessage = errorMessage.takeIf { index == 0 },
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Default),
            trailingAction = if (removable) {
                {
                    HakiIconButton(
                        icon = R.drawable.ic_trash_2,
                        contentDescription = stringResource(removeDescription, index + 1),
                        onClick = { onRemove(index) },
                    )
                }
            } else {
                null
            },
        )
    }
    if (addText != null) {
        HakiButton(
            text = addText,
            onClick = onAdd,
            style = HakiButtonStyle.Secondary,
            icon = R.drawable.ic_plus,
            enabled = items.size < PetitionDraft.MAX_ITEMS,
        )
    }
}

/** Petición libre, paso 3: así quedarán hechos y peticiones en el documento. */
@Composable
private fun StepFreeReview(state: PetitionUiState, text: PetitionText, actions: PetitionActions) {
    val draft = state.draft
    HakiSectionTitle(stringResource(R.string.petition_entity))
    HakiCard {
        Text(text.addressee(draft), style = HakiTheme.typography.cardTitle, color = HakiTheme.colors.ink)
        Text(
            stringResource(R.string.petition_request_line, text.subject(draft)),
            style = HakiTheme.typography.description,
            color = HakiTheme.colors.inkMuted,
        )
    }
    HakiSectionTitle(stringResource(R.string.petition_facts), trailing = stringResource(R.string.petition_edit), onTrailingClick = actions.onEditFacts)
    HakiCard(large = true, shadow = HakiCardShadow.Soft) {
        draft.facts.forEachIndexed { i, fact ->
            Text("${i + 1}. $fact", style = HakiTheme.typography.body, color = HakiTheme.colors.ink)
        }
    }
    HakiSectionTitle(stringResource(R.string.petition_free_requests_review), trailing = stringResource(R.string.petition_edit), onTrailingClick = actions.onEditFacts)
    HakiCard {
        draft.requests.forEachIndexed { i, request ->
            Text("${i + 1}. $request", style = HakiTheme.typography.body, color = HakiTheme.colors.ink)
        }
    }
    HakiNotice(title = stringResource(R.string.petition_last_word_title), body = stringResource(R.string.petition_last_word_body))
}

/** Paso 4: documento de identidad y representación (opcionales). */
@Composable
internal fun IdentitySection(state: PetitionUiState, text: PetitionText, actions: PetitionActions) {
    val draft = state.draft
    HakiSectionTitle(stringResource(R.string.petition_identity), trailing = stringResource(R.string.petition_optional))
    HakiChipGroup(selectable = true) {
        IdType.entries.forEach { type ->
            HakiFilterChip(text = text.idTypeName(type).replaceFirstChar { it.uppercase() }, selected = draft.idType == type, onClick = { actions.onIdType(type) })
        }
    }
    Row(horizontalArrangement = Arrangement.spacedBy(HakiTheme.spacing.s10)) {
        HakiTextField(
            value = draft.idNumber,
            onValueChange = actions.onIdNumber,
            label = stringResource(R.string.field_id_number),
            modifier = Modifier.weight(1f),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Ascii, imeAction = ImeAction.Next),
        )
        HakiTextField(
            value = draft.idCity,
            onValueChange = actions.onIdCity,
            label = stringResource(R.string.field_id_city),
            placeholder = stringResource(R.string.field_id_city_placeholder),
            modifier = Modifier.weight(1f),
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Next),
        )
    }
    HakiTextField(
        value = draft.onBehalfOf,
        onValueChange = actions.onBehalf,
        label = stringResource(R.string.field_on_behalf),
        placeholder = stringResource(R.string.field_on_behalf_placeholder),
        helperText = stringResource(if (draft.isTutela) R.string.field_on_behalf_helper_tutela else R.string.field_on_behalf_helper),
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Next),
    )
}

private fun LegalTopic.label(): Int = when (this) {
    LegalTopic.Police -> R.string.topic_police
    LegalTopic.Vendors -> R.string.topic_vendors
    LegalTopic.Work -> R.string.topic_work
    LegalTopic.Children -> R.string.topic_children
    LegalTopic.Data -> R.string.topic_data
    LegalTopic.Migrants -> R.string.topic_migrants
}

/** 24 de septiembre de 2026 a medianoche UTC: la fecha del ejemplo del Figma. */
private const val PreviewDate = 1_790_208_000_000L

private val PreviewDraft = PetitionDraft(
    dateUtcMillis = PreviewDate,
    hour = 16,
    minute = 30,
    place = "Av. Jiménez con carrera 7, Bogotá",
    authority = Authority.Police,
    goods = "Dulces, cigarrillos y una bandeja",
    noRecord = true,
    witnesses = 1,
    photos = listOf("content://preview/1"),
    name = "María R.",
    phone = "3001234567",
    email = "maria.r@email.com",
    authorized = true,
)

@Preview(name = "12 Petición paso 1", widthDp = 390, heightDp = 900, locale = "es")
@Composable
internal fun PetitionStep1Preview() = HakiTheme { PetitionScreen(PetitionUiState(step = 1), PetitionActions()) }

@Preview(name = "13 Petición paso 2", widthDp = 390, heightDp = 1000, locale = "es")
@Composable
internal fun PetitionStep2Preview() = HakiTheme { PetitionScreen(PetitionUiState(step = 2, draft = PreviewDraft), PetitionActions()) }

@Preview(name = "13 Petición paso 2 · vacío", widthDp = 390, heightDp = 1000, locale = "es")
@Composable
internal fun PetitionStep2EmptyPreview() = HakiTheme {
    PetitionScreen(
        PetitionUiState(
            step = 2,
            errors = PetitionErrors(date = R.string.error_date_required, place = R.string.error_place_required, authority = R.string.error_authority_required),
        ),
        PetitionActions(),
    )
}

@Preview(name = "14 Petición paso 3", widthDp = 390, heightDp = 844, locale = "es")
@Composable
internal fun PetitionStep3Preview() = HakiTheme { PetitionScreen(PetitionUiState(step = 3, draft = PreviewDraft, isGuest = false), PetitionActions()) }

@Preview(name = "15 Petición paso 4", widthDp = 390, heightDp = 900, locale = "es")
@Composable
internal fun PetitionStep4Preview() = HakiTheme { PetitionScreen(PetitionUiState(step = 4, draft = PreviewDraft, isGuest = false), PetitionActions()) }

/** Tutela por una petición sin respuesta, como la precarga Haki desde Mis casos. */
private val PreviewTutela = PetitionDraft(
    kind = DocumentKind.Tutela,
    entityText = "Secretaría Distrital de Gobierno",
    rights = setOf(FundamentalRight.Petition, FundamentalRight.DueProcess),
    customFacts = listOf(
        "El 24 de septiembre de 2026 presenté ante Secretaría Distrital de Gobierno un derecho de petición en el que solicité copia del acta e inventario del procedimiento.",
        "A la fecha ha vencido el plazo legal para responder y no he recibido una respuesta de fondo.",
    ),
    customRequests = listOf("Que se ORDENE a Secretaría Distrital de Gobierno que, en un término de cuarenta y ocho (48) horas, responda de fondo mi petición."),
    annexNotes = listOf("Copia del derecho de petición del 24 de septiembre de 2026 (HAK-260924-1015)."),
    sourcePetition = "HAK-260924-1015",
    name = "María R.",
    phone = "3001234567",
    email = "maria.r@email.com",
    authorized = true,
)

@Preview(name = "T1 Tutela paso 1", widthDp = 390, heightDp = 1300, locale = "es")
@Composable
internal fun TutelaStep1Preview() = HakiTheme { PetitionScreen(PetitionUiState(step = 1, draft = PreviewTutela, isGuest = false), PetitionActions()) }

@Preview(name = "T1 Tutela paso 1 · errores", widthDp = 390, heightDp = 1300, locale = "es")
@Composable
internal fun TutelaStep1ErrorsPreview() = HakiTheme {
    PetitionScreen(
        PetitionUiState(
            step = 1,
            draft = PetitionDraft(kind = DocumentKind.Tutela),
            errors = PetitionErrors(entity = R.string.error_defendant_required, rights = R.string.error_rights_required),
        ),
        PetitionActions(),
    )
}

@Preview(name = "T2 Tutela paso 2", widthDp = 390, heightDp = 1500, locale = "es")
@Composable
internal fun TutelaStep2Preview() = HakiTheme { PetitionScreen(PetitionUiState(step = 2, draft = PreviewTutela, isGuest = false), PetitionActions()) }

@Preview(name = "T3 Tutela paso 3", widthDp = 390, heightDp = 1200, locale = "es")
@Composable
internal fun TutelaStep3Preview() = HakiTheme { PetitionScreen(PetitionUiState(step = 3, draft = PreviewTutela, isGuest = false), PetitionActions()) }

@Preview(name = "T4 Tutela paso 4", widthDp = 390, heightDp = 1300, locale = "es")
@Composable
internal fun TutelaStep4Preview() = HakiTheme { PetitionScreen(PetitionUiState(step = 4, draft = PreviewTutela, isGuest = false), PetitionActions()) }
