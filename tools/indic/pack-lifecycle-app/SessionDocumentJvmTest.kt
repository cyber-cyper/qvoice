/* GPL-3.0-or-later. Private document tests with fake model access. */
package com.riniso.qvoice.integrationcheck
import com.riniso.qvoice.engine.SpeechModel
import com.riniso.qvoice.research.indic.TamilDocumentPlan
import com.riniso.qvoice.research.indic.TamilNumberFrontend
private class DocumentFake:DocumentSessionModel {
    override val sampleRate=24000; override val numSpeakers=2
    var closed=false; var active=false; var calls=0
    override var sessionOpens=0
    override fun <T> withDocumentSession(block:()->T):T {
        check(!closed && !active);active=true;sessionOpens++
        try { return block() } finally { active=false }
    }
    override fun generate(text:String,sid:Int,speed:Float,language:String?,opening:Boolean,onChunk:(FloatArray)->Boolean) {
        check(!closed && active && language=="ta" && sid in 0..1 && text.length<=80); calls++; onChunk(floatArrayOf(.1f))
    }
    override fun release(){check(!closed && !active);closed=true}
}
private class DocumentAccess:PrivateModelAccess {
    val models=mutableListOf<DocumentFake>()
    override fun <T> english(block:(SpeechModel)->T):T=error("Fallback")
    override fun newTamil():SpeechModel=DocumentFake().also{models.add(it)}
    override fun releaseEnglish()=true
}
private fun rejected(block:()->Unit) { try{block();error("Accepted invalid input")}catch(_:IllegalArgumentException){} }
fun main(){
    val text=List(18){"தமிழ் மொழி இனிமையான மொழி."}.joinToString(" ")
    val plan=TamilDocumentPlan.plan(text)
    check(text.length==467 && plan.segments.size==6 && plan.segments.all{it.length==77} && plan.segments.joinToString(" ")==text)
    println("PASS long fixture and lossless normalized segmentation")
    val longSentence=List(30){"தமிழ்"}.joinToString(" ")+"."
    val split=TamilDocumentPlan.plan(longSentence)
    check(split.segments.size>1 && split.segments.joinToString(" ")==longSentence && split.segments.all{it.length<=80})
    println("PASS oversized sentence split at whole words")
    val numeric="விலை ₹12,345.50.\n\t தள்ளுபடி 5.25%."
    check(TamilDocumentPlan.plan(numeric).normalized==TamilNumberFrontend.normalize(numeric.replace(Regex("[\\r\\n\\t]+")," ")))
    rejected{TamilDocumentPlan.plan("தமிழ் 12\n34 தமிழ்")};rejected{TamilDocumentPlan.plan("தமிழ் ₹12.50\nரூபாய்")}
    println("PASS global numeric context and whitespace")
    rejected{TamilDocumentPlan.plan("தமிழ்".repeat(1000))};rejected{TamilDocumentPlan.plan("தமிழ்".repeat(20))};rejected{TamilDocumentPlan.plan(text+" English")};rejected{TamilDocumentPlan.plan("   ")}
    println("PASS oversized and unsupported input rejected")
    val access=DocumentAccess();val c=PrivateInferenceCoordinator(access);val cat=PrivatePackCatalogue
    val req=PrivateVoiceRouter.Selection(cat.packId,cat.revision,cat.language,cat.voices().first().id)
    val reader=PrivateDocumentReader(PrivateVoiceRouter(c))
    rejected{reader.read(req,text+" English"){_,_->error("Callback")}}
    rejected{reader.read(req.copy(voiceId="unknown"),text){_,_->error("Callback")}}
    rejected{reader.read(req,text,Float.NaN){_,_->error("Callback")}}
    check(access.models.isEmpty()); println("PASS full preflight before acquiring model")
    val indices=mutableListOf<Int>();val result=reader.read(req,text){i,chunk->indices.add(i);check(chunk.sourceRange==null && !c.releaseIdle());true}
    check(result.completed && result.delivered==6 && result.samples==6L && indices==(0..5).toList() && access.models.all{it.closed && !it.active})
    check(result.sessionOpens==1 && access.models.single().calls==6)
    println("PASS ordered callbacks, one session, coordinator busy throughout and release")
    val stop=reader.read(req,text,1.5f){i,_->check(i==0);false}
    check(!stop.completed && stop.delivered==1 && stop.planned==6 && access.models.size==2 && access.models.last().calls==1 && stop.sessionOpens==1 && access.models.all{it.closed})
    println("PASS early stop prevents next synthesis and releases session")
    try{reader.read(req,text){_,_->error("consumer failure")};error("Expected failure")}catch(e:IllegalStateException){check(e.message=="consumer failure")}
    check(access.models.size==3 && access.models.all{it.closed && !it.active})
    println("PASS callback failure cleanup")
    try { reader.read(req,text){_,_->Thread.currentThread().interrupt();true};error("Expected interrupt") } catch(_:InterruptedException) { check(Thread.interrupted()) }
    check(access.models.size==4 && access.models.last().calls==1 && access.models.all{it.closed && !it.active})
    println("PASS interrupt between segments releases session")
    check(c.close()==PrivateInferenceCoordinator.Stats(0,4,2,4,true))
    println("PASS callback failure cleanup and coordinator accounting")
}
