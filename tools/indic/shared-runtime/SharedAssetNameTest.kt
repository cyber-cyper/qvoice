package com.riniso.qvoice.indicprobe
import com.riniso.qvoice.research.indic.VerifiedAssetCache
import java.io.ByteArrayInputStream
import java.io.File
import java.nio.file.Files
import java.security.MessageDigest
object SharedAssetNameTest {
    private fun sha(b:ByteArray)=MessageDigest.getInstance("SHA-256").digest(b).joinToString(""){"%02x".format(it.toInt() and 255)}
    @JvmStatic fun main(args:Array<String>) {
        val root=Files.createTempDirectory("shared-asset-test").toFile()
        var count=0
        fun test(name:String, f:()->Unit){f();count++;println("PASS $name")}
        val data="voice variant".toByteArray()
        try {
            test("safe APK asset path") { check(EnglishAssetNames.assetPath("espeak/voices/!v/Mr serious")=="espeak-files/7a5dd63d1eb184817de87eb4d5506862ce0c9e89806fe349ed4d3391d8fa2f50"); check(EnglishAssetNames.assetPath("tokens.txt")=="tokens.txt") }
            test("exact literal name") { val r=VerifiedAssetCache.ensure(root,"Mr serious",sha(data)){ByteArrayInputStream(data)}; check(r.file.name=="Mr serious" && r.file.readBytes().contentEquals(data) && !r.reused) }
            test("verified warm reuse") { check(VerifiedAssetCache.ensure(root,"Mr serious",sha(data)){error("must not open")}.reused) }
            test("empty file supported with exact hash") { val empty=byteArrayOf(); check(VerifiedAssetCache.ensure(root,"empty",sha(empty)){ByteArrayInputStream(empty)}.bytes==0L);check(VerifiedAssetCache.ensure(root,"empty",sha(empty)){error("must not open")}.reused) }
            test("corrupt replacement denied") { check(runCatching{VerifiedAssetCache.ensure(root,"Mr serious",sha(byteArrayOf(1))){ByteArrayInputStream(byteArrayOf(2))}}.isFailure);check(File(root,"Mr serious").readBytes().contentEquals(data)) }
            test("unsafe names rejected before open") { for(n in listOf("", ".", "..", "../bad", "a/b", "a\\b", "C:bad", "a\u0000b", "a\nb", "a\tb", " a", "a ", "a.", "NUL", "con.txt", "LPT1", "a?b")){check(!EnglishAssetNames.safeComponent(n));var opened=false;check(runCatching{VerifiedAssetCache.ensure(root,n,sha(data)){opened=true;ByteArrayInputStream(data)}}.isFailure);check(!opened)} }
            test("no partial files") { check(root.listFiles()!!.none{it.name.endsWith(".part")}) }
        } finally {root.deleteRecursively()}
        println("$count shared asset tests passed")
    }
}
