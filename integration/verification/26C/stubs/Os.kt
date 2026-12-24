package android.os
object Build { object VERSION { const val SDK_INT=33 } }
class Bundle
class Looper { companion object { fun getMainLooper()=Looper() } }
object Clock {
    data class Event(val owner:Handler,val r:Runnable,val due:Long)
    var now=0L
    /** Thread-safe: late answers are posted from an engine's thread. */
    val queue:MutableList<Event> = java.util.concurrent.CopyOnWriteArrayList()
    fun reset(){now=0;queue.clear()}
    fun advance(ms:Long){val end=now+ms; while(true){val e=queue.filter{it.due<=end}.minByOrNull{it.due}?:break;queue.remove(e);now=e.due;e.r.run()};now=end}
}
object SystemClock { fun elapsedRealtime()=Clock.now }
class Handler(looper:Looper) {
    fun post(r:Runnable)=postDelayed(r,0)
    fun postDelayed(r:Runnable,ms:Long):Boolean { Clock.queue.add(Clock.Event(this,r,Clock.now+ms));return true }
    fun removeCallbacks(r:Runnable){Clock.queue.removeAll{it.owner===this && it.r===r}}
    fun removeCallbacksAndMessages(token:Any?){Clock.queue.removeAll{it.owner===this}}
}
