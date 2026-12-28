package com.riniso.qvoice.voices

import com.riniso.qvoice.service.TtsLocales

/**
 * Which voices a build lists, installed or downloadable (D-063, D-069).
 *
 * Indic Tiny voices were to go public one language at a time, each after a
 * native speaker's check (the owner's gate of 23 Dec 2026). On 24 Dec 2026
 * the owner released them all at once, Tamil included, without waiting for
 * those checks or Tamil's blind test against Google (roadmap R6). The
 * per-language switch stays: it is how a language that turns out badly can
 * be withdrawn from release builds in one line. Every Indic Tiny voice keeps
 * its Preview line in the library, which asks native speakers to report a
 * wrong word: with no listener check before release, that is now how
 * mistakes come in. The EveryVoice languages (D-074) are released the same
 * way (owner, 25 Dec 2026), and carry the same line.
 */
object VoiceRelease {

    /**
     * ISO 639-1 codes whose Indic Tiny voice release builds offer: the ten of
     * QVoice's `voices-1` release, Tamil, and Indian English (owner, 24 Dec 2026). Remove a
     * code to hold a language back again.
     */
    val INDIC_TINY_RELEASED: Set<String> = setOf("hi", "bn", "mr", "te", "gu", "kn", "or", "ml", "pa", "as", "ta", "en")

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
    fun isPreview(manifest: VoiceManifest): Boolean =
        manifest.family in setOf(VoiceFamily.INDIC_TINY, VoiceFamily.EVERYVOICE, VoiceFamily.PIPER_RULES)
}
