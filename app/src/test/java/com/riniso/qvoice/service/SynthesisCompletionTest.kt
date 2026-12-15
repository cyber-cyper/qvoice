package com.riniso.qvoice.service

import android.speech.tts.SynthesisCallback
import android.speech.tts.TextToSpeech as Tts
import com.riniso.qvoice.engine.PcmStreamer
import com.riniso.qvoice.engine.ReadAhead
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SynthesisCompletionTest {
    private class Fake : SynthesisCallback {
        val calls = mutableListOf<String>()
        var started = false
        var finished = false
        var startStatus = Tts.SUCCESS
        var audioStatus = Tts.SUCCESS
        var throwOnError = false
        var throwOnDone = false
        var throwOnFinished = false
        override fun getMaxBufferSize() = 4
        override fun hasStarted() = started
        override fun hasFinished(): Boolean {
            if (throwOnFinished) throw IllegalStateException("query")
            return finished
        }
        override fun start(sampleRateInHz: Int, audioFormat: Int, channelCount: Int): Int {
            calls += "start"
            started = startStatus == Tts.SUCCESS
            return startStatus
        }
        override fun audioAvailable(buffer: ByteArray, offset: Int, length: Int): Int {
            calls += "audio"
            return audioStatus
        }
        override fun done(): Int {
            calls += "done"
            finished = true
            if (throwOnDone) throw IllegalStateException("done")
            return Tts.SUCCESS
        }
        override fun error() = error(Tts.ERROR_SYNTHESIS)
        override fun error(errorCode: Int) {
            calls += "error:$errorCode"
            if (throwOnError) throw IllegalStateException("error")
        }
        override fun rangeStart(markerInFrames: Int, start: Int, end: Int) = Unit
        fun start() = start(24000, 2, 1)
        fun audio() = audioAvailable(ByteArray(2), 0, 2)
    }
    private class Fixture {
        val callback = Fake()
        var stopped = false
        val exceptions = mutableListOf<Throwable>()
        val completion = SynthesisCompletion(callback, { stopped }, { exceptions += it })
        fun expect(vararg calls: String) = assertEquals(calls.toList(), callback.calls)
        fun error(code: Int) = "error:$code"
    }
    @Test fun successFinalizesAfterAudio() = with(Fixture()) {
        completion.run { assertTrue(completion.accept(callback.start())); assertTrue(completion.accept(callback.audio())) }
        expect("start", "audio", "done")
        assertTrue(exceptions.isEmpty())
    }
    @Test fun blankCompletesWithoutAudio() = with(Fixture()) {
        completion.run { completion.accept(callback.start()) }
        expect("start", "done")
    }
    @Test fun unavailableVoiceReportsErrorAndFinalizesBeforeStart() = with(Fixture()) {
        completion.run { completion.fail(Tts.ERROR_NOT_INSTALLED_YET) }
        expect(error(Tts.ERROR_NOT_INSTALLED_YET), "done")
    }
    @Test fun exceptionBeforeStartFinalizes() = with(Fixture()) {
        completion.run { throw IllegalStateException("selection") }
        expect(error(Tts.ERROR_SYNTHESIS), "done")
        assertEquals(1, exceptions.size)
    }
    @Test fun producerExceptionAfterStartFinalizes() = with(Fixture()) {
        completion.run {
            completion.accept(callback.start())
            ReadAhead(8).run(produce = { throw IllegalStateException("model") }, consume = { true })
        }
        expect("start", error(Tts.ERROR_SYNTHESIS), "done")
        assertEquals(1, exceptions.size)
    }
    @Test fun rejectedStartReportsOutputError() = with(Fixture()) {
        callback.startStatus = Tts.ERROR
        completion.run { assertFalse(completion.accept(callback.start())) }
        expect("start", error(Tts.ERROR_OUTPUT), "done")
        assertTrue(exceptions.isEmpty())
    }
    @Test fun rejectedAudioReportsOutputErrorAndKeepsFirstError() = with(Fixture()) {
        callback.audioStatus = Tts.ERROR
        completion.run {
            completion.accept(callback.start())
            assertFalse(completion.accept(callback.audio()))
            throw IllegalStateException("cleanup")
        }
        expect("start", "audio", error(Tts.ERROR_OUTPUT), "done")
        assertEquals("cleanup", exceptions.single().message)
    }
    @Test fun explicitStoppedStatusDoesNotReportError() = with(Fixture()) {
        callback.audioStatus = Tts.STOPPED
        completion.run {
            completion.accept(callback.start())
            assertFalse(completion.accept(callback.audio()))
            throw IllegalStateException("producer after stop")
        }
        expect("start", "audio", "done")
        assertEquals("producer after stop", exceptions.single().message)
    }
    @Test fun stopBeforeWorkSkipsWork() = with(Fixture()) {
        stopped = true
        var ran = false
        completion.run { ran = true }
        assertFalse(ran)
        expect("done")
    }
    @Test fun oldFrameworkErrorAfterClientStopDoesNotReplaceStop() = with(Fixture()) {
        callback.audioStatus = Tts.ERROR
        completion.run {
            completion.accept(callback.start())
            stopped = true
            completion.accept(callback.audio())
        }
        expect("start", "audio", "done")
    }
    @Test fun alreadyFinishedCallbackIsNotFinalizedAgain() = with(Fixture()) {
        callback.finished = true
        completion.run { completion.fail(Tts.ERROR_SYNTHESIS) }
        expect()
    }
    @Test fun errorCallbackExceptionStillAttemptsDone() = with(Fixture()) {
        callback.throwOnError = true
        completion.run { completion.fail(Tts.ERROR_SYNTHESIS) }
        expect(error(Tts.ERROR_SYNTHESIS), "done")
        assertEquals(1, exceptions.size)
    }
    @Test fun doneExceptionDoesNotCauseSecondErrorOrDone() = with(Fixture()) {
        callback.throwOnDone = true
        completion.run { completion.accept(callback.start()) }
        expect("start", "done")
        assertEquals(1, exceptions.size)
    }
    @Test fun finishedQueryExceptionStillAttemptsCompletion() = with(Fixture()) {
        callback.throwOnFinished = true
        completion.run { completion.fail(Tts.ERROR_SYNTHESIS) }
        expect(error(Tts.ERROR_SYNTHESIS), "done")
        assertEquals(1, exceptions.size)
    }
    @Test fun pcmStopBetweenBuffersDoesNotSendRemainingAudio() = with(Fixture()) {
        completion.run {
            completion.accept(callback.start())
            val streamer = PcmStreamer(4) { buffer, offset, length ->
                if (stopped) false else completion.accept(callback.audioAvailable(buffer, offset, length)).also { stopped = true }
            }
            assertFalse(streamer.write(FloatArray(10)))
            assertEquals(4L, streamer.bytesWritten)
        }
        expect("start", "audio", "done")
        assertTrue(exceptions.isEmpty())
    }
}
