package com.haki.ui.profile

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.core.content.FileProvider
import androidx.core.net.toUri
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.haki.R
import com.haki.data.session.Session
import com.haki.ui.components.HakiButton
import com.haki.ui.components.HakiButtonStyle
import com.haki.ui.components.HakiCard
import com.haki.ui.components.HakiCardShadow
import com.haki.ui.components.HakiCardTone
import com.haki.ui.components.HakiIcon
import com.haki.ui.components.HakiLinkStyle
import com.haki.ui.components.HakiNotice
import com.haki.ui.components.HakiNoticeTone
import com.haki.ui.components.HakiTag
import com.haki.ui.components.HakiTextLink
import com.haki.ui.components.HakiTopBar
import com.haki.ui.components.displayCase
import com.haki.ui.components.hakiClickable
import com.haki.ui.petition.AccountPromptDialog
import com.haki.ui.petition.HakiChoiceDialog
import com.haki.ui.theme.HakiTextSize
import com.haki.ui.theme.HakiTheme
import java.io.File

@Composable
fun ProfileDestination(
    onBack: () -> Unit,
    onSignUp: () -> Unit,
    onSignIn: () -> Unit,
    onSignedOut: () -> Unit,
    viewModel: ProfileViewModel = viewModel(factory = ProfileViewModel.Factory),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val gallery = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) viewModel.onPhotoPicked(uri)
    }
    // La cámara escribe en un archivo de la caché compartido por FileProvider; no requiere permisos.
    var pendingPhoto by rememberSaveable { mutableStateOf<String?>(null) }
    val camera = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { saved ->
        val uri = pendingPhoto
        if (saved && uri != null) viewModel.onPhotoPicked(uri.toUri())
        pendingPhoto = null
    }
    LaunchedEffect(state.signedOut) {
        if (state.signedOut) {
            viewModel.onSignedOutHandled()
            onSignedOut()
        }
    }
    ProfileScreen(
        state = state,
        actions = ProfileActions(
            onBack = onBack,
            onSignUp = onSignUp,
            onSignIn = onSignIn,
            onSignOut = viewModel::signOut,
            onTextSize = viewModel::onTextSize,
            onClearHistory = viewModel::clearHistory,
            onPickPhoto = { gallery.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
            onTakePhoto = {
                val uri = newProfilePhotoUri(context)
                pendingPhoto = uri.toString()
                camera.launch(uri)
            },
            onRemovePhoto = viewModel::removePhoto,
            onCallHelpLine = {
                // Abre el marcador con el número escrito; la llamada la confirma la persona.
                try {
                    context.startActivity(Intent(Intent.ACTION_DIAL, "tel:$HELP_LINE".toUri()))
                } catch (_: ActivityNotFoundException) {
                    // Tabletas sin teléfono: el número sigue visible en la tarjeta.
                }
            },
        ),
    )
}

class ProfileActions(
    val onBack: () -> Unit = {},
    val onSignUp: () -> Unit = {},
    val onSignIn: () -> Unit = {},
    val onSignOut: () -> Unit = {},
    val onTextSize: (HakiTextSize) -> Unit = {},
    val onClearHistory: () -> Unit = {},
    val onPickPhoto: () -> Unit = {},
    val onTakePhoto: () -> Unit = {},
    val onRemovePhoto: () -> Unit = {},
    val onCallHelpLine: () -> Unit = {},
)

