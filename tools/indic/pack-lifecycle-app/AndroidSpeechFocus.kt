/* GPL-3.0-or-later. Private API 26+ AudioManager adapter. */
package com.riniso.qvoice.integrationcheck

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.os.Handler
import android.os.Looper

internal class AndroidSpeechFocus(context:Context):FocusBackend {
    private val manager=checkNotNull(context.getSystemService(AudioManager::class.java))
    private var request:AudioFocusRequest?=null
    override fun request(onLoss:()->Unit):Boolean {
        check(request==null)
        val r=AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT)
            .setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_SPEECH).build())
            .setAcceptsDelayedFocusGain(false).setWillPauseWhenDucked(true)
            .setOnAudioFocusChangeListener({change->
                // A speech reader stops, not ducks or auto-resumes.
                if(change==AudioManager.AUDIOFOCUS_LOSS || change==AudioManager.AUDIOFOCUS_LOSS_TRANSIENT || change==AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK)onLoss()
            },Handler(Looper.getMainLooper())).build()
        request=r
        return try {
            val granted=manager.requestAudioFocus(r)==AudioManager.AUDIOFOCUS_REQUEST_GRANTED
            if(!granted)request=null
            granted
        }catch(t:Throwable){request=null;try{manager.abandonAudioFocusRequest(r)}catch(cleanup:Throwable){t.addSuppressed(cleanup)};throw t}
    }
    override fun abandon() {
        val r=checkNotNull(request);request=null
        check(manager.abandonAudioFocusRequest(r)==AudioManager.AUDIOFOCUS_REQUEST_GRANTED){"Audio focus abandonment failed"}
    }
}
