package com.haki.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import com.haki.R
import com.haki.ui.theme.HakiColors
import com.haki.ui.theme.HakiTheme

/** Tonos de aviso del Figma. */
enum class HakiNoticeTone {
    /** Durazno con texto tinta: información y consejos. */
    Info,

    /** Menta con texto verde: plazos y confirmaciones. */
    Success,

    /** Mantequilla con texto ocre: urgencia y advertencias. */
    Warning,

    /** Rosa con texto ladrillo: alertas y errores. */
    Error,
}

@Immutable
private data class NoticeColors(val container: Color, val content: Color, @param:DrawableRes val icon: Int)

private fun HakiColors.forNotice(tone: HakiNoticeTone) = when (tone) {
    HakiNoticeTone.Info -> NoticeColors(peach, ink, R.drawable.ic_circle_help)
    HakiNoticeTone.Success -> NoticeColors(successContainer, onSuccess, R.drawable.ic_check_circle)
    HakiNoticeTone.Warning -> NoticeColors(warningContainer, onWarning, R.drawable.ic_alert_triangle)
    HakiNoticeTone.Error -> NoticeColors(errorContainer, onError, R.drawable.ic_circle_alert)
}

/**
 * Aviso: ícono de 20 dp, título negrita 14 y texto 13, radio 14, relleno 12.
 * El ícono toma el color del texto. Los avisos de error se anuncian solos ([announce]).
 * [actionLabel] agrega un enlace (por ejemplo "Reintentar") que TalkBack enfoca aparte.
 */
@Composable
fun HakiNotice(
    title: String,
    modifier: Modifier = Modifier,
    body: String? = null,
    tone: HakiNoticeTone = HakiNoticeTone.Info,
    @DrawableRes icon: Int? = null,
    announce: Boolean = tone == HakiNoticeTone.Error,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
) {
    val spacing = HakiTheme.spacing
    val typography = HakiTheme.typography
    val colors = HakiTheme.colors.forNotice(tone)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(colors.container, HakiTheme.shapes.medium)
            .padding(spacing.noticePadding),
        horizontalArrangement = Arrangement.spacedBy(spacing.s10),
    ) {
        HakiIcon(icon ?: colors.icon, null, tint = colors.content)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(spacing.s2)) {
            Column(
                Modifier.semantics(mergeDescendants = true) {
                    if (announce) liveRegion = LiveRegionMode.Polite
                },
                verticalArrangement = Arrangement.spacedBy(spacing.s2),
            ) {
                Text(title, style = typography.label, color = colors.content)
                if (body != null) Text(body, style = typography.helper, color = colors.content)
            }
            if (actionLabel != null && onAction != null) {
                HakiTextLink(
                    text = actionLabel,
                    onClick = onAction,
                    style = HakiLinkStyle.Underlined,
                    textAlign = TextAlign.Start,
                )
            }
        }
    }
}

/**
 * Título de sección en Big Shoulders 24, con un dato opcional a la derecha ("4 guías", "Opcional").
 * Con [onTrailingClick] el dato es un enlace ("Ver todas") con área táctil de 48 dp.
 */
@Composable
fun HakiSectionTitle(
    title: String,
    modifier: Modifier = Modifier,
    trailing: String? = null,
    onTrailingClick: (() -> Unit)? = null,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(HakiTheme.spacing.s8),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title.displayCase(),
            modifier = Modifier
                .weight(1f)
                .semantics { heading() },
            style = HakiTheme.typography.section,
            color = HakiTheme.colors.ink,
        )
        if (trailing != null && onTrailingClick != null) {
            HakiTextLink(
                text = trailing,
                onClick = onTrailingClick,
                style = HakiLinkStyle.Accent,
                wrapContent = true,
            )
        } else if (trailing != null) {
            Text(
                text = trailing,
                style = HakiTheme.typography.label,
                color = HakiTheme.colors.accentText,
            )
        }
    }
}

@Preview(name = "Avisos", widthDp = 390)
@Composable
internal fun NoticesPreview() = HakiPreview {
    Column(verticalArrangement = Arrangement.spacedBy(HakiTheme.spacing.s12)) {
        HakiSectionTitle(stringResource(R.string.rights_most_viewed), trailing = pluralStringResource(R.plurals.rights_guides_count, 4, 4))
        HakiNotice(
            title = stringResource(R.string.welcome_notice_title),
            body = stringResource(R.string.welcome_notice_body),
        )
        HakiNotice(
            title = stringResource(R.string.petition_response_time_title),
            body = stringResource(R.string.petition_response_time_body),
            tone = HakiNoticeTone.Success,
            icon = R.drawable.ic_calendar,
        )
        HakiNotice(
            title = stringResource(R.string.chat_urgency_title),
            body = stringResource(R.string.chat_urgency_body),
            tone = HakiNoticeTone.Warning,
            icon = R.drawable.ic_clock,
        )
        HakiNotice(
            title = stringResource(R.string.case_reading_alert_title),
            body = stringResource(R.string.case_reading_alert_body),
            tone = HakiNoticeTone.Error,
            icon = R.drawable.ic_alert_triangle,
        )
        HakiNotice(
            title = stringResource(R.string.state_error_title),
            body = stringResource(R.string.state_error_body),
            tone = HakiNoticeTone.Error,
            actionLabel = stringResource(R.string.state_retry),
            onAction = {},
        )
    }
}
