/* GPL-3.0-or-later. Explicit foreground-only in-memory WAV playback. */
package com.riniso.qvoice.indicprobe

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaDataSource
import android.media.MediaPlayer
import android.os.Handler
import android.os.Looper
import com.riniso.qvoice.research.indic.PreviewBackend
import com.riniso.qvoice.research.indic.PreviewBytes

internal class AndroidPreviewBackend(context: Context, bytes: ByteArray) : PreviewBackend {
    private val audio = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private val attributes = AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA)
        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH).build()
    private val view = PreviewBytes(bytes)
    private val source = object : MediaDataSource() {
        override fun getSize(): Long = view.size
        override fun readAt(position: Long, buffer: ByteArray, offset: Int, size: Int): Int = view.readAt(position,buffer,offset,size)
        override fun close() { /* no file or stream */ }
    }
    private val player = MediaPlayer()
    private var request: AudioFocusRequest? = null
    private var focused = false
    private var released = false
    override fun prepare(onReady: () -> Unit, onComplete: () -> Unit, onError: () -> Unit, onFocusLost: () -> Unit) {
        request = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT)
            .setAudioAttributes(attributes).setAcceptsDelayedFocusGain(false).setWillPauseWhenDucked(true)
            .setOnAudioFocusChangeListener({ change -> if (change < 0 && !released) onFocusLost() }, Handler(Looper.getMainLooper())).build()
        player.setAudioAttributes(attributes)
        player.setOnPreparedListener { if (!released) onReady() }
        player.setOnCompletionListener { if (!released) onComplete() }
        player.setOnErrorListener { _, _, _ -> if (!released) onError(); true }
        player.setDataSource(source)
        player.prepareAsync()
    }
    override fun start(): Boolean {
        if (released) return false
        val focus = request ?: return false
        focused = audio.requestAudioFocus(focus) == AudioManager.AUDIOFOCUS_REQUEST_GRANTED
        if (!focused) return false
        player.start()
        return true
    }
    override fun release() {
        if (released) return
        released = true
        try { player.release() } finally {
            try { source.close() } finally { if (focused) request?.let { audio.abandonAudioFocusRequest(it) }; focused=false; request=null }
        }
    }
}