/** 20 · Perfil y ajustes. La fila "Idioma" del Figma queda oculta hasta tener traducciones. */
@Composable
fun ProfileScreen(state: ProfileUiState, actions: ProfileActions, modifier: Modifier = Modifier) {
    val spacing = HakiTheme.spacing
    val colors = HakiTheme.colors
    var showTextSize by rememberSaveable { mutableStateOf(false) }
    var showPrivacy by rememberSaveable { mutableStateOf(false) }
    var confirmClear by rememberSaveable { mutableStateOf(false) }
    var showAccount by rememberSaveable { mutableStateOf(false) }
    var showPhoto by rememberSaveable { mutableStateOf(false) }

    Column(
        modifier
            .fillMaxSize()
            .background(colors.background),
    ) {
        HakiTopBar(title = stringResource(R.string.profile_title), onBack = actions.onBack)
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(start = spacing.screenHorizontal, end = spacing.screenHorizontal, top = spacing.s4, bottom = spacing.s10),
            verticalArrangement = Arrangement.spacedBy(spacing.blockGap),
        ) {
            if (state.historyCleared) {
                HakiNotice(title = stringResource(R.string.clear_history_done), tone = HakiNoticeTone.Success, announce = true)
            }
            if (state.photoFailed) {
                HakiNotice(title = stringResource(R.string.profile_photo_failed), tone = HakiNoticeTone.Error, announce = true)
            }
            ProfileHeader(
                session = state.session,
                photo = state.photo,
                photoSaving = state.photoSaving,
                // La foto es de la cuenta: al invitado se le explica primero cómo crearla.
                onPhoto = { if (state.isGuest) showAccount = true else showPhoto = true },
                onAccount = { showAccount = true },
                onSignOut = actions.onSignOut,
            )
            SettingsBlock(stringResource(R.string.profile_accessibility)) {
                SettingItem(
                    icon = R.drawable.ic_text,
                    title = stringResource(R.string.profile_text_size),
                    value = stringResource(state.textSize.label()),
                    description = stringResource(R.string.profile_text_size_body),
                    onClick = { showTextSize = true },
                )
            }
            SettingsBlock(stringResource(R.string.profile_privacy_help)) {
                SettingItem(
                    icon = R.drawable.ic_lock,
                    title = stringResource(R.string.profile_privacy),
                    description = stringResource(R.string.profile_privacy_body),
                    onClick = { showPrivacy = true },
                )
                SettingItem(
                    icon = R.drawable.ic_trash_2,
                    title = stringResource(R.string.profile_clear_history),
                    description = stringResource(R.string.profile_clear_history_body),
                    onClick = { confirmClear = true },
                    danger = true,
                )
                HelpLineCard(onClick = actions.onCallHelpLine)
            }
            HakiNotice(
                title = stringResource(R.string.profile_important_title),
                body = stringResource(R.string.profile_important_body),
                tone = HakiNoticeTone.Warning,
            )
        }
    }

    if (showTextSize) {
        HakiChoiceDialog(
            title = stringResource(R.string.profile_text_size),
            options = HakiTextSize.entries.map { it to stringResource(it.label()) },
            selected = state.textSize,
            onSelect = {
                actions.onTextSize(it)
                showTextSize = false
            },
            onDismiss = { showTextSize = false },
        )
    }
    if (showPrivacy) {
        InfoDialog(
            title = stringResource(R.string.privacy_title),
            body = stringResource(R.string.privacy_body),
            onDismiss = { showPrivacy = false },
        )
    }
    if (confirmClear) {
        AlertDialog(
            onDismissRequest = { confirmClear = false },
            containerColor = colors.background,
            shape = HakiTheme.shapes.cardLarge,
            title = { Text(stringResource(R.string.clear_history_title).displayCase(), style = HakiTheme.typography.cardHeading, color = colors.ink) },
            text = { Text(stringResource(R.string.clear_history_body), style = HakiTheme.typography.body, color = colors.inkMuted) },
            confirmButton = {
                HakiTextLink(
                    text = stringResource(R.string.clear_history_confirm),
                    onClick = {
                        confirmClear = false
                        actions.onClearHistory()
                    },
                    wrapContent = true,
                )
            },
            dismissButton = {
                HakiTextLink(text = stringResource(R.string.action_cancel), onClick = { confirmClear = false }, wrapContent = true)
            },
        )
    }
    if (showPhoto) {
        PhotoSheet(
            hasPhoto = state.photo != null,
            onGallery = {
                showPhoto = false
                actions.onPickPhoto()
            },
            onCamera = {
                showPhoto = false
                actions.onTakePhoto()
            },
            onRemove = {
                showPhoto = false
                actions.onRemovePhoto()
            },
            onDismiss = { showPhoto = false },
        )
    }
    if (showAccount) {
        AccountPromptDialog(
            title = stringResource(R.string.profile_user_fallback),
            body = stringResource(R.string.profile_guest_body),
            onSignUp = {
                showAccount = false
                actions.onSignUp()
            },
            onSignIn = {
                showAccount = false
                actions.onSignIn()
            },
            onDismiss = { showAccount = false },
        )
    }
}

