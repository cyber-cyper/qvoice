package com.riniso.qvoice.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class VoiceLibraryLanguageTest {
    @Test fun absentAndEmptyDoNotFilter() {
        assertNull(VoiceLibraryLanguage.fromExtra(null))
        assertNull(VoiceLibraryLanguage.fromExtra(""))
    }

    @Test fun primaryLanguageAndRegionAreNormalised() {
        assertEquals("hi", VoiceLibraryLanguage.fromExtra("hi-IN"))
        assertEquals("ml", VoiceLibraryLanguage.fromExtra("ML-in"))
        assertEquals("ta", VoiceLibraryLanguage.fromExtra("ta"))
        assertEquals("en", VoiceLibraryLanguage.fromExtra("eng"))
    }

    @Test fun scriptsAndExtensionsStillFindTheLanguage() {
        assertEquals("zh", VoiceLibraryLanguage.fromExtra("zh-Hant-TW"))
        assertEquals("en", VoiceLibraryLanguage.fromExtra("en-US-u-nu-latn"))
    }

    @Test fun malformedAndNonAsciiInputIsRejected() {
        listOf("hi_IN", " hi-IN", "hi-IN ", "hi--IN", "hi-IN-", "hi/IN", "hi\nIN", "हिन्दी", "en-@", "en-123456789").forEach {
            assertNull(it, VoiceLibraryLanguage.fromExtra(it))
        }
    }

    @Test fun oversizedInputIsRejected() {
        assertNull(VoiceLibraryLanguage.fromExtra("en-x-" + "abcdefgh-".repeat(12) + "a"))
    }

    @Test fun undefinedAndPrivateOnlyDoNotFilter() {
        assertNull(VoiceLibraryLanguage.fromExtra("und"))
        assertNull(VoiceLibraryLanguage.fromExtra("und-IN"))
        assertNull(VoiceLibraryLanguage.fromExtra("x-private"))
    }

    @Test fun languageMatchingIncludesRegionalAndMultilingualPacks() {
        val languages = listOf("en-US", "hi-IN", "zh-Hans-CN")
        assertTrue(VoiceLibraryLanguage.matches("hi", languages))
        assertTrue(VoiceLibraryLanguage.matches("en", languages))
        assertTrue(VoiceLibraryLanguage.matches("zh", languages))
        assertFalse(VoiceLibraryLanguage.matches("ta", languages))
    }

    @Test fun noFilterShowsEveryPackIncludingUnknownLanguage() {
        assertTrue(VoiceLibraryLanguage.matches(null, listOf("en")))
        assertTrue(VoiceLibraryLanguage.matches(null, emptyList()))
        assertFalse(VoiceLibraryLanguage.matches("ta", emptyList()))
    }

    @Test fun unsupportedValidLanguageProducesAnEmptyResultNotEnglishFallback() {
        val language = VoiceLibraryLanguage.fromExtra("is-IS")
        assertEquals("is", language)
        assertFalse(VoiceLibraryLanguage.matches(language, listOf("en-US", "hi-IN")))
    }

    @Test fun manifestLegacyCodesAreNormalised() {
        assertTrue(VoiceLibraryLanguage.matches("ta", listOf("tam-IND")))
        assertTrue(VoiceLibraryLanguage.matches("ml", listOf("ml_IN")))
    }
}
