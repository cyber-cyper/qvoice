package com.riniso.qvoice.reader

import java.nio.ByteBuffer
import java.nio.ByteOrder

/**
 * Reads what TextToSpeech.synthesizeToFile writes: a RIFF/WAVE file of
 * 16-bit PCM. Used by "Save as audio" (AudioExport) and the debug listening
 * test. Pure Kotlin, so it is unit-tested on the JVM.
 */
object Wav {

    class Pcm(val sampleRate: Int, val samples: ShortArray)

    /** Mono, or the first channel of 16-bit PCM; null for anything else. */
    fun read(bytes: ByteArray): Pcm? {
        if (bytes.size < 12) return null
        val b = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)
        if (String(bytes, 0, 4, Charsets.US_ASCII) != "RIFF" || String(bytes, 8, 4, Charsets.US_ASCII) != "WAVE") return null
        var pos = 12
        var rate = 0
        var channels = 0
        var bits = 0
        while (pos + 8 <= bytes.size) {
            val id = String(bytes, pos, 4, Charsets.US_ASCII)
            val declared = b.getInt(pos + 4)
            val body = pos + 8
            // Some writers leave the data size at 0 or too big when streaming: read to the end then.
            val size = if (declared <= 0 || body + declared > bytes.size) bytes.size - body else declared
            when (id) {
                "fmt " -> {
                    if (size < 16 || b.getShort(body).toInt() != 1) return null
                    channels = b.getShort(body + 2).toInt()
                    rate = b.getInt(body + 4)
                    bits = b.getShort(body + 14).toInt()
                }
                "data" -> {
                    if (rate <= 0 || channels <= 0 || bits != 16) return null
                    val frames = size / (2 * channels)
                    return Pcm(rate, ShortArray(frames) { b.getShort(body + it * 2 * channels) })
                }
            }
            pos = body + size + (size and 1)
        }
        return null
    }
}
