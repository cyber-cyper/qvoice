package com.riniso.qvoice.voices

import org.junit.After
import org.junit.Assert.assertNull
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Assert.assertFalse
import org.junit.Assert.assertEquals
import org.junit.Assert.fail
import org.junit.Test
import java.io.File
import java.nio.file.Files

class VoiceIntegrityTest {
    private val root = Files.createTempDirectory("qvoice-integrity").toFile()
    private val paths = QVoicePaths(root)
    private val manifest = BundledVoices.KITTEN_NANO_EN.copy(id = "demo", espeakData = EspeakData.NONE)
    private val dir = paths.voiceDir(manifest.id).apply { mkdirs() }
    private val store = VoiceStore(paths, BundledVoices({ error("unused assets") }, paths, emptyList()))

    init {
        manifest.requiredFiles().forEach { File(dir, it).writeText("test model data") }
        File(dir, VoiceManifest.FILE_NAME).writeText(VoiceManifestJson.toJson(manifest))
    }

    @After fun cleanup() { root.deleteRecursively() }

    @Test fun legacyPackRemainsUsable() {
        assertNull(VoiceIntegrity.problem(dir, manifest))
        assertEquals(manifest, store.prepare(store.refresh().single()).manifest)
    }
    @Test fun missingModelIsNotAdvertised() {
        File(dir, manifest.files.model).delete()
        assertTrue(store.refresh().isEmpty())
        assertTrue(store.lastScanProblems.single().contains("missing"))
    }
    @Test fun directoryCannotStandInForModelFile() {
        File(dir, manifest.files.model).apply { delete(); mkdirs() }
        assertNotNull(VoiceIntegrity.problem(dir, manifest))
    }
    @Test fun emptyTokensRejected() {
        File(dir, manifest.files.tokens!!).writeText("")
        assertNotNull(VoiceIntegrity.problem(dir, manifest))
    }
    @Test fun missingMandatoryRoleRejected() {
        assertNotNull(VoiceIntegrity.problem(dir, manifest.copy(files = manifest.files.copy(tokens = null))))
    }
    @Test fun languageSpecificFilesChecked() {
        val m = manifest.copy(languageConfig = mapOf("zh" to LanguageConfig(lexicons = listOf("missing.txt"))))
        assertNotNull(VoiceIntegrity.problem(dir, m))
    }
    @Test fun requiredDictionaryMustBeDirectory() {
        val m = manifest.copy(files = manifest.files.copy(dictDir = "dict"))
        File(dir, "dict").writeText("not a directory")
        assertNotNull(VoiceIntegrity.problem(dir, m))
        File(dir, "dict").apply { delete(); mkdirs() }
        assertNotNull(VoiceIntegrity.problem(dir, m))
        File(dir, "dict/words").writeText("words")
        assertNull(VoiceIntegrity.problem(dir, m))
    }
    @Test fun receiptDetectsNonemptyTruncation() {
        VoiceIntegrity.record(dir, manifest)
        assertNull(VoiceIntegrity.problem(dir, manifest))
        File(dir, manifest.files.model).writeText("short")
        assertTrue(VoiceIntegrity.problem(dir, manifest)!!.contains("size changed"))
        assertTrue(store.refresh().isEmpty())
    }
    @Test fun damagedReceiptFailsClosed() {
        VoiceIntegrity.record(dir, manifest)
        File(dir, VoiceIntegrity.RECEIPT).writeText("unrelated=10")
        assertNotNull(VoiceIntegrity.problem(dir, manifest))
    }
    @Test fun damageAfterScanIsCaughtBeforeUse() {
        val selected = store.refresh().single()
        File(dir, manifest.files.model).delete()
        try { store.prepare(selected); fail("prepared damaged model") }
        catch (e: IllegalStateException) { assertTrue(e.message.orEmpty().contains("damaged")) }
        assertTrue(store.voices().isEmpty())
    }
    @Test fun sharedDataWithMarkerButMissingFileIsNotReady() {
        val data = paths.espeakDataDir.apply { mkdirs() }
        File(data, BundledVoices.ESPEAK_MARKER).writeText(BundledVoices.ESPEAK_DATA_VERSION)
        assertFalse(BundledVoices({ error("unused") }, paths).isReady())
    }
}
