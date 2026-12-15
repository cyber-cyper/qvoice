#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"
work=$(mktemp -d); trap 'rm -rf "$work"' EXIT
cat > "$work/InstalledVoice.kt" <<'KOTLIN'
package com.riniso.qvoice.voices
class InstalledVoice(val id:String)
KOTLIN
cat > "$work/AndroidClock.kt" <<'KOTLIN'
package android.os
object SystemClock { fun elapsedRealtimeNanos():Long=0L }
KOTLIN
cat > "$work/Json.kt" <<'KOTLIN'
package org.json
class JSONObject {
    fun put(k:String,v:Any?):JSONObject=this
    fun getJSONArray(k:String):JSONArray=JSONArray()
    fun getInt(k:String):Int=0
}
class JSONArray {
    fun put(v:Any?):JSONArray=this
    fun length():Int=0
    fun getJSONObject(i:Int):JSONObject=JSONObject()
}
KOTLIN
cat > "$work/Context.kt" <<'KOTLIN'
package android.content
class Context { val filesDir=java.io.File(".") }
KOTLIN
cat > "$work/PackLifecycleChecks.kt" <<'KOTLIN'
package com.riniso.qvoice.integrationcheck
internal object PackLifecycleChecks { fun busy(ctx:android.content.Context)=true }
KOTLIN
cat > "$work/AndroidTamilEngine.kt" <<'KOTLIN'
package com.riniso.qvoice.indicprobe
import com.riniso.qvoice.research.indic.*
class AndroidTamilEngine : ResearchSynthesis.Neural {
    override fun encode(tokens:LongArray,speaker:Long)=ResearchSynthesis.Encoder(FloatArray(100*tokens.size),FloatArray(tokens.size){1f},FloatArray(112))
    override fun velocity(x:FloatArray,alignment:FrameAlignment.Result,cond:FloatArray,t:Float)=FloatArray(x.size)
    override fun spectrum(mel:FloatArray,frames:Int)=ResearchSynthesis.Spectrum(FloatArray(513*frames){if(it<frames)1024f else 0f},FloatArray(513*frames))
    companion object {
        var active=0; private set
        fun <T> withEngine(ctx:android.content.Context,checkpoint:()->Unit,block:(AndroidTamilEngine)->T):T {
            checkpoint();check(active==0);active++
            try{return block(AndroidTamilEngine())}finally{active--}
        }
    }
}
KOTLIN
engine=../../../app/src/main/java/com/riniso/qvoice/engine
kotlinc -nowarn "$work/InstalledVoice.kt" "$work/AndroidClock.kt" "$work/Json.kt" "$engine/EngineHost.kt" "$engine/ReadAhead.kt" "$engine/TextChunker.kt" ../coordinator-app/PrivateInferenceCoordinator.kt PrivatePackCatalogue.kt PrivateTamilPack.kt "$work/Context.kt" "$work/PackLifecycleChecks.kt" "$work/AndroidTamilEngine.kt" DocumentSessionModel.kt SessionVoiceRouter.kt SessionDocumentReader.kt SessionDocumentChecks.kt SessionDocumentJvmTest.kt SessionTamilModel.kt SessionAdapterJvmTest.kt DocumentTransitions.kt TransitionChecks.kt TransitionJvmTest.kt BoundedDocumentStream.kt StreamChecks.kt StreamJvmTest.kt ../dsp/{FrameAlignment,FlowMath,SpectralReconstruction,TamilTokenFrontend,TamilNumberFrontend,TamilDocumentPlan,ResearchSynthesis}.kt -include-runtime -d "$work/test.jar"
java -cp "$work/test.jar" com.riniso.qvoice.integrationcheck.SessionDocumentJvmTestKt
java -cp "$work/test.jar" com.riniso.qvoice.integrationcheck.SessionAdapterJvmTestKt
java -cp "$work/test.jar" com.riniso.qvoice.integrationcheck.TransitionJvmTestKt

java -cp "$work/test.jar" com.riniso.qvoice.integrationcheck.StreamJvmTestKt
