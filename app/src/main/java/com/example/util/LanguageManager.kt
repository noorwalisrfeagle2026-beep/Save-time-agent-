package com.example.util

import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import java.util.Locale

data class SupportedLanguage(
    val code: String,
    val nativeLabel: String,
    val shortBadge: String,
)

object LanguageManager {
    val supportedLanguages = listOf(
        SupportedLanguage("en", "English", "EN"),
        SupportedLanguage("tr", "Türkçe", "TR"),
        SupportedLanguage("es", "Español", "ES"),
        SupportedLanguage("de", "Deutsch", "DE"),
        SupportedLanguage("fr", "Français", "FR"),
        SupportedLanguage("ar", "العربية", "AR"),
        SupportedLanguage("hi", "हिन्दी", "HI"),
        SupportedLanguage("ja", "日本語", "JA"),
    )

    fun applyLanguage(languageTag: String) {
        val locales = LocaleListCompat.forLanguageTags(languageTag)
        AppCompatDelegate.setApplicationLocales(locales)
    }

    fun currentLanguageTag(): String {
        val current = AppCompatDelegate.getApplicationLocales()
        val rawTag = if (!current.isEmpty) {
            current[0]?.language ?: Locale.getDefault().language
        } else {
            Locale.getDefault().language
        }
        val normalized = rawTag.lowercase(Locale.ROOT).substringBefore('-').substringBefore('_')
        return if (supportedLanguages.any { it.code == normalized }) normalized else "en"
    }

    fun labelFor(code: String): String =
        supportedLanguages.firstOrNull { it.code == code }?.nativeLabel ?: code
}
