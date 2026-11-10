package com.haki.ui.petition

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import com.haki.R
import com.haki.data.petition.FundamentalRight
import com.haki.data.petition.PetitionDraft
import com.haki.data.petition.PetitionText
import com.haki.ui.components.HakiButton
import com.haki.ui.components.HakiButtonStyle
import com.haki.ui.components.HakiCard
import com.haki.ui.components.HakiCardShadow
import com.haki.ui.components.HakiChipGroup
import com.haki.ui.components.HakiFilterChip
import com.haki.ui.components.HakiIcon
import com.haki.ui.components.HakiNotice
import com.haki.ui.components.HakiNoticeTone
import com.haki.ui.components.HakiSectionTitle
import com.haki.ui.components.HakiTextField
import com.haki.ui.theme.HakiTheme

/*
 * Pasos 1 a 3 de la acción de tutela. El paso 4 (datos, notificaciones, juramento y autorización)
 * es el de la petición, en PetitionScreen. La tutela se escribe con las palabras de la persona,
 * como la petición libre; Haki agrega la estructura, la pretensión de TUTELAR y las normas.
 */

/** Tutela, paso 1: contra quién, qué derechos y ante qué juez. */
@Composable
internal fun TutelaStepParties(state: PetitionUiState, text: PetitionText, actions: PetitionActions) {
    val draft = state.draft
    val errors = state.errors
    val colors = HakiTheme.colors
    val source = draft.sourcePetition
    if (source != null) {
        // Viene de una petición sin respuesta: se dice qué se precargó para que la persona lo revise.
        HakiNotice(
            title = stringResource(R.string.tutela_from_petition_notice_title, source),
            body = stringResource(R.string.tutela_from_petition_notice_body),
            icon = R.drawable.ic_file_check,
        )
    } else {
        Text(stringResource(R.string.tutela_step1_intro), style = HakiTheme.typography.body, color = colors.inkMuted)
    }

    HakiSectionTitle(stringResource(R.string.tutela_defendant))
    HakiTextField(
        value = draft.entityText,
        onValueChange = actions.onEntityText,
        label = stringResource(R.string.field_tutela_defendant),
        placeholder = stringResource(R.string.field_tutela_defendant_placeholder),
        errorMessage = errors.entity?.let { stringResource(it) },
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Next),
    )
    HakiChipGroup(selectable = true) {
        HakiFilterChip(
            text = stringResource(R.string.tutela_defendant_public),
            selected = !draft.privateEntity,
            onClick = { actions.onPrivateEntity(false) },
        )
        HakiFilterChip(
            text = stringResource(R.string.tutela_defendant_private),
            selected = draft.privateEntity,
            onClick = { actions.onPrivateEntity(true) },
        )
    }
    if (draft.privateEntity) {
        // Contra particulares la tutela solo procede en algunos casos (art. 86 C.P. y art. 42 del Decreto 2591).
        Text(stringResource(R.string.tutela_private_hint), style = HakiTheme.typography.description, color = colors.inkMuted)
    }
    HakiTextField(
        value = draft.entityContact,
        onValueChange = actions.onEntityContact,
        label = stringResource(R.string.field_tutela_defendant_contact),
        placeholder = stringResource(R.string.field_tutela_defendant_contact_placeholder),
        helperText = stringResource(R.string.field_tutela_defendant_contact_helper),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Done),
    )

    HakiSectionTitle(stringResource(R.string.tutela_rights))
    Text(stringResource(R.string.tutela_rights_body), style = HakiTheme.typography.description, color = colors.inkMuted)
    HakiChipGroup {
        FundamentalRight.entries.forEach { right ->
            HakiFilterChip(
                text = text.rightLabel(right),
                selected = right in draft.rights,
                onClick = { actions.onRight(right) },
            )
        }
    }
    errors.rights?.let { FieldError(stringResource(it)) }

    HakiSectionTitle(stringResource(R.string.tutela_court), trailing = stringResource(R.string.petition_optional))
    HakiTextField(
        value = draft.court,
        onValueChange = actions.onCourt,
        label = stringResource(R.string.field_tutela_court),
        placeholder = stringResource(R.string.tutela_court_default),
        helperText = stringResource(R.string.field_tutela_court_helper),
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Done),
    )
    if (state.isGuest) {
        HakiNotice(title = stringResource(R.string.petition_guest_title), body = stringResource(R.string.petition_guest_body))
    }
}

