package com.riniso.qvoice.reader

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

class ReaderStartupTest {
    private val saved = ReaderMemory.Saved(listOf("One.", "Two."), 1, 0, false)
    private val share = "android.intent.action.SEND"
    private val clipboard = ReaderLaunchPolicy.ACTION_READ_CLIPBOARD

    @Test
    fun delayedReadRunsOffOwnerThreadAndPublishesOnlyAfterApply() = runBlocking {
        val startup = ReaderStartup(Dispatchers.IO)
        val owner = Thread.currentThread()
        val reading = CompletableDeferred<Unit>()
        val release = CountDownLatch(1)
        var applied = false
        val job = launch {
            startup.restore(load = {
                check(Thread.currentThread() !== owner)
                reading.complete(Unit)
                check(release.await(5, TimeUnit.SECONDS))
                saved
            }, apply = {
                assertEquals(owner, Thread.currentThread())
                assertFalse(startup.ready.value)
                assertEquals(saved, it)
                applied = true
            }, onFailure = { throw AssertionError(it) })
        }
        try {
            withTimeout(5_000) { reading.await() }
            assertFalse(startup.ready.value)
            assertFalse(applied)
            // A second request must not start a competing read.
            startup.restore({ error("duplicate") }, { error("duplicate apply") }, { throw AssertionError(it) })
            assertFalse(startup.ready.value)
        } finally {
            release.countDown()
        }
        job.join()
        assertTrue(applied)
        assertTrue(startup.ready.value)
    }

    @Test
    fun missingMemoryStillUnblocksReader() = runBlocking {
        val startup = ReaderStartup()
        startup.restore({ null }, { error("no saved text") }, { throw AssertionError(it) })
        assertTrue(startup.ready.value)
    }

    @Test
    fun readFailureUnblocksWithoutApplyingInvalidState() = runBlocking {
        val startup = ReaderStartup()
        var reported = false
        startup.restore({ throw IllegalStateException("read failed") }, { error("invalid apply") }, {
            reported = true
        })
        assertTrue(reported)
        assertTrue(startup.ready.value)
    }

    @Test
    fun latestIntentWinsAndIsConsumedOnce() {
        val pending = PendingReaderLaunch<String>()
        pending.replace("old", share, fresh = true)
        pending.replace("new", share, fresh = true)
        assertTrue(pending.hasPendingShareFor("new"))
        assertFalse(pending.hasPendingShareFor("old"))
        assertEquals("new", pending.take()?.payload)
        assertNull(pending.take())
    }

    @Test
    fun backgroundingDismissesClipboardAndRevokesDeferredAutoplay() {
        val pending = PendingReaderLaunch<String>()
        pending.replace("copy", clipboard, fresh = true)
        pending.onHidden()
        assertNull(pending.take())
        pending.replace("supplied text", share, fresh = true)
        pending.onHidden()
        val request = pending.take()!!
        assertEquals("supplied text", request.payload)
        assertFalse(request.fresh)
        assertTrue(request.forceLoad)
    }

    @Test
    fun recreatedShareOnlyForcesSilentLoadIfPreviouslyUnconsumed() {
        val pending = PendingReaderLaunch<String>()
        pending.replace("old", share, fresh = false)
        assertFalse(pending.hasPendingShareFor("old"))
        pending.replace("new", share, fresh = false, forceLoad = true)
        assertTrue(pending.hasPendingShareFor("new"))
        val request = pending.take()!!
        assertFalse(request.fresh)
        assertTrue(request.forceLoad)
        assertFalse(pending.hasPendingShareFor("new"))
    }
}
