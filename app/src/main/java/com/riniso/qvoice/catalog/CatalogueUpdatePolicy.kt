package com.riniso.qvoice.catalog

import com.riniso.qvoice.voices.VoiceManifest
import java.util.Locale

/** Pure admission policy. A successful result is NOT permission to publish: the
 * caller must reverify cached history under current pins and serialize evaluation,
 * durable commit and publication with download/install ownership (future slices).
 * No persistence, clocks, network or application state is accessed here. */
internal object CatalogueUpdatePolicy {
    enum class Result { NEW_VERSION, UNCHANGED }
    enum class Reason {
        CATALOGUE_ROLLBACK, VERSION_CONFLICT, PACK_REMOVED, PACK_ROLLBACK,
        PACK_VERSION_CONFLICT, FAMILY_CHANGED, LICENCE_CHANGED, SPEAKER_CHANGED,
        LANGUAGE_REMOVED, DEFAULT_SPEAKER_CHANGED, INSTALLED_CONFLICT, DOWNLOAD_ACTIVE
    }
    class Rejected(val reason: Reason) : IllegalArgumentException("Catalogue update rejected: $reason")

    /** Bundled bytes MUST come from the trusted APK, not disk/network. Previous
     * MUST be the most recently committed authenticated payload, if any. Installed
     * and active entries must be captured under the caller's publication lock.
     * Missing durable history is not equivalent to first run (cache handles that).
     */
    fun evaluate(
        bundledBytes: ByteArray,
        previous: AuthenticatedCatalogue?,
        candidate: AuthenticatedCatalogue,
        installed: List<VoiceManifest> = emptyList(),
        activeDownloads: List<CatalogEntry> = emptyList(),
    ): Result {
        val baselineBytes = bundledBytes.copyOf()
        val baseline = RemoteCatalogueSchema.parseUntrusted(baselineBytes).catalogue
        // Reparse private authenticated bytes, not the exposed mutable list graph.
        val incomingBytes = candidate.payloadBytes()
        val incoming = RemoteCatalogueSchema.parseUntrusted(incomingBytes).catalogue
        compare(baseline, baselineBytes, incoming, incomingBytes)
        val priorBytes = previous?.payloadBytes()
        val prior = priorBytes?.let { bytes ->
            RemoteCatalogueSchema.parseUntrusted(bytes).catalogue.also { compare(it, bytes, incoming, incomingBytes) }
        }
        val byId = incoming.entries.associateBy { it.id }
        for (m in installed) {
            val next = byId[m.id]
            if (next == null) {
                if (incoming.entries.any { it.id.lowercase(Locale.ROOT) == m.id.lowercase(Locale.ROOT) })
                    reject(Reason.INSTALLED_CONFLICT)
                continue // unrelated installed voices remain untouched
            }
            if (next.manifest.version < m.version) reject(Reason.INSTALLED_CONFLICT)
            // The archive's hash says whether it is the same voice, not its address:
            // voices installed before D-073 came from sherpa-onnx's release, the
            // identical files now from QVoice's.
            if (next.manifest.version == m.version &&
                (m.sourceSha256 != next.download.sha256 ||
                 m.copy(sourceUrl = null, sourceSha256 = null) != next.manifest)) reject(Reason.INSTALLED_CONFLICT)
            compareIdentity(m, next.manifest)
        }
        for (entry in activeDownloads) {
            if (byId[entry.id] != entry) reject(Reason.DOWNLOAD_ACTIVE)
        }
        return if (incoming.version == maxOf(baseline.version, prior?.version ?: 0)) Result.UNCHANGED else Result.NEW_VERSION
    }

    private fun compare(old: Catalog, oldBytes: ByteArray, next: Catalog, nextBytes: ByteArray) {
        if (next.version < old.version) reject(Reason.CATALOGUE_ROLLBACK)
        if (next.version == old.version && !oldBytes.contentEquals(nextBytes)) reject(Reason.VERSION_CONFLICT)
        val byId = next.entries.associateBy { it.id }
        for (entry in old.entries) {
            val replacement = byId[entry.id] ?: reject(Reason.PACK_REMOVED)
            if (replacement.manifest.version < entry.manifest.version) reject(Reason.PACK_ROLLBACK)
            // Conservative: even presentation-only edits need a pack revision.
            if (replacement.manifest.version == entry.manifest.version && replacement != entry)
                reject(Reason.PACK_VERSION_CONFLICT)
            if (replacement.acceptance != entry.acceptance) reject(Reason.LICENCE_CHANGED)
            compareIdentity(entry.manifest, replacement.manifest)
        }
    }

    private fun compareIdentity(old: VoiceManifest, next: VoiceManifest) {
        if (old.family != next.family) reject(Reason.FAMILY_CHANGED)
        if (old.license != next.license) reject(Reason.LICENCE_CHANGED)
        if (!next.languages.containsAll(old.languages)) reject(Reason.LANGUAGE_REMOVED)
        if (old.defaultSpeakerKey != next.defaultSpeakerKey) reject(Reason.DEFAULT_SPEAKER_CHANGED)
        val byKey = next.speakers.associateBy { it.key }
        for (speaker in old.speakers) {
            val replacement = byKey[speaker.key] ?: reject(Reason.SPEAKER_CHANGED)
            if (speaker.sid != replacement.sid || speaker.gender != replacement.gender)
                reject(Reason.SPEAKER_CHANGED)
            if (!next.languagesOf(replacement).containsAll(old.languagesOf(speaker))) reject(Reason.LANGUAGE_REMOVED)
        }
    }

    private fun reject(reason: Reason): Nothing = throw Rejected(reason)
}
