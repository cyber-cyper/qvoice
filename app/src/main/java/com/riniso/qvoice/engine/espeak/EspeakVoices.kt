package com.riniso.qvoice.engine.espeak

/**
 * One voice of eSpeak NG's own list (espeak_ListVoices): its identifier, the
 * file under espeak-ng-data/lang ("gmq/is"), its English name ("Icelandic"),
 * and the language tags it answers to, in eSpeak NG's order with their
 * priorities (lower = preferred when that tag is asked for).
 *
 * The first tag is the voice's own language ("en-gb-scotland" for Scottish
 * English, which also answers to "en" at priority 4). Not sorted by
 * priority: that would make plain "en" the Scottish voice's language.
 */
data class EspeakVoice(
    val identifier: String,
    val name: String,
    val languages: List<String>,
    val priorities: List<Int>,
    val gender: Int,
) {
    /** The language this voice is for: eSpeak NG's first tag. */
    val language: String get() = languages.first()
}

object EspeakVoices {

    /**
     * Parses the lines [EspeakNative.nativeVoices] returns:
     * identifier TAB name TAB gender TAB "priority:tag priority:tag …".
     * Lines that don't fit are skipped rather than failing the whole list:
     * a voice eSpeak NG lists oddly shouldn't take the other hundred with it.
     */
    fun parse(lines: Array<String>): List<EspeakVoice> = lines.mapNotNull { line ->
        val parts = line.split('\t')
        if (parts.size != 4 || parts[0].isBlank() || parts[1].isBlank()) return@mapNotNull null
        val tags = parts[3].split(' ').mapNotNull { pair ->
            val colon = pair.indexOf(':')
            if (colon <= 0) return@mapNotNull null
            val priority = pair.substring(0, colon).toIntOrNull()
            val tag = pair.substring(colon + 1)
            if (priority == null || tag.isBlank()) null else tag to priority
        }
        if (tags.isEmpty()) return@mapNotNull null
        EspeakVoice(parts[0], parts[1], tags.map { it.first }, tags.map { it.second }, parts[2].toIntOrNull() ?: 0)
    }
}
