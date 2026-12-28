package com.riniso.qvoice.voices

import com.riniso.qvoice.TestFiles
import com.riniso.qvoice.catalog.BasicCatalogue
import com.riniso.qvoice.catalog.CatalogJson
import com.riniso.qvoice.catalog.Licences
import com.riniso.qvoice.catalog.isBasic
import com.riniso.qvoice.engine.espeak.EspeakModel
import com.riniso.qvoice.service.TtsLocales
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.zip.ZipFile

/** The Basic voices (D-070): the table, what the library offers, and how they speak. */
class BasicVoicesTest {

    @Test
    fun everyBasicVoiceIsAVoiceOfTheShippedESpeakNgData() {
        // The data zip holds eSpeak NG's voice files under lang/<identifier>.
        val voiceFiles = ZipFile(TestFiles.appFile("src/main/assets/bundled/espeak-ng-data.zip")).use { zip ->
            zip.entries().asSequence().map { it.name }.filter { it.startsWith("lang/") }.map { it.removePrefix("lang/") }.toSet()
        }
        val missing = BasicVoices.LANGUAGES.filter { it.identifier !in voiceFiles }
        assertTrue("not in the eSpeak NG data: $missing", missing.isEmpty())
        assertTrue(BasicVoices.LANGUAGES.size > 100)
    }

    @Test
    fun tagsAreUsableLanguagesAndUnique() {
        val tags = BasicVoices.LANGUAGES.map { it.tag }
        assertEquals(tags.size, tags.toSet().size)
        for (l in BasicVoices.LANGUAGES) {
            assertEquals("${l.tag}: a language, no region", l.tag, TtsLocales.toIso2Language(l.tag))
            assertTrue(l.voiceId, Regex("[a-z0-9][a-z0-9-]{0,60}").matches(l.voiceId))
            assertFalse("${l.name}: no fictional languages", l.tag in setOf("piqd", "qya", "sjn", "py", "qdb"))
        }
    }

    @Test
    fun aBasicManifestIsAnOrdinaryLowQualityVoice() {
        val urdu = BasicVoices.find("espeak-basic-ur")!!
        val m = BasicVoices.manifest(urdu)
        assertEquals("Urdu (Basic)", m.displayName)
        assertEquals(listOf("ur"), m.languages)
        assertEquals(VoiceQuality.LOW, m.quality)
        assertEquals(VoiceFamily.ESPEAK, m.family)
        assertEquals(listOf(BasicVoices.MODEL_FILE), m.requiredFiles())
        // Written to disk as JSON when added; must read back the same.
        assertEquals(m, VoiceManifestJson.parse(VoiceManifestJson.toJson(m)))
        assertNotNull(Licences.textAssetFor(m.license.name))
        assertTrue(TestFiles.appFile("src/main/assets/" + Licences.textAssetFor(m.license.name)).isFile)
    }

    /**
     * Offered only where no other voice of the build speaks the language
     * (owner, 23 Dec 2026). Coverage follows the build's own lists, so a
     * language held back from release builds would get its Basic voice there.
     */
    @Test
    fun theLibraryOffersBasicOnlyWhereNoOtherVoiceSpeaks() {
        val all = CatalogJson.parse(TestFiles.catalogText()).entries
        val builtIn = BundledVoices.DEFAULT.map { it.manifest }
        fun offered(experimental: Boolean): Set<String> {
            val listed = all.filter { VoiceRelease.isListed(it.manifest, experimental) }
            return BasicCatalogue.entries(listed, builtIn).onEach { assertTrue(it.isBasic) }.map { it.manifest.languages.single() }.toSet()
        }
        val debug = offered(experimental = true)
        val release = offered(experimental = false)
        for (covered in listOf("en", "hi", "zh", "de", "fr", "es", "ar", "ru", "ja", "ko", "kk", "ca", "is", "ur", "sw", "ne", "ht", "om", "af", "fa", "nb", "si", "eu", "cy", "tt", "tn")) {
            assertFalse("$covered has a better voice", covered in debug || covered in release)
        }
        for (only in listOf("my", "am", "th", "he", "yue", "ku", "ms", "sr")) {
            assertTrue("$only has no other voice", only in debug && only in release)
        }
        // The Indian voices are released (owner, 24 Dec 2026), so no Basic Bengali in either build.
        assertFalse("bn has Indic Tiny Bengali", "bn" in debug || "bn" in release)
        assertFalse("ta has Indic Tiny Tamil", "ta" in debug || "ta" in release)
    }

    @Test
    fun speedMapsToESpeakNgsWordsPerMinute() {
        assertEquals(175, EspeakModel.wordsPerMinute(1f))
        assertEquals(263, EspeakModel.wordsPerMinute(1.5f))
        assertEquals(88, EspeakModel.wordsPerMinute(0.5f))
        assertEquals(450, EspeakModel.wordsPerMinute(10f))
        assertEquals(80, EspeakModel.wordsPerMinute(0.1f))
    }

    @Test
    fun anAddedBasicVoiceIsAnInstalledVoiceTheStoreLists() {
        val work = TestFiles.tempDir("qv-basic")
        try {
            val paths = QVoicePaths(java.io.File(work, "files"))
            val m = BasicVoiceInstaller(paths).install(BasicVoices.find("espeak-basic-sw")!!)
            val store = VoiceStore(paths, BundledVoices({ throw IllegalStateException("no assets") }, paths, emptyList()))
            store.refresh()
            val voice = store.find(m.id)!!
            assertEquals(m.copy(), voice.manifest)
            assertEquals(null, VoiceIntegrity.problem(voice.dir, voice.manifest))
        } finally {
            work.deleteRecursively()
        }
    }
}
