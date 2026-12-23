package com.riniso.qvoice.download

import com.riniso.qvoice.TestFiles
import com.riniso.qvoice.catalog.ArchiveFormat
import com.riniso.qvoice.catalog.Catalog
import com.riniso.qvoice.catalog.CatalogEntry
import com.riniso.qvoice.catalog.DownloadInfo
import com.riniso.qvoice.engine.EngineHost
import com.riniso.qvoice.engine.SpeechModel
import com.riniso.qvoice.voices.ArchiveInstaller
import com.riniso.qvoice.voices.BundledVoice
import com.riniso.qvoice.voices.BundledVoices
import com.riniso.qvoice.voices.QVoicePaths
import com.riniso.qvoice.voices.VoiceFiles
import com.riniso.qvoice.voices.VoiceManifest
import com.riniso.qvoice.voices.VoiceManifestJson
import com.riniso.qvoice.voices.rollbackDir
import com.riniso.qvoice.voices.VoiceStore
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

class VoiceLibraryTest {

    /** DownloadManager stand-in: the test moves downloads through their states. */
    private inner class FakeDownloads : Downloads {
        val states = HashMap<Long, DownloadProgress>()
        val files = HashMap<Long, File>()
        val removed = ArrayList<Long>()
        var nextId = 100L
        var allowMeteredSeen: Boolean? = null
        var queryUnavailable = false
        var fileLookupUnavailable = false
        var afterQuery: (() -> Unit)? = null
        var afterFileLookup: (() -> Unit)? = null

        override fun folder(): File = downloadsDir

        override fun enqueue(url: String, fileName: String, title: String, allowMetered: Boolean): Long {
            allowMeteredSeen = allowMetered
            val id = nextId++
            states[id] = DownloadProgress(DownloadPhase.QUEUED, 0, -1, 0)
            files[id] = File(downloadsDir, fileName)
            return id
        }

        override fun query(ids: Collection<Long>): Map<Long, DownloadProgress> {
            check(!queryUnavailable) { "provider unavailable" }
            val result = ids.mapNotNull { id -> states[id]?.let { id to it } }.toMap()
            afterQuery?.also { afterQuery = null; it() }
            return result
        }

        override fun localFile(id: Long): File? {
            check(!fileLookupUnavailable) { "file lookup unavailable" }
            val result = files[id]
            afterFileLookup?.also { afterFileLookup = null; it() }
            return result
        }

        override fun remove(id: Long) {
            removed += id
            states.remove(id)
            files.remove(id)?.delete()
        }

        fun finish(id: Long, bytes: ByteArray) {
            files.getValue(id).writeBytes(bytes)
            states[id] = DownloadProgress(DownloadPhase.DONE, bytes.size.toLong(), bytes.size.toLong(), 0)
        }
    }

    private class MapPrefs : LibraryPrefs {
        val ids = HashMap<String, Long>()
        val problems = HashMap<String, Problem>()
        override fun downloadId(voiceId: String) = ids[voiceId]
        override fun setDownloadId(voiceId: String, id: Long?) {
            if (id == null) ids.remove(voiceId) else ids[voiceId] = id
        }
        override fun trackedDownloads(): Map<String, Long> = HashMap(ids)
        override fun problem(voiceId: String) = problems[voiceId]
        override fun setProblem(voiceId: String, problem: Problem?) {
            if (problem == null) problems.remove(voiceId) else problems[voiceId] = problem
        }
    }

    private val work = TestFiles.tempDir("qv-library")
    private val downloadsDir = File(work, "downloads").apply { mkdirs() }
    private val paths = QVoicePaths(File(work, "files"))
    private val fake = FakeDownloads()
    private val prefs = MapPrefs()
    private val scheduled = ArrayList<Pair<String, Long>>()
    private val released = ArrayList<String>()
    private var free = Long.MAX_VALUE
    private var now = 0L
    private var scheduleAccepted = true
    private var scheduleThrows = false
    private var duringInstallSpaceCheck: (() -> Unit)? = null

    private val archive = TestFiles.tarBz2(
        TestFiles.file("demo-voice/model.onnx", "model"),
        TestFiles.file("demo-voice/tokens.txt", "t"),
        TestFiles.file("demo-voice/voices.bin", 8),
    )

    private val manifest = BundledVoices.KITTEN_NANO_EN.copy(
        id = "demo-voice",
        displayName = "Demo",
        files = VoiceFiles(model = "model.onnx", tokens = "tokens.txt", voices = "voices.bin"),
        espeakData = com.riniso.qvoice.voices.EspeakData.NONE,
    )

