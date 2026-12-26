package com.riniso.qvoice.reader

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Locale

/** ReaderText, ReaderLanguage and the ReadAloud state machine (fake speaker and audio focus). */
class ReaderTest {

    // ---- ReaderText ----

    @Test
    fun blankLinesSeparateParagraphsAndHardWrapsAreJoined() {
        val text = "First line\nwrapped here.\n\n  \nSecond paragraph.\r\n\r\nThird\tone."
        assertEquals(
            listOf("First line wrapped here.", "Second paragraph.", "Third one."),
            ReaderText.prepare(text).paragraphs,
        )
    }

    @Test
    fun separatorsAndControlCharactersAreDropped() {
        val text = "Intro.\n\n* * *\n\n---\n\nEnd\u0007 here."
        assertEquals(listOf("Intro.", "End here."), ReaderText.prepare(text).paragraphs)
        assertTrue(ReaderText.prepare(" \n\n\t").paragraphs.isEmpty())
    }

    @Test
    fun longParagraphsAreDividedAtSentenceEnds() {
        val sentence = "This sentence has exactly fifty characters in it. "
        val paragraph = sentence.repeat(50).trim() // 2,499 characters
        val pieces = ReaderText.prepare(paragraph).paragraphs
        assertTrue(pieces.size >= 3)
        assertTrue(pieces.all { it.length <= ReaderText.MAX_PARAGRAPH && it.endsWith(".") })
        assertEquals(paragraph, pieces.joinToString(" "))
    }

    @Test
    fun hugeTextsAreCutAndSaySo() {
        val prepared = ReaderText.prepare("word ".repeat(ReaderText.MAX_CHARS))
        assertTrue(prepared.truncated)
        assertTrue(prepared.paragraphs.sumOf { it.length } <= ReaderText.MAX_CHARS)
        assertFalse(ReaderText.prepare("short").truncated)
        // Never half of a character outside the Basic Multilingual Plane.
        val emoji = "a".repeat(ReaderText.MAX_CHARS - 1) + "😀" + "b"
        assertFalse(ReaderText.prepare(emoji).paragraphs.last().last().isHighSurrogate())
    }

    @Test
    fun aSnippetIsWholeWordsAndSaysWhenItIsCut() {
        assertEquals("Short and sweet.", ReaderText.snippet("  Short and sweet.  "))
        val long = "The quick brown fox jumps over the lazy dog while the cat watches from the old fence post."
        val cut = ReaderText.snippet(long, maxChars = 40)
        assertEquals("The quick brown fox jumps over the lazy…", cut)
        assertTrue(cut.length <= 41)
        // The limit falls inside "dog": the cut goes back to the word before.
        assertEquals("The quick brown fox jumps over the lazy…", ReaderText.snippet(long, maxChars = 42))
        // No space to cut at: cut anyway, never half a character.
        assertFalse(ReaderText.snippet("a".repeat(39) + "😀" + "b".repeat(20), maxChars = 40).dropLast(1).last().isHighSurrogate())
    }

    // ---- ReaderLanguage ----

    private val india = Locale.forLanguageTag("en-IN")
    private val voices = setOf("en", "hi", "ja", "zh")

    @Test
    fun thePhonesLocaleWhenItsVoiceCanReadTheText() {
        assertEquals(india, ReaderLanguage.pick("Good morning, everyone.", india, voices))
        assertEquals(india, ReaderLanguage.pick("12:30 - 45%", india, voices)) // no script at all
    }

    @Test
    fun aVoiceOfTheTextsScriptOtherwise() {
        assertEquals("hi", ReaderLanguage.pick("नमस्ते, आप कैसे हैं?", india, voices)?.language)
        assertEquals("ja", ReaderLanguage.pick("こんにちは、元気ですか。", india, voices)?.language)
        assertEquals("zh", ReaderLanguage.pick("今天天气很好。", india, voices)?.language)
        // Latin text on a Hindi phone goes to English, not to the Hindi voice.
        assertEquals("en", ReaderLanguage.pick("See you tomorrow.", Locale.forLanguageTag("hi-IN"), voices)?.language)
        // A phone language without a voice (Tamil) falls back by script too.
        assertEquals("en", ReaderLanguage.pick("See you tomorrow.", Locale.forLanguageTag("ta-IN"), voices)?.language)
    }

    /** Several languages share Arabic letters and Devanagari (TextLanguage). */
    @Test
    fun theLanguageAmongThoseOfOneScript() {
        val many = setOf("en", "ar", "ur", "ckb", "hi", "mr", "ne", "ja", "zh")
        fun read(text: String, phone: Locale = india) = ReaderLanguage.pick(text, phone, many)?.language
        assertEquals("ur", read("آج موسم بہت خوبصورت ہے۔"))
        assertEquals("ar", read("الطقس جميل اليوم."))
        assertEquals("mr", read("मी आज घरी आहे."))
        assertEquals("ne", read("म घर जान्छु र काम पनि गर्छु।"))
        assertEquals("ja", read("東京は日本の首都です。"))
        // Also when the phone is set to another language of the same script.
        assertEquals("ur", read("آپ کیسے ہیں؟", Locale.forLanguageTag("ar-EG")))
        assertEquals("hi", read("आप कैसे हैं?", Locale.forLanguageTag("mr-IN")))
        // Nothing tells: the phone's language.
        assertEquals("mr", read("नमस्कार", Locale.forLanguageTag("mr-IN")))
    }

