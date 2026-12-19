// Diálogos de la petición: opciones, fecha, hora y cuenta.
package com.haki.ui.petition

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Text
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.haki.R
import com.haki.ui.components.HakiButton
import com.haki.ui.components.HakiButtonStyle
import com.haki.ui.components.HakiCheckOption
import com.haki.ui.components.HakiTextLink
import com.haki.ui.components.displayCase
import com.haki.ui.theme.HakiTheme

/** Diálogo con lista de elección única (autoridad, entidad), con el aspecto de las opciones del Figma. */
@Composable
fun <T> HakiChoiceDialog(
    title: String,
    options: List<Pair<T, String>>,
    selected: T?,
    onSelect: (T) -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = HakiTheme.colors.background,
        shape = HakiTheme.shapes.cardLarge,
        title = { Text(title.displayCase(), style = HakiTheme.typography.cardHeading, color = HakiTheme.colors.ink) },
        text = {
            Column(
                modifier = Modifier
                    .selectableGroup()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(HakiTheme.spacing.s8),
            ) {
                options.forEach { (value, label) ->
                    HakiCheckOption(
                        title = label,
                        checked = value == selected,
                        onCheckedChange = { onSelect(value) },
                        singleChoice = true,
                    )
                }
            }
        },
        confirmButton = {
            HakiTextLink(text = stringResource(R.string.action_cancel), onClick = onDismiss, wrapContent = true)
        },
    )
}

/** Fecha de los hechos: no se permiten fechas futuras. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HakiDateDialog(initialUtcMillis: Long?, onConfirm: (Long) -> Unit, onDismiss: () -> Unit) {
    val today = System.currentTimeMillis()
    val state = rememberDatePickerState(
        initialSelectedDateMillis = initialUtcMillis,
        selectableDates = object : SelectableDates {
            override fun isSelectableDate(utcTimeMillis: Long) = utcTimeMillis <= today
        },
    )
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            HakiTextLink(
                text = stringResource(R.string.action_accept),
                onClick = { state.selectedDateMillis?.let(onConfirm) ?: onDismiss() },
                wrapContent = true,
            )
        },
        dismissButton = {
            HakiTextLink(text = stringResource(R.string.action_cancel), onClick = onDismiss, wrapContent = true)
        },
    ) {
        DatePicker(state = state)
    }
}

/** Hora aproximada de los hechos. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HakiTimeDialog(initialHour: Int?, initialMinute: Int?, onConfirm: (Int, Int) -> Unit, onDismiss: () -> Unit) {
    val state = rememberTimePickerState(initialHour = initialHour ?: 12, initialMinute = initialMinute ?: 0, is24Hour = false)
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = HakiTheme.colors.background,
        shape = HakiTheme.shapes.cardLarge,
        title = {
            Text(stringResource(R.string.field_time).displayCase(), style = HakiTheme.typography.cardHeading, color = HakiTheme.colors.ink)
        },
        text = { TimePicker(state = state) },
        confirmButton = {
            HakiTextLink(
                text = stringResource(R.string.action_accept),
                onClick = { onConfirm(state.hour, state.minute) },
                wrapContent = true,
            )
        },
        dismissButton = {
            HakiTextLink(text = stringResource(R.string.action_cancel), onClick = onDismiss, wrapContent = true)
        },
    )
}

/** Le explica la cuenta al invitado que guarda; con "Ahora no" no pierde nada. */
@Composable
fun AccountPromptDialog(
    onSignUp: () -> Unit,
    onSignIn: () -> Unit,
    onDismiss: () -> Unit,
    title: String = stringResource(R.string.account_prompt_title),
    body: String = stringResource(R.string.account_prompt_body),
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = HakiTheme.colors.background,
        shape = HakiTheme.shapes.cardLarge,
        title = {
            Text(
                title.displayCase(),
                style = HakiTheme.typography.cardHeading,
                color = HakiTheme.colors.ink,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(HakiTheme.spacing.s12)) {
                Text(body, style = HakiTheme.typography.body, color = HakiTheme.colors.inkMuted)
                HakiButton(text = stringResource(R.string.welcome_sign_up), onClick = onSignUp)
                HakiButton(text = stringResource(R.string.welcome_sign_in), onClick = onSignIn, style = HakiButtonStyle.Secondary)
            }
        },
        confirmButton = {
            HakiTextLink(text = stringResource(R.string.account_prompt_not_now), onClick = onDismiss, wrapContent = true)
        },
    )
}
