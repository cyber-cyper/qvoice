package com.riniso.qvoice.ui

import com.riniso.qvoice.service.TtsLocales
import java.util.IllformedLocaleException
import java.util.Locale

/** A display-only filter for the public voice library. Never selects or downloads a voice. */
object VoiceLibraryLanguage {
    const val EXTRA_LANGUAGE = "com.riniso.qvoice.extra.LANGUAGE"
    private const val MAX_TAG_LENGTH = 64

    /** Strict BCP-47 input from an external caller, reduced to a primary language. */
    fun fromExtra(raw: String?): String? {
        if (raw.isNullOrEmpty() || raw.length > MAX_TAG_LENGTH) return null
        if (!raw.all { it in 'a'..'z' || it in 'A'..'Z' || it in '0'..'9' || it == '-' }) return null
        val locale = try {
            Locale.Builder().setLanguageTag(raw).build()
        } catch (_: IllformedLocaleException) {
            return null
        }
        val language = locale.language
        if (language.isEmpty() || language == "und") return null
        return TtsLocales.toIso2Language(language)
    }

    /** Packs may contain many languages, including regional variants. */
    fun matches(filter: String?, languages: List<String>): Boolean =
        filter == null || languages.any { TtsLocales.parseTag(it)?.first == filter }
}
