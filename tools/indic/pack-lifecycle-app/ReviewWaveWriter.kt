/* GPL-3.0-or-later. Private bounded PCM16 document WAV writer. */
package com.riniso.qvoice.integrationcheck
import java.io.File
import java.io.RandomAccessFile
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.security.MessageDigest

internal class ReviewWaveWriter(private val destination:File):AutoCloseable {
    companion object {
        const val MAX_SAMPLES=3_000_000
        fun sha(file:File):String {
            val digest=MessageDigest.getInstance("SHA-256")
            file.inputStream().use { input -> val b=ByteArray(32768);while(true){val n=input.read(b);if(n<0)break;digest.update(b,0,n)} }
            return digest.digest().joinToString(""){"%02x".format(it.toInt() and 255)}
        }
        fun header(samples:Int):ByteArray {
            require(samples in 0..MAX_SAMPLES)
            val bytes=samples*2
            val b=ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN)
            fun tag(s:String){b.put(s.toByteArray(Charsets.US_ASCII))}
            tag("RIFF");b.putInt(36+bytes);tag("WAVE");tag("fmt ");b.putInt(16);b.putShort(1);b.putShort(1);b.putInt(24000);b.putInt(48000);b.putShort(2);b.putShort(16);tag("data");b.putInt(bytes)
            return b.array()
        }
    }
    data class Result(val samples:Int,val bytes:Long,val sha256:String)
    private val temp=File.createTempFile("qvoice-review-", ".tmp",destination.parentFile)
    private val out=try{RandomAccessFile(temp,"rw").also{it.write(header(0))}}catch(t:Throwable){temp.delete();throw t}
    var samples=0;private set
    private var finished=false;private var closed=false
    fun append(pcm:FloatArray) {
        check(!closed && !finished)
        require(pcm.size in 1..723600 && pcm.size<=MAX_SAMPLES-samples && pcm.all{it.isFinite() && it in -1f..1f})
        val buf=ByteBuffer.allocate(8192).order(ByteOrder.LITTLE_ENDIAN)
        for(v in pcm){if(!buf.hasRemaining()){out.write(buf.array());buf.clear()};buf.putShort(Math.rint(v.toDouble()*32767).toInt().toShort())}
        out.write(buf.array(),0,buf.position());samples+=pcm.size
    }
    fun finish():Result {
        check(!closed && !finished && samples>0)
        out.seek(0);out.write(header(samples));out.fd.sync();out.close();closed=true
        val result=Result(samples,temp.length(),sha(temp));check(result.bytes==44L+2L*samples)
        Files.move(temp.toPath(),destination.toPath(),StandardCopyOption.ATOMIC_MOVE,StandardCopyOption.REPLACE_EXISTING)
        finished=true;return result
    }
    override fun close(){try{if(!closed){closed=true;out.close()}}finally{if(!finished)temp.delete()}}
}
