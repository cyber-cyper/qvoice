/* GPL-3.0-or-later. Actual JVM file-store tests with tiny synthetic graphs. */
package com.riniso.qvoice.integrationcheck
import java.io.File
import java.nio.file.Files
import java.security.MessageDigest
import java.util.zip.ZipOutputStream
import java.util.zip.ZipEntry
import java.util.concurrent.TimeUnit
import java.util.concurrent.CountDownLatch
import java.util.concurrent.atomic.AtomicReference

private val name="encoder.onnx"
private val data=byteArrayOf(1,2,3,4)
private val hash=MessageDigest.getInstance("SHA-256").digest(data).joinToString(""){ "%02x".format(it.toInt() and 255) }
private fun store(dir:File)=PinnedPackStore(dir,mapOf(name to PinnedPackStore.Pin(data.size.toLong(),hash)))
private fun rejects(block:()->Unit) { var failed=false;try{block()}catch(_:Exception){failed=true};check(failed) }
private fun busy(block:()->Unit) { var failed=false;try{block()}catch(_:PinnedPackStore.Busy){failed=true};check(failed) }
fun main(args:Array<String>) {
    if(args.size==2 && args[0]=="probe") {
        busy { store(File(args[1])).remove() }; println("CHILD_BUSY"); return
    }
    val base=Files.createTempDirectory("qvoice-pack-lifecycle-").toFile()
    val parent=File(base,"packs");val s=store(parent)
    fun zip(n:String,b:ByteArray):File=File.createTempFile("pack-",".zip",base).also{f->ZipOutputStream(f.outputStream()).use{z->z.putNextEntry(ZipEntry(n));z.write(b);z.closeEntry()}}
    val good=zip(name,data); val bad=zip(name,byteArrayOf(4,3,2,1)); val escape=zip("../$name",data)
    val root=File(parent,"private-tamil-pack-v1");val stage=File(parent,".private-tamil-stage-v1");val backup=File(parent,".private-tamil-repair-v1");val retired=File(parent,".private-tamil-removed-v1")
    try {
        check(!s.exists());rejects{s.installed()};check(!s.remove());println("PASS absent/idempotent remove")
        rejects{s.install(escape)};rejects{s.install(bad)};check(!s.exists()&&!stage.exists());println("PASS invalid archive cleanup")
        check(s.install(good));check(!s.install(good));check(!s.repair(good));rejects{s.repair(bad)};check(s.installed().resolve(name).readBytes().contentEquals(data));println("PASS valid install/repair reuse")
        s.withInstalled { dir ->
            check(dir==root);busy { store(parent).remove() };busy { store(parent).repair(good) }
            val failure=AtomicReference<Throwable?>();val done=CountDownLatch(1)
            Thread { try { busy { store(parent).remove() } } catch(t:Throwable){failure.set(t)} finally{done.countDown()} }.start()
            check(done.await(5,TimeUnit.SECONDS));check(failure.get()==null)
            val java=File(System.getProperty("java.home"),"bin/java").path
            val child=ProcessBuilder(java,"-cp",System.getProperty("java.class.path"),"com.riniso.qvoice.integrationcheck.PackLifecycleJvmTestKt","probe",parent.path).redirectErrorStream(true).start()
            if(!child.waitFor(10,TimeUnit.SECONDS)){child.destroyForcibly();error("Child lock timeout")}
            check(child.exitValue()==0 && child.inputStream.bufferedReader().readText().contains("CHILD_BUSY"))
        };println("PASS same-thread, other-thread and other-process exclusion")
        rejects{s.withInstalled { throw InterruptedException("simulated cancellation") }};check(s.remove());check(!s.exists()&&!s.remove());println("PASS lease release after failure / remove")
        check(s.install(good));val graph=root.resolve(name);graph.writeBytes(byteArrayOf(0,0,0,0));rejects{s.installed()};rejects{s.install(good)};rejects{s.repair(bad)};check(graph.readBytes().contentEquals(byteArrayOf(0,0,0,0)));println("PASS corrupt pack fail closed / bad repair preserved")
        var calls=0;rejects{s.repair(good){if(++calls==4)throw InterruptedException("cancel")}};check(!stage.exists()&&graph.readBytes().contentEquals(byteArrayOf(0,0,0,0)));println("PASS interrupted repair preserves old bytes")
        check(s.repair(good));check(store(parent).installed().resolve(name).readBytes().contentEquals(data));println("PASS repair and persistence")
        check(root.renameTo(backup));stage.mkdirs();stage.resolve(name).writeBytes(byteArrayOf(9));check(s.installed()==root&&!stage.exists()&&!backup.exists());println("PASS interrupted prepublication rollback")
        backup.mkdirs();backup.resolve(name).writeBytes(byteArrayOf(9));check(s.installed()==root&&!backup.exists());println("PASS postpublication backup cleanup")
        check(root.renameTo(retired));check(!s.exists()&&!retired.exists());println("PASS interrupted removal not resurrected")
        val outside=File(base,"outside");outside.mkdirs();outside.resolve("keep").writeText("keep");Files.createSymbolicLink(root.toPath(),outside.toPath());rejects{s.repair(good)};check(s.remove());check(outside.resolve("keep").readText()=="keep");println("PASS symlink root removal does not traverse")
        check(s.install(good));Files.createSymbolicLink(stage.toPath(),outside.toPath());check(s.installed()==root&&!Files.exists(stage.toPath(),java.nio.file.LinkOption.NOFOLLOW_LINKS));check(outside.resolve("keep").exists());println("PASS stale stage symlink cleanup does not traverse")
    } finally { base.deleteRecursively() }
}
