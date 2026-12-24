package android.speech.tts
import android.content.Context
import android.media.AudioAttributes
import android.os.Bundle
import java.io.File
import java.util.Locale
class Voice(val name:String,val locale:Locale=Locale.US,val features:Set<String> = emptySet(),val latency:Int=100,val isNetworkConnectionRequired:Boolean=false)
abstract class UtteranceProgressListener { abstract fun onStart(utteranceId:String); abstract fun onDone(utteranceId:String); abstract fun onError(utteranceId:String); open fun onError(utteranceId:String,errorCode:Int){}; open fun onStop(utteranceId:String,interrupted:Boolean){}; open fun onRangeStart(utteranceId:String,start:Int,end:Int,frame:Int){} }
class TextToSpeech(context:Context,private val init:OnInitListener,val requested:String?=null) {
    fun interface OnInitListener { fun onInit(status:Int) }
    object Engine { const val ACTION_INSTALL_TTS_DATA="install";const val KEY_FEATURE_NOT_INSTALLED="notInstalled" }
    companion object { const val SUCCESS=0;const val ERROR=-1;const val QUEUE_ADD=1;const val LANG_AVAILABLE=0; val instances=mutableListOf<TextToSpeech>();var throwConstruct=false;var rejectListener=false; fun reset(){instances.clear();throwConstruct=false;rejectListener=false} }
    init { if(throwConstruct) throw IllegalStateException("constructor");instances.add(this) }
    /** Set: the engine's process stands still, and calls into it don't return until it is released. */
    @Volatile var frozen:java.util.concurrent.CountDownLatch?=null
    private fun hold(){frozen?.await()}
    var voices:Set<Voice>? = setOf(Voice(if(requested==null) "system" else "kitten-nano-en#rosie"))
        get(){hold();return field}
    val voice get()=voices?.firstOrNull()
    var languageResult=SUCCESS; var throwSpeak=false; var throwConfigure=false; var speakResult=SUCCESS; var stopResult=SUCCESS; val files=mutableListOf<File>(); @Volatile var closed=0;@Volatile var stops=0;val sent:MutableList<Pair<String,String>> = java.util.concurrent.CopyOnWriteArrayList()
    var listener:UtteranceProgressListener?=null
    fun finishInit(status:Int=SUCCESS){init.onInit(status)}
    fun setOnUtteranceProgressListener(l:UtteranceProgressListener):Int { if(rejectListener)return ERROR;listener=l;return SUCCESS }
    fun setAudioAttributes(a:AudioAttributes)=SUCCESS
    fun setLanguage(l:Locale):Int { hold(); if(throwConfigure) error("configure"); return languageResult }
    fun setVoice(v:Voice):Int{hold();return SUCCESS}
    fun setSpeechRate(v:Float)=SUCCESS
    fun setPitch(v:Float)=SUCCESS
    fun isLanguageAvailable(l:Locale):Int{hold();return languageResult}
    fun speak(t:CharSequence,q:Int,b:Bundle,id:String):Int{hold();if(throwSpeak) error("speak"); sent.add(t.toString() to id);return speakResult}
    fun synthesizeToFile(t:CharSequence,b:Bundle,f:File,id:String):Int { files.add(f); f.writeText("render:$t"); return speak(t,QUEUE_ADD,b,id) }
    fun stop():Int{hold();stops++;return stopResult}
    fun shutdown(){hold();closed++}
}
