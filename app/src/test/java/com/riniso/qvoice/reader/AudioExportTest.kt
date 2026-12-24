package com.riniso.qvoice.reader

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.file.Files
import java.util.Locale

class AudioExportTest {

    private val en = Locale.ENGLISH
    private val ta = Locale.forLanguageTag("ta")

    // ---- file names, time left, resampling, WAV ----

    @Test
    fun suggestedNameTakesTheFirstWordsWithoutForbiddenCharacters() {
        assertEquals("Hello world.m4a", AudioExport.suggestedName("  Hello   world  "))
        assertEquals("What is it now.m4a", AudioExport.suggestedName("What: is \"it\"/now?"))
        assertEquals("The quick brown fox jumps over the lazy.m4a", AudioExport.suggestedName("The quick brown fox jumps over the lazy dog again"))
        assertEquals("a".repeat(40) + ".m4a", AudioExport.suggestedName("a".repeat(60) + " b"))
        assertEquals("QVoice audio.m4a", AudioExport.suggestedName(" ?* "))
        assertEquals("Fallback.m4a", AudioExport.suggestedName("...", "Fallback"))
        assertEquals("திருக்குறள் அறம்.m4a", AudioExport.suggestedName("திருக்குறள் அறம்"))
    }

    @Test
    fun minutesLeftWaitsForAFewSecondsAndRoundsUp() {
        assertNull(AudioExport.minutesLeft(2_000, 100, 1_000))
        assertNull(AudioExport.minutesLeft(10_000, 0, 1_000))
        assertEquals(1, AudioExport.minutesLeft(10_000, 500, 1_000)) // 10 s left
        assertEquals(9, AudioExport.minutesLeft(60_000, 100, 1_000)) // 9 min left
        assertEquals(0, AudioExport.minutesLeft(60_000, 1_000, 1_000))
    }

    @Test
    fun resampleKeepsSameRateAndScalesLength() {
        val s = shortArrayOf(0, 100, 200, 300)
        assertTrue(s === AudioExport.resample(s, 24_000, 24_000))
        val up = AudioExport.resample(ShortArray(22_050) { 1000 }, 22_050, 24_000)
        assertEquals(24_000, up.size)
        assertTrue(up.all { it.toInt() == 1000 })
        val down = AudioExport.resample(shortArrayOf(0, 100, 200, 300), 4, 2)
        assertEquals(listOf<Short>(0, 200), down.toList())
    }

    @Test
    fun wavRoundTrip() {
        val pcm = Wav.read(wav(shortArrayOf(1, -2, 3), 16_000))!!
        assertEquals(16_000, pcm.sampleRate)
        assertEquals(listOf<Short>(1, -2, 3), pcm.samples.toList())
        assertNull(Wav.read("RIFF....WAVEnope".toByteArray()))
    }

    // ---- the export itself, with fakes ----

    private class FakeRenderer(val rates: Map<String, Int>, var failures: Int = 0) : AudioExport.Renderer {
        val calls = ArrayList<Pair<String, Locale>>()
        var cancelled = 0
        var closed = 0
        var hang: CompletableDeferred<Boolean>? = null

        override suspend fun render(text: String, locale: Locale, rate: Float, out: File): Boolean {
            calls += text to locale
            hang?.let { return it.await() }
            if (failures > 0) {
                failures--
                return false
            }
            out.writeBytes(wav(ShortArray(text.length) { 7 }, rates.getValue(text)))
            return true
        }

        override fun cancel() { cancelled++ }
        override fun close() { closed++ }
    }

    private class FakeEncoder(val rate: Int, val out: File) : AudioExport.Encoder {
        val writes = ArrayList<ShortArray>()
        var finished = false
        var aborted = false
        override fun write(samples: ShortArray) { writes += samples.copyOf() }
        override fun finish() { finished = true; out.writeText("m4a") }
        override fun abort() { aborted = true }
    }

    private class FakeTarget(val failWrite: Boolean = false, val onWrite: () -> Unit = {}) : AudioExport.Target {
        var written: String? = null
        @Volatile var discarded = false
        override fun write(file: File) {
            if (failWrite) throw java.io.IOException("full")
            written = file.readText()
            onWrite()
        }
        override fun discard() { discarded = true }
        override val displayName = "Hello.m4a"
        override val location = "content://doc/1"
    }

    private val work: File = Files.createTempDirectory("export").toFile()
    private val encoders = ArrayList<FakeEncoder>()

