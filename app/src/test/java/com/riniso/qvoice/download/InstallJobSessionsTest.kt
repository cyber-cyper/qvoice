package com.riniso.qvoice.download

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

class InstallJobSessionsTest {
    @Test fun stoppedGenerationNeverRevives() {
        val sessions = InstallJobSessions()
        val first = sessions.start()
        sessions.stop()
        val second = sessions.start()
        assertFalse(sessions.isCurrent(first))
        assertTrue(sessions.isCurrent(second))
        assertNull(sessions.whileCurrent(first) { "stale dequeue" })
        assertEquals("current", sessions.whileCurrent(second) { "current" })
    }
    @Test fun staleFinishCannotRetireReplacement() {
        val sessions = InstallJobSessions()
        val first = sessions.start()
        val second = sessions.start()
        sessions.finish(first) { error("stale finish") }
        assertTrue(sessions.isCurrent(second))
        var calls = 0
        sessions.finish(second) { calls++ }
        sessions.finish(second) { calls++ }
        assertEquals(1, calls)
        assertFalse(sessions.isCurrent(second))
    }
    @Test fun stopRestartWhileWorkerIsBlockedPreventsOldAcknowledgement() {
        val sessions = InstallJobSessions()
        val first = sessions.start()
        val entered = CountDownLatch(1)
        val resume = CountDownLatch(1)
        val pool = Executors.newSingleThreadExecutor()
        try {
            val old = pool.submit<Boolean> {
                entered.countDown()
                check(resume.await(5, TimeUnit.SECONDS))
                sessions.whileCurrent(first) { true } ?: false
            }
            assertTrue(entered.await(5, TimeUnit.SECONDS))
            sessions.stop()
            val second = sessions.start()
            resume.countDown()
            assertFalse(old.get(5, TimeUnit.SECONDS))
            assertTrue(sessions.isCurrent(second))
        } finally {
            resume.countDown()
            pool.shutdownNow()
        }
    }
}
