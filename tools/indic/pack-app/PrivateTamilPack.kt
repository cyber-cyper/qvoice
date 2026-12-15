/* GPL-3.0-or-later. Private offline research pack; not a public installer. */
package com.riniso.qvoice.integrationcheck

import java.io.File
import java.io.InputStream
import java.nio.file.Files
import java.nio.file.LinkOption.NOFOLLOW_LINKS
import java.nio.file.StandardCopyOption.ATOMIC_MOVE
import java.security.MessageDigest
import java.util.zip.ZipFile

/** Immutable single-version install in a trusted app-private parent. No network, repair,
 * removal, untrusted manifest, or public activation. All methods serialized per instance.
 */
internal class PinnedPackStore(private val parent: File, private val pins: Map<String, Pin>) {
    data class Pin(val size: Long, val sha256: String)
    private val root = File(parent, "private-tamil-pack-v1")
    init {
        require(pins.isNotEmpty() && pins.size <= 3 && pins.all { (n,p) ->
            n.matches(Regex("[a-z_]+\\.onnx")) && p.size in 1..60_000_000L && p.sha256.matches(Regex("[a-f0-9]{64}")) })
    }
    private fun ensureParent() {
        check(parent.mkdirs() || parent.isDirectory)
        check(Files.isDirectory(parent.toPath(), NOFOLLOW_LINKS))
    }
    private fun verifyStream(input: InputStream, pin: Pin, checkpoint: () -> Unit, output: ((ByteArray,Int)->Unit)? = null) {
        val digest=MessageDigest.getInstance("SHA-256"); val buf=ByteArray(65536); var total=0L
        while (true) {
            checkpoint(); val n=input.read(buf); if(n<0) break
            check(n>0); total+=n; check(total<=pin.size) { "Pack member too large" }
            digest.update(buf,0,n); output?.invoke(buf,n)
        }
        checkpoint()
        check(total==pin.size && digest.digest().joinToString(""){ "%02x".format(it.toInt() and 255) }==pin.sha256) { "Pack member integrity mismatch" }
    }
    private fun verifyDirectory(dir: File, checkpoint: () -> Unit): File {
        check(Files.isDirectory(dir.toPath(), NOFOLLOW_LINKS)) { "Pack missing or invalid" }
        check(checkNotNull(dir.list()).toSet()==pins.keys) { "Pack file inventory mismatch" }
        for ((name,pin) in pins) {
            val f=File(dir,name); check(Files.isRegularFile(f.toPath(),NOFOLLOW_LINKS) && f.length()==pin.size)
            f.inputStream().use { verifyStream(it,pin,checkpoint) }
        }
        return dir
    }
    @Synchronized fun installed(checkpoint: () -> Unit = {}): File {
        ensureParent(); return verifyDirectory(root,checkpoint)
    }
    @Synchronized fun exists(): Boolean { ensureParent(); return Files.exists(root.toPath(),NOFOLLOW_LINKS) }
    @Synchronized fun install(archive: File, checkpoint: () -> Unit = {}): Boolean {
        ensureParent(); checkpoint()
        check(Files.isRegularFile(archive.toPath(),NOFOLLOW_LINKS) && archive.length() in 1..100_000_000L)
        val stage=Files.createTempDirectory(parent.toPath(), ".private-tamil-stage-").toFile()
        try {
            ZipFile(archive).use { zip ->
                check(zip.size()==pins.size) { "Unexpected pack member count" }
                val seen=mutableSetOf<String>()
                val entries=zip.entries()
                while(entries.hasMoreElements()) {
                    checkpoint(); val e=entries.nextElement(); val pin=checkNotNull(pins[e.name]) { "Unexpected pack path" }
                    check(!e.isDirectory && seen.add(e.name) && e.size==pin.size) { "Invalid pack member" }
                    val f=File(stage,e.name)
                    zip.getInputStream(e).use { input -> f.outputStream().use { out -> verifyStream(input,pin,checkpoint) { b,n -> out.write(b,0,n) }; out.fd.sync() } }
                }
                check(seen==pins.keys)
            }
            verifyDirectory(stage,checkpoint); checkpoint()
            if (Files.exists(root.toPath(),NOFOLLOW_LINKS)) { verifyDirectory(root,checkpoint); return false }
            Files.move(stage.toPath(),root.toPath(),ATOMIC_MOVE)
            return true
        } finally { check(!stage.exists() || stage.deleteRecursively()) { "Pack staging cleanup failed" } }
    }
}

internal object PrivateTamilPack {
    private val pins=mapOf(
        "text_encoder.onnx" to PinnedPackStore.Pin(17687134L,"913df02b6f584c6725ee74c955d7c55544ae5aab62bf66e3f8eb422612f41b67"),
        "flow_decoder.onnx" to PinnedPackStore.Pin(19169253L,"0cd773b1069dae3a79b9925026a9529a2bb2c4277f219ff76d469a7fcab1eabe"),
        "vocoder.onnx" to PinnedPackStore.Pin(54150036L,"44d36238a761750447038895ab194e2378f6f4ba2c2d089a4766fa52810ef353")
    )
    // The private instrumentation has one process at a time; no removal or mutation API.
    fun store(parent: File)=PinnedPackStore(parent,pins)
    const val BYTES=91006423L
}