    private fun entry(m: VoiceManifest = manifest, bytes: ByteArray = archive) = CatalogEntry(
        manifest = m,
        download = DownloadInfo("https://example.com/demo.tar.bz2", TestFiles.sha256(bytes), bytes.size.toLong(), ArchiveFormat.TAR_BZ2, "demo-voice"),
        installedSize = 100,
        summary = "demo",
        acceptance = null,
    )

    private var catalog = Catalog(1, listOf(entry()))
    private var catalogReads = 0

    private fun library(bundled: List<BundledVoice> = emptyList(), ownerLock: Any = Any(), scan: Boolean = true): Pair<VoiceLibrary, VoiceStore> {
        val store = VoiceStore(paths, BundledVoices({ throw IllegalStateException("no assets") }, paths, bundled))
        if (scan) store.refresh()
        // A loader that never runs, and a record of which voices were released.
        val engine = object : EngineHost.ModelLoader {
            override fun load(voice: com.riniso.qvoice.voices.InstalledVoice, variant: String?): SpeechModel = error("unused")
        }
        val host = EngineHost(engine)
        val lib = VoiceLibrary(
            catalog = { catalogReads++; catalog },
            store = store,
            downloads = fake,
            prefs = prefs,
            installer = ArchiveInstaller(paths, prepareSharedData = {}, freeBytes = { duringInstallSpaceCheck?.invoke(); free }),
            basicInstaller = com.riniso.qvoice.voices.BasicVoiceInstaller(paths),
            engine = host,
            paths = paths,
            scheduleInstall = { voiceId, id ->
                scheduled += voiceId to id
                check(!scheduleThrows) { "scheduler unavailable" }
                scheduleAccepted
            },
            monotonicMillis = { now },
            freeBytes = { free },
            lock = ownerLock,
        )
        return lib to store
    }

    @After
    fun cleanUp() {
        work.deleteRecursively()
    }

    private fun VoiceLibrary.state(id: String = "demo-voice") = snapshot().single { it.id == id }.state

    /**
     * A Basic voice (D-070) is added on the spot: no Android download, no
     * install job; it is on the phone (and so offered to apps) right after,
     * and deletes like any voice.
     */
    @Test
    fun basicVoiceIsAddedAtOnceAndDeletesLikeAnyVoice() {
        val urdu = com.riniso.qvoice.catalog.BasicCatalogue.entry(com.riniso.qvoice.voices.BasicVoices.find("espeak-basic-ur")!!)
        catalog = Catalog(1, listOf(entry(), urdu))
        val (lib, store) = library()
        assertEquals(PackState.Available, lib.state(urdu.id))
        assertNull(lib.download(urdu.id, allowMetered = false, expectedEntry = urdu))
        assertTrue("no Android download", fake.states.isEmpty())
        assertTrue("no install job", scheduled.isEmpty())
        assertEquals(PackState.Installed(updateAvailable = false), lib.state(urdu.id))
        val voice = store.find(urdu.id)!!
        assertEquals(com.riniso.qvoice.voices.VoiceFamily.ESPEAK, voice.manifest.family)
        assertEquals("inc/ur", java.io.File(voice.dir, com.riniso.qvoice.voices.BasicVoices.MODEL_FILE).readText().trim())
        lib.delete(urdu.id)
        assertNull(store.find(urdu.id))
        assertEquals(PackState.Available, lib.state(urdu.id))
    }

    @Test
    fun staleConfirmationCannotEnqueueChangedArchive() {
        val (lib, _) = library()
        val confirmed = catalog.entries.single()
        catalog = Catalog(2, listOf(confirmed.copy(download = confirmed.download.copy(size = confirmed.download.size + 1))))
        assertEquals(Problem.CATALOGUE_CHANGED, lib.download(confirmed.id, true, confirmed))
        assertTrue(prefs.ids.isEmpty())
        assertTrue(fake.states.isEmpty())
        assertNull(lib.download(confirmed.id, true, catalog.entries.single()))
        assertEquals(1, prefs.ids.size)
    }

    @Test
    fun catalogueInventoryRequiresFirstScan() {
        val (lib, store) = library(scan = false)
        assertTrue(runCatching { lib.catalogueInventory() }.isFailure)
        store.refresh()
        assertTrue(lib.catalogueInventory().installed.isEmpty())
    }

    @Test
    fun catalogueInventoryBlocksPersistedAndLiveDownloadIds() {
        val (lib, _) = library()
        prefs.setDownloadId("unknown-after-restart", 99L)
        assertTrue(runCatching { lib.catalogueInventory() }.isFailure)
        prefs.setDownloadId("unknown-after-restart", null)
        assertNull(lib.download("demo-voice", true))
        assertTrue(runCatching { lib.catalogueInventory() }.isFailure)
        lib.cancel("demo-voice", prefs.downloadId("demo-voice")!!)
        assertTrue(lib.catalogueInventory().activeDownloads.isEmpty())
    }

