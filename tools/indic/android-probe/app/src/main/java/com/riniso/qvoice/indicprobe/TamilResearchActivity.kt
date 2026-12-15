/* GPL-3.0-or-later. Private experimental UI. Text and generated audio held in memory. */
package com.riniso.qvoice.indicprobe

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.widget.*
import com.riniso.qvoice.research.indic.*
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.CancellationException

class TamilResearchActivity : Activity() {
    private val worker = Executors.newSingleThreadExecutor()
    private val cancelled = AtomicBoolean(false)
    private val destroyed = AtomicBoolean(false)
    private var wav: ByteArray? = null
    private var pendingExport: ByteArray? = null
    private lateinit var text: EditText
    private lateinit var speaker: RadioGroup
    private lateinit var female: RadioButton
    private lateinit var generate: Button
    private lateinit var cancel: Button
    private lateinit var export: Button
    private lateinit var play: Button
    private lateinit var stop: Button
    private lateinit var playback: PreviewPlayback
    private lateinit var status: TextView
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val layout = LinearLayout(this).apply { orientation=LinearLayout.VERTICAL; setPadding(24,24,24,24) }
        fun label(s:String) = TextView(this).apply { text=s; textSize=16f; layout.addView(this) }
        label("Private Tamil synthesis research\nNo internet. Not a production voice service.")
        label("Enter Tamil, standalone numbers up to 99,99,99,999, valid comma grouping, decimals (up to four digits), ₹12.50 or 5.25%. Currency decimals must have two digits. Write dates and times in Tamil words. No Latin letters or emoji. Single line, up to 400 characters after expansion.")
        text = EditText(this).apply { setSingleLine(true); setText("தமிழ் ஒரு அழகான மொழி. நாம் தமிழ் பேசலாம்."); isSaveEnabled=false; layout.addView(this) }
        speaker = RadioGroup(this).apply { orientation=RadioGroup.HORIZONTAL; layout.addView(this) }
        female = RadioButton(this).apply { id=101; text="Female"; speaker.addView(this) }
        RadioButton(this).apply { id=102; text="Male"; speaker.addView(this) }
        speaker.check(female.id)
        generate=Button(this).apply { text="Generate WAV"; layout.addView(this); setOnClickListener { begin() } }
        cancel=Button(this).apply { text="Cancel"; layout.addView(this); isEnabled=false; setOnClickListener { cancelled.set(true); status.text="Cancelling at the next safe checkpoint…"; isEnabled=false } }
        play=Button(this).apply { text="Play audio"; layout.addView(this); isEnabled=false; setOnClickListener {
            val bytes=wav
            if(bytes!=null) { playback.play { AndroidPreviewBackend(this@TamilResearchActivity,bytes) }; syncPlayback() }
        } }
        stop=Button(this).apply { text="Stop playback"; layout.addView(this); isEnabled=false; setOnClickListener { playback.stop(); status.text="Playback stopped"; syncPlayback() } }
        export=Button(this).apply { text="Save WAV…"; layout.addView(this); isEnabled=false; setOnClickListener { beginExport() } }
        status=label("Ready. Audio remains in memory until you explicitly save it.")
        playback=PreviewPlayback { message -> if(!destroyed.get()) { status.text=message; syncPlayback() } }
        setContentView(ScrollView(this).apply { addView(layout) })
    }
    private fun syncPlayback() {
        play.isEnabled=wav!=null && generate.isEnabled && !playback.active
        stop.isEnabled=playback.active
    }
    private fun begin() {
        playback.stop()
        val raw=text.text.toString()
        wav=null; export.isEnabled=false; syncPlayback()
        val input=try { TamilNumberFrontend.normalize(raw) } catch(e:IllegalArgumentException) { status.text=e.message ?: "Unsupported input"; return }
        val voice=if(speaker.checkedRadioButtonId==female.id) "female" else "male"
        generate.isEnabled=false; cancel.isEnabled=true
        cancelled.set(false); status.text="Generating locally…\n$input"
        worker.execute {
            try {
                fun checkpoint() { if(cancelled.get() || destroyed.get() || Thread.currentThread().isInterrupted) throw CancellationException() }
                val started=System.nanoTime()
                val result=AndroidTamilEngine.withEngine(applicationContext,::checkpoint) { engine -> ResearchSynthesis.synthesize(input,voice,engine,0L,::checkpoint) }
                val bytes=ResearchSynthesis.wav(result.pcm,::checkpoint); checkpoint()
                val seconds=result.pcm.size/24000.0
                val elapsed=(System.nanoTime()-started)/1e9
                runOnUiThread { if(!destroyed.get()) {
                    if(cancelled.get()) status.text="Cancelled" else {
                        wav=bytes; export.isEnabled=true
                        status.text="Generated $voice: %.2f seconds of audio in %.2f seconds. Play audio or save WAV.".format(seconds,elapsed)
                    }
                    generate.isEnabled=true; cancel.isEnabled=false; syncPlayback()
                } }
            } catch(e: Exception) {
                runOnUiThread { if(!destroyed.get()) { status.text=if(cancelled.get() || e is CancellationException) "Cancelled" else "Generation failed: ${e.javaClass.simpleName}: ${e.message?.take(160)}"; generate.isEnabled=true; cancel.isEnabled=false; syncPlayback() } }
            }
        }
    }
    private fun beginExport() {
        val bytes=wav ?: return
        playback.stop(); pendingExport=bytes; export.isEnabled=false; generate.isEnabled=false; syncPlayback()
        try {
            startActivityForResult(Intent(Intent.ACTION_CREATE_DOCUMENT).apply {
                addCategory(Intent.CATEGORY_OPENABLE); type="audio/wav"; putExtra(Intent.EXTRA_TITLE,"qvoice-tamil.wav")
            },201)
        } catch(e:Exception) { pendingExport=null; generate.isEnabled=true; export.isEnabled=true; syncPlayback(); status.text="No document picker available" }
    }
    @Deprecated("Research-only Activity result")
    override fun onActivityResult(requestCode:Int,resultCode:Int,data:Intent?) {
        super.onActivityResult(requestCode,resultCode,data)
        if(requestCode!=201) return
        val bytes=pendingExport; pendingExport=null
        val uri=data?.data
        if(resultCode!=RESULT_OK || uri==null || bytes==null) { generate.isEnabled=true; export.isEnabled=wav!=null; syncPlayback(); status.text="Save cancelled"; return }
        status.text="Saving WAV…"
        worker.execute {
            val message=try { contentResolver.openOutputStream(uri,"w")?.use { it.write(bytes) } ?: error("Cannot open output"); "WAV saved. You can also play audio here." } catch(e:Exception) { "Save failed; selected document may be incomplete." }
            runOnUiThread { if(!destroyed.get()) { status.text=message; generate.isEnabled=true; export.isEnabled=wav!=null; syncPlayback() } }
        }
    }
    override fun onPause() {
        if(playback.active) { playback.stop(); status.text="Playback stopped"; syncPlayback() }
        super.onPause()
    }
    override fun onStop() {
        if(cancel.isEnabled) { cancelled.set(true); cancel.isEnabled=false }
        super.onStop()
    }
    override fun onDestroy() {
        destroyed.set(true); playback.stop(); cancelled.set(true); worker.shutdownNow(); wav=null; pendingExport=null
        super.onDestroy()
    }
}
