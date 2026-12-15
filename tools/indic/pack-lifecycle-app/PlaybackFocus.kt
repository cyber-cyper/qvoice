/* GPL-3.0-or-later. One-shot speech focus; never resumes automatically. */
package com.riniso.qvoice.integrationcheck

internal interface FocusBackend {
    fun request(onLoss:()->Unit):Boolean
    fun abandon()
}
internal class PlaybackFocus(private val backend:FocusBackend,private val onStop:()->Unit):AutoCloseable {
    enum class Stop { USER, FOCUS_LOSS }
    private val lock=Any()
    private var used=false
    private var granted=false
    private var closed=false
    private var reason:Stop?=null
    fun acquire():Boolean {
        synchronized(lock){check(!used && !closed);used=true;if(reason!=null)return false}
        // Backend can call back during request. Do not hold lock across platform call.
        val ok=backend.request { stop(Stop.FOCUS_LOSS) }
        val release=synchronized(lock){granted=ok && !closed;ok && closed}
        if(release)backend.abandon()
        return synchronized(lock){granted && !closed && reason==null}
    }
    fun stop(why:Stop=Stop.USER) = synchronized(lock) {
        if(!closed && reason==null){reason=why;onStop()}
    }
    fun cancelled()=synchronized(lock){closed || reason!=null}
    fun stopReason()=synchronized(lock){reason}
    override fun close() {
        val release=synchronized(lock){if(closed)return;closed=true;val r=granted;granted=false;r}
        if(release)backend.abandon()
    }
}