/** Tutela, paso 2: hechos, qué se le pide al juez, medida provisional y pruebas. */
@Composable
internal fun TutelaStepFacts(state: PetitionUiState, actions: PetitionActions) {
    val draft = state.draft
    val errors = state.errors
    val colors = HakiTheme.colors
    Text(stringResource(R.string.tutela_step2_intro), style = HakiTheme.typography.body, color = colors.inkMuted)
    if (draft.sourcePetition != null) {
        HakiNotice(
            title = stringResource(R.string.tutela_check_date_title),
            body = stringResource(R.string.tutela_check_date_body),
            tone = HakiNoticeTone.Warning,
            icon = R.drawable.ic_calendar,
        )
    }

    HakiSectionTitle(stringResource(R.string.petition_facts))
    ItemsEditor(
        items = draft.customFacts,
        label = R.string.field_free_fact,
        placeholder = stringResource(R.string.field_tutela_fact_placeholder),
        addText = stringResource(R.string.petition_free_add_fact),
        removeDescription = R.string.cd_remove_fact,
        onChange = actions.onFact,
        onAdd = actions.onAddFact,
        onRemove = actions.onRemoveFact,
        errorMessage = errors.facts?.let { stringResource(it) },
    )

    HakiSectionTitle(stringResource(R.string.tutela_orders))
    Text(stringResource(R.string.tutela_orders_body), style = HakiTheme.typography.description, color = colors.inkMuted)
    ItemsEditor(
        items = draft.customRequests,
        label = R.string.field_tutela_order,
        placeholder = stringResource(R.string.field_tutela_order_placeholder),
        addText = stringResource(R.string.tutela_add_order),
        removeDescription = R.string.cd_remove_order,
        onChange = actions.onRequest,
        onAdd = actions.onAddRequest,
        onRemove = actions.onRemoveRequest,
        errorMessage = errors.requests?.let { stringResource(it) },
    )

    HakiSectionTitle(stringResource(R.string.tutela_measure), trailing = stringResource(R.string.petition_optional))
    Text(stringResource(R.string.tutela_measure_body), style = HakiTheme.typography.description, color = colors.inkMuted)
    HakiTextField(
        value = draft.provisionalMeasure,
        onValueChange = actions.onProvisionalMeasure,
        label = stringResource(R.string.field_tutela_measure),
        placeholder = stringResource(R.string.field_tutela_measure_placeholder),
        singleLine = false,
        minLines = 2,
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Default),
    )

    HakiSectionTitle(stringResource(R.string.tutela_evidence), trailing = stringResource(R.string.petition_optional))
    Text(stringResource(R.string.tutela_evidence_body), style = HakiTheme.typography.description, color = colors.inkMuted)
    if (draft.annexNotes.isNotEmpty()) {
        ItemsEditor(
            items = draft.annexNotes,
            label = R.string.field_tutela_evidence,
            placeholder = stringResource(R.string.field_tutela_evidence_placeholder),
            addText = null,
            removeDescription = R.string.cd_remove_evidence,
            onChange = actions.onAnnex,
            onAdd = {},
            onRemove = actions.onRemoveAnnex,
            removable = true,
        )
    }
    HakiButton(
        text = stringResource(R.string.tutela_add_evidence),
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

/** Tutela, paso 3: así quedará el documento (juez, accionado, derechos, hechos y pretensiones). */
@Composable
internal fun TutelaStepReview(state: PetitionUiState, text: PetitionText, actions: PetitionActions) {
    val draft = state.draft
    val colors = HakiTheme.colors
    val edit = stringResource(R.string.petition_edit)
    HakiSectionTitle(stringResource(R.string.tutela_review_parties), trailing = edit, onTrailingClick = actions.onEditParties)
    HakiCard {
        Text(text.court(draft), style = HakiTheme.typography.cardTitle, color = colors.ink)
        Text(
            stringResource(R.string.tutela_review_against, text.addressee(draft)),
            style = HakiTheme.typography.description,
            color = colors.inkMuted,
        )
        Text(
            stringResource(R.string.tutela_review_rights, text.join(draft.orderedRights.map(text::rightLabel))),
            style = HakiTheme.typography.description,
            color = colors.inkMuted,
        )
    }
    HakiSectionTitle(stringResource(R.string.petition_facts), trailing = edit, onTrailingClick = actions.onEditFacts)
    HakiCard(large = true, shadow = HakiCardShadow.Soft) {
        draft.facts.forEachIndexed { i, fact ->
            Text("${i + 1}. $fact", style = HakiTheme.typography.body, color = colors.ink)
        }
    }
    HakiSectionTitle(stringResource(R.string.tutela_orders), trailing = edit, onTrailingClick = actions.onEditFacts)
    HakiCard {
        text.tutelaRequests(draft).forEachIndexed { i, request ->
            Text("${i + 1}. $request", style = HakiTheme.typography.body, color = colors.ink)
        }
        Text(stringResource(R.string.tutela_review_protect_note), style = HakiTheme.typography.caption, color = colors.inkMuted)
    }
    val measure = draft.provisionalMeasure.trim()
    if (measure.isNotEmpty()) {
        HakiSectionTitle(stringResource(R.string.tutela_measure), trailing = edit, onTrailingClick = actions.onEditFacts)
        HakiCard { Text(measure, style = HakiTheme.typography.body, color = colors.ink) }
    }
    HakiNotice(title = stringResource(R.string.petition_last_word_title), body = stringResource(R.string.tutela_last_word_body))
}

/** Error de un grupo sin campo propio (los chips de derechos), con el ícono y el color de los campos. */
@Composable
private fun FieldError(message: String) {
    Row(
        modifier = Modifier.semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
        horizontalArrangement = Arrangement.spacedBy(HakiTheme.spacing.s6),
    ) {
        HakiIcon(R.drawable.ic_circle_alert, null, size = HakiTheme.sizes.iconRequirement, tint = HakiTheme.colors.errorField)
        Text(message, style = HakiTheme.typography.helper, color = HakiTheme.colors.errorField)
    }
}
