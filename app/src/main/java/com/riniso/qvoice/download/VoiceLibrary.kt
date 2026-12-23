package com.riniso.qvoice.download

import android.util.Log
import com.riniso.qvoice.catalog.Catalog
import com.riniso.qvoice.catalog.CatalogEntry
import com.riniso.qvoice.catalog.CatalogueRefreshCoordinator
import com.riniso.qvoice.catalog.isBasic
import com.riniso.qvoice.engine.EngineHost
import com.riniso.qvoice.voices.ArchiveInstaller
import com.riniso.qvoice.voices.BasicVoiceInstaller
import com.riniso.qvoice.voices.BasicVoices
import com.riniso.qvoice.voices.InstalledVoice
import com.riniso.qvoice.voices.QVoicePaths
import com.riniso.qvoice.voices.VoiceManifest
import com.riniso.qvoice.voices.VoiceStore
import com.riniso.qvoice.voices.recoverSwap
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.File
import java.io.IOException
import java.util.UUID

/** What the voice library shows for one voice pack. */
sealed interface PackState {
    data object Available : PackState
    data class Downloading(val phase: DownloadPhase, val downloaded: Long, val total: Long) : PackState
    /** Download is complete, but Android has not accepted the installation job. */
    data object WaitingToInstall : PackState
    data class Installing(val phase: ArchiveInstaller.Phase, val fraction: Float) : PackState
    data class Installed(val updateAvailable: Boolean) : PackState
    data class Failed(val problem: Problem) : PackState
    data object Deleting : PackState
}

/** One voice pack: a catalogue entry, an installed voice, or both (installed from the catalogue). */
data class PackItem(
    val id: String,
    val entry: CatalogEntry?,
    val installed: InstalledVoice?,
    val state: PackState,
    val downloadId: Long? = null,
) {
    /** What to show: the installed version if there is one. */
    val manifest: VoiceManifest get() = installed?.manifest ?: entry!!.manifest
    val bundled: Boolean get() = installed?.bundled == true
}

/**
 * Downloads, installs and deletes voice packs, and publishes their state for
 * the voice library screen.
 *
 * Nothing here is the source of truth: installed voices come from the
 * filesystem ([VoiceStore]), download progress from DownloadManager
 * ([Downloads]); the library only remembers which download belongs to which
 * voice and the last problem ([LibraryPrefs]). So a killed process, a reboot
 * or a download removed from Android's Downloads app all converge on the
 * next [refresh].
 *
 * The flow: [download] -> DownloadManager -> (broadcast or [refresh] sees it
 * finish) -> [scheduleInstall] (an install job) -> [installDownloaded] on the
 * job's thread -> [VoiceStore.refresh] -> the TTS service sees the voice.
 *
 * Threads: actions come from the UI, installs from the job's thread, refresh
 * from a poller; [lock] guards the in-memory state. Methods that do I/O or
 * IPC say so; call them off the main thread.
 */
