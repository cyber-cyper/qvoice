package com.riniso.qvoice.ui

import com.riniso.qvoice.service.VoiceDefaults
import com.riniso.qvoice.service.VoiceSelector
import com.riniso.qvoice.service.exposeVoices
import com.riniso.qvoice.voices.BundledVoices
import com.riniso.qvoice.voices.InstalledVoice
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class InstalledPreviewTest {
    private val builtIn = InstalledVoice(BundledVoices.KITTEN_NANO_EN, File("kitten"), true, "assets")
    private val choices = PreviewChoice.list(builtIn)
    private val a = choices.first()
    private val b = choices.last()

    private class FakePort(val events: InstalledPreview.Events) : InstalledPreview.Port {
        var closed = false
        var allow = true
        val spoken = mutableListOf<Pair<PreviewChoice, String>>()
        override fun speak(choice: PreviewChoice, id: String): Boolean {
            spoken += choice to id
            return allow
        }
        override fun close() { closed = true }
    }
    private class Harness {
        val ports = mutableListOf<FakePort>()
        val timers = mutableListOf<() -> Unit>()
        var eligible = true
        val p = InstalledPreview(
            connect = { FakePort(it).also(ports::add) },
            eligible = { eligible },
            schedule = { _, action -> timers += action; {} },
        )
        val last get() = ports.last()
    }
    @Test fun builtInSpeakersUseExactNamesAndSamples() {
        assertEquals(8, choices.size)
        assertEquals("kitten-nano-en#rosie", a.name)
        assertTrue(choices.all { it.languageTag == "en-US" && it.sample.isNotBlank() })
        assertEquals(8, PreviewChoice.list(builtIn.copy(ready = false)).size)
        assertTrue(PreviewChoice.list(builtIn.copy(ready = false, assetDir = null)).isEmpty())
    }
    @Test fun exactSelectionRejectsAliasesVersionsAndMissingSpeaker() {
        val selector = VoiceSelector({ exposeVoices(listOf(builtIn)) }, object : VoiceDefaults {
            override fun defaultVoiceFor(languageKey: String): String? = null
        })
        assertEquals(a.name, selector.findPreview(a.name, a.version)?.name)
        assertNull(selector.findPreview(a.name, a.version + 1))
        assertNull(selector.findPreview("kitten-nano-en", a.version))
        assertNull(selector.findPreview("kitten-nano-en#unknown", a.version))
    }
    @Test fun explicitStartAndReadyUseOnlySelectedSpeaker() {
        val h = Harness()
        assertTrue(h.ports.isEmpty())
        h.p.start(b)
        assertTrue(h.last.spoken.isEmpty())
        h.last.events.ready(true)
        val (choice, id) = h.last.spoken.single()
        assertEquals(b, choice)
        assertEquals(InstalledPreview.Phase.WAITING, h.p.state.value.phase)
        h.last.events.started(id)
        assertEquals(InstalledPreview.Phase.PLAYING, h.p.state.value.phase)
        h.last.events.ended(id, true)
        assertTrue(h.last.closed)
        assertEquals(InstalledPreview.Phase.IDLE, h.p.state.value.phase)
    }
    @Test fun replacementAndLateCallbacksCannotChangeNewSession() {
        val h = Harness()
        h.p.start(a)
        val old = h.last
        old.events.ready(true)
        val oldId = old.spoken.single().second
        h.p.start(b)
        assertTrue(old.closed)
        old.events.ready(true); old.events.ended(oldId, false); old.events.interrupted()
        assertEquals(b, h.p.state.value.choice)
        assertEquals(InstalledPreview.Phase.CONNECTING, h.p.state.value.phase)
        h.last.events.ready(true)
        assertEquals(b, h.last.spoken.single().first)
    }
    @Test fun stopDuringConnectPreventsLatePlayback() {
        val h = Harness(); h.p.start(a); val old = h.last
        h.p.stop(); old.events.ready(true)
        assertTrue(old.closed); assertTrue(old.spoken.isEmpty())
        assertNull(h.p.state.value.choice)
    }
    @Test fun changedInventoryIsCheckedAgainAtReady() {
        val h = Harness(); h.p.start(a); h.eligible = false
        h.last.events.ready(true)
        assertTrue(h.last.spoken.isEmpty()); assertTrue(h.last.closed)
        assertEquals(InstalledPreview.Phase.FAILED, h.p.state.value.phase)
    }
    @Test fun unavailableInventoryDoesNotConnect() {
        val h = Harness(); h.eligible = false; h.p.start(a)
        assertTrue(h.ports.isEmpty())
        assertEquals(InstalledPreview.Phase.FAILED, h.p.state.value.phase)
    }
    @Test fun rejectedDispatchAndDuplicateReadyDoNotReplay() {
        val h = Harness(); h.p.start(a); h.last.allow = false
        h.last.events.ready(true); h.last.events.ready(true)
        assertEquals(1, h.last.spoken.size); assertTrue(h.last.closed)
        assertEquals(InstalledPreview.Phase.FAILED, h.p.state.value.phase)
    }
    @Test fun timeoutReleasesClientAndLateCompletionIsIgnored() {
        val h = Harness(); h.p.start(a); h.last.events.ready(true)
        h.timers.first().invoke() // obsolete connect timer
        assertFalse(h.last.closed)
        h.timers.last().invoke()
        assertTrue(h.last.closed)
        h.last.events.ended(h.last.spoken.single().second, true)
        assertEquals(InstalledPreview.Phase.FAILED, h.p.state.value.phase)
    }
    @Test fun focusLossStopsWithoutAutomaticResume() {
        val h = Harness(); h.p.start(a); h.last.events.ready(true)
        h.last.events.interrupted()
        assertTrue(h.last.closed); assertNull(h.p.state.value.choice)
    }
    @Test fun wrongUtteranceCallbackIgnoredAndInitFailureCloses() {
        val h = Harness(); h.p.start(a); h.last.events.ready(true)
        h.last.events.started("wrong"); h.last.events.ended("wrong", false)
        assertEquals(InstalledPreview.Phase.WAITING, h.p.state.value.phase)
        h.p.start(b); h.last.events.ready(false)
        assertTrue(h.last.closed); assertEquals(InstalledPreview.Phase.FAILED, h.p.state.value.phase)
    }
    @Test fun connectTimeoutNeverSpeaks() {
        val h = Harness(); h.p.start(a); h.timers.last().invoke()
        h.last.events.ready(true)
        assertTrue(h.last.spoken.isEmpty()); assertTrue(h.last.closed)
        assertEquals(InstalledPreview.Phase.FAILED, h.p.state.value.phase)
    }
    @Test fun multilingualSpeakerUsesLanguageSpecificTextAndDistinctNames() {
        val speaker = builtIn.manifest.speakers.first().copy(languages = listOf("en-US", "hi-IN", "xx"))
        val m = builtIn.manifest.copy(languages = listOf("en-US", "hi-IN", "xx"), speakers = listOf(speaker))
        val samples = PreviewChoice.list(builtIn.copy(manifest = m))
        assertEquals(2, samples.size)
        val hindi = samples.single { it.languageTag == "hi-IN" }
        assertTrue(hindi.name.endsWith("@hi-IN"))
        assertTrue(hindi.sample.contains("नमस्ते"))
    }
    @Test fun thrownConnectionFailureDoesNotLeaveBusyState() {
        val preview = InstalledPreview(connect = { throw IllegalStateException("failed") }, eligible = { true }, schedule = { _, _ -> {} })
        preview.start(a)
        assertEquals(InstalledPreview.Phase.FAILED, preview.state.value.phase)
        preview.stop()
        assertEquals(InstalledPreview.Phase.IDLE, preview.state.value.phase)
    }

}
