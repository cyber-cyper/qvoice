package com.riniso.qvoice.research.indic
import java.io.ByteArrayInputStream
import java.io.File
import java.nio.file.Files
import java.security.MessageDigest
import java.util.concurrent.CancellationException
object ResourceLifecycleTest {
    private fun sha(b: ByteArray)=MessageDigest.getInstance("SHA-256").digest(b).joinToString(""){"%02x".format(it.toInt() and 255)}
    @JvmStatic fun main(args: Array<String>) {
        var count=0
        fun test(name:String, block:()->Unit) { block(); count++; println("PASS $name") }
        val root=Files.createTempDirectory("qvoice-cache-test").toFile()
        val payload=ByteArray(160000){(it%251).toByte()}; val hash=sha(payload)
        fun ensure(name:String="graph.onnx", checkpoint:()->Unit={}, bytes:ByteArray=payload)=VerifiedAssetCache.ensure(root,name,hash,checkpoint){ByteArrayInputStream(bytes)}
        fun clean()=check(root.listFiles()!!.none{it.name.endsWith(".part")})
        try {
            test("cold verified copy") { val r=ensure(); check(!r.reused && r.bytes==payload.size.toLong() && r.file.readBytes().contentEquals(payload)); clean() }
            test("warm hit never opens source") { val r=VerifiedAssetCache.ensure(root,"graph.onnx",hash){error("must not open")}; check(r.reused && r.bytes==payload.size.toLong()) }
            test("corrupt cached file repaired") { File(root,"graph.onnx").writeText("broken"); check(!ensure().reused); check(sha(File(root,"graph.onnx").readBytes())==hash); clean() }
            test("wrong source rejected without publishing") { check(runCatching{ensure("bad.onnx",bytes=byteArrayOf(1,2))}.isFailure); check(!File(root,"bad.onnx").exists()); clean() }
            test("wrong replacement leaves existing target untouched") { val f=File(root,"old.onnx"); f.writeText("old"); check(runCatching{ensure(f.name,bytes=byteArrayOf(5))}.isFailure); check(f.readText()=="old"); clean() }
            test("cancelled copy never publishes partial bytes") { var c=0; check(runCatching{ensure("cancel.onnx",{if(++c==4)throw CancellationException()})}.exceptionOrNull() is CancellationException); check(!File(root,"cancel.onnx").exists()); clean(); check(!ensure("cancel.onnx").reused) }
            test("cancelled warm verification preserves cache") { var c=0; check(runCatching{ensure(checkpoint={if(++c==3)throw CancellationException()})}.exceptionOrNull() is CancellationException); check(sha(File(root,"graph.onnx").readBytes())==hash); clean() }
            test("invalid paths and digest rejected") { for(n in listOf("../bad","/bad",".","..","a/b"))check(runCatching{ensure(n)}.isFailure); check(runCatching{VerifiedAssetCache.ensure(root,"x","invalid"){error("not called")}}.isFailure) }
            test("directory target rejected") { File(root,"dir").mkdir(); check(runCatching{ensure("dir")}.isFailure) }
            test("cancellation during spectral reconstruction") { var c=0; val ex=runCatching{SpectralReconstruction.reconstruct(FloatArray(513*64),FloatArray(513*64),64,DoubleArray(1024){1.0},256,512,512){if(++c==3)throw CancellationException()}}.exceptionOrNull(); check(ex is CancellationException) }
            test("cancellation during WAV conversion") { var c=0; check(runCatching{ResearchSynthesis.wav(FloatArray(20000){.1f}){if(++c==4)throw CancellationException()}}.exceptionOrNull() is CancellationException); check(ResearchSynthesis.wav(FloatArray(20000){.1f}).size==40044) }
        } finally { root.deleteRecursively() }
        println("$count resource lifecycle tests passed")
    }
}
