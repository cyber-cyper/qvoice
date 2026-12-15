package com.riniso.qvoice.reader

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext

/** One startup restore. Called on the reader's owning thread; only the disk read/decoding runs on IO. */
class ReaderStartup(private val io: CoroutineDispatcher = Dispatchers.IO) {
    private var started = false
    private val _ready = MutableStateFlow(false)
    val ready = _ready.asStateFlow()

    suspend fun restore(load: () -> ReaderMemory.Saved?, apply: (ReaderMemory.Saved) -> Unit, onFailure: (Exception) -> Unit) {
        if (started) return
        started = true
        try {
            withContext(io) { load() }?.let(apply)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            onFailure(e)
        }
        _ready.value = true
    }
}

/** Deferred navigation belongs to the activity, not the process. Latest launch wins. */
class PendingReaderLaunch<T> {
    data class Request<T>(val payload: T, val action: String?, val fresh: Boolean, val forceLoad: Boolean)
    private var pending: Request<T>? = null

    fun replace(payload: T, action: String?, fresh: Boolean, forceLoad: Boolean = false) {
        pending = Request(payload, action, fresh, forceLoad)
    }

    fun take(): Request<T>? = pending.also { pending = null }

    fun hasPendingShareFor(payload: T): Boolean = pending?.let {
        it.payload == payload && (it.fresh || it.forceLoad) &&
            ReaderLaunchPolicy.route(it.action, it.fresh) == ReaderLaunchPolicy.Route.SHARE
    } == true

    /** Leaving the screen revokes a clipboard offer and deferred autoplay, not supplied text. */
    fun onHidden() {
        val request = pending ?: return
        when (ReaderLaunchPolicy.route(request.action, request.fresh)) {
            ReaderLaunchPolicy.Route.OFFER_CLIPBOARD -> pending = null
            ReaderLaunchPolicy.Route.SHARE -> if (request.fresh) {
                pending = request.copy(fresh = false, forceLoad = true)
            }
            ReaderLaunchPolicy.Route.OPEN -> Unit
        }
    }
}
