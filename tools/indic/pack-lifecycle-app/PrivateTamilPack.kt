/* GPL-3.0-or-later. Private offline research pack; not a public installer. */
package com.riniso.qvoice.integrationcheck

import java.io.File
import java.io.InputStream
import java.nio.channels.FileChannel
import java.nio.channels.OverlappingFileLockException
import java.nio.file.StandardOpenOption.CREATE
import java.nio.file.StandardOpenOption.WRITE
import java.nio.file.Files
import java.nio.file.LinkOption.NOFOLLOW_LINKS
import java.nio.file.StandardCopyOption.ATOMIC_MOVE
import java.security.MessageDigest
import java.util.zip.ZipFile
import java.util.concurrent.locks.ReentrantLock

/** Private fixed-revision store. All cooperating callers use the same nonblocking
 * exclusive OS file lock, including native session lifetime. No public installer. */
internal class PinnedPackStore(private val parent: File, private val pins: Map<String, Pin>) {
    data class Pin(val size: Long, val sha256: String)
    private val root = File(parent, "private-tamil-pack-v1")
    private val stage = File(parent,".private-tamil-stage-v1")
    private val backup = File(parent,".private-tamil-repair-v1")
    private val retired = File(parent,".private-tamil-removed-v1")
    private val lockFile = File(parent,".private-tamil-lock-v1")
    companion object { private val processGuard = ReentrantLock() }
    private class InvalidPack(message: String) : IllegalStateException(message)
    private fun valid(condition: Boolean, message: String) { if (!condition) throw InvalidPack(message) }
    class Busy : IllegalStateException("Private Tamil pack busy")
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
        valid(total==pin.size && digest.digest().joinToString(""){ "%02x".format(it.toInt() and 255) }==pin.sha256, "Pack member integrity mismatch")
    }
    private fun verifyDirectory(dir: File, checkpoint: () -> Unit): File {
        valid(Files.isDirectory(dir.toPath(), NOFOLLOW_LINKS), "Pack missing or invalid")
        valid(checkNotNull(dir.list()).toSet()==pins.keys, "Pack file inventory mismatch")
        for ((name,pin) in pins) {
            val f=File(dir,name); valid(Files.isRegularFile(f.toPath(),NOFOLLOW_LINKS) && f.length()==pin.size, "Pack graph missing or invalid")
            f.inputStream().use { verifyStream(it,pin,checkpoint) }
        }
        return dir
    }
    private fun present(file: File) = Files.exists(file.toPath(), NOFOLLOW_LINKS)
    // Files.walk does not follow symbolic links by default. Delete only fixed owned paths.
    private fun erase(file: File) {
        if (!present(file)) return
        Files.walk(file.toPath()).use { paths ->
            paths.sorted(Comparator.reverseOrder()).forEach { Files.delete(it) }
        }
    }
    private fun move(from: File, to: File) {
        check(!present(to)) { "Pack transaction destination exists" }
        Files.move(from.toPath(), to.toPath(), ATOMIC_MOVE)
    }
    private fun recover() {
        // A removal rename is the commit point. Never resurrect a removed pack.
        erase(retired)
        // A repair interrupted before publication restores its previous (possibly corrupt) root.
        if (present(backup)) {
            if (!present(root)) move(backup,root) else erase(backup)
        }
        erase(stage)
    }
    private fun <T> exclusive(block: () -> T): T {
        if (processGuard.isHeldByCurrentThread || !processGuard.tryLock()) throw Busy()
        try {
            ensureParent()
            FileChannel.open(lockFile.toPath(), CREATE, WRITE, NOFOLLOW_LINKS).use { channel ->
                val lock = try { channel.tryLock() } catch (_: OverlappingFileLockException) { null }
                if (lock == null) throw Busy()
                lock.use { recover(); return block() }
            }
        } finally { processGuard.unlock() }
    }
    fun <T> withInstalled(checkpoint: () -> Unit = {}, block: (File) -> T): T = exclusive {
        block(verifyDirectory(root,checkpoint))
    }
    // For inspection only; native callers must use withInstalled and not retain paths.
    fun installed(checkpoint: () -> Unit = {}): File = withInstalled(checkpoint) { it }
    fun exists(): Boolean = exclusive { present(root) }
    fun install(archive: File, checkpoint: () -> Unit = {}): Boolean = publish(archive,false,checkpoint)
    fun repair(archive: File, checkpoint: () -> Unit = {}): Boolean = publish(archive,true,checkpoint)
    fun remove(): Boolean = exclusive {
        if (!present(root)) return@exclusive false
        move(root,retired)
        erase(retired)
        true
    }
    private fun publish(archive: File, repair: Boolean, checkpoint: () -> Unit): Boolean = exclusive {
        checkpoint()
        check(Files.isRegularFile(archive.toPath(),NOFOLLOW_LINKS) && archive.length() in 1..100_000_000L)
        Files.createDirectory(stage.toPath())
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
            if (present(root)) {
                // Do not interpret cancellation, I/O errors, or a symlink root as permission to replace.
                val valid = try { verifyDirectory(root,checkpoint) ; true } catch (e: InvalidPack) {
                    if (!repair) throw e
                    false
                }
                checkpoint()
                if (valid) return@exclusive false
                check(Files.isDirectory(root.toPath(),NOFOLLOW_LINKS)) { "Unsafe repair root; remove explicitly" }
                move(root,backup)
                try { move(stage,root) } catch (t: Throwable) {
                    if (!present(root)) move(backup,root)
                    throw t
                }
                erase(backup)
            } else move(stage,root)
            true
        } finally { erase(stage) }
    }
}

internal object PrivateTamilPack {
    private val pins=mapOf(
        "text_encoder.onnx" to PinnedPackStore.Pin(17687134L,"913df02b6f584c6725ee74c955d7c55544ae5aab62bf66e3f8eb422612f41b67"),
        "flow_decoder.onnx" to PinnedPackStore.Pin(19169253L,"0cd773b1069dae3a79b9925026a9529a2bb2c4277f219ff76d469a7fcab1eabe"),
        "vocoder.onnx" to PinnedPackStore.Pin(54150036L,"44d36238a761750447038895ab194e2378f6f4ba2c2d089a4766fa52810ef353")
    )
    // All instances share the lock in the same app-private parent.
    fun store(parent: File)=PinnedPackStore(parent,pins)
    const val BYTES=91006423L
}
