package com.riniso.qvoice.ui

import com.riniso.qvoice.service.TtsLocales
import java.util.Locale

/** Display-only discovery. Unknown speed/size is never treated as fast/zero. */
internal object VoiceDiscovery {
    enum class Status { ALL, INSTALLED, AVAILABLE }
    enum class Sort { DEFAULT, NAME, DOWNLOAD_SIZE, SPEED }
    data class Entry(
        val id: String,
        val name: String,
        val languages: List<String>,
        val searchFields: List<String>,
        val installed: Boolean,
        val downloadBytes: Long?,
        val speed: Float?,
    )
    const val MAX_QUERY = 200

    fun languageLabel(code: String, locale: Locale): String =
        TtsLocales.localeFor(code).getDisplayLanguage(locale).ifBlank { code }

    fun languages(entries: List<Entry>, locale: Locale): List<String> = entries
        .flatMap { it.languages }.mapNotNull { TtsLocales.parseTag(it)?.first }
        .distinct().sortedWith(compareBy<String> { languageLabel(it, locale).lowercase(locale) }.thenBy { it })

    fun searchIndex(entry: Entry, locale: Locale): String = buildList {
        add(entry.name)
        add(entry.id)
        addAll(entry.searchFields)
        entry.languages.forEach { tag ->
            add(tag)
            val parsed = TtsLocales.parseTag(tag) ?: return@forEach
            val language = TtsLocales.localeFor(parsed.first)
            val regional = TtsLocales.localeFor(tag)
            add(parsed.first)
            add(language.getDisplayLanguage(locale))
            add(language.getDisplayLanguage(Locale.ENGLISH))
            add(language.getDisplayLanguage(language))
            add(regional.getDisplayName(locale))
            add(regional.getDisplayName(Locale.ENGLISH))
        }
    }.joinToString(" ").lowercase(Locale.ROOT)

    fun select(
        entries: List<Entry>, query: String, language: String?, status: Status,
        fastOnly: Boolean, sort: Sort, locale: Locale, fastAt: Float,
    ): List<Entry> {
        val terms = query.take(MAX_QUERY).trim().lowercase(Locale.ROOT).split(Regex("\\s+")).filter { it.isNotEmpty() }
        val matches = entries.filter { entry ->
            VoiceLibraryLanguage.matches(language, entry.languages) &&
                (status == Status.ALL || entry.installed == (status == Status.INSTALLED)) &&
                (!fastOnly || entry.speed?.let { it.isFinite() && it >= fastAt } == true) &&
                (terms.isEmpty() || searchIndex(entry, locale).let { index -> terms.all { it in index } })
        }
        val name = compareBy<Entry> { it.name.lowercase(locale) }.thenBy { it.id }
        return when (sort) {
            Sort.DEFAULT -> matches
            Sort.NAME -> matches.sortedWith(name)
            Sort.DOWNLOAD_SIZE -> matches.sortedWith(compareBy<Entry> { it.downloadBytes?.takeIf { n -> n > 0 } == null }
                .thenBy { it.downloadBytes?.takeIf { n -> n > 0 } ?: Long.MAX_VALUE }.then(name))
            Sort.SPEED -> matches.sortedWith(compareBy<Entry> { it.speed?.takeIf { n -> n.isFinite() && n > 0 } == null }
                .thenByDescending { it.speed?.takeIf { n -> n.isFinite() && n > 0 } ?: 0f }.then(name))
        }
    }
}
