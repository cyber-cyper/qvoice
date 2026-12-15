/* GPL-3.0-or-later. Executable JVM tests for the private pack store. */
package com.riniso.qvoice.integrationcheck
import java.io.File
import java.nio.file.Files
import java.security.MessageDigest
import java.util.zip.ZipOutputStream
import java.util.zip.ZipEntry

fun main() {
    val base=Files.createTempDirectory("qvoice-pack-tests-").toFile()
    val name="encoder.onnx"; val data=byteArrayOf(1,2,3,4)
    val hash=MessageDigest.getInstance("SHA-256").digest(data).joinToString(""){ "%02x".format(it.toInt() and 255) }
    val pins=mapOf(name to PinnedPackStore.Pin(data.size.toLong(),hash))
    fun store(dir:String)=PinnedPackStore(File(base,dir),pins)
    fun zip(n:String,b:ByteArray):File=File.createTempFile("pack-",".zip",base).also{ f -> ZipOutputStream(f.outputStream()).use{ z -> z.putNextEntry(ZipEntry(n));z.write(b);z.closeEntry() } }
    fun rejects(block:()->Unit) { var failed=false;try{block()}catch(_:Exception){failed=true};check(failed) }
    try {
        val good=zip(name,data);val bad=zip(name,byteArrayOf(4,3,2,1));val escape=zip("../$name",data); val s=store("installed")
        rejects{s.installed()};check(!s.exists());println("PASS missing pack")
        rejects{s.install(escape)};check(!s.exists());println("PASS path rejection")
        rejects{s.install(bad)};check(!s.exists());check(File(base,"installed").list()!!.isEmpty());println("PASS bad digest / cleanup")
        check(s.install(good));check(s.installed().resolve(name).readBytes().contentEquals(data));println("PASS atomic install")
        check(!store("installed").install(good));check(store("installed").installed().resolve(name).readBytes().contentEquals(data));println("PASS persistent idempotent install")
        rejects{s.install(bad)};check(s.installed().resolve(name).readBytes().contentEquals(data));println("PASS invalid replacement preserves install")
        val cancelled=store("cancelled");var calls=0;rejects{cancelled.install(good){if(++calls==4)throw InterruptedException("test")}};check(!cancelled.exists());check(File(base,"cancelled").list()!!.isEmpty());println("PASS cancellation cleanup")
        s.installed().resolve(name).writeBytes(byteArrayOf(0,0,0,0));rejects{s.installed()};rejects{s.install(good)};println("PASS corrupted installed graph fails closed")
        val sym=store("symlink");val d=File(base,"symlink");d.mkdirs();Files.createSymbolicLink(File(d,"private-tamil-pack-v1").toPath(),File(base,"installed/private-tamil-pack-v1").toPath());rejects{sym.installed()};rejects{sym.install(good)};println("PASS symbolic link rejection")
    } finally { base.deleteRecursively() }
}
