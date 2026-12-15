package com.riniso.qvoice.engine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.sin

class RangedPcmOutputTest {
    private fun range(start: Int, end: Int) = TextChunker.SourceRange(start, end)

    private class Fixture(maxBuffer: Int = 4) {
        val events = mutableListOf<String>()
        var stopped = false
        var reject = false
        var failMarker = false
        var stopAtMarker = false
        var stopAfterAudio = false
        var failures = 0
        val output = RangedPcmOutput(maxBuffer, 40, { stopped }, { frame, start, end ->
            events += "mark:$frame:$start:$end"
            if (stopAtMarker) stopped = true
            if (failMarker) throw IllegalStateException("marker")
        }, { failures++ }, { _, _, length ->
            events += "audio:$length"
            if (stopAfterAudio) stopped = true
            !reject
        })
    }

    @Test fun markerPrecedesAudioAndCountsAcceptedFramesAcrossBuffers() = with(Fixture()) {
        assertTrue(output.write(FloatArray(5), range(0, 6)))
        assertTrue(output.write(FloatArray(3), range(8, 14)))
        assertEquals(listOf("mark:0:0:6", "audio:4", "audio:4", "audio:2", "mark:5:8:14", "audio:4", "audio:2"), events)
        assertEquals(8L, output.framesWritten)
    }
    @Test fun repeatedNativeBuffersDoNotRepeatMarker() = with(Fixture()) {
        output.write(FloatArray(3), range(0, 6))
        output.write(FloatArray(2), range(0, 6))
        output.write(FloatArray(1), range(7, 12))
        assertEquals(listOf("mark:0:0:6", "mark:5:7:12"), events.filter { it.startsWith("mark") })
    }
    @Test fun emptyOutputDoesNotPublishOrConsumeRange() = with(Fixture()) {
        output.write(FloatArray(0), range(0, 6))
        assertTrue(events.isEmpty())
        output.write(FloatArray(2), range(0, 6))
        assertEquals("mark:0:0:6", events.first())
    }
    @Test fun unknownAndInvalidRangesStillCountAudio() = with(Fixture()) {
        output.write(FloatArray(2), null)
        output.write(FloatArray(3), range(39, 41))
        output.write(FloatArray(1), range(0, 6))
        assertEquals(listOf("mark:5:0:6"), events.filter { it.startsWith("mark") })
    }
    @Test fun overlappingOrOlderRangesAreOmitted() = with(Fixture()) {
        output.write(FloatArray(1), range(6, 12))
        output.write(FloatArray(1), range(0, 6))
        output.write(FloatArray(1), range(10, 14))
        output.write(FloatArray(1), range(12, 15))
        assertEquals(listOf("mark:0:6:12", "mark:3:12:15"), events.filter { it.startsWith("mark") })
    }
    @Test fun markerExceptionDisablesProgressButNotAudio() = with(Fixture()) {
        failMarker = true
        assertTrue(output.write(FloatArray(2), range(0, 6)))
        assertTrue(output.write(FloatArray(2), range(7, 12)))
        assertEquals(1, failures)
        assertEquals(4L, output.framesWritten)
        assertEquals(1, events.count { it.startsWith("mark") })
    }
    @Test fun stoppedBeforeWriteHasNoSideEffects() = with(Fixture()) {
        stopped = true
        assertFalse(output.write(FloatArray(2), range(0, 6)))
        assertTrue(events.isEmpty())
    }
    @Test fun stopDuringMarkerPreventsAudioAndFurtherMarkers() = with(Fixture()) {
        stopAtMarker = true
        assertFalse(output.write(FloatArray(2), range(0, 6)))
        stopped = false
        assertFalse(output.write(FloatArray(2), range(7, 12)))
        assertEquals(listOf("mark:0:0:6"), events)
        assertEquals(0L, output.framesWritten)
    }
    @Test fun stopBetweenPcmBuffersCountsOnlyAcceptedAudio() = with(Fixture()) {
        stopAfterAudio = true
        assertFalse(output.write(FloatArray(5), range(0, 6)))
        assertEquals(2L, output.framesWritten)
        assertEquals(listOf("mark:0:0:6", "audio:4"), events)
    }
    @Test fun rejectedAudioTerminatesRequest() = with(Fixture()) {
        reject = true
        assertFalse(output.write(FloatArray(5), range(0, 6)))
        reject = false
        assertFalse(output.write(FloatArray(1), range(7, 12)))
        assertEquals(0L, output.framesWritten)
        assertEquals(listOf("mark:0:0:6", "audio:4"), events)
    }
    @Test fun actualSonicOutputDeterminesNextMarker() {
        for (prosody in listOf(Prosody.of(300, 120), Prosody.of(25, 80), Prosody.of(100, 150))) {
            val stretcher = TempoStretcher(24000, prosody)
            val raw = FloatArray(12000) { sin(it * 0.057).toFloat() * 0.3f }
            val first = stretcher.process(raw)
            val second = stretcher.process(raw)
            assertTrue(first.isNotEmpty() && second.isNotEmpty())
            val f = Fixture(2048)
            f.output.write(first, range(0, 6))
            f.output.write(second, range(7, 12))
            assertEquals(listOf("mark:0:0:6", "mark:${first.size}:7:12"), f.events.filter { it.startsWith("mark") })
            assertEquals(first.size.toLong() + second.size, f.output.framesWritten)
        }
    }
    @Test fun realReadAheadPreservesRangeOrderAtConsumer() = with(Fixture()) {
        val result = ReadAhead(4).runWithRanges(produce = { sink ->
            sink(SpeechAudioChunk(FloatArray(3), range(0, 6)))
            sink(SpeechAudioChunk(FloatArray(2), range(0, 6)))
            sink(SpeechAudioChunk(FloatArray(4), range(7, 12)))
        }, consume = { output.write(it.samples, it.sourceRange) })
        assertFalse(result.cancelled)
        assertEquals(listOf("mark:0:0:6", "mark:5:7:12"), events.filter { it.startsWith("mark") })
    }
}
