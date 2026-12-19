// 07 · Inicio: hablar con Haki, situaciones frecuentes, dato del día y Línea 123.
package com.haki.ui.home

import android.content.ActivityNotFoundException
import android.content.Intent
import android.text.format.DateFormat
import androidx.annotation.StringRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.core.net.toUri
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.haki.R
import com.haki.data.rights.FakeRightsRepository
import com.haki.data.rights.GuideSymbol
import com.haki.data.rights.Situation
import com.haki.data.text
import com.haki.ui.components.HakiAvatar
import com.haki.ui.components.HakiCard
import com.haki.ui.components.HakiCardShadow
import com.haki.ui.components.HakiCardTone
import com.haki.ui.components.HakiErrorState
import com.haki.ui.components.HakiIcon
import com.haki.ui.components.HakiIconButton
import com.haki.ui.components.HakiLoadingState
import com.haki.ui.components.HakiLogo
import com.haki.ui.components.HakiNavCard
import com.haki.ui.components.HakiNotice
import com.haki.ui.components.HakiNoticeTone
import com.haki.ui.components.HakiQuickAction
import com.haki.ui.components.HakiSectionTitle
import com.haki.ui.components.appLocale
import com.haki.ui.components.displayCase
import com.haki.ui.components.hakiClickable
import com.haki.ui.rights.icon
import com.haki.ui.rights.resolve
import com.haki.ui.theme.HakiTheme
import java.util.Calendar
import java.util.Locale

@Composable
fun HomeDestination(
    onTalkToHaki: () -> Unit,
    onSeeAllRights: () -> Unit,
    onOpenGuide: (String) -> Unit,
    onOpenProfile: () -> Unit,
    onReviewResponse: () -> Unit,
    viewModel: HomeViewModel = viewModel(factory = HomeViewModel.Factory),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    HomeScreen(
        onReviewResponse = onReviewResponse,
        onCallEmergency = {
            // Abre el marcador con el número escrito; la llamada la confirma la persona.
            try {
                context.startActivity(Intent(Intent.ACTION_DIAL, "tel:$EMERGENCY_LINE".toUri()))
            } catch (_: ActivityNotFoundException) {
                // Tabletas sin teléfono: el número sigue visible en la tarjeta.
            }
        },
        state = state,
        onTalkToHaki = onTalkToHaki,
        onSeeAllRights = onSeeAllRights,
        onOpenGuide = onOpenGuide,
        onOpenProfile = onOpenProfile,
        onRetry = viewModel::retry,
    )
}

@Composable
fun HomeScreen(
    state: HomeUiState,
    onTalkToHaki: () -> Unit,
    onSeeAllRights: () -> Unit,
    onOpenGuide: (String) -> Unit,
    onOpenProfile: () -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
    onCallEmergency: () -> Unit = {},
    onReviewResponse: () -> Unit = {},
    calendar: Calendar = remember { Calendar.getInstance() },
) {
    val spacing = HakiTheme.spacing
    Column(modifier.fillMaxSize()) {
        HomeHeader(name = state.name, photo = state.photo, calendar = calendar, onOpenProfile = onOpenProfile)
        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(
                start = spacing.screenHorizontal,
                end = spacing.screenHorizontal,
                top = spacing.s8,
                bottom = spacing.s12,
            ),
            verticalArrangement = Arrangement.spacedBy(spacing.blockGap),
        ) {
            item(key = "hero", contentType = "hero") { HeroCard(onTalkToHaki) }
            state.lastQuestion?.let { question ->
                item(key = "continue", contentType = "continue") { ContinueCard(question, onTalkToHaki) }
            }
            item(key = "frequent", contentType = "title") {
                HakiSectionTitle(
                    title = stringResource(R.string.home_frequent),
                    trailing = stringResource(R.string.home_see_all),
                    onTrailingClick = onSeeAllRights,
                )
            }
            val situations = state.situations
            when {
                state.loadFailed -> item(key = "error") { HakiErrorState(onRetry = onRetry) }
                situations == null -> item(key = "loading") { HakiLoadingState() }
                else -> items(situations, key = { it.guideId + it.symbol }, contentType = { "situation" }) { situation ->
                    HakiNavCard(
                        icon = situation.symbol.icon(),
                        title = situation.title.resolve(),
                        description = situation.summary.resolve(),
                        onClick = { onOpenGuide(situation.guideId) },
                    )
                }
            }
            item(key = "review", contentType = "review") {
                HakiNavCard(
                    icon = R.drawable.ic_file_check,
                    title = stringResource(R.string.review_response_title),
                    description = stringResource(R.string.review_response_body),
                    onClick = onReviewResponse,
                )
            }
            item(key = "tip", contentType = "tip") { TipCard(calendar) }
            item(key = "emergency", contentType = "emergency") { EmergencyCard(onCallEmergency) }
        }
    }
}

