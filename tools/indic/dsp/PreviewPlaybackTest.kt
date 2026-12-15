package com.riniso.qvoice.research.indic

object PreviewPlaybackTest {
    class Fake(var allowed: Boolean = true, var failPrepare: Boolean = false, var failStart: Boolean = false): PreviewBackend {
        lateinit var ready: () -> Unit; lateinit var end: () -> Unit; lateinit var error: () -> Unit; lateinit var lost: () -> Unit
        var starts=0; var releases=0
        override fun prepare(onReady: () -> Unit,onComplete: () -> Unit,onError: () -> Unit,onFocusLost: () -> Unit) {
            ready=onReady; end=onComplete; error=onError; lost=onFocusLost
            if(failPrepare) throw IllegalStateException("prepare failed")
        }
        override fun start(): Boolean { starts++; if(failStart) throw IllegalStateException("start failed"); return allowed }
        override fun release() { releases++ }
    }
    @JvmStatic fun main(args: Array<String>) {
        var count=0
        fun test(name: String, block: () -> Unit) { block(); count++; println("PASS $name") }
        val bytes=ByteArray(60) { it.toByte() }; val view=PreviewBytes(bytes)
        test("random-access bytes and offset") { val dst=ByteArray(9); check(view.readAt(10,dst,2,4)==4); check(dst.sliceArray(2..5).contentEquals(bytes.sliceArray(10..13))) }
        test("partial end and EOF") { val dst=ByteArray(8); check(view.readAt(58,dst,0,8)==2); check(view.readAt(60,dst,0,8)==-1); check(view.readAt(Long.MAX_VALUE,dst,0,8)==-1); check(view.readAt(60,dst,0,0)==0) }
        test("invalid read ranges") { for (f in listOf<()->Int>({view.readAt(-1,ByteArray(8),0,1)},{view.readAt(1,ByteArray(8),-1,1)},{view.readAt(1,ByteArray(8),2,Int.MAX_VALUE)})) check(runCatching(f).isFailure) }
        test("size bounds") { check(runCatching{PreviewBytes(ByteArray(43))}.isFailure); check(runCatching{PreviewBytes(ByteArray(1_440_045))}.isFailure) }
        val messages=mutableListOf<String>(); val p=PreviewPlayback { messages.add(it) }
        test("explicit play and single start") { val b=Fake(); p.play{b}; check(p.active && b.starts==0); b.ready(); b.ready(); check(b.starts==1); b.end(); check(!p.active && b.releases==1 && messages.last()=="Playback completed") }
        test("stop during preparation ignores late callbacks") { val b=Fake(); p.play{b}; p.stop(); b.ready(); b.end(); b.error(); b.lost(); check(b.starts==0 && b.releases==1 && !p.active) }
        test("replacement ignores callbacks from old player") { val a=Fake(); val b=Fake(); p.play{a}; p.play{b}; a.ready(); a.end(); a.lost(); check(a.starts==0 && a.releases==1 && p.active); b.ready(); b.end(); check(b.starts==1 && b.releases==1 && !p.active) }
        test("audio focus refusal releases") { val b=Fake(allowed=false); p.play{b}; b.ready(); check(!p.active && b.releases==1 && messages.last().contains("focus")) }
        test("focus loss and error release") { val b=Fake(); p.play{b}; b.ready(); b.lost(); b.error(); check(!p.active && b.releases==1 && messages.last().contains("focus lost")) }
        test("preparation failure releases") { val b=Fake(failPrepare=true); p.play{b}; check(!p.active && b.releases==1) }
        test("start failure releases") { val b=Fake(failStart=true); p.play{b}; b.ready(); check(!p.active && b.releases==1) }
        test("factory failure and idempotent stop") { p.play{throw IllegalStateException()}; p.stop(); p.stop(); check(!p.active && messages.last()=="Playback unavailable") }
        println("$count preview playback tests passed")
    }
}