/**
 * Encabezado de Perfil: foto grande, nombre y celular. Con cuenta, la foto se cambia tocándola o
 * con "Cambiar foto"; el invitado ve cómo crear su cuenta (la foto es de la cuenta).
 */
@Composable
private fun ProfileHeader(
    session: Session,
    photo: ImageBitmap?,
    photoSaving: Boolean,
    onPhoto: () -> Unit,
    onAccount: () -> Unit,
    onSignOut: () -> Unit,
) {
    val spacing = HakiTheme.spacing
    val colors = HakiTheme.colors
    val typography = HakiTheme.typography
    val user = session as? Session.User
    val name = user?.name?.takeIf { it.isNotBlank() }
    HakiCard(tone = HakiCardTone.Peach, large = true, shadow = HakiCardShadow.Soft, gap = spacing.s16) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(spacing.s8),
        ) {
            ProfileAvatar(
                photo = photo,
                initials = name?.initials(),
                editable = user != null,
                saving = photoSaving,
                onClick = onPhoto,
            )
            Text(
                text = when {
                    user == null -> stringResource(R.string.profile_guest_mode)
                    name == null -> stringResource(R.string.profile_user_fallback)
                    else -> name
                }.displayCase(),
                modifier = Modifier
                    .padding(top = spacing.s6)
                    .semantics { heading() },
                style = typography.titleLong,
                color = colors.ink,
                textAlign = TextAlign.Center,
            )
            Text(
                text = when {
                    user == null -> stringResource(R.string.profile_guest_body)
                    user.email != null -> user.email
                    else -> stringResource(R.string.profile_user_body)
                },
                style = typography.description,
                color = colors.inkMuted,
                textAlign = TextAlign.Center,
            )
        }
        if (user == null) {
            HakiButton(text = stringResource(R.string.profile_guest_cta), onClick = onAccount, icon = R.drawable.ic_user_round)
        } else {
            HakiButton(
                text = stringResource(if (photo == null) R.string.profile_photo_add else R.string.profile_photo_edit),
                onClick = onPhoto,
                style = HakiButtonStyle.Secondary,
                icon = R.drawable.ic_camera,
                loading = photoSaving,
            )
            HakiTextLink(
                text = stringResource(R.string.profile_sign_out),
                onClick = onSignOut,
                style = HakiLinkStyle.Accent,
            )
        }
    }
}

/**
 * Foto de perfil con anillo blanco. Sin foto muestra las iniciales (o el ícono de persona).
 * Con cuenta lleva la insignia de cámara; mientras se guarda, un velo con indicador.
 */
@Composable
private fun ProfileAvatar(photo: ImageBitmap?, initials: String?, editable: Boolean, saving: Boolean, onClick: () -> Unit) {
    val colors = HakiTheme.colors
    val sizes = HakiTheme.sizes
    val circle = HakiTheme.shapes.full
    val savingLabel = stringResource(R.string.profile_photo_saving)
    Box(
        Modifier
            .size(sizes.avatarHero)
            .hakiClickable(onClick = onClick, shape = circle, enabled = !saving, onClickLabel = stringResource(R.string.profile_photo_change)),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .border(sizes.avatarHeroRing, colors.surface, circle)
                .padding(sizes.avatarHeroRing)
                .clip(circle)
                .background(colors.accent),
            contentAlignment = Alignment.Center,
        ) {
            when {
                photo != null -> Image(
                    bitmap = photo,
                    contentDescription = stringResource(R.string.profile_photo_title),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
                initials != null -> Text(initials, style = HakiTheme.typography.titleScreen, color = colors.onInk)
                else -> HakiIcon(R.drawable.ic_user_round, null, size = sizes.avatarHero / 2, tint = colors.onInk)
            }
            if (saving) {
                Box(
                    Modifier
                        .fillMaxSize()
                        .background(colors.ink.copy(alpha = 0.45f))
                        .semantics { contentDescription = savingLabel },
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator(color = colors.onInk, strokeWidth = sizes.avatarHeroRing / 2)
                }
            }
        }
        if (editable) {
            Box(
                Modifier
                    .align(Alignment.BottomEnd)
                    .size(sizes.avatarHeroBadge)
                    .background(colors.ink, circle)
                    .border(sizes.avatarHeroRing / 2, colors.peach, circle),
                contentAlignment = Alignment.Center,
            ) {
                HakiIcon(R.drawable.ic_camera, null, size = sizes.avatarHeroBadgeIcon, tint = colors.onInk)
            }
        }
    }
}