    @Test
    fun noLocaleWhenNoVoiceReadsTheScript() {
        assertNull(ReaderLanguage.pick("வணக்கம், எப்படி இருக்கிறீர்கள்?", india, voices))
    }

    // ---- The language of Latin letters (D-077) ----

    private val latin = voices + setOf("es", "sw", "id", "ta")

    private fun found(vararg guesses: Pair<String, Float>) = guesses.map { LanguageGuess(it.first, it.second) }

    @Test
    fun aDetectedLanguageReadsLatinTextWhenAVoiceSpeaksIt() {
        val spanish = "Buenos días a todos, hoy vamos a leer un cuento."
        val detected = ReadingLanguage(detected = found("es" to 0.97f, "pt" to 0.02f))
        assertEquals("es", ReaderLanguage.pick(spanish, india, latin, detected)?.language)
        // No Spanish voice: as before, the phone's language.
        assertEquals(india, ReaderLanguage.pick(spanish, india, setOf("en", "hi"), detected))
        // The phone's own region is kept when its language is the one found.
        val mexico = Locale.forLanguageTag("es-MX")
        assertEquals(mexico, ReaderLanguage.pick(spanish, mexico, latin, detected))
        // English text on that phone: English, although Spanish could "read" it.
        assertEquals("en", ReaderLanguage.pick("Good morning, everyone.", mexico, latin, ReadingLanguage(detected = found("en" to 0.9f)))?.language)
        // Android calls Indonesian "in" (newer JVMs "id"); the voices call it "id".
        val indonesia = Locale.forLanguageTag("id-ID")
        assertEquals(indonesia, ReaderLanguage.pick("Selamat pagi, apa kabar?", indonesia, latin))
    }

    @Test
    fun aDetectionIsOnlyFollowedWhenLikely() {
        fun read(vararg guesses: Pair<String, Float>) =
            ReaderLanguage.pick("Selamat pagi semua.", india, latin, ReadingLanguage(detected = found(*guesses)))?.language
        assertEquals("a close second whose voice is installed", "id", read("ms" to 0.55f, "id" to 0.4f))
        assertEquals("a faint suspicion", "en", read("ms" to 0.9f, "id" to 0.05f))
        assertEquals("nothing likely", "en", read("es" to 0.25f, "sw" to 0.2f))
        assertEquals("en", read())
    }

    @Test
    fun detectionSaysNothingAboutOtherWritings() {
        val detected = ReadingLanguage(detected = found("es" to 0.97f))
        assertEquals("hi", ReaderLanguage.pick("नमस्ते, आप कैसे हैं?", india, latin, detected)?.language)
        assertEquals("ta", ReaderLanguage.pick("வணக்கம், எப்படி இருக்கிறீர்கள்?", india, latin, detected)?.language)
    }

    @Test
    fun theUsersChoiceGoesFirstWhereItCanRead() {
        val chosen = ReadingLanguage(chosen = "sw", detected = found("es" to 0.97f))
        assertEquals("sw", ReaderLanguage.pick("Habari za asubuhi", india, latin, chosen)?.language)
        assertEquals("hi", ReaderLanguage.pick("नमस्ते, आप कैसे हैं?", india, latin, chosen)?.language)
        // Also among languages of one script, against the phone's and the guess.
        assertEquals("mr", ReaderLanguage.pick("आप कैसे हैं?", Locale.forLanguageTag("hi-IN"), latin + "mr", ReadingLanguage(chosen = "mr"))?.language)
        // Its voice was deleted since: back to finding out.
        assertEquals("es", ReaderLanguage.pick("Buenos días", india, latin - "sw", chosen)?.language)
        assertEquals(setOf("en", "es", "sw", "id"), ReaderLanguage.choices("Habari", setOf("en", "es", "sw", "id", "hi", "ta")).toSet())
        assertEquals(listOf("hi"), ReaderLanguage.choices("नमस्ते", setOf("en", "es", "hi")))
    }

    @Test
    fun aMissingLanguageIsToldOnlyWhenCertainAndOffered() {
        val offered = { setOf("es", "sw", "en") }
        val spanish = ReadingLanguage(detected = found("es" to 0.97f))
        assertEquals("es", spanish.missing(setOf("en"), offered))
        assertNull("installed", spanish.missing(setOf("en", "es")) { throw AssertionError("the catalogue isn't needed") })
        assertNull("not certain", ReadingLanguage(detected = found("es" to 0.6f)).missing(setOf("en"), offered))
        assertNull("not in the library", ReadingLanguage(detected = found("ceb" to 0.97f)).missing(setOf("en"), offered))
        assertNull("the user knows", spanish.copy(chosen = "en").missing(setOf("en"), offered))
        assertNull(ReadingLanguage().missing(setOf("en"), offered))
    }

