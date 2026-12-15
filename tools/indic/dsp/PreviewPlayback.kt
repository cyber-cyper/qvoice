/* GPL-3.0-or-later. Main-thread playback ownership; no Android dependency. */
package com.riniso.qvoice.research.indic

/** A bounded immutable-by-contract WAV view. Caller transfers a generated buffer and must not mutate it. */
class PreviewBytes(private val bytes: ByteArray) {
    init { require(bytes.size in 44..1_440_044) { "Invalid preview size" } }
    val size: Long get() = bytes.size.toLong()
    fun readAt(position: Long, target: ByteArray, offset: Int, length: Int): Int {
        require(position >= 0 && offset >= 0 && length >= 0 && offset <= target.size && length <= target.size-offset)
        if (length == 0) return 0
        if (position >= size) return -1
        val count = minOf(length.toLong(), size-position).toInt()
        bytes.copyInto(target, offset, position.toInt(), position.toInt()+count)
        return count
    }
}

interface PreviewBackend {
    fun prepare(onReady: () -> Unit, onComplete: () -> Unit, onError: () -> Unit, onFocusLost: () -> Unit)
    fun start(): Boolean
    fun release()
}

/** All methods and callbacks must be delivered on the owning UI thread. */
class PreviewPlayback(private val report: (String) -> Unit) {
    private var current: PreviewBackend? = null
    private var generation = 0L
    private var ready = false
    val active get() = current != null
    fun play(create: () -> PreviewBackend) {
        stop()
        val token = ++generation
        val player = try { create() } catch (_: Exception) { report("Playback unavailable"); return }
        current = player
        ready = false
        fun live() = generation == token && current === player
        fun finish(message: String) { if (live()) { stop(); report(message) } }
        try {
            report("Preparing playback…")
            player.prepare(onReady = {
                if (live() && !ready) {
                    ready = true
                    try {
                        if (player.start()) { if (live()) report("Playing Tamil audio…") }
                        else finish("Playback could not obtain audio focus")
                    } catch (_: Exception) { finish("Playback failed") }
                }
            }, onComplete = { finish("Playback completed") }, onError = { finish("Playback failed") },
                onFocusLost = { finish("Playback stopped: audio focus lost") })
        } catch (_: Exception) { finish("Playback failed") }
    }
    fun stop() {
        ++generation
        val player = current
        current = null; ready = false
        try { player?.release() } catch (_: Exception) { /* already invalidated */ }
    }
}