    @Test
    fun catalogueInventoryBlocksDamagedVoiceScan() {
        val (lib, store) = library()
        paths.voiceDir("damaged").mkdirs()
        store.refresh()
        assertTrue(runCatching { lib.catalogueInventory() }.isFailure)
    }

    @Test
    fun externalCatalogueOwnerSerializesEnqueue() {
        val owner = Any()
        val (lib, _) = library(ownerLock = owner)
        val entered = CountDownLatch(1)
        val pool = Executors.newSingleThreadExecutor()
        try {
            val work = synchronized(owner) {
                val future = pool.submit<Problem?> { entered.countDown(); lib.download("demo-voice", true) }
                assertTrue(entered.await(5, TimeUnit.SECONDS))
                assertTrue(lib.catalogueInventory().activeDownloads.isEmpty())
                assertFalse(future.isDone)
                future
            }
            assertNull(work.get(5, TimeUnit.SECONDS))
            assertTrue(runCatching { lib.catalogueInventory() }.isFailure)
        } finally { pool.shutdownNow() }
    }

    @Test
    fun idlePollSkipsCatalogueRebuildButExplicitRefreshPublishes() {
        val (lib, _) = library()
        repeat(60) { lib.refresh(onlyIfTracked = true) }
        assertEquals(0, catalogReads)
        lib.refresh()
        assertEquals(1, catalogReads)
        assertEquals(1, lib.items.value.size)
    }

    @Test
    fun activePollStillReconcilesProgressAndCompletion() {
        val (lib, _) = library()
        lib.refresh(onlyIfTracked = true)
        lib.download("demo-voice", true)
        val id = prefs.ids.getValue("demo-voice")
        fake.states[id] = DownloadProgress(DownloadPhase.RUNNING, 12, 100, 0)
        lib.refresh(onlyIfTracked = true)
        assertEquals(PackState.Downloading(DownloadPhase.RUNNING, 12, 100), lib.items.value.single().state)
        fake.finish(id, archive)
        lib.refresh(onlyIfTracked = true)
        assertEquals(listOf("demo-voice" to id), scheduled)
        assertTrue(lib.items.value.single().state is PackState.Installing)
    }

    @Test
    fun pollAfterCancellationDoesNotRebuildOrResurrect() {
        val (lib, _) = library()
        lib.download("demo-voice", true)
        lib.cancel("demo-voice", prefs.ids.getValue("demo-voice"))
        val reads = catalogReads
        repeat(5) { lib.refresh(onlyIfTracked = true) }
        assertEquals(reads, catalogReads)
        assertEquals(PackState.Available, lib.items.value.single().state)
    }

    @Test
    fun stoppedBeforeLookupLeavesAttemptAndReservationIntact() {
        val (lib, _) = library()
        lib.download("demo-voice", true)
        val id = prefs.ids.getValue("demo-voice")
        fake.finish(id, archive)
        lib.refresh()
        var queried = false
        fake.afterQuery = { queried = true }
        assertEquals(VoiceLibrary.InstallOutcome.RETRY_LATER, lib.installDownloaded("demo-voice", id) { true })
        assertFalse(queried)
        fake.afterQuery = null
        lib.refresh()
        assertEquals(listOf("demo-voice" to id), scheduled)
        assertEquals(id, prefs.ids["demo-voice"])
        assertTrue(fake.files.getValue(id).exists())
    }
    @Test
    fun stopDuringLookupDoesNotDiscardArchiveOrReservation() {
        val (lib, _) = library()
        lib.download("demo-voice", true)
        val id = prefs.ids.getValue("demo-voice")
        fake.finish(id, archive)
        lib.refresh()
        var stopped = false
        fake.afterFileLookup = { stopped = true }
        assertEquals(VoiceLibrary.InstallOutcome.RETRY_LATER, lib.installDownloaded("demo-voice", id) { stopped })
        lib.refresh()
        assertEquals(listOf("demo-voice" to id), scheduled)
        assertEquals(id, prefs.ids["demo-voice"])
        assertTrue(fake.files.getValue(id).exists())
    }
    @Test
    fun busyInstallReturnsRetryAndPreservesArchive() {
        val (lib, _) = library()
        lib.download("demo-voice", true)
        val id = prefs.ids.getValue("demo-voice")
        fake.finish(id, archive)
        lib.refresh()
        var stopped = false
        var observed: VoiceLibrary.InstallOutcome? = null
        duringInstallSpaceCheck = {
            observed = lib.installDownloaded("demo-voice", id)
            stopped = true
        }
        assertEquals(VoiceLibrary.InstallOutcome.RETRY_LATER, lib.installDownloaded("demo-voice", id) { stopped })
        assertEquals(VoiceLibrary.InstallOutcome.RETRY_LATER, observed)
        duringInstallSpaceCheck = null
        lib.refresh()
        assertEquals(listOf("demo-voice" to id), scheduled)
        assertTrue(fake.files.getValue(id).exists())
        assertEquals(id, prefs.ids["demo-voice"])
    }