    @Test
    fun theSampleIsTheLatinPartOfTheText() {
        assertEquals("Capítulo 1\nHabía una vez un rey.", ReaderLanguage.sample(listOf("Capítulo 1", "नमस्ते दुनिया", "Había una vez un rey.")))
        assertNull("no Latin letters", ReaderLanguage.sample(listOf("नमस्ते, आप कैसे हैं?")))
        assertNull("a word says too little", ReaderLanguage.sample(listOf("Internationalization")))
        assertNull(ReaderLanguage.sample(listOf("OK go")))
        assertNull(ReaderLanguage.sample(emptyList()))
        assertEquals(1_000, ReaderLanguage.sample(List(50) { "palabra ".repeat(20) })!!.length)
    }

    // ---- ReadAloud ----

    private data class Call(val text: String, val id: String, val flush: Boolean, val rate: Float, val locale: Locale, val ahead: Boolean)

    private class FakeSpeaker : Speaker {
        override var listener: Speaker.Listener? = null
        val calls = ArrayList<Call>()
        var stops = 0
        var shutdowns = 0
        var voiceChanges = 0
        var refuse = false
        override fun speak(text: String, utteranceId: String, flush: Boolean, rate: Float, locale: Locale, ahead: Boolean): Boolean {
            if (refuse) return false
            calls += Call(text, utteranceId, flush, rate, locale, ahead)
            return true
        }
        override fun stop() {
            stops++
        }
        override fun shutdown() {
            shutdowns++
        }
        override fun voicesChanged() {
            voiceChanges++
        }
    }

    private class FakeGuard : PlaybackGuard {
        var granted = true
        var active = false
        var listener: PlaybackGuard.Listener? = null
        override fun start(listener: PlaybackGuard.Listener): Boolean {
            if (!granted) return false
            this.listener = listener
            active = true
            return true
        }
        override fun stop() {
            active = false
        }
    }

    private val speaker = FakeSpeaker()
    private val guard = FakeGuard()
    private val savedRates = ArrayList<Float>()
    private var unreadable: String? = null
    /** The reader's clock (ms), moved by hand. */
    private var now = 0L
    private val reader = ReadAloud(
        speaker,
        guard,
        localeFor = { p, _ -> if (p == unreadable) null else Locale.US },
        onRateChanged = { savedRates += it },
        clock = { now },
    )
    private val text = "One.\n\nTwo.\n\nThree.\n\nFour."

    private fun lastIdOf(paragraph: String) = speaker.calls.last { it.text == paragraph }.id

    /** Paragraph [paragraph] begins playing (the engine's onStart). */
    private fun started(paragraph: String) = reader.onStart(lastIdOf(paragraph))

    @Test
    fun eachParagraphQueuesTheNextWhenItStarts() {
        reader.load(text, play = true)
        assertEquals(ReadAloud.Status.PLAYING, reader.state.value.status)
        assertEquals(listOf("One." to true), speaker.calls.map { it.text to it.flush })
        assertTrue(guard.active)

        started("One.")
        assertEquals(listOf("One." to true, "Two." to false), speaker.calls.map { it.text to it.flush })
        started("Two.")
        assertEquals(1, reader.state.value.index)
        assertEquals("Three." to false, speaker.calls.last().let { it.text to it.flush })
        started("Two.") // repeated callbacks queue nothing twice
        assertEquals(1, speaker.calls.count { it.text == "Three." })
    }

    @Test
    fun callbacksOfDroppedUtterancesAreIgnored() {
        reader.load(text, play = true)
        started("One.")
        val oldTwo = lastIdOf("Two.")
        reader.jumpTo(3)
        assertEquals(3, reader.state.value.index)
        reader.onStart(oldTwo) // arrives late, after the jump
        assertEquals(3, reader.state.value.index)
        reader.onDone(oldTwo)
        assertEquals(ReadAloud.Status.PLAYING, reader.state.value.status)
    }

    @Test
    fun pauseKeepsThePlaceAndPlayResumesThere() {
        reader.load(text, play = true)
        started("One.")
        started("Two.")
        reader.pause()
        assertEquals(ReadAloud.Status.PAUSED, reader.state.value.status)
        assertFalse(guard.active)
        reader.play()
        assertEquals("Two.", speaker.calls.last { it.flush }.text)
        assertEquals(ReadAloud.Status.PLAYING, reader.state.value.status)
    }

    @Test
    fun theEndFinishesAndPlayStartsOver() {
        reader.load("Only one.", play = true)
        reader.onDone(lastIdOf("Only one."))
        assertEquals(ReadAloud.Status.FINISHED, reader.state.value.status)
        assertFalse(guard.active)
        reader.play()
        assertEquals(2, speaker.calls.count { it.text == "Only one." })
    }