/** Logo pequeño, fecha y saludo, y acceso a Perfil. 72 dp de alto como en el Figma. */
@Composable
private fun HomeHeader(name: String?, photo: ImageBitmap?, calendar: Calendar, onOpenProfile: () -> Unit) {
    val spacing = HakiTheme.spacing
    val sizes = HakiTheme.sizes
    // Idioma de los textos de la app, no el del teléfono: la fecha va en el mismo idioma que el saludo.
    val locale = appLocale()
    val date = remember(calendar, locale) { formatDate(calendar, locale) }
    val greeting = greeting(name, calendar.get(Calendar.HOUR_OF_DAY))
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.statusBars)
            .heightIn(min = sizes.homeHeaderHeight)
            .padding(horizontal = spacing.screenHorizontal),
        horizontalArrangement = Arrangement.spacedBy(spacing.homeHeaderGap),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        HakiLogo(
            width = sizes.logoHome,
            areaHeight = sizes.logoHomeAreaHeight,
            modifier = Modifier.width(sizes.logoHomeArea),
        )
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(vertical = spacing.s8)
                .semantics(mergeDescendants = true) { heading() },
            verticalArrangement = Arrangement.spacedBy(HakiTheme.sizes.divider),
        ) {
            Text(date, style = HakiTheme.typography.helper, color = HakiTheme.colors.inkMuted)
            Text(greeting, style = HakiTheme.typography.leadStrong, color = HakiTheme.colors.ink)
        }
        if (photo != null) {
            val circle = HakiTheme.shapes.full
            val label = stringResource(R.string.profile_title)
            Image(
                bitmap = photo,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .size(sizes.iconButton)
                    .hakiClickable(onClick = onOpenProfile, shape = circle)
                    .clip(circle)
                    .semantics { contentDescription = label },
            )
        } else {
            HakiIconButton(
                icon = R.drawable.ic_user_round,
                contentDescription = stringResource(R.string.profile_title),
                onClick = onOpenProfile,
                soft = true,
            )
        }
    }
}

/** Retomar el chat: el último mensaje que la persona le escribió a Haki. */
@Composable
private fun ContinueCard(question: String, onContinue: () -> Unit) {
    val spacing = HakiTheme.spacing
    val colors = HakiTheme.colors
    HakiCard(onClick = onContinue, onClickLabel = stringResource(R.string.home_continue_action)) {
        Row(horizontalArrangement = Arrangement.spacedBy(spacing.s12), verticalAlignment = Alignment.CenterVertically) {
            HakiAvatar(compact = true)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(spacing.s2)) {
                Text(stringResource(R.string.home_continue_title), style = HakiTheme.typography.overline, color = colors.accentText)
                Text(
                    "“$question”",
                    style = HakiTheme.typography.description,
                    color = colors.ink,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            HakiIcon(R.drawable.ic_chevron_right, null, size = HakiTheme.sizes.iconField, tint = colors.inkMuted)
        }
    }
}

/** Un dato práctico distinto cada día. */
@Composable
private fun TipCard(calendar: Calendar) {
    val tip = Tips[calendar.get(Calendar.DAY_OF_YEAR) % Tips.size]
    HakiNotice(
        title = stringResource(R.string.home_tip_title),
        body = stringResource(tip),
        tone = HakiNoticeTone.Warning,
        icon = R.drawable.ic_sparkles,
    )
}

/** Acceso directo a la Línea 123: tarjeta tinta para que se distinga del resto. */
@Composable
private fun EmergencyCard(onCall: () -> Unit) {
    val spacing = HakiTheme.spacing
    val colors = HakiTheme.colors
    val shape = HakiTheme.shapes.cardLarge
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .hakiClickable(
                onClick = onCall,
                shape = shape,
                role = Role.Button,
                onClickLabel = stringResource(R.string.home_emergency_action),
                rippleColor = colors.onInk,
            )
            .background(colors.ink, shape)
            .padding(spacing.cardPadding),
        horizontalArrangement = Arrangement.spacedBy(spacing.s12),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(HakiTheme.sizes.iconButton)
                .background(colors.accent, HakiTheme.shapes.full),
            contentAlignment = Alignment.Center,
        ) {
            HakiIcon(R.drawable.ic_phone, null, size = HakiTheme.sizes.iconLarge, tint = colors.onInk)
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(spacing.s2)) {
            Text(stringResource(R.string.home_emergency_title), style = HakiTheme.typography.cardTitle, color = colors.onInk)
            Text(stringResource(R.string.home_emergency_body), style = HakiTheme.typography.footnote, color = colors.onInk.copy(alpha = 0.8f))
        }
    }
}

