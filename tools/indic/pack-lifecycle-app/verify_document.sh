#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"
work=$(mktemp -d); trap 'rm -rf "$work"' EXIT
# Match the J private staging substitution; never modify the I source router.
sed 's/require(speed == 1f) { "Unsupported private speed" }/com.riniso.qvoice.research.indic.ResearchSynthesis.requireSpeed(speed)/' PrivateVoiceRouter.kt > "$work/PrivateVoiceRouter.kt"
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
engine=../../../app/src/main/java/com/riniso/qvoice/engine
kotlinc -nowarn "$work/InstalledVoice.kt" "$work/AndroidClock.kt" "$work/Json.kt" "$engine/EngineHost.kt" "$engine/ReadAhead.kt" "$engine/TextChunker.kt" ../coordinator-app/PrivateInferenceCoordinator.kt PrivatePackCatalogue.kt PrivateTamilPack.kt "$work/PrivateVoiceRouter.kt" PrivateDocumentReader.kt DocumentChecks.kt DocumentJvmTest.kt ../dsp/{FrameAlignment,FlowMath,SpectralReconstruction,TamilTokenFrontend,TamilNumberFrontend,TamilDocumentPlan,ResearchSynthesis}.kt -include-runtime -d "$work/test.jar"
java -cp "$work/test.jar" com.riniso.qvoice.integrationcheck.DocumentJvmTestKt
