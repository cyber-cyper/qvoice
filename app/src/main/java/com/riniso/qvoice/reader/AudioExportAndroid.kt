package com.riniso.qvoice.reader

import android.content.ContentResolver
import android.content.Context
import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaFormat
import android.media.MediaMuxer
import android.net.Uri
import android.os.Bundle
import android.provider.DocumentsContract
import android.provider.OpenableColumns
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import com.riniso.qvoice.service.QVoiceTtsService
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.io.File
import java.io.IOException
import java.nio.ByteOrder
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicInteger

/**
 * [AudioExport.Renderer] on QVoice through the public TextToSpeech API, bound
 * by package name like the reader's own speaker (TtsSpeaker): the same voice
 * per language, speed and pronunciation corrections as reading aloud. One
 * paragraph per request, so TalkBack gets a turn between paragraphs (the TTS
 * service handles one request at a time for every app).
 */
class TtsFileRenderer(context: Context) : AudioExport.Renderer {

    private val appContext = context.applicationContext
    private val pending = ConcurrentHashMap<String, CompletableDeferred<Boolean>>()
    private val counter = AtomicInteger()

    @Volatile
    private var tts: TextToSpeech? = null
    private var language: Locale? = null

    override suspend fun render(text: String, locale: Locale, rate: Float, out: File): Boolean {
        val engine = connect() ?: return false
        if (locale != language) {
            engine.setLanguage(locale)
            language = locale
        }
        engine.setSpeechRate(rate)
        val id = "export-${counter.incrementAndGet()}"
        val done = CompletableDeferred<Boolean>()
        pending[id] = done
        try {
            // No fast-start cut: nobody is waiting for the first sound of a file,
            // and the cut would put a seam near each paragraph's start.
            val params = Bundle().apply { putBoolean(QVoiceTtsService.PARAM_QUEUED_AHEAD, true) }
            if (engine.synthesizeToFile(text, params, out, id) != TextToSpeech.SUCCESS) return false
            // Only against an engine that hangs, so generous: Kokoro on a Galaxy
            // M31 needs 4 s per second of speech, about 260 ms a character at
            // normal speed and more when slowed down.
            val perChar = 600 / rate.coerceIn(0.25f, 1f)
            val ok = withTimeoutOrNull(60_000L + (text.length * perChar).toLong()) { done.await() } ?: false
            if (!ok) engine.stop()
            return ok && out.length() > WAV_HEADER
        } finally {
            pending.remove(id)
        }
    }

    override fun cancel() {
        runCatching { tts?.stop() }
    }

    override fun close() {
        val engine = tts ?: return
        tts = null
        language = null
        runCatching { engine.stop() }
        runCatching { engine.shutdown() }
        pending.values.forEach { it.complete(false) }
    }

    private suspend fun connect(): TextToSpeech? {
        tts?.let { return it }
        val ready = CompletableDeferred<Boolean>()
        // Created on the main thread, as the reader's speaker is: the
        // init callback comes from the service connection there.
        val engine = withContext(Dispatchers.Main) {
            TextToSpeech(appContext, { status -> ready.complete(status == TextToSpeech.SUCCESS) }, appContext.packageName)
        }
        if (withTimeoutOrNull(10_000) { ready.await() } != true) {
            runCatching { engine.shutdown() }
            return null
        }
        engine.setOnUtteranceProgressListener(
            object : UtteranceProgressListener() {
                override fun onStart(utteranceId: String?) {}

                override fun onDone(utteranceId: String?) {
                    pending[utteranceId]?.complete(true)
                }

                @Deprecated("Deprecated in Java")
                override fun onError(utteranceId: String?) {
                    pending[utteranceId]?.complete(false)
                }

                override fun onError(utteranceId: String?, errorCode: Int) {
                    pending[utteranceId]?.complete(false)
                }

                override fun onStop(utteranceId: String?, interrupted: Boolean) {
                    pending[utteranceId]?.complete(false)
                }
            },
        )
        tts = engine
        return engine
    }

    private companion object {
        const val WAV_HEADER = 44L
    }
}

/**
 * [AudioExport.Encoder]: AAC-LC in an MPEG-4 file (.m4a), with Android's own
 * MediaCodec and MediaMuxer, so no encoder library ships with the app. M4A
 * rather than MP3 because Android has no MP3 encoder; rather than WAV because
 * WAV is about 12 times larger (an hour of speech: ~170 MB against ~29 MB),
 * too big to send in a chat app. Every Android phone, iPhone and computer
 * plays M4A, and the chat apps accept it.
 */
class AacFileEncoder(private val sampleRate: Int, private val out: File) : AudioExport.Encoder {

