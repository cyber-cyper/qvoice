package com.riniso.qvoice.voices

import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import java.io.File
import java.io.IOException
import java.nio.file.Files

/** Actual directory renames, with injected failures at selected transaction boundaries. */
class VoiceRollbackTest {
    private val root = Files.createTempDirectory("qv-rollback").toFile()
    private val paths = QVoicePaths(root)
    private val target = paths.voiceDir("demo-voice")
    private val backup = rollbackDir(target)
    @After fun cleanup() { root.deleteRecursively() }

    private fun fill(dir: File, value: String): File = dir.apply {
        check(mkdirs() || isDirectory)
        File(this, "model").writeText(value)
    }
    private fun value(dir: File) = File(dir, "model").readText()
    private fun old() = fill(target, "old")
    private fun staged() = fill(paths.newStagingDir("demo-voice"), "new")
    private fun expectIo(action: () -> Unit) {
        try { action(); fail("expected IOException") } catch (_: IOException) { }
    }

    @Test fun successfulUpdateReplacesOldAndRetiresBackup() {
        old()
        swapIntoPlace(staged(), target, paths.stagingRoot)
        assertEquals("new", value(target))
        assertFalse(backup.exists())
        assertTrue(paths.stagingRoot.listFiles().orEmpty().isEmpty())
    }
    @Test fun cannotPreserveOldAbortsWithoutDeletingIt() {
        old()
        val new = staged()
        expectIo {
            swapIntoPlace(new, target, paths.stagingRoot) { from, to ->
                if (from == target) false else from.renameTo(to)
            }
        }
        assertEquals("old", value(target))
        assertEquals("new", value(new))
        assertFalse(backup.exists())
    }
    @Test fun failedPublicationRestoresOldImmediately() {
        old()
        val new = staged()
        expectIo {
            swapIntoPlace(new, target, paths.stagingRoot) { from, to ->
                if (from == new) false else from.renameTo(to)
            }
        }
        assertEquals("old", value(target))
        assertFalse(backup.exists())
    }
    @Test fun failedPublicationAndRestoreRetainBackupForStartup() {
        old()
        val new = staged()
        expectIo {
            swapIntoPlace(new, target, paths.stagingRoot) { from, to ->
                if (to == target) false else from.renameTo(to)
            }
        }
        assertFalse(target.exists())
        assertEquals("old", value(backup))
        QVoicePaths(root).clearStaging()
        assertEquals("old", value(target))
        assertFalse(backup.exists())
        assertFalse(new.exists())
    }
    @Test fun processInterruptedBeforePublicationRestoresOldBeforeCleanup() {
        old()
        val new = staged()
        assertTrue(target.renameTo(backup))
        QVoicePaths(root).clearStaging()
        assertEquals("old", value(target))
        assertFalse(backup.exists())
        assertFalse(new.exists())
        QVoicePaths(root).clearStaging()
        assertEquals("old", value(target))
    }
    @Test fun processInterruptedAfterPublicationKeepsNewAndRetiresOld() {
        old()
        assertTrue(target.renameTo(backup))
        assertTrue(staged().renameTo(target))
        QVoicePaths(root).clearStaging()
        assertEquals("new", value(target))
        assertFalse(backup.exists())
    }
    @Test fun failedRetirementDoesNotReportFailedPublicationOrDamageBackup() {
        old()
        swapIntoPlace(staged(), target, paths.stagingRoot) { from, to ->
            if (from == backup) false else from.renameTo(to)
        }
        assertEquals("new", value(target))
        assertEquals("old", value(backup))
        QVoicePaths(root).clearStaging()
        assertEquals("new", value(target))
        assertFalse(backup.exists())
    }
    @Test fun subsequentUpdateResolvesInterruptedPriorUpdateFirst() {
        old()
        assertTrue(target.renameTo(backup))
        swapIntoPlace(staged(), target, paths.stagingRoot)
        assertEquals("new", value(target))
        assertFalse(backup.exists())
    }
    @Test fun failedBackupRetirementBlocksFurtherReplacement() {
        old()
        fill(backup, "previous")
        val new = staged()
        expectIo {
            swapIntoPlace(new, target, paths.stagingRoot) { from, to ->
                if (from == backup) false else from.renameTo(to)
            }
        }
        assertEquals("old", value(target))
        assertEquals("previous", value(backup))
        assertEquals("new", value(new))
    }
    @Test fun recoveryBeforeDeletionPreventsResurrection() {
        old()
        fill(backup, "previous")
        recoverSwap(target, paths.stagingRoot)
        assertTrue(target.deleteRecursively())
        QVoicePaths(root).clearStaging()
        assertFalse(target.exists())
        assertFalse(backup.exists())
    }
    @Test fun firstInstallFailureDoesNotPublishOrCreateRollback() {
        val new = staged()
        expectIo { swapIntoPlace(new, target, paths.stagingRoot) { _, _ -> false } }
        assertFalse(target.exists())
        assertFalse(backup.exists())
    }
    @Test fun sharedDataRecoveryWorksAlongsideVoiceRecovery() {
        old()
        assertTrue(target.renameTo(backup))
        val shared = fill(paths.espeakDataDir, "old-shared")
        assertTrue(shared.renameTo(rollbackDir(shared)))
        QVoicePaths(root).clearStaging()
        assertEquals("old", value(target))
        assertEquals("old-shared", value(shared))
        assertFalse(rollbackDir(shared).exists())
    }
    @Test fun failedRecoveryLeavesBackupForAnotherAttempt() {
        old()
        assertTrue(target.renameTo(backup))
        expectIo { recoverSwap(target, paths.stagingRoot) { _, _ -> false } }
        assertEquals("old", value(backup))
        assertFalse(target.exists())
        QVoicePaths(root).clearStaging()
        assertEquals("old", value(target))
    }
}
