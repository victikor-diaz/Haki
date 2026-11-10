package com.haki.data.settings

import android.content.Context
import androidx.core.content.edit
import com.haki.ui.theme.HakiTextSize
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Ajustes de la persona que se guardan en el teléfono (Perfil y ajustes). */
interface SettingsRepository {
    val textSize: StateFlow<HakiTextSize>
    fun setTextSize(size: HakiTextSize)
}

class PreferencesSettingsRepository(context: Context) : SettingsRepository {
    private val prefs = context.getSharedPreferences(FILE, Context.MODE_PRIVATE)

    private val size = MutableStateFlow(
        prefs.getString(KEY_TEXT_SIZE, null)
            ?.let { saved -> HakiTextSize.entries.firstOrNull { it.name == saved } }
            ?: HakiTextSize.Medium,
    )
    override val textSize: StateFlow<HakiTextSize> = size.asStateFlow()

    override fun setTextSize(size: HakiTextSize) {
        prefs.edit { putString(KEY_TEXT_SIZE, size.name) }
        this.size.value = size
    }

    private companion object {
        const val FILE = "haki_settings"
        const val KEY_TEXT_SIZE = "text_size"
    }
}