class VoiceLibrary(
    private val catalog: () -> Catalog,
    private val store: VoiceStore,
    private val downloads: Downloads,
    private val prefs: LibraryPrefs,
    private val installer: ArchiveInstaller,
    private val basicInstaller: BasicVoiceInstaller,
    private val engine: EngineHost,
    private val paths: QVoicePaths,
    private val scheduleInstall: (String, Long) -> Boolean,
    private val freeBytes: (File) -> Long = { it.usableSpace },
    private val monotonicMillis: () -> Long = { System.nanoTime() / 1_000_000L },
    private val lock: Any = Any(),
) {
    enum class InstallOutcome { INSTALLED, NOTHING_TO_DO, RETRY_LATER, FAILED }

    private val installing = HashMap<String, PackState.Installing>()
    private val deleting = HashSet<String>()
    private val scheduled = HashMap<String, Long>()
    private data class ScheduleRetry(val id: Long, val failedAt: Long, val delayMillis: Long)
    private val scheduleRetries = HashMap<String, ScheduleRetry>()
    private var refreshSequence = 0L
    private var appliedRefresh = 0L
    private var statuses: Map<String, DownloadProgress> = emptyMap()

    private val _items = MutableStateFlow<List<PackItem>>(emptyList())
    val items: StateFlow<List<PackItem>> = _items.asStateFlow()

    init {
        store.addListener { publish() }
    }

    /** Space a download needs: the archive and the unpacked voice exist side by side while installing. */
    fun bytesNeeded(entry: CatalogEntry): Long =
        entry.download.size + entry.installedSize + ArchiveInstaller.SPACE_MARGIN

    fun freeSpace(): Long = freeBytes(paths.filesDir)

    fun hasSpaceFor(entry: CatalogEntry): Boolean = freeSpace() >= bytesNeeded(entry)

    /**
     * Starts downloading [voiceId] (IPC). [allowMetered] false makes a large
     * download wait for Wi-Fi.
     * @return the problem that prevented it, or null when started or already busy.
     */
    fun download(voiceId: String, allowMetered: Boolean, expectedEntry: CatalogEntry? = null): Problem? = synchronized(lock) {
        // A duplicate tap must not replace a live attempt or its archive.
        if (prefs.downloadId(voiceId) != null || voiceId in installing || voiceId in deleting) return@synchronized null
        val entry = catalog().find(voiceId) ?: return@synchronized Problem.GONE
        // The user may have confirmed a different size, archive or licence in an old dialog.
        if (expectedEntry != null && entry != expectedEntry) return@synchronized fail(voiceId, Problem.CATALOGUE_CHANGED)
        if (entry.isBasic) return@synchronized addBasic(entry)
        if (downloads.folder() == null) return@synchronized fail(voiceId, Problem.NO_STORAGE)
        if (!hasSpaceFor(entry)) return@synchronized fail(voiceId, Problem.NO_SPACE)
        // Each attempt owns its own file, even if removing an old Android row failed.
        val fileName = "$voiceId-${UUID.randomUUID()}.${entry.download.format.key}"
        val id = try {
            downloads.enqueue(entry.download.url, fileName, entry.manifest.displayName, allowMetered)
        } catch (e: Exception) {
            return@synchronized fail(voiceId, Problem.NO_STORAGE)
        }
        prefs.setDownloadId(voiceId, id)
        prefs.setProblem(voiceId, null)
        statuses = statuses + (voiceId to DownloadProgress(DownloadPhase.QUEUED, 0, entry.download.size, 0))
        publish()
        null
    }

    /**
     * A Basic voice (D-070) is added on the spot: its folder is written and
     * the voice store refreshed, so the TTS service offers it at once. No
     * download, so no download id, no install job, nothing to cancel.
     */
    private fun addBasic(entry: CatalogEntry): Problem? {
        val language = BasicVoices.find(entry.id) ?: return fail(entry.id, Problem.GONE)
        try {
            basicInstaller.install(language)
        } catch (_: IOException) {
            return fail(entry.id, Problem.INSTALL)
        }
        prefs.setProblem(entry.id, null)
        store.refresh()
        publish()
        return null
    }

    /** Stops only the attempt shown by the caller, never a replacement or active install. */
    fun cancel(voiceId: String, expectedId: Long) {
        synchronized(lock) {
            if (prefs.downloadId(voiceId) != expectedId || voiceId in installing) return
            clearAttempt(voiceId, expectedId, null)
            runCatching { downloads.remove(expectedId) }
            publish()
        }
    }

    fun dismissProblem(voiceId: String) {
        synchronized(lock) {
            prefs.setProblem(voiceId, null)
            publish()
        }
    }

    /**
     * Removes a downloaded voice (blocks: waits for a running synthesis or
     * install). Bundled voices can't be removed.
     *
     * Order matters: the folder is moved away first (atomic; new loads now
     * fail cleanly instead of reading half-deleted files), the voice list is
     * refreshed so nothing selects it, then its loaded model is released —
     * EngineHost waits for a synthesis using it to finish — and only then are
     * the files deleted.
     */
    fun delete(voiceId: String) {
        val voice = store.find(voiceId) ?: return
        if (voice.bundled) return
        synchronized(lock) {
            if (prefs.downloadId(voiceId) != null || voiceId in installing || !deleting.add(voiceId)) return
        }
        publish()
        try {
            val trash = synchronized(paths.installLock) {
                val dir = paths.voiceDir(voiceId)
                recoverSwap(dir, paths.stagingRoot)
                if (!dir.exists()) return@synchronized null
                paths.stagingRoot.mkdirs()
                val aside = File(paths.stagingRoot, "trash-$voiceId-${System.nanoTime()}")
                if (dir.renameTo(aside)) {
                    aside
                } else {
                    throw IOException("could not move voice for deletion: ${dir.path}")
                }
            }
            store.refresh()
            engine.release(voiceId)
            trash?.deleteRecursively()
            prefs.setProblem(voiceId, null)
        } catch (_: IOException) {
            // Keep the active directory/rollback intact if storage refuses a rename.
            prefs.setProblem(voiceId, Problem.INSTALL)
        } finally {
            synchronized(lock) { deleting -= voiceId }
            publish()
        }
    }

    /**
     * Re-reads every tracked download (IPC): records failures, forgets
     * downloads Android no longer knows, and hands finished ones to the
     * install job. Called by the voice screen's poller, the download-complete
     * broadcast and at app start.
     */
    fun refresh(onlyIfTracked: Boolean = false) {
        val (sequence, tracked) = synchronized(lock) {
            val attempts = prefs.trackedDownloads()
            // Idle visible-screen polls need not rebuild the entire catalogue.
            // Explicit/startup refresh and the store listener still publish.
            if (onlyIfTracked && attempts.isEmpty()) return
            ++refreshSequence to attempts
        }
        val found = try {
            if (tracked.isEmpty()) emptyMap() else downloads.query(tracked.values)
        } catch (e: Exception) {
            // A failed lookup is not evidence of deletion (25B).
            publish()
            return
        }
        synchronized(lock) {
            // A newer successful observation already won, including for the same ID.
            if (sequence <= appliedRefresh) return
            appliedRefresh = sequence
            for ((voiceId, id) in tracked) {
                if (prefs.downloadId(voiceId) != id || voiceId in installing) continue
                val progress = found[id]
                when {
                    progress == null -> clearAttempt(voiceId, id, null)
                    progress.phase == DownloadPhase.FAILED -> {
                        // The reason is DownloadManager's ERROR_* code or the HTTP
                        // status: logged, because the message shown is only a summary.
                        Log.w(TAG, "download of $voiceId failed, DownloadManager reason ${progress.reason}")
                        clearAttempt(voiceId, id, DownloadStates.problemOf(progress.reason))
                        runCatching { downloads.remove(id) }
                    }
                    else -> {
                        statuses = statuses + (voiceId to progress)
                        if (progress.phase == DownloadPhase.DONE && scheduled[voiceId] != id) {
                            tryScheduleInstall(voiceId, id)
                        }
                    }
                }
            }
            publish()
        }
    }

    /** Caller holds lock. Only a confirmed enqueue owns a reservation. A failed
     * enqueue retains the downloaded file and is retried on a later refresh.
     * Backoff is per attempt, monotonic and capped; no background timer is created.
     */
    private fun tryScheduleInstall(voiceId: String, id: Long) {
        val previous = scheduleRetries[voiceId]?.takeIf { it.id == id }
        if (previous != null && monotonicMillis() - previous.failedAt < previous.delayMillis) return
        val accepted = try {
            scheduleInstall(voiceId, id)
        } catch (e: Exception) {
            false
        }
        if (accepted) {
            scheduled[voiceId] = id
            scheduleRetries.remove(voiceId)
        } else {
            val delay = previous?.let { (it.delayMillis * 2).coerceAtMost(60_000L) } ?: 5_000L
            scheduleRetries[voiceId] = ScheduleRetry(id, monotonicMillis(), delay)
        }
    }

    /** From the download-complete broadcast (IPC). Ignores downloads that aren't QVoice voices. */
    fun onDownloadComplete(downloadId: Long) {
        if (downloadId in prefs.trackedDownloads().values) refresh()
    }

    /**
     * Installs a finished download (blocks for up to a minute or two; runs on
     * the install job's thread). [isCancelled] turns true when Android stops
     * the job; the download is kept and the job retried later.
     */
    fun installDownloaded(voiceId: String, expectedId: Long, isCancelled: () -> Boolean = { false }): InstallOutcome {
        val id = expectedId
        synchronized(lock) {
            if (prefs.downloadId(voiceId) != id) return InstallOutcome.NOTHING_TO_DO
            if (voiceId in installing || isCancelled()) return InstallOutcome.RETRY_LATER
        }
        var claimed = false
        var retry = false
        try {
            val progress = try {
                downloads.query(listOf(id))[id]
            } catch (e: Exception) {
                if (synchronized(lock) { prefs.downloadId(voiceId) != id }) {
                    return InstallOutcome.NOTHING_TO_DO
                }
                retry = true
                return InstallOutcome.RETRY_LATER
            }
            // Failures and vanished downloads are refresh()'s job.
            synchronized(lock) {
                if (prefs.downloadId(voiceId) != id) return InstallOutcome.NOTHING_TO_DO
                if (voiceId in installing || isCancelled()) {
                    retry = true
                    return InstallOutcome.RETRY_LATER
                }
            }
            if (progress?.phase != DownloadPhase.DONE) return InstallOutcome.NOTHING_TO_DO
            val file = try {
                downloads.localFile(id)
            } catch (e: Exception) {
                if (synchronized(lock) { prefs.downloadId(voiceId) != id }) {
                    return InstallOutcome.NOTHING_TO_DO
                }
                retry = true
                return InstallOutcome.RETRY_LATER
            }
            val entry = synchronized(lock) {
                // The lookups above may have overlapped a cancellation or retry.
                if (prefs.downloadId(voiceId) != id) return InstallOutcome.NOTHING_TO_DO
                if (voiceId in installing || isCancelled()) {
                    retry = true
                    return InstallOutcome.RETRY_LATER
                }
                val current = catalog().find(voiceId)
                if (current == null || file == null) {
                    finishAttempt(voiceId, id, Problem.INSTALL)
                    return InstallOutcome.FAILED
                }
                installing[voiceId] = PackState.Installing(ArchiveInstaller.Phase.VERIFYING, 0f)
                claimed = true
                current
            }
            publish()
            try {
                installer.install(checkNotNull(entry), checkNotNull(file), { phase, done, total -> onProgress(voiceId, phase, done, total) }, isCancelled)
            } catch (e: ArchiveInstaller.InstallException) {
                if (e.failure == ArchiveInstaller.Failure.CANCELLED || isCancelled()) {
                    retry = true
                    return InstallOutcome.RETRY_LATER
                }
                finishAttempt(voiceId, id, when (e.failure) {
                    ArchiveInstaller.Failure.CHECKSUM -> Problem.CHECKSUM
                    ArchiveInstaller.Failure.NO_SPACE -> Problem.NO_SPACE
                    else -> Problem.INSTALL
                })
                return InstallOutcome.FAILED
            } catch (t: Throwable) {
                if (isCancelled()) {
                    retry = true
                    return InstallOutcome.RETRY_LATER
                }
                // Drop a permanently failing archive rather than scheduling forever.
                finishAttempt(voiceId, id, Problem.INSTALL)
                return InstallOutcome.FAILED
            }
            engine.release(voiceId)
            finishAttempt(voiceId, id, null)
            store.refresh()
            return InstallOutcome.INSTALLED
        } finally {
            synchronized(lock) {
                if (claimed) installing -= voiceId
                // Never release another attempt's reservation or an active worker's.
                if (!retry && voiceId !in installing && scheduled[voiceId] == id) scheduled.remove(voiceId)
                publish()
            }
        }
    }

    /** Conservative live admission boundary: never infer an active archive's exact
     * metadata from a newer catalogue. The existing preferences persist only IDs.
     * Called by the coordinator under the SAME owner lock, on a background thread.
     * Until durable entry pinning exists, all tracked/claimed/deleting work blocks
     * remote admission. No scan or filesystem mutation is initiated here. */
    internal fun catalogueInventory(): CatalogueRefreshCoordinator.Inventory = synchronized(lock) {
        check(store.awaitFirstScan(0)) { "Voice inventory not initialized" }
        check(prefs.trackedDownloads().isEmpty() && installing.isEmpty() && deleting.isEmpty()) {
            "Voice operation in progress"
        }
        check(store.lastScanProblems.isEmpty()) { "Voice inventory needs review" }
        CatalogueRefreshCoordinator.Inventory(store.voices().map { it.manifest }, emptyList())
    }

    /** Rebuilds [items] from memory, the voice store and the last download states. No I/O beyond prefs. */
    fun publish() {
        synchronized(lock) { _items.value = snapshot() }
    }

    internal fun snapshot(): List<PackItem> {
        synchronized(lock) {
            val entries = catalog().entries
            val voices = store.voices()
            val out = ArrayList<PackItem>(entries.size + voices.size)
            for (entry in entries) {
                val installed = voices.firstOrNull { it.id == entry.id }
                out += PackItem(entry.id, entry, installed, stateOf(entry, installed), prefs.downloadId(entry.id))
            }
            val listed = entries.map { it.id }.toSet()
            for (voice in voices) {
                if (voice.id in listed) continue
                // Bundled, or installed from an older catalogue.
                val state = if (voice.id in deleting) PackState.Deleting else PackState.Installed(updateAvailable = false)
                out += PackItem(voice.id, null, voice, state)
            }
            return out
        }
    }

    private fun stateOf(entry: CatalogEntry, installed: InstalledVoice?): PackState {
        val id = entry.id
        if (id in deleting) return PackState.Deleting
        installing[id]?.let { return it }
        statuses[id]?.let { p ->
            return if (p.phase == DownloadPhase.DONE) {
                if (scheduled[id] != null && scheduled[id] == prefs.downloadId(id)) {
                    PackState.Installing(ArchiveInstaller.Phase.VERIFYING, 0f)
                } else {
                    PackState.WaitingToInstall
                }
            } else {
                PackState.Downloading(p.phase, p.downloaded, if (p.total > 0) p.total else entry.download.size)
            }
        }
        // After a process restart, there may be a persisted ID but no progress yet.
        // Until a successful refresh resolves it, keep it cancellable rather than
        // presenting it as available for a second download.
        if (prefs.downloadId(id) != null) {
            return PackState.Downloading(DownloadPhase.RETRYING, 0, entry.download.size)
        }
        prefs.problem(id)?.let { return PackState.Failed(it) }
        if (installed != null) return PackState.Installed(installed.manifest.version < entry.manifest.version)
        return PackState.Available
    }

    private fun onProgress(voiceId: String, phase: ArchiveInstaller.Phase, done: Long, total: Long) {
        val fraction = if (total > 0) (done.toDouble() / total).toFloat().coerceIn(0f, 1f) else 0f
        val changed = synchronized(lock) {
            val last = installing[voiceId]
            // Whole percents only: a progress bar needs no more, and each
            // publish rebuilds the list.
            if (last != null && last.phase == phase && (fraction * 100).toInt() == (last.fraction * 100).toInt()) {
                false
            } else {
                installing[voiceId] = PackState.Installing(phase, fraction)
                true
            }
        }
        if (changed) publish()
    }

    /** Caller holds lock; no-op for an obsolete attempt. */
    private fun clearAttempt(voiceId: String, id: Long, problem: Problem?): Boolean {
        if (prefs.downloadId(voiceId) != id) return false
        prefs.setDownloadId(voiceId, null)
        prefs.setProblem(voiceId, problem)
        statuses = statuses - voiceId
        if (scheduled[voiceId] == id) scheduled.remove(voiceId)
        if (scheduleRetries[voiceId]?.id == id) scheduleRetries.remove(voiceId)
        return true
    }

    private fun finishAttempt(voiceId: String, id: Long, problem: Problem?) {
        synchronized(lock) {
            if (clearAttempt(voiceId, id, problem)) runCatching { downloads.remove(id) }
        }
    }

    private fun fail(voiceId: String, problem: Problem): Problem {
        prefs.setProblem(voiceId, problem)
        publish()
        return problem
    }
}

private const val TAG = "QVoice.Library"