/** "María José Pérez" → "MP". */
private fun String.initials(): String =
    trim().split(Regex("\\s+")).filter { it.isNotEmpty() }.let { listOfNotNull(it.firstOrNull(), it.drop(1).lastOrNull()) }
        .joinToString("") { it.first().uppercase() }

/** Panel inferior de la foto: galería, cámara y, si ya hay foto, quitarla. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PhotoSheet(
    hasPhoto: Boolean,
    onGallery: () -> Unit,
    onCamera: () -> Unit,
    onRemove: () -> Unit,
    onDismiss: () -> Unit,
) {
    val spacing = HakiTheme.spacing
    val colors = HakiTheme.colors
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = colors.background,
        shape = HakiTheme.shapes.cardLarge,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = spacing.screenHorizontal, end = spacing.screenHorizontal, bottom = spacing.s24),
            verticalArrangement = Arrangement.spacedBy(spacing.s8),
        ) {
            Text(
                stringResource(R.string.profile_photo_title).displayCase(),
                modifier = Modifier.semantics { heading() },
                style = HakiTheme.typography.cardHeading,
                color = colors.ink,
            )
            Text(
                stringResource(R.string.profile_photo_sheet_body),
                modifier = Modifier.padding(bottom = spacing.s8),
                style = HakiTheme.typography.description,
                color = colors.inkMuted,
            )
            PhotoOption(R.drawable.ic_image, stringResource(R.string.profile_photo_gallery), onGallery)
            PhotoOption(R.drawable.ic_camera, stringResource(R.string.profile_photo_camera), onCamera)
            if (hasPhoto) {
                PhotoOption(R.drawable.ic_trash_2, stringResource(R.string.profile_photo_remove), onRemove, danger = true)
            }
        }
    }
}

@Composable
private fun PhotoOption(@DrawableRes icon: Int, label: String, onClick: () -> Unit, danger: Boolean = false) {
    val colors = HakiTheme.colors
    val spacing = HakiTheme.spacing
    val shape = HakiTheme.shapes.card
    val content = if (danger) colors.onError else colors.ink
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .hakiClickable(onClick = onClick, shape = shape, role = Role.Button)
            .background(colors.surface, shape)
            .border(HakiTheme.sizes.border, colors.outline, shape)
            .padding(horizontal = spacing.s12, vertical = spacing.s10),
        horizontalArrangement = Arrangement.spacedBy(spacing.s12),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(HakiTheme.sizes.sheetOptionIcon)
                .background(if (danger) colors.errorContainer else colors.peach, HakiTheme.shapes.full),
            contentAlignment = Alignment.Center,
        ) {
            HakiIcon(icon, null, size = HakiTheme.sizes.iconField, tint = content)
        }
        Text(label, style = HakiTheme.typography.option, color = content)
    }
}

private fun newProfilePhotoUri(context: Context): Uri {
    val folder = File(context.cacheDir, "profile").apply { mkdirs() }
    val file = File(folder, "perfil-${System.currentTimeMillis()}.jpg")
    return FileProvider.getUriForFile(context, "${context.packageName}.files", file)
}

/** Bloque blanco con título 24 ("Accesibilidad", "Privacidad y ayuda"). */
@Composable
private fun SettingsBlock(title: String, content: @Composable () -> Unit) {
    HakiCard(gap = HakiTheme.spacing.blockGap) {
        Text(
            title.displayCase(),
            modifier = Modifier.semantics { heading() },
            style = HakiTheme.typography.section,
            color = HakiTheme.colors.ink,
        )
        content()
    }
}