    @Test
    fun rejectedInstallScheduleRetainsArchiveAndRecoversWithoutDuplicate() {
        val (lib, _) = library()
        lib.download("demo-voice", true)
        val id = prefs.ids.getValue("demo-voice")
        fake.finish(id, archive)
        scheduleAccepted = false
        lib.refresh()
        assertEquals(PackState.WaitingToInstall, lib.state())
        assertEquals(id, prefs.ids["demo-voice"])
        assertTrue(fake.files.getValue(id).exists())
        assertTrue(fake.removed.isEmpty())
        assertTrue(prefs.problems.isEmpty())
        assertEquals(lib.snapshot(), lib.items.value)
        now = 4_999
        repeat(10) { lib.refresh() }
        assertEquals(1, scheduled.size)
        now = 5_000
        scheduleAccepted = true
        lib.refresh()
        assertTrue(lib.state() is PackState.Installing)
        repeat(10) { lib.refresh() }
        assertEquals(listOf("demo-voice" to id, "demo-voice" to id), scheduled)
    }

    @Test
    fun schedulerExceptionIsRecoverableAndUsesCappedBackoff() {
        val (lib, _) = library()
        lib.download("demo-voice", true)
        val id = prefs.ids.getValue("demo-voice")
        fake.finish(id, archive)
        scheduleThrows = true
        lib.refresh()
        for (delay in listOf(5_000L, 10_000L, 20_000L, 40_000L, 60_000L, 60_000L)) {
            val calls = scheduled.size
            now += delay - 1
            lib.refresh()
            assertEquals(calls, scheduled.size)
            now++
            lib.refresh()
            assertEquals(calls + 1, scheduled.size)
            assertEquals(PackState.WaitingToInstall, lib.state())
        }
        assertEquals(id, prefs.ids["demo-voice"])
        assertTrue(fake.files.getValue(id).exists())
        scheduleThrows = false
        now += 60_000
        lib.refresh()
        assertTrue(lib.state() is PackState.Installing)
    }

    @Test
    fun cancelledScheduleBackoffDoesNotBlockReplacementAttempt() {
        val (lib, _) = library()
        lib.download("demo-voice", true)
        val old = prefs.ids.getValue("demo-voice")
        fake.finish(old, archive)
        scheduleAccepted = false
        lib.refresh()
        lib.cancel("demo-voice", old)
        assertEquals(PackState.Available, lib.state())
        assertTrue(old in fake.removed)
        lib.download("demo-voice", true)
        val replacement = prefs.ids.getValue("demo-voice")
        fake.finish(replacement, archive)
        scheduleAccepted = true
        lib.refresh()
        assertEquals(listOf("demo-voice" to old, "demo-voice" to replacement), scheduled)
        assertTrue(lib.state() is PackState.Installing)
        lib.cancel("demo-voice", old)
        assertEquals(replacement, prefs.ids["demo-voice"])
    }

    @Test
    fun rejectedScheduleRecoversOnProcessRestart() {
        val (lib, _) = library()
        lib.download("demo-voice", true)
        val id = prefs.ids.getValue("demo-voice")
        fake.finish(id, archive)
        scheduleAccepted = false
        lib.refresh()
        val (restarted, _) = library()
        scheduleAccepted = true
        restarted.refresh()
        assertTrue(restarted.state() is PackState.Installing)
        assertEquals(listOf("demo-voice" to id, "demo-voice" to id), scheduled)
        assertTrue(fake.files.getValue(id).exists())
    }

    @Test
    fun missingDownloadClearsRejectedScheduleTracking() {
        val (lib, _) = library()
        lib.download("demo-voice", true)
        val id = prefs.ids.getValue("demo-voice")
        fake.finish(id, archive)
        scheduleAccepted = false
        lib.refresh()
        fake.remove(id)
        lib.refresh()
        assertEquals(PackState.Available, lib.state())
        assertTrue(prefs.ids.isEmpty())
        now += 60_000
        lib.refresh()
        assertEquals(1, scheduled.size)
    }

