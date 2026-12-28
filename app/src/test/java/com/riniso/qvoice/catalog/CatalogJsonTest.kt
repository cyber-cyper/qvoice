package com.riniso.qvoice.catalog

import com.riniso.qvoice.TestFiles
import com.riniso.qvoice.engine.SpeedEstimate
import com.riniso.qvoice.engine.arabic.ArabicVowelModel
import com.riniso.qvoice.engine.piper.PiperRulesConfig
import com.riniso.qvoice.service.SampleTexts
import com.riniso.qvoice.service.TtsLocales
import com.riniso.qvoice.service.VoiceDefaults
import com.riniso.qvoice.service.VoiceSelector
import com.riniso.qvoice.service.exposeVoices
import com.riniso.qvoice.voices.BundledVoices
import com.riniso.qvoice.voices.EspeakData
import com.riniso.qvoice.voices.InstalledVoice
import com.riniso.qvoice.voices.VoiceFamily
import com.riniso.qvoice.voices.VoiceManifestJson
import com.riniso.qvoice.voices.VoiceQuality
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import java.io.File

/**
 * Checks the catalogue that ships in the APK (assets/catalog.json, generated
 * by tools/catalog/make_catalog.py from the real archives) and the parser's
 * rejections. A mistake in the catalogue fails here rather than on a phone.
 */
class CatalogJsonTest {

    private val catalog = CatalogJson.parse(TestFiles.catalogText())

    /** Remote schema must preserve every field of the current bundled catalogue. */
    @Test
    fun strictCandidateMatchesBundledParserExactly() {
        assertEquals(catalog, RemoteCatalogueSchema.parseUntrusted(TestFiles.catalogText().toByteArray()).catalogue)
    }

    @Test
    fun shippedCatalogueParsesAndIsConsistent() {
        assertTrue(catalog.entries.size >= 7)
        val bundledIds = BundledVoices.DEFAULT.map { it.manifest.id }.toSet()
        for (e in catalog.entries) {
            val m = e.manifest
            assertTrue("${e.id}: bundled voices are not downloadable", e.id !in bundledIds)
            // Indian voices come from QVoice's own releases (D-069; Tamil from its second, English from its third), EveryVoice and Afrikaans from its fifth (D-074), its own Piper packs from its sixth (D-078, D-079; Arabic from its seventh, D-080), the rest from the copies in its fourth (D-073).
            val base = when {
                e.id == "indic-tiny-ta" -> CatalogJsonTestData.VOICES_2
                e.id == "indic-tiny-en" -> CatalogJsonTestData.VOICES_3
                m.family == VoiceFamily.INDIC_TINY -> CatalogJsonTestData.VOICES_1
                m.family == VoiceFamily.EVERYVOICE || e.id.startsWith("vits-mimic3-af_ZA") -> CatalogJsonTestData.VOICES_5
                e.id == "piper-ar_JO-clartts-medium" -> CatalogJsonTestData.VOICES_7
                e.id.startsWith("piper-") -> CatalogJsonTestData.VOICES_6
                else -> CatalogJsonTestData.BASE
            }
            assertTrue("${e.id}: url", e.download.url == base + e.id + ".tar.bz2")
            assertEquals("${e.id}: archive folder is the voice id", e.id, e.download.root)
            assertTrue("${e.id}: installed size", e.installedSize > e.download.size / 2)
            assertNotNull("${e.id}: licence text", Licences.textAssetFor(m.license.name))
            assertTrue("${e.id}: licence file", TestFiles.appFile("src/main/assets/" + Licences.textAssetFor(m.license.name)).isFile)
            assertTrue("${e.id}: speakers", m.speakers.isNotEmpty())
            assertEquals("${e.id}: speaker ids unique", m.speakers.size, m.speakers.map { it.sid }.toSet().size)
            assertTrue("${e.id}: default speaker", m.speakers.any { it.key == m.defaultSpeakerKey })
            for (s in m.speakers) {
                for (tag in m.languagesOf(s)) assertTrue("${e.id}#${s.key}: $tag not a model language", tag in m.languages)
            }
            if (m.family in setOf(VoiceFamily.SUPERTONIC, VoiceFamily.INDIC_TINY, VoiceFamily.EVERYVOICE, VoiceFamily.PIPER_RULES)) {
                assertEquals(EspeakData.NONE, m.espeakData)
            } else {
                // Every espeak-based archive was checked byte-identical to the shared copy.
                assertEquals("${e.id}: espeak", EspeakData.SHARED, m.espeakData)
            }
            // The manifest round-trips (it is written to disk as-is after install).
            assertEquals(m, VoiceManifestJson.parse(VoiceManifestJson.toJson(m)))
        }
    }