    @Test
    fun aParagraphNoVoiceCanReadStopsReadingThereAndSaysWhy() {
        unreadable = "Three."
        reader.load(text, play = true)
        started("One.")
        started("Two.") // "Three." can't be queued
        reader.onDone(lastIdOf("Two."))
        assertEquals(2, reader.state.value.index)
        assertEquals(ReadAloud.Status.PAUSED, reader.state.value.status)
        assertEquals(ReadAloud.Problem.NO_VOICE, reader.state.value.problem)
        // Skipping it reads on.
        reader.next()
        assertEquals(3, reader.state.value.index)
        reader.play()
        assertEquals("Four.", speaker.calls.last().text)
        assertNull(reader.state.value.problem)
    }

    @Test
    fun busyAudioMeansNoReading() {
        guard.granted = false
        reader.load(text, play = true)
        assertTrue(speaker.calls.isEmpty())
        assertEquals(ReadAloud.Problem.AUDIO_BUSY, reader.state.value.problem)
        assertEquals(ReadAloud.Status.READY, reader.state.value.status)
    }

    @Test
    fun aCallPausesAndReadingResumesAfterIt() {
        reader.load(text, play = true)
        started("One.")
        started("Two.")
        guard.listener!!.onPauseRequested(resumeLater = true)
        assertEquals(ReadAloud.Status.PAUSED, reader.state.value.status)
        assertTrue("still holding the audio request, for the callback", guard.active)
        guard.listener!!.onResumeAllowed()
        assertEquals(ReadAloud.Status.PLAYING, reader.state.value.status)
        assertEquals("Two.", speaker.calls.last { it.flush }.text)
    }

    @Test
    fun unpluggedHeadphonesPauseForGood() {
        reader.load(text, play = true)
        val listener = guard.listener!!
        listener.onPauseRequested(resumeLater = false)
        assertEquals(ReadAloud.Status.PAUSED, reader.state.value.status)
        assertFalse(guard.active)
        listener.onResumeAllowed()
        assertEquals(ReadAloud.Status.PAUSED, reader.state.value.status)
    }

    @Test
    fun aNewSpeedIsHeardAtOnceAndRemembered() {
        reader.load(text, play = true)
        started("One.")
        started("Two.")
        reader.setRate(2f)
        val restart = speaker.calls.last { it.flush }
        assertEquals("Two." to 2f, restart.text to restart.rate)
        assertEquals(listOf(2f), savedRates)
        assertEquals(2f, reader.state.value.rate, 0f)
    }

    @Test
    fun engineErrorsPauseWithTheReason() {
        reader.load(text, play = true)
        reader.onError(lastIdOf("One."), -3)
        assertEquals(ReadAloud.Status.PAUSED, reader.state.value.status)
        assertEquals(ReadAloud.Problem.ENGINE, reader.state.value.problem)
        speaker.refuse = true
        reader.play()
        assertEquals(ReadAloud.Problem.ENGINE, reader.state.value.problem)
        assertEquals(ReadAloud.Status.PAUSED, reader.state.value.status)
    }

    @Test
    fun stopEndsTheSessionButKeepsTheTextAndThePlace() {
        reader.load(text, play = true)
        started("One.")
        started("Two.")
        val two = lastIdOf("Two.")
        reader.stop()
        assertEquals(ReadAloud.Status.READY, reader.state.value.status)
        assertEquals(1, reader.state.value.index)
        assertEquals(4, reader.state.value.paragraphs.size)
        assertEquals(1, speaker.shutdowns)
        assertFalse(guard.active)
        reader.onDone(two) // a late callback from before the stop changes nothing
        assertEquals(ReadAloud.Status.READY, reader.state.value.status)
        // Play goes on where it was.
        reader.play()
        assertEquals("Two." to true, speaker.calls.last().let { it.text to it.flush })
    }

    @Test
    fun stopAfterTheEndStartsOverAndStopWithNothingIsHarmless() {
        reader.stop()
        assertEquals(ReadAloud.Status.EMPTY, reader.state.value.status)
        reader.load("A.\n\nB.", play = true)
        started("A.")
        reader.onDone(lastIdOf("A."))
        reader.onDone(lastIdOf("B."))
        assertEquals(ReadAloud.Status.FINISHED, reader.state.value.status)
        reader.stop()
        assertEquals(ReadAloud.Status.READY, reader.state.value.status)
        assertEquals(0, reader.state.value.index)
    }

    // ---- "Preparing the voice" ----

    @Test
    fun theReaderSaysWhenTheVoiceIsStillPreparing() {
        reader.load(text, play = true)
        assertTrue(reader.state.value.preparing) // Play pressed, no audio yet
        started("One.")
        assertFalse(reader.state.value.preparing)
        // The paragraph ends; the next one (queued ahead) hasn't started yet.
        reader.onDone(lastIdOf("One."))
        assertTrue(reader.state.value.preparing)
        started("Two.")
        assertFalse(reader.state.value.preparing)
        // A jump restarts the wait.
        reader.jumpTo(3)
        assertTrue(reader.state.value.preparing)
    }