    @Test
    fun rejectedScheduleDoesNotBlockOtherVoices() {
        catalog = Catalog(1, listOf(entry(), entry(manifest.copy(id = "other-voice"))))
        val (lib, _) = library()
        lib.download("demo-voice", true)
        val first = prefs.ids.getValue("demo-voice")
        fake.finish(first, archive)
        scheduleAccepted = false
        lib.refresh()
        lib.download("other-voice", true)
        val second = prefs.ids.getValue("other-voice")
        fake.finish(second, archive)
        scheduleAccepted = true
        lib.refresh()
        assertEquals(PackState.WaitingToInstall, lib.state())
        assertTrue(lib.state("other-voice") is PackState.Installing)
        now = 5_000
        lib.refresh()
        assertTrue(lib.state() is PackState.Installing)
        assertEquals(listOf("demo-voice" to first, "other-voice" to second, "demo-voice" to first), scheduled)
    }

    @Test
    fun downloadInstallAndDelete() {
        val (lib, store) = library()
        assertEquals(PackState.Available, lib.state())
        assertNull(lib.download("demo-voice", allowMetered = false))
        assertEquals(false, fake.allowMeteredSeen)
        val id = prefs.ids.getValue("demo-voice")
        assertTrue(lib.state() is PackState.Downloading)

        fake.states[id] = DownloadProgress(DownloadPhase.RUNNING, 50, 200, 0)
        lib.refresh()
        assertEquals(PackState.Downloading(DownloadPhase.RUNNING, 50, 200), lib.state())

        fake.finish(id, archive)
        lib.refresh()
        lib.refresh() // polled again before the job starts: scheduled once only
        assertEquals(listOf("demo-voice" to id), scheduled)
        assertTrue(lib.state() is PackState.Installing)

        assertEquals(VoiceLibrary.InstallOutcome.INSTALLED, lib.installDownloaded("demo-voice", id))
        assertEquals(PackState.Installed(updateAvailable = false), lib.state())
        assertTrue(store.find("demo-voice")!!.ready)
        assertTrue("download file deleted after install", id in fake.removed)
        assertTrue(prefs.ids.isEmpty())
        assertEquals(lib.snapshot(), lib.items.value)

        lib.delete("demo-voice")
        assertEquals(PackState.Available, lib.state())
        assertNull(store.find("demo-voice"))
        assertFalse(paths.voiceDir("demo-voice").exists())
        assertTrue(paths.stagingRoot.listFiles().orEmpty().isEmpty())
    }

    @Test
    fun deletingInstalledVoiceRetiresRollbackBeforeRemoval() {
        val dir = paths.voiceDir(manifest.id).apply { mkdirs() }
        for (name in manifest.requiredFiles()) File(dir, name).writeText("fixture")
        File(dir, VoiceManifest.FILE_NAME).writeText(VoiceManifestJson.toJson(manifest))
        val backup = rollbackDir(dir).apply { mkdirs() }
        File(backup, VoiceManifest.FILE_NAME).writeText(VoiceManifestJson.toJson(manifest.copy(version = 1)))
        val (lib, store) = library()
        assertTrue(store.find(manifest.id) != null)
        lib.delete(manifest.id)
        paths.clearStaging()
        store.refresh()
        assertFalse(dir.exists())
        assertFalse(backup.exists())
        assertNull(store.find(manifest.id))
        assertEquals(PackState.Available, lib.state())
    }

    @Test
    fun failedDownloadsAreRecordedAndCleanedUp() {
        val (lib, _) = library()
        lib.download("demo-voice", allowMetered = true)
        val id = prefs.ids.getValue("demo-voice")
        fake.states[id] = DownloadProgress(DownloadPhase.FAILED, 0, -1, 404)
        lib.refresh()
        assertEquals(PackState.Failed(Problem.GONE), lib.state())
        assertTrue(id in fake.removed)
        assertTrue(prefs.ids.isEmpty())
        lib.dismissProblem("demo-voice")
        assertEquals(PackState.Available, lib.state())
    }

    @Test
    fun downloadsRemovedOutsideQVoiceAreForgotten() {
        val (lib, _) = library()
        lib.download("demo-voice", allowMetered = true)
        fake.states.clear() // e.g. cleared in Android's Downloads app
        lib.refresh()
        assertEquals(PackState.Available, lib.state())
        assertTrue(prefs.ids.isEmpty())
    }

    @Test
    fun transientQueryFailurePreservesProgressAndTrackingUntilRecovery() {
        val (lib, _) = library()
        lib.download("demo-voice", allowMetered = true)
        val id = prefs.ids.getValue("demo-voice")
        fake.states[id] = DownloadProgress(DownloadPhase.RUNNING, 50, 200, 0)
        lib.refresh()
        fake.queryUnavailable = true
        repeat(3) { lib.refresh() }
        assertEquals(PackState.Downloading(DownloadPhase.RUNNING, 50, 200), lib.state())
        assertEquals(lib.snapshot(), lib.items.value)
        assertEquals(id, prefs.ids["demo-voice"])
        assertTrue(fake.removed.isEmpty())
        assertTrue(scheduled.isEmpty())
        assertTrue(prefs.problems.isEmpty())
        fake.queryUnavailable = false
        fake.states[id] = DownloadProgress(DownloadPhase.RUNNING, 100, 200, 0)
        lib.refresh()
        assertEquals(PackState.Downloading(DownloadPhase.RUNNING, 100, 200), lib.state())
    }

