/* GPL-3.0-or-later. Research only; not wired into Android. */
package com.riniso.qvoice.research.indic
import kotlin.math.*

/** One-sided inverse real FFT and weighted overlap-add. Bin-major [bins,frames].
 * Assumes identical analysis and synthesis windows. No model-specific defaults. */
object SpectralReconstruction {
    fun reconstruct(real: FloatArray, imag: FloatArray, frames: Int,
                    window: DoubleArray, hop: Int, trimLeft: Int, trimRight: Int, checkpoint: () -> Unit = {}): FloatArray {
        checkpoint()
        val n = window.size
        require(n in 2..4096 && (n and (n-1)) == 0)
        require(frames in 1..8192 && hop in 1..n)
        val bins = n/2+1
        val count = bins.toLong()*frames
        require(count <= 4_300_000 && real.size.toLong() == count && imag.size.toLong() == count)
        require(window.all { it.isFinite() && abs(it) <= 1.0 })
        require(real.all { it.isFinite() } && imag.all { it.isFinite() })
        val full = (frames-1L)*hop+n
        require(full <= 1_440_000 && trimLeft >= 0 && trimRight >= 0 && trimLeft.toLong()+trimRight < full)
        val audio = DoubleArray(full.toInt()); val weights = DoubleArray(audio.size)
        val re = DoubleArray(n); val im = DoubleArray(n)
        for (frame in 0 until frames) {
            if (frame % 16 == 0) checkpoint()
            for (k in 0 until bins) {
                val index = k*frames+frame
                re[k] = real[index].toDouble()
                im[k] = if (k == 0 || k == n/2) 0.0 else imag[index].toDouble()
            }
            for (k in 1 until n/2) { re[n-k] = re[k]; im[n-k] = -im[k] }
            inverseFft(re, im)
            val start = frame*hop
            for (i in 0 until n) {
                val w = window[i]
                audio[start+i] += re[i]/n*w; weights[start+i] += w*w
            }
        }
        checkpoint()
        return FloatArray(audio.size-trimLeft-trimRight) { i ->
            if (i % 4096 == 0) checkpoint()
            val j = i+trimLeft
            require(weights[j] > 1e-12) { "uncovered sample; verify window and trimming" }
            val sample = (audio[j]/weights[j]).toFloat()
            require(sample.isFinite()); sample
        }
    }
    private fun inverseFft(re: DoubleArray, im: DoubleArray) {
        val n = re.size; var j = 0
        for (i in 1 until n) {
            var bit = n shr 1
            while ((j and bit) != 0) { j = j xor bit; bit = bit shr 1 }
            j = j xor bit
            if (i < j) { val a = re[i]; re[i] = re[j]; re[j] = a; val b = im[i]; im[i] = im[j]; im[j] = b }
        }
        var len = 2
        while (len <= n) {
            val angle = 2*PI/len; val c = cos(angle); val s = sin(angle)
            for (base in 0 until n step len) {
                var wr = 1.0; var wi = 0.0
                for (k in 0 until len/2) {
                    val a = base+k; val b = a+len/2
                    val tr = wr*re[b]-wi*im[b]; val ti = wr*im[b]+wi*re[b]
                    re[b] = re[a]-tr; im[b] = im[a]-ti; re[a] += tr; im[a] += ti
                    val next = wr*c-wi*s; wi = wr*s+wi*c; wr = next
                }
            }
            len *= 2
        }
    }
}