    @Test
    fun kokoroSpeaksOneLanguageEachWithALoadConfigForIt() {
        val kokoro = catalog.find("kokoro-multi-lang-v1_0")!!.manifest
        assertEquals("af_heart", kokoro.defaultSpeakerKey)
        assertEquals(kokoro.speakers.first().key, kokoro.defaultSpeakerKey)
        for (s in kokoro.speakers) {
            assertEquals("${s.key} must list exactly one language", 1, s.languages.size)
            val config = kokoro.configFor(s.languages.single())
            assertNotNull("${s.key}: no load config for ${s.languages}", config?.espeakVoice)
            assertNotNull("${s.key}: quality set explicitly", s.quality)
        }
        // Japanese is excluded (espeak-ng can't read kanji), so is zf_xiaoni (garbled).
        assertTrue(kokoro.speakers.none { it.key.startsWith("j") || it.key == "zf_xiaoni" })
        // Chinese number rules only for Chinese: on English they read digits in Chinese.
        for ((tag, config) in kokoro.languageConfig) {
            assertEquals(tag, tag.startsWith("zh"), config.ruleFsts.orEmpty().isNotEmpty())
        }
        assertTrue(kokoro.files.ruleFsts.isEmpty())
        assertEquals(VoiceQuality.VERY_HIGH, kokoro.speakers.first { it.key == "af_heart" }.quality)
        assertEquals(VoiceQuality.NORMAL, kokoro.speakers.first { it.key == "hf_alpha" }.quality)
    }

    @Test
    fun supertonicNeedsItsLicenceAccepted() {
        val supertonic = catalog.entries.single { it.manifest.family == VoiceFamily.SUPERTONIC }
        assertEquals(Licences.OPENRAIL_M, supertonic.acceptance)
        assertEquals(31, supertonic.manifest.languages.size)
        assertEquals(
            setOf("duration_predictor", "text_encoder", "vector_estimator", "vocoder", "tts_json", "unicode_indexer", "voice_style"),
            supertonic.manifest.files.extra.keys,
        )
        assertTrue(catalog.entries.filter { it !== supertonic }.all { it.acceptance == null })
    }

    /** What an app asking for a language gets, once the catalogue voices are installed. */
    @Test
    fun defaultsWithEverythingInstalled() {
        val kitten = InstalledVoice(BundledVoices.KITTEN_NANO_EN, File("k"), ready = true, assetDir = BundledVoices.DEFAULT.single().assetDir)
        val downloaded = catalog.entries.map { InstalledVoice(it.manifest, File(it.id), ready = true) }
        val all = listOf(kitten) + downloaded
        val selector = VoiceSelector({ exposeVoices(all) }, object : VoiceDefaults {
            override fun defaultVoiceFor(languageKey: String): String? = null
        })
        assertEquals("kokoro-multi-lang-v1_0#af_heart", selector.defaultFor("eng", "USA")?.name)
        assertEquals("kokoro-multi-lang-v1_0#bf_emma", selector.defaultFor("eng", "GBR")?.name)
        // Hindi: Supertonic (HIGH) over Kokoro's C-grade Hindi voices, both tagged hi-IN.
        assertEquals("sherpa-onnx-supertonic-3-tts-int8-2026-05-11#f1@hi-IN", selector.defaultFor("hin", "IND")?.name)
        assertEquals("sherpa-onnx-supertonic-3-tts-int8-2026-05-11#f1@ko-KR", selector.defaultFor("kor", "KOR")?.name)
        assertEquals("indic-tiny-ta#female", selector.defaultFor("tam", "IND")?.name)
        // A request names a language's region or another country's; the one voice there is answers.
        assertEquals("everyvoice-ur#male", selector.defaultFor("urd", "PAK")?.name)
        assertEquals("everyvoice-ur#male", selector.defaultFor("urd", "IND")?.name)
        assertEquals("everyvoice-sw#female", selector.defaultFor("swa", "TZA")?.name)
        assertEquals("vits-mimic3-af_ZA-google-nwu_low#female", selector.defaultFor("afr", "ZAF")?.name)

        // Only the bundled voice plus one Piper voice: the download wins a tie.
        val piper = downloaded.single { it.id == "vits-piper-en_US-kristin-medium" }
        val small = VoiceSelector({ exposeVoices(listOf(kitten, piper)) }, object : VoiceDefaults {
            override fun defaultVoiceFor(languageKey: String): String? = null
        })
        assertEquals("vits-piper-en_US-kristin-medium#kristin", small.defaultFor("eng", "USA")?.name)
    }