    @Test
    fun coldStartWithUnavailableQueryKeepsDownloadCancellable() {
        val (original, _) = library()
        original.download("demo-voice", allowMetered = true)
        val id = prefs.ids.getValue("demo-voice")
        fake.queryUnavailable = true
        val (restarted, _) = library()
        restarted.refresh()
        assertEquals(id, prefs.ids["demo-voice"])
        assertEquals(PackState.Downloading(DownloadPhase.RETRYING, 0, archive.size.toLong()), restarted.state())
        assertEquals(restarted.snapshot(), restarted.items.value)
        restarted.cancel("demo-voice", id)
        assertTrue(id in fake.removed)
        assertEquals(PackState.Available, restarted.state())
    }

    @Test
    fun successfulEmptyQueryAfterFailureStillForgetsMissingDownload() {
        val (lib, _) = library()
        lib.download("demo-voice", allowMetered = true)
        fake.states.clear()
        fake.queryUnavailable = true
        lib.refresh()
        assertTrue(prefs.ids.isNotEmpty())
        fake.queryUnavailable = false
        lib.refresh()
        assertTrue(prefs.ids.isEmpty())
        assertEquals(PackState.Available, lib.state())
    }

    @Test
    fun completionDuringQueryFailureIsRecoveredOnNextRefresh() {
        val (lib, _) = library()
        lib.download("demo-voice", allowMetered = true)
        val id = prefs.ids.getValue("demo-voice")
        fake.finish(id, archive)
        fake.queryUnavailable = true
        lib.onDownloadComplete(id)
        assertEquals(id, prefs.ids["demo-voice"])
        assertTrue(scheduled.isEmpty())
        fake.queryUnavailable = false
        lib.refresh()
        fake.queryUnavailable = true
        lib.refresh()
        fake.queryUnavailable = false
        lib.refresh()
        assertEquals(listOf("demo-voice" to id), scheduled)
        assertTrue(lib.state() is PackState.Installing)
    }

    @Test
    fun installerQueryFailureReturnsRetryWithoutDroppingArchive() {
        val (lib, _) = library()
        lib.download("demo-voice", allowMetered = true)
        val id = prefs.ids.getValue("demo-voice")
        fake.finish(id, archive)
        lib.refresh()
        fake.queryUnavailable = true
        assertEquals(VoiceLibrary.InstallOutcome.RETRY_LATER, lib.installDownloaded("demo-voice", id))
        assertEquals(id, prefs.ids["demo-voice"])
        assertTrue(fake.files.getValue(id).isFile)
        assertTrue(prefs.problems.isEmpty())
        assertTrue(fake.removed.isEmpty())
        fake.queryUnavailable = false
        lib.refresh()
        assertEquals(listOf("demo-voice" to id), scheduled)
    }

    @Test
    fun installerFileLookupFailureReturnsRetryWithoutDroppingArchive() {
        val (lib, _) = library()
        lib.download("demo-voice", allowMetered = true)
        val id = prefs.ids.getValue("demo-voice")
        fake.finish(id, archive)
        lib.refresh()
        fake.fileLookupUnavailable = true
        assertEquals(VoiceLibrary.InstallOutcome.RETRY_LATER, lib.installDownloaded("demo-voice", id))
        assertEquals(id, prefs.ids["demo-voice"])
        assertTrue(fake.files.getValue(id).isFile)
        assertTrue(prefs.problems.isEmpty())
        assertTrue(fake.removed.isEmpty())
        fake.fileLookupUnavailable = false
        lib.refresh()
        assertEquals(listOf("demo-voice" to id), scheduled)
    }

    @Test
    fun cancelRemovesTheDownload() {
        val (lib, _) = library()
        lib.download("demo-voice", allowMetered = true)
        val id = prefs.ids.getValue("demo-voice")
        lib.cancel("demo-voice", id)
        assertEquals(PackState.Available, lib.state())
        assertTrue(id in fake.removed)
    }

    @Test
    fun aTamperedDownloadIsRejectedAndDeleted() {
        val (lib, store) = library()
        lib.download("demo-voice", allowMetered = true)
        val id = prefs.ids.getValue("demo-voice")
        fake.finish(id, archive.copyOf().also { it[it.size / 2] = (it[it.size / 2].toInt() xor 1).toByte() })
        assertEquals(VoiceLibrary.InstallOutcome.FAILED, lib.installDownloaded("demo-voice", id))
        assertEquals(PackState.Failed(Problem.CHECKSUM), lib.state())
        assertNull(store.find("demo-voice"))
        assertTrue(id in fake.removed)
    }

