/* GPL-3.0-or-later. Private debug routing only. */
package com.riniso.qvoice.integrationcheck

import com.riniso.qvoice.engine.SpeechModel
import java.util.concurrent.locks.ReentrantLock

internal interface PrivateModelAccess {
    fun <T> english(block: (SpeechModel) -> T): T
    fun newTamil(): SpeechModel
    fun releaseEnglish(): Boolean
}

/** Serializes only callers through this private coordinator. Do not retain a model
 * or reenter the coordinator from its callback. Waiting acquisition is interruptible;
 * running native calls remain cooperative, not forcibly interrupted. */
internal class PrivateInferenceCoordinator(private val access: PrivateModelAccess) {
    private val lock = ReentrantLock(true)
    private var closed = false
    private var english = 0
    private var tamil = 0
    private var failures = 0
    private var releases = 0
    data class Stats(val english: Int, val tamil: Int, val failures: Int, val releases: Int, val closed: Boolean)

    private fun <T> exclusive(block: () -> T): T {
        check(!lock.isHeldByCurrentThread) { "Reentrant inference request" }
        lock.lockInterruptibly()
        try { return block() } finally { lock.unlock() }
    }
    fun <T> withModel(language: String, block: (SpeechModel) -> T): T {
        require(language == "en" || language == "ta") { "Unsupported private route" }
        return exclusive {
            check(!closed) { "Coordinator closed" }
            try {
                if (language == "en") {
                    english++
                    access.english(block)
                } else {
                    tamil++
                    check(access.releaseEnglish()) { "English engine busy outside coordinator" }
                    releases++
                    val model = access.newTamil()
                    try { block(model) } finally { model.release() }
                }
            } catch (t: Throwable) { failures++; throw t }
        }
    }
    fun releaseIdle(): Boolean {
        if (lock.isHeldByCurrentThread || !lock.tryLock()) return false
        try { return !closed && access.releaseEnglish() } finally { lock.unlock() }
    }
    fun close(): Stats = exclusive {
        if (!closed) {
            check(access.releaseEnglish()) { "English engine busy at close" }
            closed = true
        }
        Stats(english, tamil, failures, releases, closed)
    }
}