private val Tips = listOf(
    R.string.home_tip_1,
    R.string.home_tip_2,
    R.string.home_tip_3,
    R.string.home_tip_4,
    R.string.home_tip_5,
)

private const val EMERGENCY_LINE = "123"

/** Tarjeta destacada "¿Te pasó algo?". */
@Composable
private fun HeroCard(onTalkToHaki: () -> Unit) {
    HakiCard(tone = HakiCardTone.Peach, large = true, shadow = HakiCardShadow.Soft) {
        Text(
            text = stringResource(R.string.home_hero_title).displayCase(),
            modifier = Modifier.semantics { heading() },
            style = HakiTheme.typography.titleScreenWithSubtitle,
            color = HakiTheme.colors.ink,
        )
        Text(
            text = stringResource(R.string.home_hero_body),
            style = HakiTheme.typography.body,
            color = HakiTheme.colors.ink,
        )
        HakiQuickAction(text = stringResource(R.string.home_talk_to_haki), onClick = onTalkToHaki)
    }
}

/** "Viernes, 25 de septiembre": patrón del idioma activo, con mayúscula inicial. */
private fun formatDate(calendar: Calendar, locale: Locale): String {
    val pattern = DateFormat.getBestDateTimePattern(locale, "EEEEdMMMM")
    val formatted = java.text.SimpleDateFormat(pattern, locale).format(calendar.time)
    return formatted.replaceFirstChar { if (it.isLowerCase()) it.titlecase(locale) else it.toString() }
}

/** Saludo según la hora, con el nombre si hay cuenta. */
@Composable
private fun greeting(name: String?, hour: Int): String {
    @StringRes val withName: Int
    @StringRes val withoutName: Int
    when (hour) {
        in 5..11 -> {
            withName = R.string.home_greeting_morning
            withoutName = R.string.home_greeting_morning_guest
        }
        in 12..18 -> {
            withName = R.string.home_greeting_afternoon
            withoutName = R.string.home_greeting_afternoon_guest
        }
        else -> {
            withName = R.string.home_greeting_evening
            withoutName = R.string.home_greeting_evening_guest
        }
    }
    return if (name != null) stringResource(withName, name) else stringResource(withoutName)
}

private val PreviewSituations = listOf(
    Situation(GuideSymbol.Package, text(R.string.situation_seized_title), text(R.string.situation_seized_summary), FakeRightsRepository.SEIZURE),
    Situation(GuideSymbol.BadgeAlert, text(R.string.situation_removed_title), text(R.string.situation_removed_summary), FakeRightsRepository.PROCEDURE),
)

/** 25 de septiembre de 2026, 9:41: la fecha del Figma. */
private fun previewCalendar() = Calendar.getInstance().apply { set(2026, Calendar.SEPTEMBER, 25, 9, 41) }

@Preview(name = "07 Inicio", widthDp = 390, heightDp = 760, locale = "es")
@Composable
internal fun HomeScreenPreview() = HakiTheme {
    HomeScreen(
        state = HomeUiState(name = "María", situations = PreviewSituations),
        onTalkToHaki = {}, onSeeAllRights = {}, onOpenGuide = {}, onOpenProfile = {}, onRetry = {},
        calendar = previewCalendar(),
    )
}

@Preview(name = "07 Inicio · cargando invitado", widthDp = 390, heightDp = 760, locale = "es")
@Composable
internal fun HomeScreenLoadingPreview() = HakiTheme {
    HomeScreen(
        state = HomeUiState(),
        onTalkToHaki = {}, onSeeAllRights = {}, onOpenGuide = {}, onOpenProfile = {}, onRetry = {},
        calendar = previewCalendar(),
    )
}
