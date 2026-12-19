// Idioma de los textos de la app, que puede no ser el del teléfono.
package com.haki.data

import android.content.Context
import com.haki.R
import java.util.Locale

/** Idioma que usan las fechas, el dictado, el PDF y la IA. */
fun Context.appLocale(): Locale = Locale.forLanguageTag(getString(R.string.app_locale))