    @Test
    fun anInterruptedInstallKeepsTheDownloadForTheRetry() {
        val (lib, _) = library()
        lib.download("demo-voice", allowMetered = true)
        val id = prefs.ids.getValue("demo-voice")
        fake.finish(id, archive)
        lib.refresh()
        assertEquals(VoiceLibrary.InstallOutcome.RETRY_LATER, lib.installDownloaded("demo-voice", id) { true })
        assertEquals(id, prefs.ids["demo-voice"])
        assertFalse(id in fake.removed)
        // The retried job installs it.
        assertEquals(VoiceLibrary.InstallOutcome.INSTALLED, lib.installDownloaded("demo-voice", id))
        assertEquals(PackState.Installed(false), lib.state())
        // A late duplicate work item finds nothing to do.
        assertEquals(VoiceLibrary.InstallOutcome.NOTHING_TO_DO, lib.installDownloaded("demo-voice", id))
    }

    @Test
    fun refusesToStartWithoutSpace() {
        free = 10
        val (lib, _) = library()
        assertEquals(Problem.NO_SPACE, lib.download("demo-voice", allowMetered = true))
        assertTrue(fake.states.isEmpty())
        assertEquals(PackState.Failed(Problem.NO_SPACE), lib.state())
    }

    @Test
    fun newerCatalogueVersionOffersAnUpdate() {
        val (lib, _) = library()
        lib.download("demo-voice", allowMetered = true)
        val id = prefs.ids.getValue("demo-voice")
        fake.finish(id, archive)
        lib.installDownloaded("demo-voice", id)
        catalog = Catalog(2, listOf(entry(manifest.copy(version = 2))))
        assertEquals(PackState.Installed(updateAvailable = true), lib.state())
    }

    @Test
    fun bundledVoicesAreListedAndNeverDeleted() {
        val (lib, store) = library(bundled = listOf(BundledVoices.DEFAULT.single()))
        val kitten = lib.snapshot().single { it.id == BundledVoices.KITTEN_NANO_EN.id }
        assertTrue(kitten.bundled)
        assertNull(kitten.entry)
        assertEquals(PackState.Installed(false), kitten.state)
        lib.delete(kitten.id)
        assertTrue(store.find(kitten.id) != null)
    }

    @Test
    fun duplicateDownloadDoesNotReplaceTheExistingAttempt() {
        val (lib, _) = library()
        lib.download("demo-voice", false)
        val id = prefs.ids.getValue("demo-voice")
        lib.download("demo-voice", true)
        assertEquals(id, prefs.ids["demo-voice"])
        assertEquals(101L, fake.nextId)
        assertEquals(false, fake.allowMeteredSeen)
        assertTrue(fake.removed.isEmpty())
    }

    @Test
    fun lateMissingResultCannotClearReplacement() {
        val (lib, _) = library()
        lib.download("demo-voice", true)
        val old = prefs.ids.getValue("demo-voice")
        val oldFile = fake.files.getValue(old)
        fake.states.remove(old)
        fake.afterQuery = {
            lib.cancel("demo-voice", old)
            lib.download("demo-voice", true)
        }
        lib.refresh()
        val current = prefs.ids.getValue("demo-voice")
        assertTrue(old != current)
        assertTrue(oldFile != fake.files.getValue(current))
        assertEquals(PackState.Downloading(DownloadPhase.QUEUED, 0, archive.size.toLong()), lib.state())
        assertEquals(current, lib.items.value.single().downloadId)
    }

    @Test
    fun lateFailureCannotPoisonReplacementOrRemoveItsFile() {
        val (lib, _) = library()
        lib.download("demo-voice", true)
        val old = prefs.ids.getValue("demo-voice")
        fake.states[old] = DownloadProgress(DownloadPhase.FAILED, 0, -1, 404)
        fake.afterQuery = {
            lib.cancel("demo-voice", old)
            lib.download("demo-voice", true)
            fake.files.getValue(prefs.ids.getValue("demo-voice")).writeText("new")
        }
        lib.refresh()
        val current = prefs.ids.getValue("demo-voice")
        assertTrue(fake.files.getValue(current).isFile)
        assertTrue(prefs.problems.isEmpty())
        assertEquals(listOf(old), fake.removed)
    }

