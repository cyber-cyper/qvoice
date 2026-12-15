package com.riniso.qvoice.integrationcheck
import com.riniso.qvoice.research.indic.ResearchSynthesis
import com.riniso.qvoice.research.indic.TamilDocumentPlan
import java.io.File
import java.nio.file.Files
fun main(){
    val dir=Files.createTempDirectory("review-writer-test").toFile()
    try {
        val a=FloatArray(5000){(it%101-50)/50f};val b=floatArrayOf(0f,-1f,1f,.25f,-.75f)
        val dst=File(dir,"test.wav")
        ReviewWaveWriter(dst).use { w->w.append(a);w.append(b);val r=w.finish();check(r.samples==a.size+b.size && r.bytes==44L+2*(a.size+b.size) && r.sha256==ReviewWaveWriter.sha(dst)) }
        check(dst.readBytes().contentEquals(ResearchSynthesis.wav(a+b)));println("PASS exact incremental PCM16 and RIFF parity")
        val before=dst.readBytes();ReviewWaveWriter(dst).use { w->w.append(a) };check(dst.readBytes().contentEquals(before) && dir.listFiles()!!.size==1);println("PASS abort preserves existing completed file and removes temp")
        ReviewWaveWriter(File(dir,"invalid.wav")).use { w->check(runCatching{w.append(floatArrayOf(Float.NaN))}.isFailure);check(runCatching{w.finish()}.isFailure) };check(!File(dir,"invalid.wav").exists());println("PASS invalid PCM and empty finish rejected")
        ReviewWaveWriter(File(dir,"long.wav")).use{w->repeat(4){w.append(FloatArray(720000){.1f})};check(runCatching{w.append(FloatArray(120001))}.isFailure);check(w.samples==2880000);w.finish()};check(File(dir,"long.wav").length()==5760044L);println("PASS bounded large document and overflow rejection")
        val text="தமிழ் மொழி இனிமையான மொழி. இன்று பள்ளியில் மாணவர்கள் புத்தகம் படித்தனர். விலை ₹12,345.50. தள்ளுபடி 5.25%. மேலும் 2026 ஆம் ஆண்டு புதிய திட்டம் தொடங்கியது. மக்கள் ஒன்றாக இணைந்து செயல்பட்டனர்."
        val plan=TamilDocumentPlan.plan(text);check(plan.segments.size>1 && plan.segments.joinToString(" ")==plan.normalized && plan.normalized.none{it.isDigit()});println("PASS actual review corpus: ${plan.segments.size} normalized segments; ${plan.normalized}")
    }finally{dir.deleteRecursively()}
}
