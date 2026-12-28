package com.example.autoadskipper

import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat

object LocaleHelper {
    fun applyLanguage(langCode: String) {
        val locales = when (langCode) {
            "en" -> LocaleListCompat.forLanguageTags("en")
            "tr" -> LocaleListCompat.forLanguageTags("tr")
            else -> LocaleListCompat.getEmptyLocaleList()
        }
        AppCompatDelegate.setApplicationLocales(locales)
    }
}