    @Test
    fun nothingIsPreparingOnceReadingStops() {
        reader.load(text, play = true)
        reader.pause()
        assertFalse(reader.state.value.preparing)
        reader.play()
        reader.onError(lastIdOf("One."), -1)
        assertFalse(reader.state.value.preparing)
        // The last paragraph ends: finished, not preparing.
        reader.jumpTo(3)
        reader.play()
        started("Four.")
        reader.onDone(lastIdOf("Four."))
        assertEquals(ReadAloud.Status.FINISHED, reader.state.value.status)
        assertFalse(reader.state.value.preparing)
        // A next paragraph no voice can read stops reading with its reason, not "preparing".
        unreadable = "Two."
        reader.jumpTo(0)
        reader.play()
        started("One.")
        reader.onDone(lastIdOf("One."))
        assertEquals(ReadAloud.Problem.NO_VOICE, reader.state.value.problem)
        assertFalse(reader.state.value.preparing)
    }

    // ---- Sentence by sentence ----

    private val sentences = "First one. Second one.\n\nThird one. Fourth one.\n\nLast."

    private fun place() = reader.state.value.let { it.index to it.sentence }

    @Test
    fun eachSentenceIsReadAloneAndTheMarkFollowsIt() {
        reader.load(sentences, play = true)
        assertEquals(listOf("First one." to true), speaker.calls.map { it.text to it.flush })
        assertEquals(0 to 0, place())
        started("First one.")
        // The next sentence is queued ahead, inside the paragraph or across it.
        assertEquals("Second one." to false, speaker.calls.last().let { it.text to it.flush })
        started("Second one.")
        assertEquals(0 to 1, place())
        assertEquals("Third one.", speaker.calls.last().text)
        started("Third one.")
        assertEquals(1 to 0, place())
        assertFalse(reader.state.value.lastSentence)
        reader.jumpTo(2)
        started("Last.")
        assertTrue(reader.state.value.lastSentence)
    }

    @Test
    fun onlyASentenceQueuedWhileAnotherPlaysIsMarkedAhead() {
        reader.load(sentences, play = true)
        assertFalse("Play: the first sound is waited for", speaker.calls.single().ahead)
        started("First one.")
        assertTrue("queued while the first plays", speaker.calls.last().ahead)
        // Queued only when the one before ended (a screen reader's turn, or a
        // late queue): someone waits for it.
        val talkBackSpeaker = FakeSpeaker()
        val withTalkBack = ReadAloud(talkBackSpeaker, FakeGuard(), localeFor = { _, _ -> Locale.US }, screenReaderOn = { true })
        withTalkBack.load(sentences, play = true)
        withTalkBack.onStart(talkBackSpeaker.calls.single().id)
        withTalkBack.onDone(talkBackSpeaker.calls.single().id)
        assertFalse(talkBackSpeaker.calls.last().ahead)
    }

    @Test
    fun nextAndPreviousMoveBySentenceAndAParagraphTapStartsIt() {
        reader.load(sentences, play = false)
        reader.next()
        assertEquals(0 to 1, place())
        reader.next()
        assertEquals("over the paragraph's end", 1 to 0, place())
        reader.previous()
        assertEquals(0 to 1, place())
        assertEquals("not started yet: still ready", ReadAloud.Status.READY, reader.state.value.status)
        reader.jumpTo(1)
        assertEquals(1 to 0, place())
        // While reading, a skip restarts the reading there at once.
        reader.play()
        started("Third one.")
        reader.next()
        assertEquals("Fourth one." to true, speaker.calls.last().let { it.text to it.flush })
        reader.previous()
        reader.previous()
        assertEquals("Second one." to true, speaker.calls.last().let { it.text to it.flush })
        // Nothing before the first sentence, nothing after the last.
        reader.jumpTo(0)
        reader.previous()
        assertEquals(0 to 0, place())
        reader.jumpTo(2)
        reader.next()
        assertEquals(2 to 0, place())
    }

    @Test
    fun aNewSpeedRestartsTheSentenceNotTheParagraph() {
        reader.load(sentences, play = true)
        started("First one.")
        started("Second one.")
        reader.setRate(2f)
        assertEquals("Second one." to true, speaker.calls.last().let { it.text to it.flush })
    }

    @Test
    fun theSleepTimerStillEndsAtAParagraphsEnd() {
        reader.load(sentences, play = true)
        reader.setSleepTimer(15)
        val end = 15 * 60_000L
        now = end - 60_000 // the last minutes
        started("First one.")
        // Inside the paragraph the next sentence is still queued ahead...
        assertEquals(1, speaker.calls.count { it.text == "Second one." })
        now = end + 1_000 // ...and the time is up in the middle of the paragraph:
        reader.onDone(lastIdOf("First one."))
        assertEquals("the paragraph is read to its end", ReadAloud.Status.PLAYING, reader.state.value.status)
        started("Second one.")
        // At the paragraph's last sentence nothing is queued across its end.
        assertEquals(0, speaker.calls.count { it.text == "Third one." })
        reader.onDone(lastIdOf("Second one."))
        val stopped = reader.state.value
        assertEquals(ReadAloud.Status.PAUSED, stopped.status)
        assertEquals("Play goes on with the next paragraph", 1 to 0, stopped.index to stopped.sentence)
    }

