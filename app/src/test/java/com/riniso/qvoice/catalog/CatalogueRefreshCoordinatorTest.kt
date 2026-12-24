package com.riniso.qvoice.catalog

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import java.nio.file.Files
import java.nio.file.Path
import java.io.IOException
import org.junit.Test
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicReference
import com.riniso.qvoice.catalog.CatalogueRefreshCoordinator.Outcome
import com.riniso.qvoice.catalog.CatalogueRefreshCoordinator.Status
import com.riniso.qvoice.catalog.CatalogueRefreshCoordinator.Inventory
import java.io.File
import java.security.KeyPairGenerator
import java.security.MessageDigest
import java.security.Signature
import java.util.Base64

class CatalogueRefreshCoordinatorTest {
    companion object {
        private val pair by lazy { KeyPairGenerator.getInstance("RSA").apply { initialize(3072) }.generateKeyPair() }
        private val ring by lazy { CatalogueTrustRing(listOf(pair.public.encoded)) }
        private val keyId by lazy { MessageDigest.getInstance("SHA-256").digest(pair.public.encoded)
            .joinToString("") { (it.toInt() and 255).toString(16).padStart(2, '0') } }
    }
    private val asset = listOf(File("src/main/assets/catalog.json"), File("app/src/main/assets/catalog.json")).first { it.isFile }.readText()
    private val entries = RemoteCatalogueSchema.parseUntrusted(asset.toByteArray()).catalogue.entries
    /**
     * The version numbers in these cases were written when the bundled
     * catalogue was version 2; [shift] keeps them relative to whatever the
     * bundled version is now (1 = below it, 3 = the next one), so adding a
     * voice and bumping the catalogue doesn't break the policy tests.
     */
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
    private fun signed(v: Int) = payload(v).let { AuthenticatedCatalogue.verify(it, signature(it), ring) }
    private val empty = Inventory(emptyList(), emptyList())
    private fun withDir(block: (File) -> Unit) {
        val dir = Files.createTempDirectory("qvoice-refresh-test").toFile()
        try { block(dir) } finally { dir.deleteRecursively() }
    }
    private fun owner(c: AuthenticatedCatalogueCache, lock: Any = Any(), inv: () -> Inventory = { empty },
                      fetch: (() -> AuthenticatedCatalogue)? = { signed(3) }) =
        CatalogueRefreshCoordinator(asset.toByteArray(), c, lock, inv, fetch)
    private fun version(c: AuthenticatedCatalogueCache) = (c.load() as AuthenticatedCatalogueCache.State.Ready).catalogue.catalogue.version - shift
    private fun await(latch: CountDownLatch) { assertTrue(latch.await(10, TimeUnit.SECONDS)) }
    private fun duringFetch(c: AuthenticatedCatalogueCache, lock: Any = Any(), inv: () -> Inventory = { empty },
                            action: (CatalogueRefreshCoordinator) -> Unit): Outcome? {
        val started = CountDownLatch(1); val release = CountDownLatch(1)
        val result = AtomicReference<Outcome>(); val error = AtomicReference<Throwable>()
        val coord = owner(c, lock, inv) { started.countDown(); await(release); signed(4) }
        val worker = Thread { try { result.set(coord.refresh()) } catch (t: Throwable) { error.set(t) } }
        worker.start()
        try { await(started); action(coord) } finally { release.countDown(); worker.join(15000) }
        assertTrue(!worker.isAlive); error.get()?.let { throw AssertionError(it) }
        return result.get()
    }
    @Test fun disabledDoesNotLoadCacheOrInventory() = withDir { dir ->
        val c = cache(dir); accept(c, payload(3))
        val q = owner(c, inv = { error("not called") }, fetch = null)
        assertEquals(Status.DISABLED, q.initialize().status); assertEquals(2, (q.catalogue().version - shift))
        assertEquals(Outcome.DISABLED, q.refresh()); assertEquals(3, version(c))
    }
    @Test fun successfulCommitThenPublicationAndReplay() = withDir { dir ->
        val c = cache(dir); val q = owner(c)
        assertEquals(2, (q.initialize().version - shift)); assertEquals(Outcome.UPDATED, q.refresh())
        assertEquals(3, version(c)); assertEquals(3, (q.catalogue().version - shift)); assertTrue(q.view().remote)
        assertEquals(Outcome.UNCHANGED, q.refresh()); assertEquals(Status.UNCHANGED, q.view().status)
        assertEquals(3, (owner(cache(dir)).initialize().version - shift))
    }
    @Test fun networkFailurePreservesCommittedView() = withDir { dir ->
        val c = cache(dir); accept(c, payload(3)); val q = owner(c) { throw IOException("offline") }
        assertEquals(Outcome.FAILED, q.refresh()); assertEquals(3, (q.catalogue().version - shift))
        assertEquals(CatalogueRefreshCoordinator.Failure.RETRIEVAL, q.view().failure); assertEquals(3, version(c))
    }
    @Test fun concurrentRequestRejectedAndLockAvailableDuringFetch() = withDir { dir ->
        val c = cache(dir); val lock = Any()
        assertEquals(Outcome.UPDATED, duringFetch(c, lock) { q ->
            synchronized(lock) { assertEquals(Status.REFRESHING, q.view().status) }
            assertEquals(Outcome.BUSY, q.refresh()); assertTrue(c.load() is AuthenticatedCatalogueCache.State.Fresh)
        }); assertEquals(4, version(c))
    }
    @Test fun cancelledRequestCannotCommitOrOverlap() = withDir { dir ->
        val c = cache(dir); accept(c, payload(3))
        assertEquals(Outcome.CANCELLED, duringFetch(c) { q ->
            assertTrue(q.cancel()); assertEquals(Status.CANCELLING, q.view().status)
            assertTrue(!q.cancel()); assertEquals(Outcome.BUSY, q.refresh()); assertEquals(3, (q.catalogue().version - shift))
        }); assertEquals(3, version(c))
    }
    @Test fun closeRevokesPendingPublication() = withDir { dir ->
        val c = cache(dir); accept(c, payload(3))
        assertEquals(Outcome.CLOSED, duringFetch(c) { q ->
            q.close(); assertEquals(Status.CLOSED, q.view().status); assertEquals(2, (q.catalogue().version - shift))
            assertEquals(Outcome.CLOSED, q.refresh()); assertTrue(!q.cancel())
        }); assertEquals(3, version(c))
    }
    @Test fun freshInventoryCapturedAfterFetchUnderOwnerLock() = withDir { dir ->
        val c = cache(dir); val lock = Any(); var inv = empty
        val conflicting = entries.first().copy(summary = "active download changed")
        assertEquals(Outcome.FAILED, duringFetch(c, lock, { assertTrue(Thread.holdsLock(lock)); inv }) {
            synchronized(lock) { inv = Inventory(emptyList(), listOf(conflicting)) }
        }); assertTrue(c.load() is AuthenticatedCatalogueCache.State.Fresh)
    }
    @Test fun installedConflictPreventsCommit() = withDir { dir ->
        val c = cache(dir); val m = entries.first().manifest
        val q = owner(c, inv = { Inventory(listOf(m.copy(version = m.version + 1)), emptyList()) })
        assertEquals(Outcome.FAILED, q.refresh()); assertEquals(CatalogueRefreshCoordinator.Failure.UPDATE_POLICY, q.view().failure)
        assertTrue(c.load() is AuthenticatedCatalogueCache.State.Fresh)
    }
    @Test fun oldSignedCandidateRejectedWithoutChangingView() = withDir { dir ->
        val c = cache(dir); accept(c, payload(4)); val q = owner(c)
        assertEquals(Outcome.FAILED, q.refresh()); assertEquals(4, (q.catalogue().version - shift)); assertEquals(4, version(c))
    }
    @Test fun blockedCachePreventsFetchAndUsesBundled() = withDir { dir ->
        val c = cache(dir); accept(c, payload(3)); File(dir,"catalogue-0.bin").writeText("broken")
        val q = owner(c) { error("fetch must not run") }
        assertEquals(Status.BLOCKED, q.initialize().status); assertEquals(Outcome.BLOCKED, q.refresh())
        assertEquals(2, (q.catalogue().version - shift)); assertTrue(!q.view().remote)
    }
    @Test fun interruptedCommitPreservesOldCatalogue() = withDir { dir ->
        accept(cache(dir), payload(3)); val c = cache(dir) { path -> if (path.fileName.toString() == "accepted.anchor") throw IOException("injected") }
        val q = owner(c) { signed(4) }
        assertEquals(Outcome.FAILED, q.refresh()); assertEquals(3, (q.catalogue().version - shift)); assertEquals(3, version(c))
    }
    @Test fun failedFirstAnchorCommitBlocksRatherThanResetting() = withDir { dir ->
        val c = cache(dir) { path -> if (path.fileName.toString() == "accepted.anchor") throw IOException("injected") }
        val q = owner(c); assertEquals(Outcome.BLOCKED, q.refresh()); assertEquals(2, (q.catalogue().version - shift))
        assertTrue(c.load() is AuthenticatedCatalogueCache.State.Blocked); assertEquals(Outcome.BLOCKED, q.refresh())
    }
    @Test fun cacheLossDuringFetchCannotResetObservedHistory() = withDir { dir ->
        val c = cache(dir); accept(c, payload(3))
        assertEquals(Outcome.BLOCKED, duringFetch(c) { dir.listFiles()!!.forEach { f -> f.delete() } })
        assertTrue(c.load() is AuthenticatedCatalogueCache.State.Fresh)
    }
    @Test fun cachePublicationRechecksLiveInstalledInventory() = withDir { dir ->
        val c = cache(dir); accept(c, payload(3)); val m = entries.first().manifest
        val q = owner(c, inv = { Inventory(listOf(m.copy(version = m.version + 1)), emptyList()) })
        assertEquals(Status.BLOCKED, q.initialize().status); assertEquals(2, (q.catalogue().version - shift)); assertEquals(3, version(c))
    }
    @Test fun cancellationExceptionReleasesFlightAndAllowsRetry() = withDir { dir ->
        val c = cache(dir); var count = 0
        val q = owner(c) { if (++count == 1) throw java.util.concurrent.CancellationException(); signed(3) }
        assertEquals(Outcome.CANCELLED, q.refresh()); assertEquals(Status.CANCELLED, q.view().status)
        assertEquals(Outcome.UPDATED, q.refresh()); assertTrue(!q.cancel())
    }
    @Test fun catalogueSnapshotCannotMutateAuthenticatedPublication() = withDir { dir ->
        val q = owner(cache(dir)); assertEquals(Outcome.UPDATED, q.refresh())
        val copy = q.catalogue(); (copy.entries as MutableList<CatalogEntry>).clear()
        assertEquals(entries.size, q.catalogue().entries.size); assertEquals(3, q.view().version - shift)
    }
    @Test fun cacheReauthenticatesCandidateWithItsOwnTrustRing() = withDir { dir ->
        val c = AuthenticatedCatalogueCache(dir, asset.toByteArray(), CatalogueTrustRing(emptyList()))
        val q = owner(c)
        assertEquals(Outcome.FAILED, q.refresh())
        assertEquals(CatalogueRefreshCoordinator.Failure.AUTHENTICATION_OR_SCHEMA, q.view().failure)
        assertTrue(c.load() is AuthenticatedCatalogueCache.State.Fresh)
    }
    @Test fun inventoryFailureCannotCommitAndCanRetry() = withDir { dir ->
        val c = cache(dir); var broken = true
        val q = owner(c, inv = { if (broken) error("inventory unavailable") else empty })
        assertEquals(Outcome.FAILED, q.refresh())
        assertEquals(CatalogueRefreshCoordinator.Failure.STORAGE_OR_INVENTORY, q.view().failure)
        assertTrue(c.load() is AuthenticatedCatalogueCache.State.Fresh)
        broken = false
        assertEquals(Outcome.UPDATED, q.refresh()); assertEquals(3, version(c))
    }
}