    // Unconfined: the export runs inside start() until it suspends, so no waiting.
    private fun exporter(renderer: FakeRenderer) = AudioExport(
        renderer = renderer,
        encoderFactory = { rate, file -> FakeEncoder(rate, file).also { encoders += it } },
        workDir = work,
        scope = CoroutineScope(Dispatchers.Unconfined),
        io = Dispatchers.Unconfined,
    )

    @Test
    fun joinsParagraphsWithPausesAndLeavesOutThoseWithoutAVoice() {
        val renderer = FakeRenderer(mapOf("one" to 24_000, "three" to 24_000))
        val target = FakeTarget()
        val export = exporter(renderer)
        assertTrue(export.start(listOf(AudioExport.Piece("one", en), AudioExport.Piece("two", null), AudioExport.Piece("three", ta)), 1.5f, target))

        assertEquals(AudioExport.State.Finished("Hello.m4a", "content://doc/1", skipped = 1), export.state.value)
        assertEquals(listOf("one" to en, "three" to ta), renderer.calls)
        val enc = encoders.single()
        assertEquals(24_000, enc.rate)
        assertEquals(listOf(3, 24_000 * AudioExport.PARAGRAPH_PAUSE_MS / 1000, 5), enc.writes.map { it.size })
        assertTrue(enc.writes[1].all { it.toInt() == 0 })
        assertTrue(enc.finished)
        assertFalse(enc.aborted)
        assertEquals("m4a", target.written)
        assertFalse(target.discarded)
        assertFalse(work.exists())
        assertEquals(1, renderer.closed)
    }

    @Test
    fun aSecondVoiceAtAnotherRateIsResampledToTheFirst() {
        val renderer = FakeRenderer(mapOf("abcd" to 24_000, "xyz" to 12_000))
        exporter(renderer).start(listOf(AudioExport.Piece("abcd", en), AudioExport.Piece("xyz", ta)), 1f, FakeTarget())
        assertEquals(listOf(4, 8_400, 6), encoders.single().writes.map { it.size })
    }

    @Test
    fun oneEngineFailureIsRetriedWithAFreshConnection() {
        val renderer = FakeRenderer(mapOf("one" to 22_050), failures = 1)
        val export = exporter(renderer)
        export.start(listOf(AudioExport.Piece("one", en)), 1f, FakeTarget())
        assertTrue(export.state.value is AudioExport.State.Finished)
        assertEquals(2, renderer.calls.size)
        assertEquals(2, renderer.closed) // the retry's reconnect, then the end
    }

    @Test
    fun twoEngineFailuresStopTheExportAndRemoveTheFile() {
        val inner = FakeRenderer(mapOf("one" to 22_050))
        // The first paragraph is fine; the second fails, and fails again on the retry.
        val renderer = object : AudioExport.Renderer by inner {
            var secondTries = 0
            override suspend fun render(text: String, locale: Locale, rate: Float, out: File): Boolean {
                if (text == "two") { secondTries++; return false }
                return inner.render(text, locale, rate, out)
            }
        }
        val target = FakeTarget()
        val export = AudioExport(renderer, { r, f -> FakeEncoder(r, f).also { encoders += it } }, work, CoroutineScope(Dispatchers.Unconfined), Dispatchers.Unconfined)
        export.start(listOf(AudioExport.Piece("one", en), AudioExport.Piece("two", en)), 1f, target)
        assertEquals(AudioExport.State.Failed(AudioExport.Failure.ENGINE), export.state.value)
        assertEquals(2, renderer.secondTries)
        assertTrue(encoders.single().aborted)
        assertFalse(encoders.single().finished)
        assertTrue(target.discarded)
        assertFalse(work.exists())
    }

    @Test
    fun noVoiceAtAllIsReported() {
        val target = FakeTarget()
        val export = exporter(FakeRenderer(emptyMap()))
        export.start(listOf(AudioExport.Piece("one", null)), 1f, target)
        assertEquals(AudioExport.State.Failed(AudioExport.Failure.NO_VOICE), export.state.value)
        assertTrue(target.discarded)
        assertTrue(encoders.isEmpty())
    }

    @Test
    fun aTargetThatCantBeWrittenIsReported() {
        val target = FakeTarget(failWrite = true)
        val export = exporter(FakeRenderer(mapOf("one" to 24_000)))
        export.start(listOf(AudioExport.Piece("one", en)), 1f, target)
        assertEquals(AudioExport.State.Failed(AudioExport.Failure.TARGET), export.state.value)
        assertTrue(target.discarded)
    }

