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
        /** A Basic voice (eSpeak NG, D-070), added rather than downloaded. */
        val basic: Boolean = false,
    )
    const val MAX_QUERY = 200

    fun languageLabel(code: String, locale: Locale): String =
        TtsLocales.localeFor(code).getDisplayLanguage(locale).ifBlank { code }

    fun languages(entries: List<Entry>, locale: Locale): List<String> = entries
        .flatMap { it.languages }.mapNotNull { TtsLocales.parseTag(it)?.first }
        .distinct().sortedWith(compareBy<String> { languageLabel(it, locale).lowercase(locale) }.thenBy { it })

    /**
     * One row of the language picker (roadmap L4): the language's name in
     * itself ("हिन्दी"), in the phone's language ("Hindi") and how many
     * voice packs speak it.
     */
    data class LanguageOption(val code: String, val native: String, val local: String, val packs: Int)

    /** The picker's two groups, as Android's own language settings show them. */
    data class LanguageOptions(val suggested: List<LanguageOption>, val others: List<LanguageOption>) {
        val isEmpty: Boolean get() = suggested.isEmpty() && others.isEmpty()
    }

    /**
     * The picker for 45+ languages: the phone's own languages first, in the
     * order the user put them in Settings ([phoneLanguages], any tag form),
     * then the rest alphabetically by their name in [locale]. [query]
     * matches the code or the name in itself, in [locale] or in English, so
     * "Hindi", "हिन्दी" and "hi" all find Hindi.
     */
    fun languageOptions(entries: List<Entry>, locale: Locale, phoneLanguages: List<String>, query: String = ""): LanguageOptions {
        val packs = HashMap<String, Int>()
        for (entry in entries) {
            entry.languages.mapNotNull { TtsLocales.parseTag(it)?.first }.distinct().forEach { packs.merge(it, 1, Int::plus) }
        }
        val q = query.take(MAX_QUERY).trim().lowercase(Locale.ROOT)
        val options = languages(entries, locale).map { code ->
            val language = TtsLocales.localeFor(code)
            LanguageOption(
                code = code,
                native = language.getDisplayLanguage(language).ifBlank { code }.replaceFirstChar { it.titlecase(language) },
                local = languageLabel(code, locale).replaceFirstChar { it.titlecase(locale) },
                packs = packs[code] ?: 0,
            )
        }.filter { o ->
            q.isEmpty() || o.code == q || listOf(o.native, o.local, TtsLocales.localeFor(o.code).getDisplayLanguage(Locale.ENGLISH))
                .any { it.lowercase(Locale.ROOT).contains(q) }
        }
        val phone = phoneLanguages.mapNotNull { TtsLocales.parseTag(it)?.first }.distinct()
        val suggested = phone.mapNotNull { code -> options.firstOrNull { it.code == code } }
        return LanguageOptions(suggested, options.filter { it !in suggested })
    }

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
        fastOnly: Boolean, sort: Sort, locale: Locale, fastAt: Float, keepsUpAt: Float,
    ): List<Entry> {
        val terms = query.take(MAX_QUERY).trim().lowercase(Locale.ROOT).split(Regex("\\s+")).filter { it.isNotEmpty() }
        // The unfiltered list leaves out Basic voices not yet added: some 70
        // robotic voices would bury the real ones. Picking a language or
        // searching shows them (slice 48), as does "On this phone" once added.
        val browsing = language == null && terms.isEmpty()
        val matches = entries.filter { entry ->
            !(browsing && entry.basic && !entry.installed) &&
            VoiceLibraryLanguage.matches(language, entry.languages) &&
                (status == Status.ALL || entry.installed == (status == Status.INSTALLED)) &&
                (!fastOnly || entry.speed?.let { it.isFinite() && it >= fastAt } == true) &&
                (terms.isEmpty() || searchIndex(entry, locale).let { index -> terms.all { it in index } })
        }
        val name = compareBy<Entry> { it.name.lowercase(locale) }.thenBy { it.id }
        return when (sort) {
            // For one language, what this phone can read without pauses comes first:
            // on a slow phone Spanish would otherwise open with two big packs that
            // stutter, and the small fast voice below them (D-078). Unknown speed isn't slow.
            Sort.DEFAULT -> if (language == null) matches else matches.sortedBy { e -> e.speed?.let { it.isFinite() && it < keepsUpAt } == true }
            Sort.NAME -> matches.sortedWith(name)
            Sort.DOWNLOAD_SIZE -> matches.sortedWith(compareBy<Entry> { it.downloadBytes?.takeIf { n -> n > 0 } == null }
                .thenBy { it.downloadBytes?.takeIf { n -> n > 0 } ?: Long.MAX_VALUE }.then(name))
            Sort.SPEED -> matches.sortedWith(compareBy<Entry> { it.speed?.takeIf { n -> n.isFinite() && n > 0 } == null }
                .thenByDescending { it.speed?.takeIf { n -> n.isFinite() && n > 0 } ?: 0f }.then(name))
        }
    }
}
