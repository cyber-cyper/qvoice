package com.riniso.qvoice.ui

import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Test

class VoiceDiscoveryTest {
    private val english = VoiceDiscovery.Entry("kitten", "Kitten Nano", listOf("en-US"), listOf("Rosie", "Apache-2.0"), true, null, 2f)
    private val multi = VoiceDiscovery.Entry("multi", "Multilingual", listOf("en-GB", "hi-IN"), listOf("Hindi speaker", "Alpha"), false, 200, 1.5f)
    private val tamil = VoiceDiscovery.Entry("tamil", "Tamil model", listOf("tam-IND"), listOf("VITS"), false, 100, null)
    private val slow = VoiceDiscovery.Entry("slow", "Slow English", listOf("en"), emptyList(), true, 50, 0.5f)
    private val all = listOf(english, multi, tamil, slow)
    private fun select(query: String = "", language: String? = null,
                       status: VoiceDiscovery.Status = VoiceDiscovery.Status.ALL, fast: Boolean = false,
                       sort: VoiceDiscovery.Sort = VoiceDiscovery.Sort.DEFAULT,
                       entries: List<VoiceDiscovery.Entry> = all) =
        VoiceDiscovery.select(entries, query, language, status, fast, sort, Locale.ENGLISH, 1.5f, 1.1f).map { it.id }
    /** Basic voices (D-070, slice 48) stay out of the unfiltered list until added; a language or a search finds them. */
    @Test fun basicVoicesWaitForALanguageOrASearch() {
        val urdu = VoiceDiscovery.Entry("espeak-basic-ur", "Urdu (Basic)", listOf("ur"), emptyList(), false, 0, 20f, basic = true)
        val added = urdu.copy(id = "espeak-basic-sw", name = "Swahili (Basic)", languages = listOf("sw"), installed = true)
        val entries = all + urdu + added
        assertEquals(listOf("kitten", "multi", "tamil", "slow", "espeak-basic-sw"), select(entries = entries))
        assertEquals(listOf("espeak-basic-ur"), select(language = "ur", entries = entries))
        assertEquals(listOf("espeak-basic-ur"), select("urdu", entries = entries))
        assertEquals(listOf("multi", "tamil"), select(status = VoiceDiscovery.Status.AVAILABLE, entries = entries))
    }
    @Test fun defaultPreservesCatalogueOrder() { assertEquals(listOf("kitten", "multi", "tamil", "slow"), select()) }
    /** For one language, voices this phone can't keep up with come last (D-078); unknown speed counts as fine. */
    @Test fun aLanguageStartsWithTheVoicesThePhoneKeepsUpWith() {
        fun voice(id: String, speed: Float?) = VoiceDiscovery.Entry(id, id, listOf("es"), emptyList(), false, 1, speed)
        val entries = listOf(voice("kokoro", 0.26f), voice("supertonic", 0.7f), voice("new", null), voice("piper", 2.7f)) + all
        assertEquals(listOf("new", "piper", "kokoro", "supertonic"), select(language = "es", entries = entries))
        assertEquals("on a fast phone nothing moves", listOf("kitten", "multi", "slow").take(2), select(language = "en").take(2))
        assertEquals("nor in the whole list", "kokoro", select(entries = entries).first())
    }
    @Test fun searchFindsPackNameAndSpeaker() { assertEquals(listOf("kitten"), select("  KITTEN  rosie ")) }
    @Test fun searchFindsLanguageAndTag() { assertEquals(listOf("multi"), select("hi-IN")); assertEquals(listOf("multi"), select("Hindi")) }
    @Test fun searchFindsNativeLanguageName() { assertEquals(listOf("tamil"), select("தமிழ்")) }
    @Test fun searchFindsLicenceAndFamily() { assertEquals(listOf("kitten"), select("apache-2.0")); assertEquals(listOf("tamil"), select("vits")) }
    @Test fun searchTermsMustAllMatch() { assertEquals(emptyList<String>(), select("kitten Hindi")) }
    @Test fun languageIncludesRegionalAndLegacyCodes() { assertEquals(listOf("kitten", "multi", "slow"), select(language = "en")); assertEquals(listOf("tamil"), select(language = "ta")) }
    @Test fun unsupportedLanguageDoesNotFallBack() { assertEquals(emptyList<String>(), select(language = "ml")) }
    @Test fun installationStatusUsesInstalledFlag() { assertEquals(listOf("kitten", "slow"), select(status = VoiceDiscovery.Status.INSTALLED)); assertEquals(listOf("multi", "tamil"), select(status = VoiceDiscovery.Status.AVAILABLE)) }
    @Test fun fastFilterExcludesSlowUnknownAndInvalid() { assertEquals(listOf("kitten", "multi"), select(fast = true, entries = all + tamil.copy(id = "bad", speed = Float.POSITIVE_INFINITY))) }
    @Test fun filtersIntersect() { assertEquals(listOf("multi"), select("Hindi", "en", VoiceDiscovery.Status.AVAILABLE, true)); assertEquals(emptyList<String>(), select("Hindi", "en", VoiceDiscovery.Status.INSTALLED, true)) }
    @Test fun nameSortIsStable() { assertEquals(listOf("kitten", "multi", "slow", "tamil"), select(sort = VoiceDiscovery.Sort.NAME)); assertEquals(listOf("a", "b"), select(sort = VoiceDiscovery.Sort.NAME, entries = listOf(english.copy(id = "b"), english.copy(id = "a")))) }
    @Test fun smallestDownloadSortPutsUnknownLast() { assertEquals(listOf("slow", "tamil", "multi", "kitten"), select(sort = VoiceDiscovery.Sort.DOWNLOAD_SIZE)) }
    @Test fun speedSortPutsUnknownLast() { assertEquals(listOf("kitten", "multi", "slow", "tamil"), select(sort = VoiceDiscovery.Sort.SPEED)) }
    @Test fun languageChoicesAreDeduplicatedAndSorted() { assertEquals(listOf("en", "hi", "ta"), VoiceDiscovery.languages(all, Locale.ENGLISH)) }
    private fun options(phone: List<String> = emptyList(), query: String = "", locale: Locale = Locale.ENGLISH) =
        VoiceDiscovery.languageOptions(all, locale, phone, query)
    @Test fun languagePickerPutsThePhonesLanguagesFirstInTheirOrder() {
        val o = options(phone = listOf("ta-IN", "en-GB", "fr-FR"))
        assertEquals(listOf("ta", "en"), o.suggested.map { it.code })
        assertEquals(listOf("hi"), o.others.map { it.code })
        assertEquals(listOf("en", "hi", "ta"), options().others.map { it.code })
    }
    @Test fun languagePickerShowsNativeAndLocalNamesAndPackCounts() {
        val hindi = options().others.single { it.code == "hi" }
        assertEquals("हिन्दी", hindi.native)
        assertEquals("Hindi", hindi.local)
        assertEquals(1, hindi.packs)
        // en-US, en-GB and "en" packs: three packs speak English, multi counted once.
        assertEquals(3, options().others.single { it.code == "en" }.packs)
    }
    @Test fun languagePickerSearchMatchesAnyName() {
        for (q in listOf("hindi", "हिन्दी", "HI", "hin")) assertEquals(q, listOf("hi"), options(query = q).others.map { it.code })
        // Searching in the phone's language: German UI, "Englisch".
        assertEquals(listOf("en"), options(query = "englisch", locale = Locale.GERMAN).others.map { it.code })
        assertEquals(true, options(query = "klingon").isEmpty)
    }
    @Test fun blankSearchAndEmptyListAreSafe() { assertEquals(select(), select(" \t ")); assertEquals(emptyList<String>(), select(entries = emptyList())) }
}
