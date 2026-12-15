/* GPL-3.0-or-later. Private research asset staging; no downloads. */
package com.riniso.qvoice.research.indic

import java.io.File
import java.io.InputStream
import java.nio.file.Files
import java.nio.file.LinkOption
import java.nio.file.StandardCopyOption
import java.security.MessageDigest

object VerifiedAssetCache {
    data class Entry(val file: File, val reused: Boolean, val bytes: Long)
    private const val LIMIT = 60_000_000L
    private fun hex(md: MessageDigest) = md.digest().joinToString("") { "%02x".format(it.toInt() and 255) }
    private fun digest(input: InputStream, checkpoint: () -> Unit, write: (ByteArray, Int) -> Unit): Pair<String, Long> {
        val md = MessageDigest.getInstance("SHA-256")
        val buf = ByteArray(65536)
        var total = 0L
        while (true) {
            checkpoint()
            val n = input.read(buf)
            if (n < 0) break
            check(n > 0) { "Unexpected empty asset read" }
            total += n
            require(total <= LIMIT) { "Asset exceeds research limit" }
            md.update(buf, 0, n)
            write(buf, n)
        }
        checkpoint()
        return hex(md) to total
    }
    /** Root must be app-private. Never use an unverified file or overwrite a target with partial data. */
    fun ensure(root: File, name: String, expected: String, checkpoint: () -> Unit = {}, open: () -> InputStream): Entry {
        require(name.matches(Regex("[A-Za-z0-9_.-]+")) && name !in setOf(".", ".."))
        require(expected.matches(Regex("[0-9a-f]{64}")))
        checkpoint()
        check(root.mkdirs() || root.isDirectory)
        check(!Files.isSymbolicLink(root.toPath()))
        val target = File(root, name)
        val path = target.toPath()
        if (Files.exists(path, LinkOption.NOFOLLOW_LINKS)) {
            check(Files.isRegularFile(path, LinkOption.NOFOLLOW_LINKS)) { "Invalid cached asset type" }
            if (target.length() in 1..LIMIT) {
                val (hash, bytes) = target.inputStream().use { digest(it, checkpoint) { _, _ -> } }
                if (hash == expected) return Entry(target, true, bytes)
            }
        }
        val temp = Files.createTempFile(root.toPath(), ".qvoice-", ".part")
        try {
            val (hash, bytes) = open().use { input ->
                Files.newOutputStream(temp).use { out -> digest(input, checkpoint) { b, n -> out.write(b, 0, n) } }
            }
            check(bytes > 0 && hash == expected) { "Asset hash mismatch: $name" }
            checkpoint()
            // Fail closed if the private filesystem cannot provide atomic replacement.
            Files.move(temp, path, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING)
            return Entry(target, false, bytes)
        } finally {
            Files.deleteIfExists(temp)
        }
    }
}
