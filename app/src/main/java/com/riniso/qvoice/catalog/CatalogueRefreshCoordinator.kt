package com.riniso.qvoice.catalog

import com.riniso.qvoice.voices.VoiceManifest
import java.io.IOException
import java.util.concurrent.CancellationException

/** Inactive, single-process publication coordinator. One instance per owner/cache.
 * All download/install mutations, catalogue reads used to start downloads, and
 * snapshot capture MUST share [ownerLock]. No production owner is wired yet.
 * initialize/refresh perform disk/crypto IO: call on a background worker, never
 * the main thread. Network retrieval runs outside the lock. Commit is serialized
 * with the live snapshot and cannot be cancelled once that critical section starts.
 * No callbacks into UI, no retries, no background scheduling. */
internal class CatalogueRefreshCoordinator(
    bundledBytes: ByteArray,
    private val cache: AuthenticatedCatalogueCache,
    private val ownerLock: Any,
    private val snapshot: () -> Inventory,
    private val fetch: (() -> AuthenticatedCatalogue)?,
) {
    data class Inventory(val installed: List<VoiceManifest>, val activeDownloads: List<CatalogEntry>)
    enum class Status { DISABLED, IDLE, REFRESHING, CANCELLING, UPDATED, UNCHANGED, CANCELLED, FAILED, BLOCKED, CLOSED }
    enum class Failure { RETRIEVAL, AUTHENTICATION_OR_SCHEMA, UPDATE_POLICY, STORAGE_OR_INVENTORY }
    data class View(val status: Status, val version: Int, val remote: Boolean, val failure: Failure? = null)
    enum class Outcome { DISABLED, BUSY, UPDATED, UNCHANGED, CANCELLED, FAILED, BLOCKED, CLOSED }
    private class Flight(var cancelled: Boolean = false)
    private val bundled = bundledBytes.copyOf()
    private val baselineVersion = RemoteCatalogueSchema.parseUntrusted(bundled).catalogue.version
    private var published: AuthenticatedCatalogue? = null
    private var status = if (fetch == null) Status.DISABLED else Status.IDLE
    private var failure: Failure? = null
    private var flight: Flight? = null
    private var closed = false
    private var observedVersion: Int? = null
    private var observedHash: String? = null

    fun view(): View = synchronized(ownerLock) {
        View(status, published?.catalogue?.version ?: baselineVersion, published != null, failure)
    }

    /** Fresh parse: callers cannot mutate the coordinator's authenticated state.
     * For download admission, caller must retain ownerLock across read AND enqueue. */
    fun catalogue(): Catalog = synchronized(ownerLock) {
        RemoteCatalogueSchema.parseUntrusted(published?.payloadBytes() ?: bundled).catalogue
    }

    /** Revalidate committed history against live inventory before exposing it.
     * Never resets cache history; a blocked cache exposes bundled definitions only. */
    fun initialize(): View = synchronized(ownerLock) {
        if (!closed && fetch != null && flight == null) {
            failure = null
            status = if (reloadLocked()) Status.IDLE else Status.BLOCKED
        }
        view()
    }

    /** Cancels admission, not necessarily a blocking socket. Keep the flight slot
     * until its worker exits, so a cancelled request cannot overlap a replacement. */
    fun cancel(): Boolean = synchronized(ownerLock) {
        val current = flight ?: return@synchronized false
        if (closed || current.cancelled || status != Status.REFRESHING) return@synchronized false
        current.cancelled = true
        status = Status.CANCELLING
        true
    }

    /** Permanent lifecycle end. In-flight network result can no longer commit. */
    fun close() = synchronized(ownerLock) {
        closed = true
        flight?.cancelled = true
        published = null
        failure = null
        status = Status.CLOSED
    }

    fun refresh(): Outcome {
        val retrieve = fetch ?: return synchronized(ownerLock) { if (closed) Outcome.CLOSED else Outcome.DISABLED }
        val request = synchronized(ownerLock) {
            if (closed) return Outcome.CLOSED
            if (flight != null) return Outcome.BUSY
            failure = null
            if (!reloadLocked()) { status = Status.BLOCKED; return Outcome.BLOCKED }
            Flight().also { flight = it; status = Status.REFRESHING }
        }
        try {
            val candidate = try { retrieve() }
            catch (e: Exception) {
                return synchronized(ownerLock) {
                    stoppedLocked(request) ?: if (e is CancellationException || e is InterruptedException) {
                        if (e is InterruptedException) Thread.currentThread().interrupt()
                        status = Status.CANCELLED; Outcome.CANCELLED
                    } else failLocked(classify(e, true))
                }
            }
            return synchronized(ownerLock) {
                stoppedLocked(request)?.let { return@synchronized it }
                // Capture fresh installed/download state AFTER retrieval, and hold the
                // same lock through acceptance, revalidation and publication.
                try {
                    if (!reloadLocked()) { status = Status.BLOCKED; return@synchronized Outcome.BLOCKED }
                    val inventory = snapshot()
                    stoppedLocked(request)?.let { return@synchronized it }
                    val result = cache.accept(candidate.payloadBytes(), candidate.signatureBytes(),
                        inventory.installed, inventory.activeDownloads)
                    if (!reloadLocked()) {
                        status = Status.BLOCKED
                        Outcome.BLOCKED
                    } else if (result == CatalogueUpdatePolicy.Result.NEW_VERSION) {
                        status = Status.UPDATED; Outcome.UPDATED
                    } else {
                        status = Status.UNCHANGED; Outcome.UNCHANGED
                    }
                } catch (e: Exception) {
                    // A failed commit can leave a first-time orphan or an unreadable
                    // cache. Never keep publishing a stale in-memory remote view.
                    val reason = classify(e, false)
                    if (!reloadLocked()) { status = Status.BLOCKED; Outcome.BLOCKED }
                    else failLocked(reason)
                }
            }
        } finally {
            synchronized(ownerLock) {
                if (flight === request) {
                    flight = null
                    // Fatal/unexpected throw must not leave a permanently busy status.
                    if (status == Status.REFRESHING || status == Status.CANCELLING) {
                        status = if (request.cancelled) Status.CANCELLED else Status.FAILED
                        if (!request.cancelled) failure = Failure.STORAGE_OR_INVENTORY
                    }
                }
            }
        }
    }

    private fun stoppedLocked(request: Flight): Outcome? {
        if (closed) return Outcome.CLOSED
        if (flight !== request || request.cancelled || Thread.currentThread().isInterrupted) {
            status = Status.CANCELLED
            return Outcome.CANCELLED
        }
        return null
    }

    private fun failLocked(reason: Failure): Outcome {
        failure = reason; status = Status.FAILED
        return Outcome.FAILED
    }

    private fun classify(e: Exception, retrieving: Boolean): Failure = when (e) {
        is CatalogueUpdatePolicy.Rejected -> Failure.UPDATE_POLICY
        is IllegalArgumentException -> Failure.AUTHENTICATION_OR_SCHEMA
        is IOException -> if (retrieving) Failure.RETRIEVAL else Failure.STORAGE_OR_INVENTORY
        else -> if (retrieving) Failure.RETRIEVAL else Failure.STORAGE_OR_INVENTORY
    }

    private fun reloadLocked(): Boolean {
        published = null
        return try {
            when (val state = cache.load()) {
                AuthenticatedCatalogueCache.State.Fresh -> {
                    if (observedVersion != null) { failure = Failure.STORAGE_OR_INVENTORY; false } else true
                }
                is AuthenticatedCatalogueCache.State.Blocked -> {
                    failure = Failure.STORAGE_OR_INVENTORY; false
                }
                is AuthenticatedCatalogueCache.State.Ready -> {
                    val version = state.catalogue.catalogue.version
                    val prior = observedVersion
                    if (prior != null && (version < prior ||
                            (version == prior && observedHash != state.catalogue.payloadSha256))) {
                        failure = Failure.STORAGE_OR_INVENTORY
                        return false
                    }
                    observedVersion = version
                    observedHash = state.catalogue.payloadSha256
                    val inventory = snapshot()
                    CatalogueUpdatePolicy.evaluate(bundled, null, state.catalogue,
                        inventory.installed, inventory.activeDownloads)
                    published = state.catalogue
                    true
                }
            }
        } catch (e: Exception) {
            failure = classify(e, false); false
        }
    }
}
