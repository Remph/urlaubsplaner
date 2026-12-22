// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Remph

package de.remph.urlaubsplaner

import android.annotation.SuppressLint
import android.content.Context
import android.content.res.Configuration
import android.os.LocaleList
import de.remph.urlaubsplaner.core.ics.IcsLanguage
import java.util.Locale

/**
 * The language of the texts for a phone with these languages: the first German or English one, and
 * German when there is none. The screens and the widget both ask here, and the calendar file uses
 * the same rule ([IcsLanguage]).
 */
fun LocaleList.appLocale(): Locale =
    IcsLanguage.firstSupported(List(size()) { get(it) }) ?: Locale.GERMAN

/**
 * For `attachBaseContext` of every activity. On a phone set to a third language Android finds no
 * texts for it and takes the German ones, but dates, digits and the direction of the layout still
 * come from the phone's language: German sentences with Turkish weekdays, or ٣٠ days on an Arabic
 * phone. With this the whole screen is in the language of its texts, dialogs included.
 *
 * A phone in German or English gets its context back unchanged.
 *
 * Lint would want a download of the language: that is for app bundles split by language, and this
 * APK carries both.
 */
@SuppressLint("AppBundleLocaleChanges")
fun Context.withAppLanguage(): Context {
    val locales = resources.configuration.locales
    val locale = locales.appLocale()
    if (locale == locales[0]) return this
    // Only the language: the rest stays unset, so it goes on following the phone.
    return createConfigurationContext(
        Configuration().apply {
            fontScale = 0f
            setLocales(LocaleList(locale))
        },
    )
}
