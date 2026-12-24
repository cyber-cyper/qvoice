package com.riniso.qvoice.catalog

import com.riniso.qvoice.catalog.CatalogueUpdatePolicy.Result
import org.junit.Assert.assertEquals
import org.junit.Assert.fail
import org.junit.Assert.assertTrue
import java.nio.file.Files
import java.nio.file.Path
import java.io.IOException
import org.junit.Test
import java.io.File
import java.security.KeyPairGenerator
import java.security.MessageDigest
import java.security.Signature
import java.util.Base64

class AuthenticatedCatalogueCacheTest {
    companion object {
        private val pair by lazy { KeyPairGenerator.getInstance("RSA").apply { initialize(3072) }.generateKeyPair() }
        private val ring by lazy { CatalogueTrustRing(listOf(pair.public.encoded)) }
        private val keyId by lazy { MessageDigest.getInstance("SHA-256").digest(pair.public.encoded)
            .joinToString("") { (it.toInt() and 255).toString(16).padStart(2, '0') } }
    }
    private val asset = listOf(File("src/main/assets/catalog.json"), File("app/src/main/assets/catalog.json")).first { it.isFile }.readText()
    private val entries = RemoteCatalogueSchema.parseUntrusted(asset.toByteArray()).catalogue.entries
    /** Versions below are written as if the bundled catalogue were version 2 (see CatalogueUpdatePolicyTest). */
    private val shift = RemoteCatalogueSchema.parseUntrusted(asset.toByteArray()).catalogue.version - 2
    private val packs = Regex("(?ms)^  \\{\\n.*?^  \\}").findAll(asset.replace("\r\n", "\n")).map { it.value }.toList()
    private fun catalogue(version: Int, items: List<String> = packs) =
        "{\"schema\":1,\"version\":${version + shift},\"voices\":[${items.joinToString(",") }]}"
    private fun payload(v: Int) = catalogue(v).toByteArray()
    private fun signature(bytes: ByteArray): ByteArray {
        val prefix = "${AuthenticatedCatalogue.HEADER}\n$keyId\n"
        val signature = Signature.getInstance("SHA256withRSA").run {
            initSign(pair.private); update(prefix.toByteArray(Charsets.US_ASCII)); update(bytes); sign()
        }
        return (prefix + Base64.getEncoder().encodeToString(signature) + "\n").toByteArray()
    }
    private fun cache(dir: File, hook: (Path) -> Unit = {}) = AuthenticatedCatalogueCache(dir, asset.toByteArray(), ring, hook)
    private fun accept(c: AuthenticatedCatalogueCache, bytes: ByteArray) = c.accept(bytes, signature(bytes), emptyList(), emptyList())
    private fun restore(c: AuthenticatedCatalogueCache, bytes: ByteArray) = c.restoreExact(bytes, signature(bytes), emptyList(), emptyList())
    private fun ready(c: AuthenticatedCatalogueCache) = (c.load() as AuthenticatedCatalogueCache.State.Ready).catalogue.catalogue.version - shift
    private fun blocked(c: AuthenticatedCatalogueCache) = assertTrue(c.load() is AuthenticatedCatalogueCache.State.Blocked)
    private fun withDir(block: (File) -> Unit) {
        val dir = Files.createTempDirectory("qvoice-cache-test").toFile()
        try { block(dir) } finally { dir.deleteRecursively() }
    }
    private fun ioFailure(block: () -> Unit) { try { block(); fail("expected IO failure") } catch (_: IOException) {} }
    private fun policyFailure(block: () -> Unit) { try { block(); fail("expected policy failure") } catch (_: CatalogueUpdatePolicy.Rejected) {} }
    @Test fun freshAndIdenticalBaselineDoesNotCreateHistory() = withDir { dir ->
        val c = cache(dir); assertTrue(c.load() is AuthenticatedCatalogueCache.State.Fresh)
        assertEquals(Result.UNCHANGED, accept(c, asset.toByteArray()))
        assertTrue(cache(dir).load() is AuthenticatedCatalogueCache.State.Fresh)
    }
    @Test fun persistsAcrossInstancesAndRejectsRollback() = withDir { dir ->
        accept(cache(dir), payload(3)); accept(cache(dir), payload(4)); assertEquals(4, ready(cache(dir)))
        policyFailure { accept(cache(dir), payload(3)) }; assertEquals(4, ready(cache(dir)))
    }
    @Test fun equalVersionConflictAndExactReplay() = withDir { dir ->
        accept(cache(dir), payload(3)); policyFailure { accept(cache(dir), payload(3) + byteArrayOf(32)) }
        assertEquals(Result.UNCHANGED, accept(cache(dir), payload(3)))
    }
    @Test fun failureBeforeRecordRenamePreservesPrior() = withDir { dir ->
        accept(cache(dir), payload(3)); ioFailure { accept(cache(dir) { throw IOException("injected") }, payload(4)) }
        assertEquals(3, ready(cache(dir))); assertTrue(dir.listFiles()!!.none { it.name.endsWith(".tmp") })
    }
    @Test fun failureBeforeAnchorRenamePreservesPriorAndRetry() = withDir { dir ->
        accept(cache(dir), payload(3)); ioFailure { accept(cache(dir) { if (it.fileName.toString() == "accepted.anchor") throw IOException("injected") }, payload(4)) }
        assertEquals(3, ready(cache(dir))); accept(cache(dir), payload(4)); assertEquals(4, ready(cache(dir)))
    }
    @Test fun interruptedFirstCommitFailsClosedWithOrphanRecord() = withDir { dir ->
        ioFailure { accept(cache(dir) { if (it.fileName.toString() == "accepted.anchor") throw IOException("injected") }, payload(3)) }
        blocked(cache(dir)); ioFailure { accept(cache(dir), payload(4)) }
    }
    @Test fun corruptedActiveRecordNeverFallsBackToOlderSlot() = withDir { dir ->
        accept(cache(dir), payload(3)); accept(cache(dir), payload(4)); File(dir, "catalogue-1.bin").writeBytes(byteArrayOf(1))
        blocked(cache(dir)); ioFailure { accept(cache(dir), payload(5)) }; ioFailure { restore(cache(dir), payload(3)) }
        restore(cache(dir), payload(4)); assertEquals(4, ready(cache(dir)))
    }
    @Test fun deletedAnchorDoesNotResetHistory() = withDir { dir ->
        accept(cache(dir), payload(3)); File(dir, "accepted.anchor").delete(); blocked(cache(dir))
        ioFailure { accept(cache(dir), payload(4)) }; ioFailure { restore(cache(dir), payload(3)) }
    }
    @Test fun deletedActiveRecordRequiresExactRecovery() = withDir { dir ->
        accept(cache(dir), payload(3)); File(dir, "catalogue-0.bin").delete(); blocked(cache(dir))
        ioFailure { restore(cache(dir), payload(4)) }; restore(cache(dir), payload(3)); assertEquals(3, ready(cache(dir)))
    }
    @Test fun modifiedSignatureRejectedOnLoad() = withDir { dir ->
        accept(cache(dir), payload(3)); val f = File(dir, "catalogue-0.bin"); val bytes = f.readBytes()
        bytes[bytes.lastIndex - 5] = 0; f.writeBytes(bytes); blocked(cache(dir))
    }
    @Test fun revokedPinBlocksPreviouslyAcceptedRecord() = withDir { dir ->
        accept(cache(dir), payload(3)); blocked(AuthenticatedCatalogueCache(dir, asset.toByteArray(), CatalogueTrustRing(emptyList())))
    }
    @Test fun corruptAndOversizeAnchorRejected() = withDir { dir ->
        accept(cache(dir), payload(3)); val f = File(dir, "accepted.anchor"); f.writeBytes(ByteArray(45)); blocked(cache(dir))
        f.writeBytes(ByteArray(44)); blocked(cache(dir))
    }
    @Test fun oversizeRecordRejectedBeforeParsing() = withDir { dir ->
        accept(cache(dir), payload(3)); File(dir, "catalogue-0.bin").writeBytes(ByteArray(2 * 1024 * 1024)); blocked(cache(dir))
    }
    @Test fun newBundledFloorBlocksOldCache() = withDir { dir ->
        accept(cache(dir), payload(3)); blocked(AuthenticatedCatalogueCache(dir, payload(4), ring))
    }
    @Test fun activeDownloadPolicyPreventsCommit() = withDir { dir ->
        val c = cache(dir); val different = entries.first().copy(summary = "Different snapshot")
        policyFailure { val b = payload(3); c.accept(b, signature(b), emptyList(), listOf(different)) }
        assertTrue(c.load() is AuthenticatedCatalogueCache.State.Fresh)
    }
}
