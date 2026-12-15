package com.riniso.qvoice.engine

/**
 * Request-local mono PCM output and optional Android text-range markers.
 * Call on the consumer thread, with samples AFTER any tempo/pitch processing.
 * Mark before handing audio to Android so playback cannot overtake the marker.
 * Frame counts come only from PCM accepted by the downstream callback.
 */
internal class RangedPcmOutput(
    maxBufferBytes: Int,
    private val textLength: Int,
    private val isStopped: () -> Boolean,
    private val mark: (frame: Int, start: Int, end: Int) -> Unit,
    private val markerFailure: (RuntimeException) -> Unit,
    sink: (ByteArray, Int, Int) -> Boolean,
) {
    private val streamer = PcmStreamer(maxBufferBytes) { buffer, offset, length ->
        !isStopped() && sink(buffer, offset, length)
    }
    private var lastEnd = 0
    private var markersEnabled = true
    private var terminal = false

    /** PCM16 mono: exactly two bytes per frame. Keep a Long until the Android API boundary. */
    val framesWritten: Long get() = streamer.bytesWritten / 2L

    fun write(samples: FloatArray, range: TextChunker.SourceRange?): Boolean {
        if (terminal || isStopped()) {
            terminal = true
            return false
        }
        if (samples.isEmpty()) return true
        // Repeated native buffers share the same source span. Invalid, overlapping,
        // out-of-order and unrepresentable markers are omitted, not fabricated.
        if (markersEnabled && range != null && range.start >= lastEnd &&
            range.endExclusive <= textLength && framesWritten <= Int.MAX_VALUE.toLong()
        ) {
            try {
                mark(framesWritten.toInt(), range.start, range.endExclusive)
                lastEnd = range.endExclusive
            } catch (e: RuntimeException) {
                // Optional progress metadata must never break otherwise valid audio.
                markersEnabled = false
                runCatching { markerFailure(e) }
            }
        }
        val accepted = streamer.write(samples)
        if (!accepted) terminal = true
        return accepted
    }
}
