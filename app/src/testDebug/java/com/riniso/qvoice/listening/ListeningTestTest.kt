package com.riniso.qvoice.listening

import com.riniso.qvoice.listening.ListeningTest.Answer
import com.riniso.qvoice.listening.ListeningTest.Choice
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.sqrt

/** The listening test's logic (debug builds only, D-065). */
class ListeningTestTest {

    @Test
    fun theOrderIsTheSameForOneSeedAndMixedAcrossSentences() {
        val a = ListeningTest.qvoiceIsA(42, 200)
        assertEquals(a.toList(), ListeningTest.qvoiceIsA(42, 200).toList())
        // Not all on one side: QVoice is A for some sentences and B for others.
        assertTrue(a.count { it } in 60..140)
    }

    @Test
    fun answersAreCountedForTheEngineBehindTheLetter() {
        val qvoiceIsA = booleanArrayOf(true, false, true, false, true)
        val answers = listOf(
            Answer(Choice.A),                     // QVoice
            Answer(Choice.A, bWrong = true),      // other preferred; QVoice (B) mispronounced
            Answer(Choice.SAME, aWrong = true),   // same; QVoice (A) mispronounced
            Answer(Choice.B),                     // QVoice
            Answer(),                             // not answered
        )
        assertEquals(ListeningTest.Summary(qvoice = 2, other = 1, same = 1, unanswered = 1, qvoiceWrong = 2, otherWrong = 0),
            ListeningTest.summary(answers, qvoiceIsA))
    }

    @Test
    fun theReportSaysWhatAAndBWere() {
        val report = ListeningTest.report("Ravi", "Speech Services by Google", "ta-in-x-tad-local", "indic-tiny-ta#female",
            listOf("ஒன்று", "இரண்டு"), listOf(Answer(Choice.B), Answer(Choice.A, aWrong = true)), booleanArrayOf(false, true))
        assertTrue(report, report.contains("Listener: Ravi"))
        assertTrue(report, report.contains("Preferred QVoice: 2 · preferred the other: 0"))
        assertTrue(report, report.contains("1. [A=other] better: QVoice"))
        assertTrue(report, report.contains("2. [A=QVoice] better: QVoice · mispronounced: QVoice"))
    }

    private fun wav(samples: ShortArray, rate: Int = 24000, extraChunk: Boolean = false): ByteArray {
        val out = ByteArrayOutputStream()
        fun le(n: Int, bytes: Int) = ByteBuffer.allocate(4).order(ByteOrder.LITTLE_ENDIAN).putInt(n).array().copyOf(bytes)
        val data = ByteBuffer.allocate(samples.size * 2).order(ByteOrder.LITTLE_ENDIAN).apply { samples.forEach { putShort(it) } }.array()
        out.write("RIFF".toByteArray()); out.write(le(36 + data.size, 4)); out.write("WAVE".toByteArray())
        out.write("fmt ".toByteArray()); out.write(le(16, 4)); out.write(le(1, 2)); out.write(le(1, 2))
        out.write(le(rate, 4)); out.write(le(rate * 2, 4)); out.write(le(2, 2)); out.write(le(16, 2))
        if (extraChunk) { out.write("LIST".toByteArray()); out.write(le(3, 4)); out.write(byteArrayOf(1, 2, 3, 0)) }
        out.write("data".toByteArray()); out.write(le(data.size, 4)); out.write(data)
        return out.toByteArray()
    }

    @Test
    fun wavFilesAreReadIncludingExtraChunksAndOddSizes() {
        val samples = shortArrayOf(0, 1000, -1000, 32767, -32768)
        val pcm = ListeningTest.readWav(wav(samples, 22050, extraChunk = true))!!
        assertEquals(22050, pcm.sampleRate)
        assertEquals(samples.toList(), pcm.samples.toList())
        assertNull(ListeningTest.readWav("not a wav file".toByteArray()))
    }

    @Test
    fun loudnessIsMatchedWithoutClipping() {
        val quiet = ShortArray(24000) { if (it % 2 == 0) 1000 else -1000 }
        val gain = ListeningTest.gainFor(quiet, targetRms = 0.08)
        val rms = sqrt(quiet.sumOf { (it * gain).toDouble().let { v -> v * v } } / quiet.size) / 32768.0
        assertEquals(0.08, rms, 1e-3)
        // A loud peak limits the gain so nothing clips.
        val peaky = ShortArray(24000) { if (it == 0) 30000 else 10 }
        assertTrue(ListeningTest.gainFor(peaky) * 30000 <= 0.98 * 32768 + 1)
        assertEquals(1f, ListeningTest.gainFor(ShortArray(100)))
    }

    @Test
    fun theDefaultSentencesAreTwentyAndTamil() {
        assertEquals(20, ListeningTest.DEFAULT_SENTENCES.size)
        assertTrue(ListeningTest.DEFAULT_SENTENCES.all { s -> s.any { it in '஀'..'௿' } })
    }
}
