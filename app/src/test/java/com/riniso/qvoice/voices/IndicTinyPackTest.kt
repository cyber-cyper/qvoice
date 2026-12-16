package com.riniso.qvoice.voices

import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.io.IOException
import java.nio.file.Files

/**
 * The Tamil pack as tools/packs/Install-IndicTinyTamil.ps1 builds it: its
 * manifest parses, passes preflight with its files present, and is listed
 * only where experimental families are on (debug builds, D-063).
 */
class IndicTinyPackTest {

    private val root: File = Files.createTempDirectory("indic-tiny").toFile()
    private val packDir = File("../tools/packs/indic-tiny-ta")
    private val manifest = VoiceManifestJson.parse(File(packDir, VoiceManifest.FILE_NAME).readText())

    @After fun cleanup() { root.deleteRecursively() }

    private fun installInto(paths: QVoicePaths): File {
        val dir = paths.voiceDir(manifest.id).apply { mkdirs() }
        for (name in manifest.requiredFiles()) File(dir, name).writeText("fixture")
        File(packDir, "indic-tiny.json").copyTo(File(dir, "indic-tiny.json"), overwrite = true)
        File(packDir, VoiceManifest.FILE_NAME).copyTo(File(dir, VoiceManifest.FILE_NAME))
        return dir
    }

    private fun store(paths: QVoicePaths, experimental: Boolean) =
        VoiceStore(paths, BundledVoices(AssetSource { throw IOException("no assets") }, paths, declared = emptyList()), experimental)

    @Test
    fun theTamilManifestDescribesAnIndicTinyVoiceInTamil() {
        assertEquals(VoiceFamily.INDIC_TINY, manifest.family)
        assertEquals("indic-tiny-ta", manifest.id)
        assertEquals(listOf("ta-IN"), manifest.languages)
        assertEquals(24_000, manifest.sampleRate)
        assertEquals(listOf("female" to Gender.FEMALE, "male" to Gender.MALE), manifest.speakers.map { it.key to it.gender })
        assertEquals(EspeakData.NONE, manifest.espeakData)
        assertEquals(
            setOf("flow_decoder.onnx", "vocoder.onnx", "text_encoder.onnx", "indic-tiny.json"),
            manifest.requiredFiles().toSet(),
        )
    }

    @Test
    fun thePackPassesPreflightAndEachFileIsRequired() {
        val dir = installInto(QVoicePaths(root))
        assertNull(VoiceIntegrity.problem(dir, manifest))
        File(dir, "text_encoder.onnx").delete()
        assertTrue(VoiceIntegrity.problem(dir, manifest)!!.contains("text_encoder.onnx"))
    }

    @Test
    fun aManifestWithoutTheConfigRoleIsRejected() {
        val broken = manifest.copy(files = manifest.files.copy(extra = mapOf("text_encoder" to "text_encoder.onnx")))
        assertEquals("manifest lacks role config", VoiceIntegrity.problem(installInto(QVoicePaths(root)), broken))
    }

    @Test
    fun listedOnlyWhereExperimentalFamiliesAreOn() {
        val paths = QVoicePaths(root)
        installInto(paths)
        assertEquals(listOf("indic-tiny-ta"), store(paths, experimental = true).refresh().map { it.id })
        val release = store(paths, experimental = false)
        assertEquals(emptyList<String>(), release.refresh().map { it.id })
        assertTrue(release.lastScanProblems.single().contains("not offered in this build"))
    }
}
