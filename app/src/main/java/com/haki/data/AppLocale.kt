package com.haki.data

import android.content.Context
import com.haki.R
import java.util.Locale

/**
 * Idioma en que están los textos de la app. Puede no ser el del teléfono (un teléfono en inglés
 * ve la app en español porque no hay traducción): fechas, dictado, PDF e IA usan este.
 */
fun Context.appLocale(): Locale = Locale.forLanguageTag(getString(R.string.app_locale))
