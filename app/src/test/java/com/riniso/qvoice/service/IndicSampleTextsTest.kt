package com.riniso.qvoice.service

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Text/locale readiness only; does not assert that any model is installed. */
class IndicSampleTextsTest {
    private val languages = mapOf(
        "hi" to "hin", "ta" to "tam", "ml" to "mal", "te" to "tel",
        "kn" to "kan", "bn" to "ben", "mr" to "mar", "gu" to "guj",
        "pa" to "pan", "or" to "ori", "as" to "asm", "ur" to "urd",
    )

    @Test fun allTargetLanguagesHaveDistinctNativeSamples() {
        assertTrue(SampleTexts.languages.containsAll(languages.keys))
        val samples = languages.keys.map { SampleTexts.forLanguage(it) }
        assertEquals(languages.size, samples.toSet().size)
        assertTrue(samples.all { it.isNotBlank() && it.length <= 200 })
        assertFalse(SampleTexts.forLanguage("en") in samples)
    }

    @Test fun eachSampleMatchesItsExpectedScript() {
        for (lang in languages.keys) {
            val text = SampleTexts.forLanguage(lang)
            val script = ScriptDetector.scriptOfLanguage(lang)
            assertTrue(script != null)
            assertEquals(script, ScriptDetector.dominantScript(text))
            assertTrue(ScriptDetector.canRead(lang, text))
            assertFalse(ScriptDetector.canRead("en", text))
        }
    }

    @Test fun androidIso3AliasesResolveToSameSample() {
        for ((lang, iso3) in languages) {
            assertEquals(lang, TtsLocales.toIso2Language(iso3))
            assertEquals(SampleTexts.forLanguage(lang), SampleTexts.forLanguage(iso3))
            assertEquals("$iso3-IND", TtsLocales.checkDataTag("$lang-IN"))
        }
    }

    @Test fun regionalVariantsUseSameLanguageSample() {
        for (lang in languages.keys) {
            assertEquals(SampleTexts.forLanguage(lang), SampleTexts.forLanguage("$lang-IN"))
            assertEquals(SampleTexts.forLanguage(lang), SampleTexts.forLanguage("${lang}_IN"))
        }
        assertEquals(SampleTexts.forLanguage("bn-IN"), SampleTexts.forLanguage("bn-BD"))
        assertEquals(SampleTexts.forLanguage("ur-IN"), SampleTexts.forLanguage("ur-PK"))
    }

    @Test fun unknownLanguageFallbackUnchanged() {
        assertEquals(SampleTexts.forLanguage("en"), SampleTexts.forLanguage(null))
        assertEquals(SampleTexts.forLanguage("en"), SampleTexts.forLanguage("zzz"))
        assertTrue("zzz" !in SampleTexts.languages)
    }
}
