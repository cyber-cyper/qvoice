package com.riniso.qvoice.catalog

import com.riniso.qvoice.voices.VoiceFamily
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import java.io.File

class RemoteCatalogueSchemaTest {
    private val asset = listOf(File("src/main/assets/catalog.json"), File("app/src/main/assets/catalog.json"))
        .first { it.isFile }.readText()
    private fun parse(text: String = asset) = RemoteCatalogueSchema.parseUntrusted(text.toByteArray()).catalogue
    private fun reject(text: String) = reject(text.toByteArray())
    private fun reject(bytes: ByteArray) {
        try { RemoteCatalogueSchema.parseUntrusted(bytes); fail("expected rejection") }
        catch (_: InvalidRemoteCatalogue) { /* expected */ }
    }
    /**
     * The bundled catalogue's own values, read rather than typed: a new
     * catalogue version or a renewed pin (Kokoro's, slice 41) must not turn
     * these mutation tests into no-ops or failures.
     */
    private val bundled by lazy { RemoteCatalogueSchema.parseUntrusted(asset.toByteArray()).catalogue }
    private val kokoro by lazy { bundled.entries.first { it.id == "kokoro-multi-lang-v1_0" }.download }

    private fun change(old: String, new: String): String {
        assertTrue("fixture contains $old", old in asset)
        return asset.replaceFirst(old, new)
    }
    @Test fun bundledCatalogueIsValidCandidate() {
        val c = parse()
        assertEquals(10, c.version)
        assertEquals(80, c.entries.size)
        // The twelve Indian voices from QVoice's own releases pass the strict schema too.
        assertEquals(12, c.entries.count { it.manifest.family == VoiceFamily.INDIC_TINY })
        assertEquals(20, c.entries.count { it.manifest.family == VoiceFamily.EVERYVOICE })
        assertEquals(3, c.entries.count { it.manifest.family == VoiceFamily.PIPER_RULES })
        assertEquals("openrail-m", c.entries[1].acceptance)
        assertEquals("af_heart", c.entries[0].manifest.defaultSpeakerKey)
        assertEquals(31, c.entries[1].manifest.languages.size)
    }
    @Test fun rejectsDuplicateKeysIncludingEscapedAliases() {
        reject(change("\"schema\": 1", "\"schema\": 1, \"sch\\u0065ma\": 1"))
        reject(change("\"sid\": 3", "\"sid\": 3, \"sid\": 3"))
    }
    @Test fun rejectsTrailingOrLenientJson() {
        reject(asset + " {}")
        reject(change("\"schema\": 1", "'schema': 1"))
        reject(change("\"schema\": 1", "\"schema\": /*comment*/ 1"))
        reject(change("\"schema\": 1,", "\"schema\": 1,,"))
        reject(change("\"version\": ${bundled.version},", "\"version\": ${bundled.version},\u00a0"))
    }
    @Test fun rejectsInvalidUtf8AndSurrogates() {
        reject(byteArrayOf(0xC3.toByte(), 0x28))
        reject(change("\"Kokoro\"", "\"\\uD800\""))
        reject(change("\"Kokoro\"", "\"\\uDC00\""))
        assertEquals("😀", parse(change("\"Kokoro\"", "\"\\uD83D\\uDE00\"")).entries[0].manifest.displayName)
    }
    @Test fun rejectsSizeDepthAndStringLimits() {
        reject(ByteArray(StrictCatalogueJson.MAX_BYTES + 1) { 32 })
        reject("[".repeat(18) + "0" + "]".repeat(18))
        reject(change("\"Kokoro\"", "\"" + "a".repeat(4097) + "\""))
        reject("{\"a\":[" + "0,".repeat(100_000) + "0]}")
    }
    @Test fun rejectsWrongSchemaAndUnknownFields() {
        reject(change("\"schema\": 1", "\"schema\": 2"))
        reject(change("\"schema\": 1", "\"schema\": 1, \"unexpected\": true"))
        reject("{\"schema\":1,\"version\":2,\"voices\":[]}")
    }
    @Test fun rejectsNumericCoercionAndOverflow() {
        for (v in listOf("\"2\"", "2.0", "2e0", "true", "null", "2147483648", "0", "02", "-1", "999999999999999999999999"))
            reject(change("\"version\": ${bundled.version}", "\"version\": $v"))
        reject(change("\"sampleRate\": 24000", "\"sampleRate\": 0"))
        reject(change("\"size\": ${kokoro.size}", "\"size\": 2147483649"))
    }
    @Test fun rejectsInvalidDownloadOriginAndPath() {
        val old = "https://github.com/cyber-cyper/qvoice/releases/download/voices-4/kokoro-multi-lang-v1_0.tar.bz2"
        for (url in listOf(old.replace("https", "http"), old.replace("github.com", "github.com.evil.test"),
            old.replace("github.com", "github.com@evil.test"), "$old?track=1", "$old#fragment", old.replace("kokoro", "other"),
            old.replace("github.com", "github.com:443"))) reject(change(old, url))
    }
    @Test fun acceptsQVoicesOwnVoiceReleasesOnly() {
        // D-069: voices-1, voices-2, ... of cyber-cyper/qvoice, nothing else there.
        val old = "https://github.com/cyber-cyper/qvoice/releases/download/voices-4/kokoro-multi-lang-v1_0.tar.bz2"
        val own = "https://github.com/cyber-cyper/qvoice/releases/download/voices-1/kokoro-multi-lang-v1_0.tar.bz2"
        RemoteCatalogueSchema.parseUntrusted(change(old, own).toByteArray())
        for (url in listOf(own.replace("voices-1", "voices-0"), own.replace("voices-1", "voices-01"),
            own.replace("voices-1", "gpl-sources-1.13.8"), own.replace("voices-1/", "voices-1/x/"),
            own.replace("cyber-cyper/qvoice", "cyber-cyper/other"), own.replace("voices-1", "Voices-1"),
            // D-073: the original the copies were made from is no longer a download source.
            "https://github.com/k2-fsa/sherpa-onnx/releases/download/tts-models/kokoro-multi-lang-v1_0.tar.bz2")) reject(change(old, url))
    }
    @Test fun rejectsInvalidDigestAndArchiveRoot() {
        val old = kokoro.sha256
        reject(change(old, "0".repeat(64)))
        reject(change(old, old.uppercase()))
        reject(change(old, "ab"))
        reject(change("\"root\": \"kokoro-multi-lang-v1_0\"", "\"root\": \"../escape\""))
        reject(change("\"format\": \"tar.bz2\"", "\"format\": \"zip\""))
    }
    @Test fun rejectsUnsafeOrReservedIds() {
        for (id in listOf("../escape", ".hidden", "kitten-nano-en", "KITTEN-NANO-EN", "kitten-nano-en-v0_8-int8", "voice#speaker"))
            reject(asset.replace("kokoro-multi-lang-v1_0", id))
    }
    @Test fun rejectsDuplicatePacksIncludingCaseCollision() {
        val firstStart = asset.indexOf("{", asset.indexOf("\"voices\""))
        val next = asset.indexOf("\n  },\n  {", firstStart)
        assertTrue(next > firstStart)
        val first = asset.substring(firstStart, next + "\n  }".length)
        reject(asset.substring(0, firstStart) + first + "," + asset.substring(firstStart))
        reject(asset.substring(0, firstStart) + first.replace("kokoro-multi-lang-v1_0", "KOKORO-multi-lang-v1_0") + "," + asset.substring(firstStart))
    }
    @Test fun rejectsNativePathEscapesAndMissingFiles() {
        for (path in listOf("../model.onnx", "/model.onnx", "C:/model.onnx", "foo//model.onnx", "foo/./model.onnx", "a,b.onnx", "a%2fb.onnx", "qvoice-voice.json", "a\\\\model.onnx"))
            reject(change("\"model.onnx\"", "\"$path\""))
        reject(change("\"tokens\": \"tokens.txt\"", "\"tokens\": null"))
        reject(change("\"voices\": \"voices.bin\"", "\"voices\": null"))
    }
    @Test fun rejectsUnreviewedFamiliesAndInvalidEnums() {
        reject(change("\"family\": \"kokoro\"", "\"family\": \"pocket\""))
        reject(change("\"quality\": \"high\"", "\"quality\": \"unknown\""))
        reject(change("\"gender\": \"female\"", "\"gender\": \"other\""))
        reject(change("\"espeakData\": \"shared\"", "\"espeakData\": \"bundled\""))
    }
    @Test fun rejectsSpeakerConflictsAndInvalidDefault() {
        reject(change("\"sid\": 2", "\"sid\": 3"))
        reject(change("\"key\": \"af_bella\"", "\"key\": \"af_heart\""))
        reject(change("\"defaultSpeaker\": \"af_heart\"", "\"defaultSpeaker\": \"missing\""))
        reject(change("\"sid\": 3", "\"sid\": 4096"))
    }
    @Test fun rejectsInvalidLanguagesAndConfig() {
        reject(change("\"en-US\"", "\"en_US\""))
        reject(change("\"en-GB\"", "\"en-US\""))
        reject(change("\"en-us\"", "\"../en\""))
        reject(change("\"languageConfig\": {", "\"languageConfig\": { \"ta-IN\": {\"espeakVoice\":\"ta\"},"))
    }
    @Test fun rejectsLicenceBypassAndBadLinks() {
        reject(change("\"acceptance\": \"openrail-m\"", "\"acceptance\": null"))
        reject(change("\"Apache-2.0\"", "\"unknown\""))
        reject(change("https://huggingface.co/hexgrad/Kokoro-82M", "https://huggingface.co@evil.test/hexgrad/Kokoro-82M"))
    }
    @Test fun rejectsMissingSupertonicRole() {
        reject(change("\"duration_predictor\": \"duration_predictor.int8.onnx\"", "\"duration_predictor\": null"))
        reject(change("\"duration_predictor\": \"duration_predictor.int8.onnx\"", "\"mystery\": \"duration_predictor.int8.onnx\""))
    }
    @Test fun rejectsDisplayControls() {
        reject(change("\"Kokoro\"", "\"Kokoro\\u202E\""))
        reject(change("\"Kokoro\"", "\"Kokoro\\n\""))
    }
    @Test fun acceptsOptionalSpeedAbsenceButRejectsInvalidHint() {
        val hint = Regex("\"speedHint\": [0-9.]+").find(asset)!!.value
        reject(change(hint, "\"speedHint\": \"1\""))
        reject(change(hint, "\"speedHint\": 1e999"))
        reject(change(hint, "\"speedHint\": 0"))
        assertEquals(null, parse(change(hint, "\"speedHint\": null")).entries[0].speedHint)
    }
}