    @Test
    fun theNotificationHasNextUntilTheLastSentence() {
        reader.load("One.\n\nTwo. And three.", play = true)
        reader.jumpTo(1)
        started("Two.")
        assertTrue("one more sentence in the last paragraph", NowPlaying.of(reader.state.value)!!.hasNext)
        started("And three.")
        assertFalse(NowPlaying.of(reader.state.value)!!.hasNext)
        assertEquals(2, NowPlaying.of(reader.state.value)!!.paragraph)
    }

    @Test
    fun aRememberedSentenceIsWhereReadingGoesOn() {
        reader.restore(listOf("One.", "Two. Three. Four."), index = 1, sentence = 2, truncated = false)
        assertEquals(1 to 2, place())
        reader.play()
        assertEquals("Four.", speaker.calls.single().text)
    }

    @Test
    fun sentencesAreFoundWhereTheEngineWouldSplitThem() {
        fun pieces(p: String) = ReaderText.sentenceRanges(p).map { p.substring(it.first, it.last + 1) }
        assertEquals(listOf("Dr. Rao came at 3.45 p.m. today.", "He sat down!"), pieces("Dr. Rao came at 3.45 p.m. today. He sat down!"))
        assertEquals(listOf("今天很好。", "明天见。"), pieces("今天很好。明天见。"))
        assertEquals(listOf("नमस्ते।", "आप कैसे हैं?"), pieces("नमस्ते। आप कैसे हैं?"))
        assertEquals(listOf("No full stop at all"), pieces("No full stop at all"))
        // Every range lies inside the paragraph, in order, without overlaps.
        val p = "One. Two? Three! Four…"
        val ranges = ReaderText.sentenceRanges(p)
        assertEquals(4, ranges.size)
        assertTrue(ranges.zipWithNext().all { (a, b) -> a.last < b.first })
        assertTrue(ranges.all { it.first >= 0 && it.last < p.length })
    }

    // ---- A remembered text (ReaderMemory) ----

    @Test
    fun aRememberedTextComesBackReadyAtItsPlaceWithoutSpeaking() {
        reader.setRate(1.5f)
        reader.restore(listOf("One.", "Two.", "Three."), index = 2, sentence = 0, truncated = true)
        val s = reader.state.value
        assertEquals(ReadAloud.Status.READY, s.status)
        assertEquals(2, s.index)
        assertTrue(s.truncated)
        assertEquals(1.5f, s.rate, 0f)
        // Nothing is said unasked, and the audio isn't taken.
        assertTrue(speaker.calls.isEmpty())
        assertFalse(guard.active)
        // Play goes on from the remembered paragraph.
        reader.play()
        assertEquals("Three.", speaker.calls.single().text)
    }

    @Test
    fun aRestoreNeverReplacesATextThatCameFirst() {
        reader.load(text, play = false)
        reader.restore(listOf("Old."), index = 0, sentence = 0, truncated = false)
        assertEquals(listOf("One.", "Two.", "Three.", "Four."), reader.state.value.paragraphs)
        // Nor does an empty memory fill an empty reader.
        reader.load("", play = false)
        reader.restore(emptyList(), index = 0, sentence = 0, truncated = false)
        assertEquals(ReadAloud.Status.EMPTY, reader.state.value.status)
    }

    @Test
    fun aRememberedPlaceOutsideTheTextIsClamped() {
        reader.restore(listOf("One.", "Two."), index = 7, sentence = 5, truncated = false)
        assertEquals(1, reader.state.value.index)
        assertEquals(0, reader.state.value.sentence) // "Two." has one sentence
    }

    // ---- The voice choice ----

    @Test
    fun anotherVoiceIsHeardAtOnceFromTheParagraphsStart() {
        reader.load(text, play = true)
        started("One.")
        started("Two.")
        reader.voiceChanged()
        assertEquals(1, speaker.voiceChanges)
        assertEquals("Two." to true, speaker.calls.last().let { it.text to it.flush })
        assertEquals(ReadAloud.Status.PLAYING, reader.state.value.status)
        // Paused, the new voice is simply used from the next Play on.
        reader.pause()
        val before = speaker.calls.size
        reader.voiceChanged()
        assertEquals(2, speaker.voiceChanges)
        assertEquals(before, speaker.calls.size)
    }

    @Test
    fun theVoiceChoiceListsTheLanguageOfTheParagraph() {
        reader.load(text, play = false)
        assertEquals(Locale.US, reader.localeOf(0))
        unreadable = "Two."
        assertNull(reader.localeOf(1))
        assertNull(reader.localeOf(9))
    }

    // ---- Waiting for the text's language ----

    /** Detection answered by hand; English until a language is known or chosen. */
    private val asked = ArrayList<Pair<String, (List<LanguageGuess>) -> Unit>>()
    private val finder = ReadAloud(
        speaker,
        guard,
        localeFor = { p, language -> ReaderLanguage.pick(p, Locale.US, setOf("en", "es", "sw"), language) },
        detectLanguage = { sample, done -> asked += sample to done },
    )
    private val cuento = "Había una vez un rey. Tenía tres hijas."

