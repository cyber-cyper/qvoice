/* GPL-3.0-or-later. Private routing tests with fake model access. */
package com.riniso.qvoice.integrationcheck
import com.riniso.qvoice.engine.SpeechModel
private class SpeedFake: SpeechModel {
    override val sampleRate=24000
    override val numSpeakers=2
    var received: Float?=null
    var speaker: Int?=null
    var closed=false
    override fun generate(text:String,sid:Int,speed:Float,language:String?,opening:Boolean,onChunk:(FloatArray)->Boolean) {
        check(language=="ta" && !closed)
        received=speed; speaker=sid; onChunk(floatArrayOf(.1f))
    }
    override fun release(){check(!closed);closed=true}
}
private class SpeedAccess: PrivateModelAccess {
    val models=mutableListOf<SpeedFake>()
    override fun <T> english(block:(SpeechModel)->T):T=error("Unexpected fallback")
    override fun newTamil():SpeechModel=SpeedFake().also{models.add(it)}
    override fun releaseEnglish()=true
}
fun main(){
    val a=SpeedAccess(); val coordinator=PrivateInferenceCoordinator(a);val router=PrivateVoiceRouter(coordinator)
    val c=PrivatePackCatalogue
    for(v in c.voices()) for(speed in listOf(.75f,1f,1.2f,1.5f)) {
        val req=PrivateVoiceRouter.Selection(c.packId,c.revision,c.language,v.id)
        check(router.generate(req,"தமிழ்",speed){check(it.sourceRange==null);false}==v)
        check(a.models.last().received==speed && a.models.last().speaker==v.speaker && a.models.last().closed)
    }
    println("PASS eight valid routing combinations")
    val req=PrivateVoiceRouter.Selection(c.packId,c.revision,c.language,c.voices().first().id)
    for(speed in listOf(0f,.74f,1.51f,Float.NaN,Float.NEGATIVE_INFINITY,Float.POSITIVE_INFINITY)) {
        var rejected=false
        try { router.generate(req,"தமிழ்",speed){error("callback")} } catch(_:IllegalArgumentException){rejected=true}
        check(rejected && a.models.size==8)
    }
    println("PASS six invalid speeds rejected before acquisition")
    check(coordinator.close()==PrivateInferenceCoordinator.Stats(0,8,0,8,true))
    println("PASS coordinator closure and exact resource counters")
}