    /**
     * Relative speeds from the Galaxy M31 logs (built-in voice = 1.0): Piper
     * medium and x_low much faster, Kokoro much slower, Supertonic estimated
     * in between. Piper "high" (Kazakh, slice 41) is a larger model: measured
     * about 5.8x slower than Piper medium, so slower than the built-in voice.
     */
    @Test
    fun everyVoiceHasAPlausibleSpeedHint() {
        for (e in catalog.entries) {
            val hint = e.speedHint
            assertNotNull("${e.id}: speedHint", hint)
            when (e.manifest.family) {
                VoiceFamily.VITS -> if (e.id.endsWith("-high")) {
                    assertTrue("${e.id}: Piper high is slower than the built-in voice", hint!! in 0.1f..1f)
                } else {
                    assertTrue("${e.id}: Piper medium and x_low are faster than the built-in voice", hint!! > 1.2f)
                }
                VoiceFamily.KOKORO -> assertTrue("${e.id}: Kokoro is far slower", hint!! < 0.5f)
                // Sandbox, Hindi against Piper LJ medium: 1.5-1.8 (make_catalog.py).
                VoiceFamily.INDIC_TINY -> assertTrue("${e.id}: Indic Tiny about Piper medium's speed", hint!! in 1.2f..2.2f)
                else -> assertTrue("${e.id}: ${hint}", hint!! in 0.05f..5f)
            }
        }
    }

    /** What a Galaxy M31 (built-in voice measured at 1.5x) gets as automatic defaults. */
    @Test
    fun defaultsOnASlowPhoneKeepUp() {
        val kitten = InstalledVoice(BundledVoices.KITTEN_NANO_EN, File("k"), ready = true, assetDir = BundledVoices.DEFAULT.single().assetDir)
        val downloaded = catalog.entries.map { InstalledVoice(it.manifest, File(it.id), ready = true) }
        val measured = mapOf(BundledVoices.KITTEN_NANO_EN.id to 1.5f)
        val speedOf = { id: String ->
            SpeedEstimate.of(id, BundledVoices.KITTEN_NANO_EN.id, { measured[it] }, { catalog.find(it)?.speedHint })?.factor
        }
        fun selectorOf(voices: List<InstalledVoice>) = VoiceSelector({ exposeVoices(listOf(kitten) + voices) }, object : VoiceDefaults {
            override fun defaultVoiceFor(languageKey: String): String? = null
        }, speedOf)
        val selector = selectorOf(downloaded)
        // English: a fast Piper voice, not Kokoro (0.26x there).
        assertEquals(VoiceFamily.VITS, selector.defaultFor("eng", "USA")?.voice?.manifest?.family)
        assertEquals("vits-piper-en_GB-cori-medium#cori", selector.defaultFor("eng", "GBR")?.name)
        // An Indian phone gets the Indian accent once that voice is downloaded; others don't.
        assertEquals("indic-tiny-en#female", selector.defaultFor("eng", "IND")?.name)
        // Hindi: the Indian voice keeps up there (hint 1.6 -> 2.4x), Supertonic
        // (0.45 -> 0.7x) and Kokoro's Hindi don't, so speed beats Supertonic's
        // higher quality label (slice 45).
        assertEquals("indic-tiny-hi#female", selector.defaultFor("hin", "IND")?.name)
        // The big European languages: the small Piper voices, not Supertonic (D-078).
        assertEquals("piper-es_ES-sharvard-medium#female", selector.defaultFor("spa", "MEX")?.name)
        assertEquals("piper-fr_FR-siwis-medium#siwis", selector.defaultFor("fra", "FRA")?.name)
        assertEquals("piper-nl_NL-pim-medium#pim", selector.defaultFor("nld", "NLD")?.name)
        assertEquals("piper-nl_BE-nathalie-medium#nathalie", selector.defaultFor("nld", "BEL")?.name)
        // Without it Hindi has only slow voices on that phone: the better one still speaks.
        val withoutIndian = selectorOf(downloaded.filter { it.manifest.family != VoiceFamily.INDIC_TINY })
        assertEquals("sherpa-onnx-supertonic-3-tts-int8-2026-05-11#f1@hi-IN", withoutIndian.defaultFor("hin", "IND")?.name)
    }