/** Ajuste: caja crema con ícono, título, valor opcional, flecha y descripción. [danger]: en ladrillo. */
@Composable
private fun SettingItem(
    @DrawableRes icon: Int,
    title: String,
    description: String,
    onClick: () -> Unit,
    value: String? = null,
    danger: Boolean = false,
) {
    val spacing = HakiTheme.spacing
    val colors = HakiTheme.colors
    val shape = HakiTheme.shapes.large
    val content = if (danger) colors.onError else colors.ink
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = HakiTheme.sizes.minTouchTarget)
            .hakiClickable(onClick = onClick, shape = shape)
            .background(colors.background, shape)
            .border(HakiTheme.sizes.border, colors.outline, shape)
            .padding(spacing.s12),
        verticalArrangement = Arrangement.spacedBy(spacing.s8),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(spacing.s10), verticalAlignment = Alignment.CenterVertically) {
            HakiIcon(icon, null, size = HakiTheme.sizes.iconButtonGlyph, tint = content)
            Text(
                title,
                modifier = Modifier.weight(1f),
                style = if (danger) HakiTheme.typography.button else HakiTheme.typography.body,
                color = content,
            )
            if (value != null) Text(value, style = HakiTheme.typography.label, color = colors.inkMuted)
            HakiIcon(R.drawable.ic_chevron_right, null, size = HakiTheme.sizes.iconSmall, tint = if (danger) content else colors.inkMuted)
        }
        Text(description, style = HakiTheme.typography.footnote, color = if (danger) colors.onError else colors.inkMuted)
    }
}

/** Línea 195: tarjeta menta que abre el marcador. */
@Composable
private fun HelpLineCard(onClick: () -> Unit) {
    val colors = HakiTheme.colors
    HakiCard(tone = HakiCardTone.Success, onClick = onClick, onClickLabel = stringResource(R.string.profile_help_line_action)) {
        Row(horizontalArrangement = Arrangement.spacedBy(HakiTheme.spacing.s10), verticalAlignment = Alignment.CenterVertically) {
            HakiIcon(R.drawable.ic_phone, null, size = HakiTheme.sizes.iconLarge, tint = colors.onSuccess)
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.profile_help_line_title), style = HakiTheme.typography.option, color = colors.onSuccess)
                Text(stringResource(R.string.profile_help_line_body), style = HakiTheme.typography.subtitle, color = colors.onSuccess)
            }
        }
    }
}

@Composable
private fun InfoDialog(title: String, body: String, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = HakiTheme.colors.background,
        shape = HakiTheme.shapes.cardLarge,
        title = { Text(title.displayCase(), style = HakiTheme.typography.cardHeading, color = HakiTheme.colors.ink) },
        text = {
            Text(
                body,
                modifier = Modifier
                    .clip(HakiTheme.shapes.small)
                    .verticalScroll(rememberScrollState()),
                style = HakiTheme.typography.body,
                color = HakiTheme.colors.ink,
            )
        },
        confirmButton = { HakiTextLink(text = stringResource(R.string.action_close), onClick = onDismiss, wrapContent = true) },
    )
}

private fun HakiTextSize.label(): Int = when (this) {
    HakiTextSize.Small -> R.string.text_size_small
    HakiTextSize.Medium -> R.string.text_size_medium
    HakiTextSize.Large -> R.string.text_size_large
    HakiTextSize.ExtraLarge -> R.string.text_size_extra_large
}

private const val HELP_LINE = "195"

@Preview(name = "20 Perfil invitado", widthDp = 390, heightDp = 931)
@Composable
internal fun ProfileGuestPreview() = HakiTheme { ProfileScreen(ProfileUiState(), ProfileActions()) }

@Preview(name = "20 Perfil con cuenta", widthDp = 390, heightDp = 931)
@Composable
internal fun ProfileUserPreview() = HakiTheme {
    ProfileScreen(ProfileUiState(session = Session.User("María"), textSize = HakiTextSize.Large), ProfileActions())
}
