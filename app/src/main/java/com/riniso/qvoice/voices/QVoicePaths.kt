package com.riniso.qvoice.voices

import java.io.File
import java.io.IOException
import java.util.UUID

/**
 * Every on-disk location QVoice uses, in one place.
 *
 * All of it lives under the app's private `filesDir` so that staging folders
 * and final folders sit on the same filesystem. Individual renames are atomic;
 * the two-rename replacement is recoverable, not a single atomic operation.
 *
 * ```
 * files/
 *   voices/<voiceId>/            one folder per downloaded voice (built-in
 *                                voices are read from the APK's assets)
 *       qvoice-voice.json        written last; no manifest = not installed
 *   shared/espeak-ng-data/       the single espeak-ng data copy (see EspeakData.SHARED)
 *       .qvoice-data-version     marker naming which data build is present
 *   voices/.qvoice-rollback-<id>   previous voice during a replacement
 *   shared/.qvoice-rollback-espeak-ng-data  previous shared data
 *   staging/                     disposable installs/trash; wiped on start-up
 * ```
 */
class QVoicePaths(val filesDir: File) {
    val voicesDir: File = File(filesDir, "voices")
    val sharedDir: File = File(filesDir, "shared")
    val espeakDataDir: File = File(sharedDir, "espeak-ng-data")
    val stagingRoot: File = File(filesDir, "staging")

    /**
     * Held by every installer for the whole of an install (extract, verify,
     * swap) and by [clearStaging]. Without it, start-up cleanup could delete
     * a staging folder that the first synthesis request is filling right now
     * (the eSpeak NG data copy can start from the TTS service before the
     * background cleanup has run). Voice downloads must take it too.
     */
    val installLock = Any()

    fun voiceDir(voiceId: String): File = File(voicesDir, voiceId)

    /** A fresh, empty staging folder for one install attempt. */
    fun newStagingDir(label: String): File {
        stagingRoot.mkdirs()
        var dir: File
        do {
            dir = File(stagingRoot, "$label-${System.nanoTime()}")
        } while (dir.exists())
        dir.mkdirs()
        return dir
    }

    /** Recover interrupted replacements before deleting disposable staging files. */
    fun clearStaging() {
        synchronized(installLock) {
            var failure: IOException? = null
            for (parent in listOf(voicesDir, sharedDir)) {
                for (backup in parent.listFiles().orEmpty()) {
                    if (!backup.name.startsWith(ROLLBACK_PREFIX)) continue
                    val name = backup.name.removePrefix(ROLLBACK_PREFIX)
                    // Only the reserved sibling naming scheme is recoverable.
                    if (name.isBlank() || name.startsWith(".")) continue
                    try {
                        recoverSwap(File(parent, name), stagingRoot)
                    } catch (e: IOException) {
                        val previous = failure
                        if (previous == null) failure = e else previous.addSuppressed(e)
                    }
                }
            }
            stagingRoot.listFiles()?.forEach { it.deleteRecursively() }
            failure?.let { throw it }
        }
    }
}

private const val ROLLBACK_PREFIX = ".qvoice-rollback-"

internal fun rollbackDir(target: File): File =
    File(requireNotNull(target.parentFile), "$ROLLBACK_PREFIX${target.name}")

/** Retire the intact backup by rename before any recursive deletion. A failed
 * retirement leaves the complete backup available for a later recovery. */
private fun retireBackup(backup: File, stagingRoot: File, move: (File, File) -> Boolean) {
    stagingRoot.mkdirs()
    val trash = File(stagingRoot, "trash-committed-${UUID.randomUUID()}")
    if (!move(backup, trash)) throw IOException("could not retire rollback ${backup.path}")
    trash.deleteRecursively() // disposable, even if cleanup is incomplete
}

/**
 * Resolve a prior swap under installLock. If publication never completed,
 * restore the old directory. If it completed, keep the new directory and
 * retire the old one. A failed rename leaves both existing directories alone.
 * Call before any deliberate deletion so recovery cannot resurrect it.
 */
internal fun recoverSwap(
    target: File,
    stagingRoot: File,
    move: (File, File) -> Boolean = { from, to -> from.renameTo(to) },
) {
    val backup = rollbackDir(target)
    if (!backup.exists()) return
    if (!target.exists()) {
        if (!move(backup, target)) throw IOException("could not restore rollback ${backup.path}")
    } else {
        retireBackup(backup, stagingRoot, move)
    }
}

/**
 * Replace a fully prepared directory under installLock. Never delete the
 * active directory as a fallback. The reserved backup is outside staging,
 * so startup cleanup cannot erase it before recovery. A failed publish
 * attempts immediate restoration; if that also fails, keep the backup for
 * the next startup or install. After publication, failed backup retirement
 * is not an installation failure. This protects process-interruption and
 * rename failures, not storage corruption or power-loss durability.
 */
internal fun swapIntoPlace(
    staged: File,
    target: File,
    stagingRoot: File,
    move: (File, File) -> Boolean = { from, to -> from.renameTo(to) },
) {
    target.parentFile?.mkdirs()
    recoverSwap(target, stagingRoot, move)
    val backup = rollbackDir(target)
    if (target.exists() && !move(target, backup)) {
        throw IOException("could not preserve previous ${target.path}")
    }
    if (!move(staged, target)) {
        val failure = IOException("could not move ${staged.name} into ${target.path}")
        try {
            recoverSwap(target, stagingRoot, move)
        } catch (e: IOException) {
            failure.addSuppressed(e)
        }
        throw failure
    }
    // Commit: target is the fully staged directory. Keep a recoverable
    // backup on retirement failure; retry retirement on the next recovery.
    if (backup.exists()) {
        try {
            retireBackup(backup, stagingRoot, move)
        } catch (_: IOException) {
            // Do not report a successful publication as failed.
        }
    }
}
