package com.riniso.qvoice.voices

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** Which voices a build lists (D-063, D-069), on the real pack manifests. */
class VoiceReleaseTest {

    private fun pack(code: String) =
        VoiceManifestJson.parse(File("../tools/packs/indic-tiny-$code/qvoice-voice.json").readText())

    @Test
    fun indianVoicesCanBeHeldBackLanguageByLanguage() {
        val hindi = pack("hi")
        // The switch still works per language, for withdrawing one if needed.
        assertFalse(VoiceRelease.isListed(hindi, experimental = false, released = emptySet()))
        assertTrue(VoiceRelease.isListed(hindi, experimental = true, released = emptySet()))
        assertTrue(VoiceRelease.isListed(hindi, experimental = false, released = setOf("hi")))
        assertFalse(VoiceRelease.isListed(pack("bn"), experimental = false, released = setOf("hi")))
        assertTrue(VoiceRelease.isListed(pack("ta"), experimental = false, released = setOf("ta")))
    }

    @Test
    fun otherFamiliesAreAlwaysListedAndOnlyIndianVoicesArePreview() {
        val kitten = BundledVoices.DEFAULT.first().manifest
        assertTrue(VoiceRelease.isListed(kitten, experimental = false))
        assertFalse(VoiceRelease.isPreview(kitten))
        assertTrue(VoiceRelease.isPreview(pack("kn")))
    }

    @Test
    fun everyIndianLanguageIsReleased() {
        // Owner, 24 Dec 2026: all of them, Tamil included, without waiting for listener checks.
        for (code in listOf("hi", "bn", "mr", "te", "gu", "kn", "or", "ml", "pa", "as", "ta")) {
            assertTrue(code, VoiceRelease.isListed(pack(code), experimental = false))
        }
    }
}
