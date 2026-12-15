package com.riniso.qvoice.catalog

import com.riniso.qvoice.voices.VoiceManifest
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardCopyOption

/** Inactive cache for a future single-process owner. Use an app-private, non-backed-up
 * directory. All callers must additionally serialize installed/download snapshots and
 * publication with their owner. Local storage is not a hardware anti-rollback counter. */
internal class AuthenticatedCatalogueCache(
    directory: File,
    bundledBytes: ByteArray,
    private val ring: CatalogueTrustRing,
    // Test-only failure injection, immediately before an atomic rename.
    private val beforeRename: (Path) -> Unit = {},
) {
    private val root = directory.toPath()
    private val bundled = bundledBytes.copyOf()
    private val anchorPath = root.resolve("accepted.anchor")
    private fun slot(n: Int) = root.resolve("catalogue-$n.bin")

    sealed class State {
        object Fresh : State()
        class Ready(val catalogue: AuthenticatedCatalogue) : State()
        class Blocked(val reason: String) : State()
    }
    class CacheBlocked(message: String) : IOException(message)
    private data class Anchor(val slot: Int, val version: Int, val hash: String)
    private companion object {
        val lock = Any() // serializes cache instances within this process
        const val ANCHOR_MAGIC = 0x51564131
        const val RECORD_MAGIC = 0x51564331
        const val ANCHOR_SIZE = 44
        const val RECORD_MAX = 12 + StrictCatalogueJson.MAX_BYTES + AuthenticatedCatalogue.MAX_SIGNATURE_BYTES
    }

    /** Never returns an unverified record or falls back to an earlier slot. */
    fun load(): State = synchronized(lock) { loadLocked() }

    /** Commit before publishing. Requires actual snapshots supplied by the future owner. */
    fun accept(payload: ByteArray, signature: ByteArray, installed: List<VoiceManifest>,
               activeDownloads: List<CatalogEntry>): CatalogueUpdatePolicy.Result = synchronized(lock) {
        val candidate = AuthenticatedCatalogue.verify(payload, signature, ring)
        val prior = when (val state = loadLocked()) {
            State.Fresh -> null
            is State.Ready -> state.catalogue
            is State.Blocked -> throw CacheBlocked(state.reason)
        }
        val result = CatalogueUpdatePolicy.evaluate(bundled, prior, candidate, installed, activeDownloads)
        if (result == CatalogueUpdatePolicy.Result.UNCHANGED) return@synchronized result
        val target = if (prior == null) 0 else 1 - readAnchor().slot
        Files.createDirectories(root)
        // Until the anchor commits, the previous active record is untouched.
        atomicWrite(slot(target), encodeRecord(candidate))
        atomicWrite(anchorPath, encodeAnchor(Anchor(target, candidate.catalogue.version, candidate.payloadSha256)))
        result
    }

    /** Recovery requires the exact committed payload, signed by a currently trusted key.
     * No newer update can bypass missing per-pack history. Missing anchor cannot be repaired here. */
    fun restoreExact(payload: ByteArray, signature: ByteArray, installed: List<VoiceManifest>,
                     activeDownloads: List<CatalogEntry>) = synchronized(lock) {
        val anchor = readAnchor()
        val candidate = AuthenticatedCatalogue.verify(payload, signature, ring)
        if (candidate.catalogue.version != anchor.version || candidate.payloadSha256 != anchor.hash)
            throw CacheBlocked("Recovery does not match committed catalogue")
        CatalogueUpdatePolicy.evaluate(bundled, null, candidate, installed, activeDownloads)
        atomicWrite(slot(anchor.slot), encodeRecord(candidate))
    }

    private fun loadLocked(): State = try {
        if (Files.notExists(anchorPath)) {
            if (Files.notExists(slot(0)) && Files.notExists(slot(1))) State.Fresh
            else State.Blocked("Catalogue history is missing")
        } else {
            val anchor = readAnchor()
            val data = DataInputStream(ByteArrayInputStream(readBounded(slot(anchor.slot), RECORD_MAX)))
            val candidate = data.use {
                if (it.readInt() != RECORD_MAGIC) throw CacheBlocked("Invalid record header")
                val size = it.readInt()
                val sigSize = it.readInt()
                if (size !in 1..StrictCatalogueJson.MAX_BYTES || sigSize !in 1..AuthenticatedCatalogue.MAX_SIGNATURE_BYTES ||
                    it.available() != size + sigSize) throw CacheBlocked("Invalid record length")
                val payload = ByteArray(size).also(it::readFully)
                val sig = ByteArray(sigSize).also(it::readFully)
                AuthenticatedCatalogue.verify(payload, sig, ring)
            }
            if (candidate.catalogue.version != anchor.version || candidate.payloadSha256 != anchor.hash)
                throw CacheBlocked("Record does not match committed catalogue")
            CatalogueUpdatePolicy.evaluate(bundled, null, candidate)
            State.Ready(candidate)
        }
    } catch (_: IOException) { State.Blocked("Catalogue cache unavailable or damaged") }
      catch (_: IllegalArgumentException) { State.Blocked("Catalogue cache failed trust or compatibility checks") }
      catch (_: SecurityException) { State.Blocked("Catalogue cache access denied") }

    private fun readAnchor(): Anchor = DataInputStream(ByteArrayInputStream(readBounded(anchorPath, ANCHOR_SIZE))).use {
        if (it.available() != ANCHOR_SIZE || it.readInt() != ANCHOR_MAGIC) throw CacheBlocked("Invalid catalogue anchor")
        val n = it.readInt(); val version = it.readInt()
        if (n !in 0..1 || version < 1) throw CacheBlocked("Invalid catalogue anchor fields")
        val hash = ByteArray(32).also(it::readFully).joinToString("") { b -> (b.toInt() and 255).toString(16).padStart(2, '0') }
        Anchor(n, version, hash)
    }

    private fun encodeAnchor(anchor: Anchor) = encode {
        writeInt(ANCHOR_MAGIC); writeInt(anchor.slot); writeInt(anchor.version)
        write(anchor.hash.chunked(2).map { it.toInt(16).toByte() }.toByteArray())
    }
    private fun encodeRecord(candidate: AuthenticatedCatalogue) = encode {
        val bytes = candidate.payloadBytes(); val sig = candidate.signatureBytes()
        writeInt(RECORD_MAGIC); writeInt(bytes.size); writeInt(sig.size); write(bytes); write(sig)
    }
    private fun encode(block: DataOutputStream.() -> Unit): ByteArray = ByteArrayOutputStream().let { bytes ->
        DataOutputStream(bytes).use { it.block() }; bytes.toByteArray()
    }
    private fun readBounded(path: Path, max: Int): ByteArray = Files.newInputStream(path).use { input ->
        val out = ByteArrayOutputStream(); val buffer = ByteArray(8192)
        while (true) {
            val count = input.read(buffer, 0, minOf(buffer.size, max + 1 - out.size()))
            if (count < 0) break
            out.write(buffer, 0, count)
            if (out.size() > max) throw CacheBlocked("Oversized catalogue cache record")
        }
        out.toByteArray()
    }
    private fun atomicWrite(target: Path, bytes: ByteArray) {
        val temp = Files.createTempFile(root, ".catalogue-", ".tmp")
        try {
            FileOutputStream(temp.toFile()).use { it.write(bytes); it.fd.sync() }
            beforeRename(target)
            // No non-atomic fallback. Unsupported filesystems fail closed.
            Files.move(temp, target, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING)
        } finally { Files.deleteIfExists(temp) }
        // Directory fsync is not portable through this JVM API. Process interruption
        // safety is tested; sudden power loss and device filesystem durability are not guaranteed.
    }
}
