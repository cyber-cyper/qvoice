package com.riniso.qvoice.catalog

import com.riniso.qvoice.catalog.CatalogueUpdatePolicy.Reason
import com.riniso.qvoice.catalog.CatalogueUpdatePolicy.Result
import com.riniso.qvoice.voices.VoiceManifest
import org.junit.Assert.assertEquals
import org.junit.Assert.fail
import org.junit.Test
import java.io.File
import java.security.KeyPairGenerator
import java.security.MessageDigest
import java.security.Signature
import java.util.Base64

class CatalogueUpdatePolicyTest {
    companion object {
        private val pair by lazy { KeyPairGenerator.getInstance("RSA").apply { initialize(3072) }.generateKeyPair() }
        private val ring by lazy { CatalogueTrustRing(listOf(pair.public.encoded)) }
        private val keyId by lazy { MessageDigest.getInstance("SHA-256").digest(pair.public.encoded)
            .joinToString("") { (it.toInt() and 255).toString(16).padStart(2, '0') } }
    }
    private val asset = listOf(File("src/main/assets/catalog.json"), File("app/src/main/assets/catalog.json")).first { it.isFile }.readText()
    private val entries = RemoteCatalogueSchema.parseUntrusted(asset.toByteArray()).catalogue.entries
    /**
     * The version numbers in these cases were written when the bundled
     * catalogue was version 2; [shift] keeps them relative to whatever the
     * bundled version is now (1 = below it, 3 = the next one), so adding a
     * voice and bumping the catalogue doesn't break the policy tests.
     */
    private val shift = RemoteCatalogueSchema.parseUntrusted(asset.toByteArray()).catalogue.version - 2
    private val packs = Regex("(?ms)^  \\{\\n.*?^  \\}").findAll(asset.replace("\r\n", "\n")).map { it.value }.toList()
    private fun catalogue(version: Int, items: List<String> = packs) =
        "{\"schema\":1,\"version\":${version + shift},\"voices\":[${items.joinToString(",") }]}"
    private fun change(index: Int, transform: (String) -> String) = packs.mapIndexed { i, p -> if (i == index) transform(p) else p }
    private fun bump(pack: String) = pack.replaceFirst("\"version\": 1", "\"version\": 2")
    private fun auth(text: String): AuthenticatedCatalogue {
        val bytes = text.toByteArray()
        val prefix = "${AuthenticatedCatalogue.HEADER}\n$keyId\n"
        val signature = Signature.getInstance("SHA256withRSA").run {
            initSign(pair.private); update(prefix.toByteArray(Charsets.US_ASCII)); update(bytes); sign()
        }
        return AuthenticatedCatalogue.verify(bytes, (prefix + Base64.getEncoder().encodeToString(signature) + "\n").toByteArray(), ring)
    }
    private fun evaluate(text: String, prior: AuthenticatedCatalogue? = null,
                         installed: List<VoiceManifest> = emptyList(), active: List<CatalogEntry> = emptyList()) =
        CatalogueUpdatePolicy.evaluate(asset.toByteArray(), prior, auth(text), installed, active)
    private fun rejects(reason: Reason, text: String, prior: AuthenticatedCatalogue? = null,
                        installed: List<VoiceManifest> = emptyList(), active: List<CatalogEntry> = emptyList()) {
        try { evaluate(text, prior, installed, active); fail("expected $reason") }
        catch (e: CatalogueUpdatePolicy.Rejected) { assertEquals(reason, e.reason) }
    }
    private fun installed() = entries[0].let { it.manifest.copy(sourceUrl = it.download.url, sourceSha256 = it.download.sha256) }
    @Test fun identicalBundledBytesAreUnchanged() { assertEquals(Result.UNCHANGED, evaluate(asset)) }
    @Test fun rejectsBelowBundledFloor() { rejects(Reason.CATALOGUE_ROLLBACK, catalogue(1)) }
    @Test fun rejectsSameVersionEvenWhenOnlyFormattingChanged() { rejects(Reason.VERSION_CONFLICT, asset + "\n") }
    @Test fun acceptsHigherCatalogueWithUnchangedEntries() {
        assertEquals(entries.size, packs.size); assertEquals(Result.NEW_VERSION, evaluate(catalogue(3)))
    }
    @Test fun acceptsAdditionAndReordering() {
        val added = packs[2].replace(entries[2].id, "vits-piper-en_US-new-medium")
        assertEquals(Result.NEW_VERSION, evaluate(catalogue(3, (packs + added).reversed())))
    }
    @Test fun rejectsBelowPriorAcceptedVersion() { rejects(Reason.CATALOGUE_ROLLBACK, catalogue(3), auth(catalogue(4))) }
    @Test fun rejectsConflictingPriorVersionAndAllowsExactReplay() {
        val text = catalogue(3); val prior = auth(text)
        rejects(Reason.VERSION_CONFLICT, text + " ", prior)
        assertEquals(Result.UNCHANGED, evaluate(text, prior))
    }
    @Test fun rejectsRemovalOfBundledOrPreviouslyAddedPack() {
        rejects(Reason.PACK_REMOVED, catalogue(3, packs.drop(1)))
        val added = packs[2].replace(entries[2].id, "vits-piper-en_US-new-medium")
        rejects(Reason.PACK_REMOVED, catalogue(4), auth(catalogue(3, packs + added)))
    }
    @Test fun rejectsCaseRenamedPack() {
        rejects(Reason.PACK_REMOVED, catalogue(3, change(0) { it.replace(entries[0].id, entries[0].id.uppercase()) }))
    }
    @Test fun rejectsPackRollbackDespiteHigherCatalogueVersion() {
        val prior = auth(catalogue(3, change(0) { bump(it) }))
        rejects(Reason.PACK_ROLLBACK, catalogue(4), prior)
    }
    @Test fun rejectsSilentHashOrMetadataChange() {
        rejects(Reason.PACK_VERSION_CONFLICT, catalogue(3, change(0) { it.replace(entries[0].download.sha256, "a".repeat(64)) }))
        rejects(Reason.PACK_VERSION_CONFLICT, catalogue(3, change(0) { it.replace("Needs a recent phone.", "New description.") }))
    }
    @Test fun acceptsVersionedHashChange() {
        assertEquals(Result.NEW_VERSION, evaluate(catalogue(3, change(0) { bump(it).replace(entries[0].download.sha256, "a".repeat(64)) })))
    }
    @Test fun rejectsLicenceChangeDespiteBump() {
        rejects(Reason.LICENCE_CHANGED, catalogue(3, change(0) { bump(it).replace("Apache-2.0", "MIT") }))
        rejects(Reason.LICENCE_CHANGED, catalogue(3, change(0) { bump(it).replace("hexgrad (Kokoro-82M)", "Other holder") }))
    }
    @Test fun rejectsFamilyChangeDespiteBump() {
        val replacement = bump(packs[2]).replace(entries[2].id, entries[0].id).replace("MIT", "Apache-2.0")
        rejects(Reason.FAMILY_CHANGED, catalogue(3, change(0) { replacement }))
    }
    @Test fun rejectsSpeakerIdentityAndDefaultChanges() {
        rejects(Reason.SPEAKER_CHANGED, catalogue(3, change(0) { bump(it).replaceFirst("\"sid\": 3,", "\"sid\": 1000,") }))
        rejects(Reason.SPEAKER_CHANGED, catalogue(3, change(0) { bump(it).replace("af_bella", "af_replaced") }))
        rejects(Reason.DEFAULT_SPEAKER_CHANGED, catalogue(3, change(0) { bump(it).replace("\"defaultSpeaker\": \"af_heart\"", "\"defaultSpeaker\": \"af_bella\"") }))
    }
    @Test fun rejectsLanguageRemoval() {
        rejects(Reason.LANGUAGE_REMOVED, catalogue(3, change(1) { bump(it).replace("     \"ko-KR\",\n", "") }))
    }
    @Test fun protectsInstalledVersionAndProvenance() {
        assertEquals(Result.NEW_VERSION, evaluate(catalogue(3), installed = listOf(installed())))
        // D-073: the same archive installed from its old address is no conflict.
        assertEquals(Result.NEW_VERSION, evaluate(catalogue(3), installed = listOf(installed().copy(sourceUrl = "https://github.com/k2-fsa/sherpa-onnx/releases/download/tts-models/x.tar.bz2"))))
        rejects(Reason.INSTALLED_CONFLICT, catalogue(3), installed = listOf(installed().copy(version = 2)))
        rejects(Reason.INSTALLED_CONFLICT, catalogue(3), installed = listOf(installed().copy(sourceSha256 = null)))
        rejects(Reason.INSTALLED_CONFLICT, catalogue(3), installed = listOf(installed().copy(sampleRate = 22050)))
        rejects(Reason.INSTALLED_CONFLICT, catalogue(3), installed = listOf(installed().copy(id = entries[0].id.uppercase())))
        assertEquals(Result.NEW_VERSION, evaluate(catalogue(3), installed = listOf(installed().copy(id = "unrelated"))))
    }
    @Test fun protectsActiveDownloadSnapshot() {
        assertEquals(Result.NEW_VERSION, evaluate(catalogue(3), active = listOf(entries[0])))
        rejects(Reason.DOWNLOAD_ACTIVE, catalogue(3, change(0) { bump(it) }), active = listOf(entries[0]))
    }
    @Test fun ignoresMutableParsedViewAndUsesAuthenticatedBytes() {
        val candidate = auth(catalogue(3)); (candidate.catalogue.entries as MutableList<CatalogEntry>).clear()
        assertEquals(Result.NEW_VERSION, CatalogueUpdatePolicy.evaluate(asset.toByteArray(), null, candidate))
    }
}
