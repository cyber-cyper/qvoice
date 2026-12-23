package com.riniso.qvoice.voices

import com.riniso.qvoice.service.TtsLocales

/**
 * Which voices a build lists, installed or downloadable (D-063, D-069).
 *
 * Indic Tiny voices go public one language at a time: a language joins
 * [INDIC_TINY_RELEASED] when one native speaker has heard its five Preview
 * sentences and understood them (the owner's gate of 23 Dec 2026; Tamil and
 * Hindi also take the blind test against Google's voices, roadmap R6). Until
 * then only debug builds list it, for testing. Every Indic Tiny voice carries
 * a Preview badge in the library while native speakers keep checking it.
 */
object VoiceRelease {

    /** ISO 639-1 codes whose Indic Tiny voice is offered in release builds. Add one per passed check. */
    val INDIC_TINY_RELEASED: Set<String> = emptySet()

    /**
     * Whether a build lists [manifest]: everything but Indic Tiny always;
     * Indic Tiny in debug builds ([experimental]), or when all its languages
     * are released.
     */
    fun isListed(manifest: VoiceManifest, experimental: Boolean, released: Set<String> = INDIC_TINY_RELEASED): Boolean {
        if (manifest.family != VoiceFamily.INDIC_TINY || experimental) return true
        val languages = manifest.languages.mapNotNull { TtsLocales.parseTag(it)?.first }
        return languages.isNotEmpty() && languages.all { it in released }
    }

    /** Shown with a Preview badge: new voices native speakers are still checking. */
    fun isPreview(manifest: VoiceManifest): Boolean = manifest.family == VoiceFamily.INDIC_TINY
}
