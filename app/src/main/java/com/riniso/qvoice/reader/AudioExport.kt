package com.riniso.qvoice.reader

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.isActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.io.File
import java.util.Locale

/**
 * "Save as audio" in the reader (D-067): the reader's text, paragraph by
 * paragraph in each paragraph's language, as one M4A (AAC) file the user
 * saves where they choose.
 *
 * Each paragraph goes through the public TextToSpeech API to QVoice, the
 * same way the reader hears it ([Renderer]), so the user's voices, speed and
 * pronunciation corrections (D-066) are all in the file. The WAVs that come
 * back are joined, with a short pause between paragraphs, by one [Encoder].
 * The finished file is copied to the [Target] (a document the user created
 * with the system's "Save to" screen) only at the end: an encoder needs a
 * seekable file, which a cloud document isn't.
 *
 * App-wide (AppGraph), so a rotation or closing the reader doesn't stop it.
 * Without Android types so the sequencing is unit-tested with fakes.
 */
class AudioExport(
    private val renderer: Renderer,
    /** An encoder for [Int] Hz mono that writes to [File]. */
    private val encoderFactory: (Int, File) -> Encoder,
    /** Temporary files; emptied before and after each export. */
    private val workDir: File,
    private val scope: CoroutineScope,
    private val io: CoroutineDispatcher = Dispatchers.IO,
    /** Milliseconds, for the time-left estimate. */
    private val clock: () -> Long = { System.nanoTime() / 1_000_000 },
    private val log: (String, Throwable?) -> Unit = { _, _ -> },
) {

    /** Speaks [text] into a WAV file. */
    interface Renderer {
        /** @return false if the engine refused or failed (cancellation throws instead). */
        suspend fun render(text: String, locale: Locale, rate: Float, out: File): Boolean

        /** Stops the request in progress (Cancel). */
        fun cancel()

        /** Lets go of the engine after an export; the next [render] connects again. */
        fun close()
    }

    /** Mono 16-bit PCM in, a compressed file out. */
    interface Encoder {
        fun write(samples: ShortArray)

        /** Completes the file. */
        fun finish()

        /** Gives up: releases everything and deletes the file. */
        fun abort()
    }

    /** Where the finished file goes. */
    interface Target {
        /** Copies [file] there; throws if it can't. */
        fun write(file: File)

        /** Removes what was created there (cancel, failure). Best effort. */
        fun discard()

        /** The name the user sees (they may have changed it on the "Save to" screen). */
        val displayName: String

        /** Where it is, for Share (a content URI as text). */
        val location: String
    }

    /** One paragraph and its language; null: no installed voice reads it, so it's left out. */
    class Piece(val text: String, val locale: Locale?)

    enum class Failure {
        /** Not one paragraph has an installed voice for its language. */
        NO_VOICE,

        /** QVoice refused or failed a paragraph twice. */
        ENGINE,

        /** The phone couldn't make the audio file (encoder error, storage full). */
        ENCODER,

        /** The finished file couldn't be written where the user chose. */
        TARGET,
    }

    sealed interface State {
        data object Idle : State

        data class Running(
            /** Paragraphs done, of [paragraphs]. */
            val done: Int,
            val paragraphs: Int,
            /** 0..1, by characters, since paragraphs differ in length. */
            val progress: Float,
            /** Null until there's enough to estimate from. */
            val minutesLeft: Int?,
        ) : State

        data class Finished(val name: String, val location: String, val skipped: Int) : State

        data class Failed(val failure: Failure) : State
    }

    private val _state = MutableStateFlow<State>(State.Idle)
    val state: StateFlow<State> = _state.asStateFlow()

    private var job: Job? = null

    /** Starts an export, unless one is running (false then). Call on the main thread. */
    fun start(pieces: List<Piece>, rate: Float, target: Target): Boolean {
        if (job?.isActive == true) return false
        val spoken = pieces.count { it.locale != null }
        _state.value = State.Running(done = 0, paragraphs = spoken, progress = 0f, minutesLeft = null)
        // A cancelled export may still be cleaning up (deleting the work folder,
        // closing the engine connection), which would hit this one's files.
        val previous = job
        job = scope.launch(io) {
            previous?.join()
            run(pieces, rate, target)
        }
        return true
    }

    /** Stops the export and removes the half-made file. */
    fun cancel() {
        job?.cancel()
        renderer.cancel()
        _state.value = State.Idle
    }

    /** Closes the "saved" or "failed" message. */
    fun dismiss() {
        if (_state.value !is State.Running) _state.value = State.Idle
    }

    private suspend fun run(pieces: List<Piece>, rate: Float, target: Target) {
        val wav = File(workDir, "paragraph.wav")
        val out = File(workDir, "audio.m4a")
        var encoder: Encoder? = null
        var outRate = 0
        var delivered = false
        try {
            workDir.deleteRecursively()
            workDir.mkdirs()
            val todo = pieces.filter { it.locale != null }
            if (todo.isEmpty()) {
                publish(State.Failed(Failure.NO_VOICE))
                return
            }
            val totalChars = todo.sumOf { it.text.length }.coerceAtLeast(1)
            var doneChars = 0
            val started = clock()
            for ((i, piece) in todo.withIndex()) {
                val locale = piece.locale!!
                wav.delete()
                // One retry, with a fresh connection: the engine may have been
                // killed by the system between paragraphs of a long text.
                val rendered = renderer.render(piece.text, locale, rate, wav) || run {
                    renderer.close()
                    wav.delete()
                    renderer.render(piece.text, locale, rate, wav)
                }
                if (!rendered) {
                    publish(State.Failed(Failure.ENGINE))
                    return
                }
                val pcm = Wav.read(wav.readBytes())
                if (pcm == null) {
                    publish(State.Failed(Failure.ENGINE))
                    return
                }
                val current = encoder ?: encoderFactory(pcm.sampleRate, out).also {
                    encoder = it
                    outRate = pcm.sampleRate
                }
                if (i > 0) current.write(ShortArray(outRate * PARAGRAPH_PAUSE_MS / 1000))
                current.write(resample(pcm.samples, pcm.sampleRate, outRate))
                doneChars += piece.text.length
                publish(
                    State.Running(
                        done = i + 1,
                        paragraphs = todo.size,
                        progress = doneChars.toFloat() / totalChars,
                        minutesLeft = minutesLeft(clock() - started, doneChars, totalChars),
                    ),
                )
            }
            try {
                encoder!!.finish()
                encoder = null
            } catch (e: Exception) {
                log("Audio file not completed", e)
                publish(State.Failed(Failure.ENCODER))
                return
            }
            try {
                target.write(out)
            } catch (e: Exception) {
                log("Audio file not written to the chosen place", e)
                publish(State.Failed(Failure.TARGET))
                return
            }
            // Published first: Cancel during the copy throws here, and the file is then removed.
            publish(State.Finished(target.displayName, target.location, skipped = pieces.size - todo.size))
            delivered = true
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // Encoder errors during writing (a codec failure, the cache full).
            log("Save as audio failed", e)
            if (currentCoroutineContext().isActive) _state.value = State.Failed(Failure.ENCODER)
        } finally {
            encoder?.let { runCatching { it.abort() } }
            runCatching { renderer.close() }
            workDir.deleteRecursively()
            if (!delivered) runCatching { target.discard() }
        }
    }

    /**
     * Sets the state unless Cancel came first: [cancel] already showed Idle,
     * and a late "Running" from this coroutine mustn't bring the dialog back.
     */
    private suspend fun publish(s: State) {
        currentCoroutineContext().ensureActive()
        _state.value = s
    }

    companion object {
        /**
         * Between paragraphs. The reader speaks paragraphs back to back and
         * the screen shows where one ends; a file has only the sound, so a
         * short pause marks the break (about a breath; longer reads as a gap).
         */
        const val PARAGRAPH_PAUSE_MS = 350

        /** Characters of a file name taken from the text (most file managers show about this much). */
        const val NAME_CHARS = 40

        /**
         * The name offered on the "Save to" screen: the text's first words,
         * so files from several texts are told apart. Without the characters
         * Windows and Android file systems refuse, ending in ".m4a" (which
         * the system keeps for audio/mp4).
         */
        fun suggestedName(text: String, fallback: String = "QVoice audio"): String {
            val words = text.replace(Regex("[\\\\/:*?\"<>|\\p{Cntrl}]"), " ")
                .trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
            val name = StringBuilder()
            for (w in words) {
                val next = if (name.isEmpty()) w else "$name $w"
                if (next.length > NAME_CHARS) {
                    if (name.isEmpty()) name.append(w.take(NAME_CHARS))
                    break
                }
                name.setLength(0)
                name.append(next)
            }
            val clean = name.toString().trim('.', ' ')
            return (clean.ifEmpty { fallback }) + ".m4a"
        }

        /**
         * Whole minutes left, rounded up, from the pace so far; null until a
         * few seconds have passed (the first paragraph includes connecting to
         * the engine and loading the voice, so an earlier guess is far off).
         */
        fun minutesLeft(elapsedMs: Long, doneChars: Int, totalChars: Int): Int? {
            if (elapsedMs < 3_000 || doneChars <= 0) return null
            val leftMs = elapsedMs.toDouble() * (totalChars - doneChars) / doneChars
            return kotlin.math.ceil(leftMs / 60_000).toInt()
        }

        /**
         * [samples] at [to] Hz. Only when one text uses voices with different
         * rates (a Tamil paragraph in an English text, say); linear
         * interpolation is enough for speech going to a 64 kbit/s AAC file.
         */
        fun resample(samples: ShortArray, from: Int, to: Int): ShortArray {
            if (from == to || samples.isEmpty()) return samples
            val n = maxOf(1, (samples.size.toLong() * to / from).toInt())
            val step = from.toDouble() / to
            return ShortArray(n) { i ->
                val x = i * step
                val j = x.toInt().coerceAtMost(samples.lastIndex)
                val k = minOf(j + 1, samples.lastIndex)
                val f = x - j
                (samples[j] + (samples[k] - samples[j]) * f).toInt().toShort()
            }
        }
    }
}