    @Test
    fun olderProgressCannotOverwriteNewerSuccessfulObservation() {
        val (lib, _) = library()
        lib.download("demo-voice", true)
        val id = prefs.ids.getValue("demo-voice")
        fake.states[id] = DownloadProgress(DownloadPhase.RUNNING, 10, 200, 0)
        fake.afterQuery = {
            fake.states[id] = DownloadProgress(DownloadPhase.RUNNING, 90, 200, 0)
            lib.refresh()
        }
        lib.refresh()
        assertEquals(PackState.Downloading(DownloadPhase.RUNNING, 90, 200), lib.state())
        assertEquals(lib.snapshot(), lib.items.value)
    }

    @Test
    fun lateCompletionAfterCancelDoesNotScheduleInstallation() {
        val (lib, _) = library()
        lib.download("demo-voice", true)
        val id = prefs.ids.getValue("demo-voice")
        fake.finish(id, archive)
        fake.afterQuery = { lib.cancel("demo-voice", id) }
        lib.refresh()
        assertTrue(scheduled.isEmpty())
        assertTrue(prefs.ids.isEmpty())
        assertEquals(PackState.Available, lib.state())
    }

    @Test
    fun staleCancelAndQueuedJobCannotTouchNewAttempt() {
        val (lib, _) = library()
        lib.download("demo-voice", true)
        val old = prefs.ids.getValue("demo-voice")
        fake.finish(old, archive)
        lib.refresh()
        lib.cancel("demo-voice", old)
        lib.download("demo-voice", true)
        val current = prefs.ids.getValue("demo-voice")
        fake.finish(current, archive)
        lib.refresh()
        lib.cancel("demo-voice", old)
        assertEquals(VoiceLibrary.InstallOutcome.NOTHING_TO_DO, lib.installDownloaded("demo-voice", old))
        lib.refresh()
        assertEquals(listOf("demo-voice" to old, "demo-voice" to current), scheduled)
        assertEquals(current, prefs.ids["demo-voice"])
        assertTrue(fake.files.getValue(current).isFile)
    }

    @Test
    fun obsoleteInstallerLookupCannotClaimOrClearReplacement() {
        val (lib, _) = library()
        lib.download("demo-voice", true)
        val old = prefs.ids.getValue("demo-voice")
        fake.finish(old, archive)
        lib.refresh()
        fake.afterFileLookup = {
            lib.cancel("demo-voice", old)
            lib.download("demo-voice", true)
            fake.finish(prefs.ids.getValue("demo-voice"), archive)
            lib.refresh()
        }
        assertEquals(VoiceLibrary.InstallOutcome.NOTHING_TO_DO, lib.installDownloaded("demo-voice", old))
        val current = prefs.ids.getValue("demo-voice")
        lib.refresh()
        assertEquals(listOf("demo-voice" to old, "demo-voice" to current), scheduled)
        assertTrue(fake.files.getValue(current).isFile)
        assertTrue(prefs.problems.isEmpty())
    }

    @Test
    fun refreshPreservesDownloadAddedAfterItsSnapshot() {
        val (lib, _) = library()
        lib.download("demo-voice", true)
        val old = prefs.ids.getValue("demo-voice")
        // A second catalogue entry uses a distinct ID and archive destination.
        val second = entry(manifest.copy(id = "second-voice"))
        catalog = Catalog(2, listOf(entry(), second))
        fake.afterQuery = { lib.download("second-voice", true) }
        lib.refresh()
        assertEquals(old, prefs.ids["demo-voice"])
        assertEquals(PackState.Downloading(DownloadPhase.QUEUED, 0, archive.size.toLong()), lib.state("second-voice"))
    }

    @Test
    fun blockedQueryAllowsCancelAndReplacementOnAnotherThread() {
        val (lib, _) = library()
        lib.download("demo-voice", true)
        val old = prefs.ids.getValue("demo-voice")
        val captured = CountDownLatch(1)
        val release = CountDownLatch(1)
        fake.states[old] = DownloadProgress(DownloadPhase.FAILED, 0, -1, 404)
        fake.afterQuery = {
            captured.countDown()
            check(release.await(5, TimeUnit.SECONDS)) { "replacement timed out" }
        }
        val executor = Executors.newFixedThreadPool(2)
        try {
            val refresh = executor.submit { lib.refresh() }
            assertTrue(captured.await(5, TimeUnit.SECONDS))
            val replacement = executor.submit {
                lib.cancel("demo-voice", old)
                lib.download("demo-voice", true)
            }
            replacement.get(5, TimeUnit.SECONDS)
            release.countDown()
            refresh.get(5, TimeUnit.SECONDS)
            assertTrue(old != prefs.ids.getValue("demo-voice"))
            assertTrue(prefs.problems.isEmpty())
            assertEquals(listOf(old), fake.removed)
            assertEquals(PackState.Downloading(DownloadPhase.QUEUED, 0, archive.size.toLong()), lib.state())
        } finally {
            release.countDown()
            executor.shutdownNow()
        }
    }
}
