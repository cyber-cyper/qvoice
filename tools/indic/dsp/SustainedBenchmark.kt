/* GPL-3.0-or-later. Private bounded benchmark, not production telemetry. */
package com.riniso.qvoice.research.indic

import java.security.MessageDigest
import java.util.concurrent.CancellationException
import kotlin.math.abs

object SustainedBenchmark {
    data class Prompt(val id: String, val raw: String)
    val prompts = listOf(
        Prompt("short", "வணக்கம்! இன்று ஒரு நல்ல நாள்."),
        Prompt("numeric", "விலை ₹12,345.50. தள்ளுபடி 5.25%."),
        Prompt("reading", "நாம் தினமும் புதிய விஷயங்களைக் கற்றுக்கொள்ளலாம். புத்தகங்கள் நமது அறிவை வளர்க்கின்றன. தமிழ் ஒரு அழகான மொழி. நாம் தமிழ் பேசலாம்.")
    )
    const val ROUNDS = 3
    const val SEED = 2026L
    data class Trial(val round:Int, val prompt:String, val voice:String, val chunks:Int, val tokens:Int,
                     val samples:Int, val computeMs:Double, val rtf:Double, val beforeKib:Long, val afterKib:Long,
                     val peak:Float, val clippedSamples:Int, val hash:String, val matchesFirst:Boolean)
    /** Fixed finite workload; no audio retained between trials. Timings exclude WAV encoding and PSS sampling. */
    fun run(neural:ResearchSynthesis.Neural, now:()->Long, pss:()->Long, emit:(Trial)->Unit,
            checkpoint:()->Unit = {}) {
        val firstHashes = mutableMapOf<Pair<String,String>,String>()
        for(round in 1..ROUNDS) for(prompt in prompts) {
            val text=TamilNumberFrontend.normalize(prompt.raw)
            // Alternate ordering to reduce speaker warmup bias.
            val voices=if(round%2==1) listOf("female","male") else listOf("male","female")
            for(voice in voices) {
                checkpoint()
                val before=pss(); val start=now()
                val result=ResearchSynthesis.synthesize(text,voice,neural,SEED,checkpoint)
                val elapsed=(now()-start)/1e6
                require(elapsed.isFinite() && elapsed>=0)
                val after=pss()
                require(before>=0 && after>=0)
                val hash=MessageDigest.getInstance("SHA-256").digest(ResearchSynthesis.wav(result.pcm)).joinToString(""){ "%02x".format(it.toInt() and 255) }
                val key=prompt.id to voice
                val first=firstHashes.getOrPut(key){hash}
                emit(Trial(round,prompt.id,voice,result.chunks,result.tokens,result.pcm.size,elapsed,
                    elapsed/1000/(result.pcm.size/24000.0),before,after,result.pcm.maxOf{abs(it)},
                    result.pcm.count{abs(it)>=1f},hash,first==hash))
            }
        }
    }
    /** Throw at the first boundary after encoder returns; next benchmark call tests recovery with same sessions. */
    fun cancelAfterEncoder(neural:ResearchSynthesis.Neural):Int {
        var checkpoints=0
        try {
            ResearchSynthesis.synthesize("வணக்கம்!","female",neural,SEED) {
                if(++checkpoints==2) throw CancellationException("benchmark cancellation")
            }
            error("Cancellation did not stop synthesis")
        } catch(e:CancellationException) { check(checkpoints==2); return checkpoints }
    }
}
