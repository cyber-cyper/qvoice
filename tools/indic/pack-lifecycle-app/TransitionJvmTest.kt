/* GPL-3.0-or-later. Executable boundary rendering and orchestration tests. */
package com.riniso.qvoice.integrationcheck
import com.riniso.qvoice.engine.SpeechModel
import com.riniso.qvoice.research.indic.TamilDocumentPlan
import com.riniso.qvoice.research.indic.ResearchSynthesis

private class TransitionFake:DocumentSessionModel {
    override val sampleRate=24000; override val numSpeakers=2
    override var sessionOpens=0
    var active=false;var released=false;var calls=0
    override fun <T> withDocumentSession(block:()->T):T {
        check(!active && !released);active=true;sessionOpens++
        try{return block()}finally{active=false}
    }
    override fun generate(text:String,sid:Int,speed:Float,language:String?,opening:Boolean,onChunk:(FloatArray)->Boolean) {
        check(active && !released && language=="ta");calls++;onChunk(floatArrayOf(.1f,-.2f,.3f))
    }
    override fun release(){check(!active && !released);released=true}
}
private class TransitionAccess:PrivateModelAccess {
    val models=mutableListOf<TransitionFake>()
    override fun <T> english(block:(SpeechModel)->T):T=error("Fallback")
    override fun newTamil():SpeechModel=TransitionFake().also{models.add(it)}
    override fun releaseEnglish()=true
}
fun main(){
    val text=List(15){"தமிழ்"}.joinToString(" ")+". தமிழ் மொழி இனிமையான மொழி."
    val plan=TamilDocumentPlan.plan(text)
    check(plan.segments.size==3 && plan.segments.joinToString(" ")==text)
    check(plan.segments.indices.map{DocumentTransitions.pauseBefore(plan,it)}==listOf(0,1440,3600))
    for(p in listOf('.', '!', '?'))check(DocumentTransitions.pauseBefore(TamilDocumentPlan.Plan("",listOf("தமிழ்$p","தமிழ்")),1)==3600)
    println("PASS actual plan; sentence and forced word boundaries")
    val speech=floatArrayOf(.1f,-.2f,.3f)
    check(DocumentTransitions.render(speech,0)===speech)
    for(p in listOf(1440,3600)){
        val out=DocumentTransitions.render(speech,p)
        check(out.size==p+speech.size && out.take(p).all{it==0f} && out.copyOfRange(p,out.size).contentEquals(speech))
    }
    check(DocumentTransitions.render(FloatArray(ResearchSynthesis.MAX_SAMPLES),3600).size==723600)
    println("PASS exact PCM preservation and bounded render")
    for(bad in listOf(-1,1,3601))try{DocumentTransitions.render(speech,bad);error("Accepted invalid pause")}catch(_:IllegalArgumentException){}
    try{DocumentTransitions.render(floatArrayOf(Float.NaN),0);error("Accepted NaN")}catch(_:IllegalArgumentException){}
    println("PASS invalid render input rejected")
    val access=TransitionAccess();val c=PrivateInferenceCoordinator(access);val cat=PrivatePackCatalogue
    val selection=PrivateVoiceRouter.Selection(cat.packId,cat.revision,cat.language,cat.voices().first().id)
    val reader=TransitionDocumentReader(PrivateDocumentReader(PrivateVoiceRouter(c)))
    val seen=mutableListOf<Int>()
    val full=reader.read(selection,text,1.5f){f->seen.add(f.index);check(f.pcm.copyOfRange(f.pauseBeforeSamples,f.pcm.size).contentEquals(speech));true}
    check(seen==listOf(0,1,2) && full.document.completed && full.document.sessionOpens==1 && full.pauseSamples==5040L && full.renderedSamples==5049L && access.models.single().released)
    println("PASS ordered rendering, fixed pauses at variable speed, one session")
    val stop=reader.read(selection,text){f->check(f.index==0 && f.pauseBeforeSamples==0);false}
    check(!stop.document.completed && stop.document.delivered==1 && stop.pauseSamples==0L && stop.renderedSamples==3L && access.models.last().calls==1 && access.models.last().released)
    println("PASS early stop has no dangling pause or extra generation")
    try{reader.read(selection,text){error("consumer failure")};error("Expected error")}catch(e:IllegalStateException){check(e.message=="consumer failure")}
    check(access.models.last().released && c.close()==PrivateInferenceCoordinator.Stats(0,3,1,3,true))
    println("PASS callback failure releases session")
}