    @Test
    fun playWaitsForTheLanguageAndSpeaksOnce() {
        finder.load(cuento, play = true)
        assertEquals(cuento, asked.single().first)
        assertEquals(0, speaker.calls.size)
        assertEquals(ReadAloud.Status.PLAYING, finder.state.value.status)
        assertTrue("shown as preparing", finder.state.value.preparing)
        asked.single().second(listOf(LanguageGuess("es", 0.98f)))
        assertEquals(listOf("es"), speaker.calls.map { it.locale.language })
        assertEquals("es", finder.localeOf(0)?.language)
    }

    @Test
    fun aLateAnswerSaysTheSentenceAgainOnlyInAnotherLanguage() {
        finder.load(cuento, play = true)
        asked.single().second(emptyList()) // too slow
        assertEquals(listOf("en"), speaker.calls.map { it.locale.language })
        asked.single().second(listOf(LanguageGuess("es", 0.98f)))
        assertEquals(listOf("en", "es"), speaker.calls.map { it.locale.language })
        assertEquals(speaker.calls[0].text, speaker.calls[1].text)
        asked.single().second(listOf(LanguageGuess("es", 0.9f)))
        assertEquals(2, speaker.calls.size)
    }

    @Test
    fun pausingWhileWaitingStaysPaused() {
        finder.load(cuento, play = true)
        finder.pause()
        asked.single().second(listOf(LanguageGuess("es", 0.98f)))
        assertEquals(0, speaker.calls.size)
        assertEquals(ReadAloud.Status.PAUSED, finder.state.value.status)
        finder.play()
        assertEquals(listOf("es"), speaker.calls.map { it.locale.language })
    }

    @Test
    fun anAnswerAboutAnEarlierTextIsIgnored() {
        finder.load(cuento, play = true)
        finder.load("Good morning, everyone.", play = true)
        asked[0].second(listOf(LanguageGuess("es", 0.98f)))
        assertEquals(0, speaker.calls.size)
        asked[1].second(listOf(LanguageGuess("en", 0.98f)))
        assertEquals(listOf("en"), speaker.calls.map { it.locale.language })
        finder.load("", play = false)
        asked[1].second(listOf(LanguageGuess("es", 0.98f)))
        assertTrue(finder.state.value.language.detected.isEmpty())
    }

    @Test
    fun aChosenLanguageIsHeardAtOnceAndEndsWithTheText() {
        finder.load(cuento, play = true)
        finder.chooseLanguage("sw") // needs no answer
        assertEquals(listOf("sw"), speaker.calls.map { it.locale.language })
        asked.single().second(listOf(LanguageGuess("es", 0.98f)))
        assertEquals(1, speaker.calls.size)
        finder.chooseLanguage(null)
        assertEquals(listOf("sw", "es"), speaker.calls.map { it.locale.language })
        finder.chooseLanguage("sw")
        finder.load("Good morning, everyone.", play = false)
        assertNull(finder.state.value.language.chosen)
        finder.load("", play = false)
        finder.restore(listOf(cuento), index = 0, sentence = 1, truncated = false, language = "sw")
        assertEquals("sw", finder.localeOf(0)?.language)
    }

    @Test
    fun textInOtherLettersWaitsForNothing() {
        finder.load("नमस्ते, आप कैसे हैं?", play = false)
        assertEquals(0, asked.size)
    }

    // ---- The sleep timer ----

    @Test
    fun theSleepTimerStopsBetweenParagraphsOnceItsTimeIsUp() {
        reader.load(text, play = true)
        reader.setSleepTimer(15)
        val end = 15 * 60_000L
        assertEquals(end, reader.state.value.sleepAt)

        started("One.") // far from the end: the next is queued ahead as usual
        assertEquals(1, speaker.calls.count { it.text == "Two." })
        reader.onDone(lastIdOf("One."))
        now = end - 60_000 // the last minutes: nothing more is queued ahead...
        started("Two.")
        assertEquals(0, speaker.calls.count { it.text == "Three." })
        now = end - 30_000 // ...but reading goes on, one paragraph at a time
        reader.onDone(lastIdOf("Two."))
        assertEquals("Three." to false, speaker.calls.last().let { it.text to it.flush })
        started("Three.")
        assertEquals(0, speaker.calls.count { it.text == "Four." })

        now = end + 5_000 // time is up during "Three.": it's read to its end, then reading stops
        reader.onDone(lastIdOf("Three."))
        val stopped = reader.state.value
        assertEquals(ReadAloud.Status.PAUSED, stopped.status)
        assertEquals("Play goes on with the next paragraph", 3, stopped.index)
        assertNull(stopped.sleepAt)
        assertFalse(guard.active)
        assertEquals(0, speaker.calls.count { it.text == "Four." })
        reader.play()
        assertEquals("Four." to true, speaker.calls.last().let { it.text to it.flush })
    }