    @Test
    fun everyCatalogueLanguageHasASampleSentence() {
        val languages = catalog.entries.flatMap { it.manifest.languages }.map { TtsLocales.parseTag(it)!!.first }.toSet()
        val missing = languages - SampleTexts.languages
        assertTrue("no sample sentence for $missing", missing.isEmpty())
    }

    /**
     * The twelve Indian voices (slices 45, 54 and 57, D-069): each catalogue manifest is the
     * pack's own tools/packs/indic-tiny-<code>/qvoice-voice.json (the file the
     * debug installer pushes), so a downloaded voice and a pushed one are the
     * same voice. Credits name the model's author and the recordings, as
     * CC BY 4.0 asks.
     */
    @Test
    fun indianVoicesAreTheirPacksFromQVoicesOwnRelease() {
        val indian = catalog.entries.filter { it.manifest.family == VoiceFamily.INDIC_TINY }
        assertEquals(listOf("hi", "bn", "mr", "te", "gu", "kn", "or", "ml", "pa", "as", "ta", "en"), indian.map { it.id.removePrefix("indic-tiny-") })
        for (e in indian) {
            val code = e.id.removePrefix("indic-tiny-")
            val pack = VoiceManifestJson.parse(File("../tools/packs/indic-tiny-$code/qvoice-voice.json").readText())
            assertEquals(e.id, pack.copy(sourceUrl = null), e.manifest)
            assertEquals(listOf("$code-IN"), e.manifest.languages)
            assertEquals("CC BY 4.0", e.manifest.license.name)
            assertTrue(e.id, e.manifest.license.holder.startsWith("Sulabh Katiyar") && "recordings:" in e.manifest.license.holder)
            assertEquals(e.id, e.manifest.id, e.download.root)
        }
    }

    /** The EveryVoice voices (slice 65, D-074), from tools/openbible/voices.py. Each names its own recordings' owners. */
    @Test
    fun everyVoiceVoicesAreTheirPacksAndCarryTheirCredits() {
        val voices = catalog.entries.filter { it.manifest.family == VoiceFamily.EVERYVOICE }
        assertEquals(20, voices.size)
        for (e in voices) {
            val m = e.manifest
            val pack = VoiceManifestJson.parse(File("../tools/packs/${e.id}/qvoice-voice.json").readText())
            assertEquals(e.id, pack.copy(sourceUrl = null), m)
            assertEquals("CC BY-SA 4.0", m.license.name)
            val holder = m.license.holder
            assertTrue("${e.id}: $holder", holder.startsWith("OpenBibleTTS, changed for QVoice") && "recordings:" in holder)
            // Biblica's own sentence, wherever the recordings are Biblica's, and only there.
            assertEquals(e.id, "Biblica, Inc" in holder, "The original work by Biblica, Inc. is available for free at www.biblica.com and open.bible." in holder)
        }
        assertTrue("Ron Smith" in voices.single { it.id == "everyvoice-ht" }.manifest.license.holder)
        assertTrue("Bridge Connectivity Solutions" in voices.single { it.id == "everyvoice-ur" }.manifest.license.holder)
    }

