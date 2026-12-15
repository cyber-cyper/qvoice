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
class Looper { companion object { fun getMainLooper()=Looper() } }
class Handler(l:Looper)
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
class Context { val filesDir=java.io.File("."); fun <T> getSystemService(c:Class<T>):T?=null }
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
cat > "$work/Audio.kt" <<'KOTLIN'
package android.media
class AudioAttributes { class Builder { fun setUsage(n:Int)=this; fun setContentType(n:Int)=this; fun build()=AudioAttributes() }; companion object { const val USAGE_MEDIA=1;const val CONTENT_TYPE_SPEECH=1 } }
class AudioManager { fun requestAudioFocus(r:AudioFocusRequest)=1;fun abandonAudioFocusRequest(r:AudioFocusRequest)=1;companion object { const val AUDIOFOCUS_GAIN_TRANSIENT=2;const val AUDIOFOCUS_LOSS=-1;const val AUDIOFOCUS_LOSS_TRANSIENT=-2;const val AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK=-3;const val AUDIOFOCUS_REQUEST_GRANTED=1 } }
class AudioFocusRequest { class Builder(gain:Int) { fun setAudioAttributes(a:AudioAttributes)=this;fun setAcceptsDelayedFocusGain(b:Boolean)=this;fun setWillPauseWhenDucked(b:Boolean)=this;fun setOnAudioFocusChangeListener(l:(Int)->Unit,h:android.os.Handler)=this;fun build()=AudioFocusRequest() } }
class AudioFormat { class Builder {fun setSampleRate(n:Int)=this;fun setChannelMask(n:Int)=this;fun setEncoding(n:Int)=this;fun build()=AudioFormat()}; companion object { const val CHANNEL_OUT_MONO=4;const val ENCODING_PCM_16BIT=2 } }
class AudioTrack { class Builder {fun setAudioAttributes(a:AudioAttributes)=this;fun setAudioFormat(a:AudioFormat)=this;fun setBufferSizeInBytes(n:Int)=this;fun setTransferMode(n:Int)=this;fun build()=AudioTrack()}; val state=1;val sampleRate=24000;val playState=3;val playbackHeadPosition=0;val underrunCount=0;val bufferSizeInFrames=24000;fun setVolume(v:Float)=0;fun play(){};fun write(a:ShortArray,o:Int,n:Int,m:Int)=n;fun pause(){};fun flush(){};fun release(){};companion object {const val STATE_INITIALIZED=1;const val MODE_STREAM=1;const val SUCCESS=0;const val PLAYSTATE_PLAYING=3;const val WRITE_NON_BLOCKING=1;fun getMinBufferSize(r:Int,c:Int,e:Int)=4096} }
KOTLIN
cp ../dsp/TamilNumberFrontend.kt "$work/"
cp ReviewChecks.kt "$work/"
PYTHONPATH=.. python3 - "$work" <<'PYTHON'
from pathlib import Path
import sys
import pack_calendar_integration as q
import pack_measurement_integration as r
import pack_finance_integration as s
import pack_abbreviation_integration as v
import pack_pronunciation_integration as w
work=Path(sys.argv[1]); q.overlay(work); q.overlay_review(work/'ReviewChecks.kt'); r.overlay(work); s.overlay(work); v.overlay(work); w.overlay(work)
PYTHON
engine=../../../app/src/main/java/com/riniso/qvoice/engine
kotlinc -nowarn "$work/Audio.kt" "$work/InstalledVoice.kt" "$work/AndroidClock.kt" "$work/Json.kt" "$engine/EngineHost.kt" "$engine/ReadAhead.kt" "$engine/TextChunker.kt" ../coordinator-app/PrivateInferenceCoordinator.kt PrivatePackCatalogue.kt PrivateTamilPack.kt "$work/Context.kt" "$work/PackLifecycleChecks.kt" "$work/AndroidTamilEngine.kt" DocumentSessionModel.kt SessionVoiceRouter.kt SessionDocumentReader.kt SessionDocumentChecks.kt SessionDocumentJvmTest.kt SessionTamilModel.kt SessionAdapterJvmTest.kt DocumentTransitions.kt TransitionChecks.kt TransitionJvmTest.kt BoundedDocumentStream.kt StreamChecks.kt StreamJvmTest.kt StressPlaybackDrain.kt BufferedAndroidDocumentPlayback.kt PlaybackJvmTest.kt BufferedPlaybackJvmTest.kt "$work/ReviewChecks.kt" CalendarChecks.kt CalendarJvmTest.kt MeasurementChecks.kt MeasurementJvmTest.kt FinanceChecks.kt FinanceJvmTest.kt AbbreviationChecks.kt AbbreviationJvmTest.kt PronunciationChecks.kt PronunciationJvmTest.kt ReviewWaveWriter.kt ReviewWaveWriterJvmTest.kt PlaybackFocus.kt AndroidSpeechFocus.kt BufferedFocusPlaybackChecks.kt LongPlaybackChecks.kt LongPlaybackJvmTest.kt FocusJvmTest.kt ../dsp/{FrameAlignment,FlowMath,SpectralReconstruction,TamilTokenFrontend,TamilDocumentPlan,ResearchSynthesis}.kt "$work/TamilNumberFrontend.kt" "$work/TamilCalendarFrontend.kt" "$work/TamilMeasurementFrontend.kt" "$work/TamilFinanceFrontend.kt" "$work/TamilAbbreviationFrontend.kt" "$work/TamilPronunciationFrontend.kt" ../dsp/TamilNumberFrontendTest.kt -include-runtime -d "$work/test.jar"
java -cp "$work/test.jar" com.riniso.qvoice.integrationcheck.SessionDocumentJvmTestKt
java -cp "$work/test.jar" com.riniso.qvoice.integrationcheck.SessionAdapterJvmTestKt
java -cp "$work/test.jar" com.riniso.qvoice.integrationcheck.TransitionJvmTestKt

java -cp "$work/test.jar" com.riniso.qvoice.integrationcheck.StreamJvmTestKt

java -cp "$work/test.jar" com.riniso.qvoice.integrationcheck.PlaybackJvmTestKt

java -cp "$work/test.jar" com.riniso.qvoice.integrationcheck.ReviewWaveWriterJvmTestKt

java -cp "$work/test.jar" com.riniso.qvoice.integrationcheck.FocusJvmTestKt

java -Dfile.encoding=UTF-8 -cp "$work/test.jar" com.riniso.qvoice.research.indic.CalendarJvmTest
java -Dfile.encoding=UTF-8 -cp "$work/test.jar" com.riniso.qvoice.research.indic.TamilNumberFrontendTest ..

java -Dfile.encoding=UTF-8 -cp "$work/test.jar" com.riniso.qvoice.research.indic.MeasurementJvmTest

java -Dfile.encoding=UTF-8 -cp "$work/test.jar" com.riniso.qvoice.research.indic.FinanceJvmTest

java -cp "$work/test.jar" com.riniso.qvoice.integrationcheck.BufferedPlaybackJvmTestKt

java -cp "$work/test.jar" com.riniso.qvoice.integrationcheck.LongPlaybackJvmTestKt

java -Dfile.encoding=UTF-8 -cp "$work/test.jar" com.riniso.qvoice.research.indic.AbbreviationJvmTest

java -Dfile.encoding=UTF-8 -cp "$work/test.jar" com.riniso.qvoice.research.indic.PronunciationJvmTest