    @Test
    fun aTimerThatRanOutWhilePausedDoesntStopTheNextStart() {
        reader.load(text, play = true)
        reader.setSleepTimer(15)
        started("One.")
        reader.pause()
        now = 20 * 60_000L
        reader.play()
        assertNull(reader.state.value.sleepAt)
        started("One.")
        assertEquals("queued ahead again", "Two.", speaker.calls.last().text)
    }

    @Test
    fun theTimerEndsWithTheTextOrWhenTurnedOff() {
        reader.load("A.", play = true)
        reader.setSleepTimer(30)
        reader.setSleepTimer(null)
        assertNull(reader.state.value.sleepAt)
        reader.setSleepTimer(30)
        reader.onDone(lastIdOf("A."))
        assertEquals(ReadAloud.Status.FINISHED, reader.state.value.status)
        assertNull(reader.state.value.sleepAt)
        reader.setSleepTimer(30)
        reader.stop()
        assertNull(reader.state.value.sleepAt)
    }

    // ---- NowPlaying (the notification and the media session) ----

    @Test
    fun theNotificationExistsOnlyDuringAListeningSession() {
        assertNull(NowPlaying.of(reader.state.value)) // nothing loaded
        reader.load(text, play = false)
        assertNull(NowPlaying.of(reader.state.value)) // loaded, not started
        assertFalse(NowPlaying.startsService(reader.state.value))

        reader.play()
        assertTrue(NowPlaying.startsService(reader.state.value))
        assertEquals(NowPlaying(playing = true, paragraph = 1, paragraphs = 4, finished = false, problem = null), NowPlaying.of(reader.state.value))
        reader.setSleepTimer(45)
        assertEquals("the notification shows when it stops", 45 * 60_000L, NowPlaying.of(reader.state.value)?.sleepAt)
        started("One.")
        started("Two.")
        reader.pause()
        val paused = NowPlaying.of(reader.state.value)!!
        assertFalse(paused.playing)
        assertEquals(2, paused.paragraph)
        assertTrue(paused.hasNext)
        assertFalse(NowPlaying.startsService(reader.state.value))

        reader.stop()
        assertNull(NowPlaying.of(reader.state.value))
    }

    @Test
    fun theNotificationSaysWhenReadingIsDoneOrWhyItStopped() {
        unreadable = "Two."
        reader.load(text, play = true)
        reader.onDone(lastIdOf("One.")) // "Two." has no voice
        val stuck = NowPlaying.of(reader.state.value)!!
        assertEquals(ReadAloud.Problem.NO_VOICE, stuck.problem)
        assertEquals(2, stuck.paragraph)

        unreadable = null
        reader.jumpTo(3)
        reader.play()
        reader.onDone(lastIdOf("Four."))
        val done = NowPlaying.of(reader.state.value)!!
        assertTrue(done.finished)
        assertFalse(done.playing)
        assertFalse("nothing after the last paragraph", done.hasNext)
        assertNull(done.problem)
    }

    /** A Play that can't read anything brings up no notification. */
    @Test
    fun aPlayThatFailsAtOnceStartsNoService() {
        unreadable = "One."
        reader.load(text, play = true)
        assertEquals(ReadAloud.Status.PAUSED, reader.state.value.status)
        assertFalse(NowPlaying.startsService(reader.state.value))
    }

    @Test
    fun newTextReplacesTheOldAndKeepsTheSpeed() {
        reader.setRate(1.5f)
        reader.load(text, play = true)
        reader.load("Something else.", play = false)
        assertEquals(listOf("Something else."), reader.state.value.paragraphs)
        assertEquals(ReadAloud.Status.READY, reader.state.value.status)
        assertEquals(1.5f, reader.state.value.rate, 0f)
        assertFalse(guard.active)
    }

    /**
     * With TalkBack on, Android's TTS service would make TalkBack wait for
     * whatever the reader has queued: short pieces, one at a time.
     */
    @Test
    fun aScreenReaderGetsATurnAfterEverySentence() {
        val talkBackSpeaker = FakeSpeaker()
        val withTalkBack = ReadAloud(talkBackSpeaker, FakeGuard(), localeFor = { _, _ -> Locale.US }, screenReaderOn = { true })
        val sentence = "This sentence has exactly fifty characters in it."
        val long = "$sentence ".repeat(20).trim()
        withTalkBack.load("$long\n\nLast.", play = true)
        val pieces = withTalkBack.state.value.paragraphs
        assertTrue(pieces.size > 3)
        assertTrue(pieces.all { it.length <= ReaderText.SCREEN_READER_PARAGRAPH })
        // One sentence at a time, and nothing queued ahead: TalkBack gets a
        // turn after every sentence.
        assertEquals(sentence, talkBackSpeaker.calls.single().text)
        withTalkBack.onStart(talkBackSpeaker.calls.single().id)
        assertEquals("nothing queued ahead", 1, talkBackSpeaker.calls.size)
        withTalkBack.onDone(talkBackSpeaker.calls.single().id)
        assertEquals(2, talkBackSpeaker.calls.size)
        assertEquals(sentence to false, talkBackSpeaker.calls.last().let { it.text to it.flush })
        assertEquals(ReadAloud.Status.PLAYING, withTalkBack.state.value.status)
    }
}