    private val codec: MediaCodec = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_AUDIO_AAC)
    private val muxer = MediaMuxer(out.path, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
    private val info = MediaCodec.BufferInfo()
    private var track = -1
    private var muxing = false
    private var released = false

    /** Samples queued so far: the next buffer's presentation time. */
    private var frames = 0L

    init {
        try {
            val format = MediaFormat.createAudioFormat(MediaFormat.MIMETYPE_AUDIO_AAC, sampleRate, 1).apply {
                setInteger(MediaFormat.KEY_AAC_PROFILE, MediaCodecInfo.CodecProfileLevel.AACObjectLC)
                setInteger(MediaFormat.KEY_BIT_RATE, BIT_RATE)
                setInteger(MediaFormat.KEY_MAX_INPUT_SIZE, INPUT_BYTES)
            }
            codec.configure(format, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
            codec.start()
        } catch (e: Exception) {
            abort()
            throw e
        }
    }

    override fun write(samples: ShortArray) {
        var pos = 0
        while (pos < samples.size) {
            val index = codec.dequeueInputBuffer(TIMEOUT_US)
            if (index < 0) {
                drain(untilEnd = false)
                continue
            }
            val buffer = checkNotNull(codec.getInputBuffer(index))
            buffer.clear()
            val count = minOf(samples.size - pos, buffer.remaining() / 2)
            // MediaCodec takes PCM in the platform's byte order.
            buffer.order(ByteOrder.nativeOrder()).asShortBuffer().put(samples, pos, count)
            codec.queueInputBuffer(index, 0, count * 2, timeUs(), 0)
            frames += count
            pos += count
            drain(untilEnd = false)
        }
    }

    override fun finish() {
        while (true) {
            val index = codec.dequeueInputBuffer(TIMEOUT_US)
            if (index >= 0) {
                codec.queueInputBuffer(index, 0, 0, timeUs(), MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                break
            }
            drain(untilEnd = false)
        }
        drain(untilEnd = true)
        if (!muxing) throw IOException("encoder produced no audio")
        muxer.stop()
        muxing = false
        release()
    }

    override fun abort() {
        release()
        out.delete()
    }

    private fun timeUs() = frames * 1_000_000L / sampleRate

    /** Moves encoded frames to the file; with [untilEnd], waits for the last one. */
    private fun drain(untilEnd: Boolean) {
        var idle = 0
        while (true) {
            val index = codec.dequeueOutputBuffer(info, if (untilEnd) TIMEOUT_US else 0)
            when {
                index == MediaCodec.INFO_TRY_AGAIN_LATER -> {
                    if (!untilEnd) return
                    // A codec that never ends the stream mustn't hang the export forever.
                    if (++idle > MAX_IDLE_POLLS) throw IOException("encoder did not finish")
                }
                index == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                    // Carries the codec config (csd-0) the muxer writes into the file.
                    track = muxer.addTrack(codec.outputFormat)
                    muxer.start()
                    muxing = true
                }
                index >= 0 -> {
                    val buffer = checkNotNull(codec.getOutputBuffer(index))
                    // The config also arrives as a buffer; it's in the format already.
                    if (info.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG != 0) info.size = 0
                    if (info.size > 0 && muxing) {
                        buffer.position(info.offset)
                        buffer.limit(info.offset + info.size)
                        muxer.writeSampleData(track, buffer, info)
                    }
                    codec.releaseOutputBuffer(index, false)
                    if (info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0) return
                    idle = 0
                }
            }
        }
    }

    private fun release() {
        if (released) return
        released = true
        runCatching { codec.stop() }
        runCatching { codec.release() }
        if (muxing) runCatching { muxer.stop() }
        runCatching { muxer.release() }
    }

    private companion object {
        /** Clear for speech at 22–24 kHz mono; ~29 MB an hour. */
        const val BIT_RATE = 64_000
        const val INPUT_BYTES = 16 * 1024
        const val TIMEOUT_US = 10_000L
        /** 10 ms each: 20 s without output at the end means the codec is stuck. */
        const val MAX_IDLE_POLLS = 2_000
    }
}

/**
 * [AudioExport.Target]: a document the user created on the system's "Save
 * to" screen (ACTION_CREATE_DOCUMENT), so no storage permission is needed
 * and the user picks the folder, a memory card or a cloud drive.
 */
class DocumentTarget(private val resolver: ContentResolver, private val uri: Uri) : AudioExport.Target {

    override fun write(file: File) {
        // "wt" truncates; a few providers refuse the mode, and the document
        // is new and empty anyway, so plain "w" is the fallback.
        val stream = runCatching { resolver.openOutputStream(uri, "wt") }.getOrNull()
            ?: resolver.openOutputStream(uri, "w")
            ?: throw IOException("cannot open $uri")
        stream.use { output -> file.inputStream().use { it.copyTo(output, 64 * 1024) } }
    }

    override fun discard() {
        runCatching { DocumentsContract.deleteDocument(resolver, uri) }
    }

    override val displayName: String
        get() = runCatching {
            resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                if (c.moveToFirst()) c.getString(0) else null
            }
        }.getOrNull() ?: uri.lastPathSegment.orEmpty()

    override val location: String get() = uri.toString()

    companion object {
        /** What ACTION_CREATE_DOCUMENT is asked for; Android keeps the ".m4a" name with it. */
        const val MIME_TYPE = "audio/mp4"
    }
}
