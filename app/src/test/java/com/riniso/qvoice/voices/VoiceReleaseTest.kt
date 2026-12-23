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
    fun indianVoicesWaitForTheirPreviewCheckInReleaseBuilds() {
        val hindi = pack("hi")
        assertFalse(VoiceRelease.isListed(hindi, experimental = false))
        assertTrue(VoiceRelease.isListed(hindi, experimental = true))
        // Released language by language.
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
    fun noIndianLanguageIsReleasedYet() {
        // Each needs its native listener's yes first (owner, 23 Dec 2026).
        assertTrue(VoiceRelease.INDIC_TINY_RELEASED.isEmpty())
    }
}