    /** QVoice's own Piper packs (slice 68, D-078), from tools/piper/voices.py: whom each licence asks to name. */
    @Test
    fun pipersCleanVoicesCarryTheirCredits() {
        val voices = catalog.entries.filter { it.id.startsWith("piper-") }
        assertEquals(36, voices.size)
        assertEquals(29, voices.map { it.manifest.languages.single().substringBefore('-') }.toSet().size)
        for (e in voices) {
            val license = e.manifest.license
            // Languages eSpeak NG can't read have their own spelling table (D-079).
            val rules = e.manifest.languages.single() in setOf("xh-ZA", "st-ZA", "tn-ZA")
            assertEquals(e.id, if (rules) VoiceFamily.PIPER_RULES else VoiceFamily.VITS, e.manifest.family)
            if (rules) {
                assertEquals("CC BY-SA 4.0", license.name)
                assertTrue(license.holder, "Google and North-West University" in license.holder && "Hi-Fi TTS" in license.holder)
                val config = PiperRulesConfig.parse(File("../tools/packs/${e.id}/piper-rules.json").readText())
                assertEquals("${e.id}: the speakers the pack describes", config.speakers.size, e.manifest.speakers.size)
                assertEquals("${e.manifest.languages}", listOf(config.language), e.manifest.languages.map { it.substringBefore('-') })
            }
            assertTrue("${e.id}: ${license.holder}", Regex("(changed|packed) for QVoice").containsMatchIn(license.holder))
            // CC0 asks for nothing; every other licence for a name.
            if (license.name != "CC0 1.0") {
                assertTrue("${e.id}: ${license.holder}", "ecordings" in license.holder || "Hi-Fi TTS (NVIDIA" in license.holder)
            }
            if ("Hi-Fi TTS" in license.holder) assertTrue(e.id, license.name != "CC0 1.0")
            // The exact version packed, model card included.
            assertTrue(e.id, Regex("https://huggingface.co/(rhasspy/piper-voices|alifthi/persian-TTS)/tree/[0-9a-f]{40}.*").matches(license.url))
        }
        // Arabic is the one that brings a model for its vowels, and the engine looks for that role.
        assertEquals(listOf("piper-ar_JO-clartts-medium"), voices.filter { ArabicVowelModel.FILE_ROLE in it.manifest.files.extra }.map { it.id })
        assertEquals("CC BY-SA 4.0", voices.single { it.id == "piper-si_LK-google-medium" }.manifest.license.name)
    }

    @Test
    fun rejectsBadEntries() {
        fun mutated(change: (JSONObject) -> Unit): String {
            val root = JSONObject(TestFiles.catalogText())
            change(root.getJSONArray("voices").getJSONObject(0))
            return root.toString()
        }
        expectInvalid(mutated { it.getJSONObject("download").put("url", "http://example.com/x.tar.bz2") }, "https")
        expectInvalid(mutated { it.getJSONObject("download").put("sha256", "ABC") }, "sha256")
        expectInvalid(mutated { it.getJSONObject("download").put("format", "rar") }, "format")
        expectInvalid(mutated { it.getJSONObject("download").put("size", 0) }, "size")
        expectInvalid(mutated { it.getJSONObject("download").put("root", "../x") }, "unsafe")
        expectInvalid(mutated { it.put("acceptance", "sign-in-blood") }, "licence")
        expectInvalid(mutated { it.put("installedSize", -1) }, "installedSize")
        expectInvalid(mutated { it.getJSONObject("manifest").put("family", "mystery") }, "unknown family")
        expectInvalid(mutated { it.put("speedHint", 0) }, "speedHint")
        expectInvalid(mutated { it.put("speedHint", 99) }, "speedHint")
        expectInvalid(mutated { it.put("speedHint", "fast") }, "speedHint")
        // Optional: an older catalogue without hints still parses.
        val withoutHint = CatalogJson.parse(mutated { it.remove("speedHint") })
        assertEquals(null, withoutHint.entries.first().speedHint)
        val root = JSONObject(TestFiles.catalogText())
        root.getJSONArray("voices").put(JSONObject(root.getJSONArray("voices").getJSONObject(0).toString()))
        expectInvalid(root.toString(), "duplicate")
        expectInvalid("""{"schema": 2, "version": 1, "voices": []}""", "newer")
    }

    private fun expectInvalid(json: String, messagePart: String) {
        try {
            CatalogJson.parse(json)
            fail("expected InvalidCatalogException containing '$messagePart'")
        } catch (e: CatalogJson.InvalidCatalogException) {
            assertTrue("message was: ${e.message}", e.message.orEmpty().contains(messagePart))
        }
    }
}

private object CatalogJsonTestData {
    const val BASE = "https://github.com/cyber-cyper/qvoice/releases/download/voices-4/"
    const val VOICES_1 = "https://github.com/cyber-cyper/qvoice/releases/download/voices-1/"
    const val VOICES_2 = "https://github.com/cyber-cyper/qvoice/releases/download/voices-2/"
    const val VOICES_3 = "https://github.com/cyber-cyper/qvoice/releases/download/voices-3/"
    const val VOICES_5 = "https://github.com/cyber-cyper/qvoice/releases/download/voices-5/"
    const val VOICES_6 = "https://github.com/cyber-cyper/qvoice/releases/download/voices-6/"
    const val VOICES_7 = "https://github.com/cyber-cyper/qvoice/releases/download/voices-7/"
}