    @Test
    fun cancelStopsTheEngineAndRemovesTheFile() {
        val renderer = FakeRenderer(mapOf("one" to 24_000)).apply { hang = CompletableDeferred() }
        val target = FakeTarget()
        val export = exporter(renderer)
        export.start(listOf(AudioExport.Piece("one", en)), 1f, target)
        assertTrue(export.state.value is AudioExport.State.Running)
        assertFalse(export.start(listOf(AudioExport.Piece("one", en)), 1f, FakeTarget())) // one at a time
        export.cancel()
        assertEquals(AudioExport.State.Idle, export.state.value)
        assertEquals(1, renderer.cancelled)
        assertTrue(target.discarded)
        assertFalse(work.exists())
    }

    /** Slice 59: a cloud drive can take a while to copy to; Cancel then must not leave the file behind. */
    @Test
    fun cancelDuringTheFinalCopyRemovesTheFile() {
        val copying = java.util.concurrent.CountDownLatch(1)
        val finishCopy = java.util.concurrent.CountDownLatch(1)
        val target = FakeTarget(onWrite = { copying.countDown(); finishCopy.await() })
        val export = AudioExport(FakeRenderer(mapOf("one" to 24_000)), { rate, file -> FakeEncoder(rate, file) }, work,
            CoroutineScope(Dispatchers.Default), Dispatchers.Default)
        export.start(listOf(AudioExport.Piece("one", en)), 1f, target)
        assertTrue(copying.await(5, java.util.concurrent.TimeUnit.SECONDS))
        export.cancel()
        finishCopy.countDown()
        val until = System.nanoTime() + 5_000_000_000
        while (!target.discarded && System.nanoTime() < until) Thread.sleep(10)
        assertEquals(AudioExport.State.Idle, export.state.value)
        assertTrue(target.discarded)
    }

    /** Slice 59: the cancelled export's clean-up deletes the work folder the next one would be using. */
    @Test
    fun aNewExportWaitsForACancelledOneToCleanUp() {
        val copying = java.util.concurrent.CountDownLatch(1)
        val finishCopy = java.util.concurrent.CountDownLatch(1)
        val renderer = FakeRenderer(mapOf("one" to 24_000, "two" to 24_000))
        val export = AudioExport(renderer, { rate, file -> FakeEncoder(rate, file) }, work, CoroutineScope(Dispatchers.Default), Dispatchers.Default)
        export.start(listOf(AudioExport.Piece("one", en)), 1f, FakeTarget(onWrite = { copying.countDown(); finishCopy.await() }))
        assertTrue(copying.await(5, java.util.concurrent.TimeUnit.SECONDS))
        export.cancel()
        val second = FakeTarget()
        assertTrue(export.start(listOf(AudioExport.Piece("two", en)), 1f, second))
        Thread.sleep(100)
        assertEquals("the second hasn't started", listOf("one"), renderer.calls.map { it.first })
        finishCopy.countDown()
        val until = System.nanoTime() + 5_000_000_000
        while (export.state.value !is AudioExport.State.Finished && System.nanoTime() < until) Thread.sleep(10)
        assertTrue(export.state.value is AudioExport.State.Finished)
        assertEquals("m4a", second.written)
        assertFalse(second.discarded)
    }

    @Test
    fun dismissClearsAResultButNotARunningExport() {
        val export = exporter(FakeRenderer(mapOf("one" to 24_000)))
        export.start(listOf(AudioExport.Piece("one", en)), 1f, FakeTarget())
        export.dismiss()
        assertEquals(AudioExport.State.Idle, export.state.value)
    }

    companion object {
        fun wav(samples: ShortArray, rate: Int): ByteArray {
            val data = samples.size * 2
            val b = ByteBuffer.allocate(44 + data).order(ByteOrder.LITTLE_ENDIAN)
            b.put("RIFF".toByteArray()).putInt(36 + data).put("WAVE".toByteArray())
            b.put("fmt ".toByteArray()).putInt(16).putShort(1).putShort(1).putInt(rate).putInt(rate * 2).putShort(2).putShort(16)
            b.put("data".toByteArray()).putInt(data)
            samples.forEach { b.putShort(it) }
            return b.array()
        }
    }
}
