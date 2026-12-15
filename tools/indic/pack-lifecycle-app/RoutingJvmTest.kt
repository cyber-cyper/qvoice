/* GPL-3.0-or-later. Fake model access; actual coordinator/router/catalogue. */
package com.riniso.qvoice.integrationcheck

import com.riniso.qvoice.engine.SpeechModel

private class RoutingFake(override val sampleRate: Int = 24000, override val numSpeakers: Int = 2): SpeechModel {
    var released = false
    var sid: Int? = null
    override fun generate(text:String,sid:Int,speed:Float,language:String?,opening:Boolean,onChunk:(FloatArray)->Boolean) {
        check(!released && language == "ta" && speed == 1f && text == "தமிழ்")
        this.sid = sid
        onChunk(floatArrayOf(sid.toFloat()/10))
    }
    override fun release() { check(!released); released = true }
}
private class RoutingAccess: PrivateModelAccess {
    var english = 0
    var releases = 0
    var badRate = false
    val models = mutableListOf<RoutingFake>()
    override fun <T> english(block:(SpeechModel)->T):T { english++; error("Unexpected English fallback") }
    override fun newTamil():SpeechModel = RoutingFake(if(badRate) 16000 else 24000).also { models.add(it) }
    override fun releaseEnglish():Boolean { releases++; return true }
}
private inline fun <reified E:Throwable> rejected(block:()->Unit) {
    try { block() } catch(e:Throwable) { check(e is E); return }; error("Unexpected acceptance")
}
fun main() {
    val c = PrivatePackCatalogue
    val selection = PrivateVoiceRouter.Selection(c.packId,c.revision,c.language,"ta-in-research-female")
    var tests = 0
    fun test(name:String, block:()->Unit) { block(); tests++; println("PASS $name") }
    test("stable ID maps to correct speaker and releases models") {
        val a=RoutingAccess();val coordinator=PrivateInferenceCoordinator(a);val router=PrivateVoiceRouter(coordinator)
        for(v in c.voices()) {
            var calls=0
            val selected=router.generate(selection.copy(voiceId=v.id),"தமிழ்") { chunk ->
                check(chunk.sourceRange==null && chunk.samples.single()==v.speaker.toFloat()/10);calls++;false
            }
            check(calls==1 && selected==v && a.models.last().sid==v.speaker && a.models.last().released)
        }
        check(a.english==0 && coordinator.close()==PrivateInferenceCoordinator.Stats(0,2,0,2,true))
    }
    test("invalid selection never acquires model") {
        val a=RoutingAccess();val coordinator=PrivateInferenceCoordinator(a);val router=PrivateVoiceRouter(coordinator)
        for(s in listOf(selection.copy(packId="unknown"),selection.copy(revision=0),selection.copy(revision=2),selection.copy(locale="ml-IN"),selection.copy(voiceId="unknown"),selection.copy(voiceId="TA-IN-RESEARCH-FEMALE"))) {
            rejected<IllegalArgumentException>{router.generate(s,"தமிழ்"){error("callback")}}
        }
        for(speed in listOf(0f,1.2f,Float.NaN,Float.POSITIVE_INFINITY)) rejected<IllegalArgumentException>{router.generate(selection,"தமிழ்",speed){error("callback")}}
        check(a.models.isEmpty() && a.english==0 && a.releases==0)
        check(coordinator.close()==PrivateInferenceCoordinator.Stats(0,0,0,0,true))
    }
    test("closed coordinator rejects valid request") {
        val a=RoutingAccess();val coordinator=PrivateInferenceCoordinator(a);val router=PrivateVoiceRouter(coordinator);coordinator.close()
        rejected<IllegalStateException>{router.generate(selection,"தமிழ்"){error("callback")}}
        check(a.models.isEmpty() && a.english==0)
    }
    test("wrong model contract fails closed and releases") {
        val a=RoutingAccess();a.badRate=true;val coordinator=PrivateInferenceCoordinator(a);val router=PrivateVoiceRouter(coordinator)
        rejected<IllegalStateException>{router.generate(selection,"தமிழ்"){error("callback")}}
        check(a.models.single().released && a.models.single().sid==null && a.english==0)
        a.badRate=false;router.generate(selection,"தமிழ்"){false};check(coordinator.close().failures==1)
    }
    test("callback failure releases model and does not fall back") {
        val a=RoutingAccess();val coordinator=PrivateInferenceCoordinator(a);val router=PrivateVoiceRouter(coordinator)
        rejected<UnsupportedOperationException>{router.generate(selection,"தமிழ்"){throw UnsupportedOperationException()}}
        check(a.models.single().released && a.english==0)
        router.generate(selection,"தமிழ்"){false};check(coordinator.close().failures==1)
    }
    println("$tests private routing JVM tests passed")
}
