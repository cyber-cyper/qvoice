package com.riniso.qvoice.catalog

import com.riniso.qvoice.service.TtsLocales
import com.riniso.qvoice.voices.BasicVoices
import com.riniso.qvoice.voices.VoiceFamily
import com.riniso.qvoice.voices.VoiceManifest

/**
 * The Basic voices the library offers (D-070): one per eSpeak NG language
 * that no voice of this build speaks, neither a listed catalogue entry nor
 * a built-in voice (owner's rule, 23 Dec 2026: "offered only where no better
 * voice exists"). Computed from the build's own lists, so a release build,
 * where the Indian voices wait for their Preview check, offers Basic
 * Bengali or Marathi meanwhile, and a debug build doesn't.
 *
 * Coverage is by language, not region: Hindi has Supertonic, so there is no
 * Basic Hindi, whatever the region. A language that gets a better voice
 * later drops its Basic entry; a Basic voice already added stays (it's an
 * installed folder), so nobody loses the voice they chose.
 */
object BasicCatalogue {

    /** Bytes an added Basic voice takes: its two small files and the receipt (a block each, rounded). */
    const val INSTALLED_SIZE = 12L * 1024

    /**
     * eSpeak NG writes a sentence in milliseconds (sandbox: 3 s of speech in
     * 3 ms); the hint is capped at the catalogue's maximum, 20 times the
     * built-in voice, which is already "faster than anyone listens".
     */
    const val SPEED_HINT = 20f

    fun entries(listed: List<CatalogEntry>, builtIn: List<VoiceManifest>): List<CatalogEntry> {
        val covered = (listed.map { it.manifest } + builtIn)
            .flatMap { it.languages }
            .mapNotNull { TtsLocales.toIso2Language(it) }
            .toSet()
        return BasicVoices.LANGUAGES
            .filter { TtsLocales.toIso2Language(it.tag) !in covered }
            .map(::entry)
    }

    fun entry(language: BasicVoices.BasicLanguage): CatalogEntry = CatalogEntry(
        manifest = BasicVoices.manifest(language),
        // Nothing is downloaded: the library adds a Basic voice on the spot
        // (VoiceLibrary.download sees isBasic). The download fields only keep
        // the entry's shape; size 0 also keeps space and mobile-data
        // questions away.
        download = DownloadInfo(url = "", sha256 = "", size = 0L, format = ArchiveFormat.TAR_BZ2, root = null),
        installedSize = INSTALLED_SIZE,
        summary = "Robotic, but it speaks ${language.name}. Nothing to download; " +
            "for when no other voice speaks the language.",
        acceptance = null,
        speedHint = SPEED_HINT,
    )
}

/** A Basic voice (eSpeak NG), added on the spot rather than downloaded. */
val CatalogEntry.isBasic: Boolean get() = manifest.family == VoiceFamily.ESPEAK
