package com.riniso.qvoice.catalog

import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.InterruptedIOException
import java.net.SocketTimeoutException
import java.net.URI
import java.net.URL
import javax.net.ssl.HttpsURLConnection

/** Exact reviewed endpoints, supplied only by local application configuration.
 * No production endpoint exists yet; never populate this from an intent, cache,
 * catalogue or server response. Same HTTPS origin; no redirects, even same host. */
internal class CatalogueEndpoints(payload: String, signature: String) {
    val payloadUrl = validate(payload)
    val signatureUrl = validate(signature)
    init {
        require(payloadUrl.host == signatureUrl.host && payload != signature) { "Invalid catalogue endpoint pair" }
    }
    private fun validate(value: String): URL {
        require(value.length in 1..512) { "Invalid catalogue endpoint length" }
        val u = try { URI(value) } catch (_: java.net.URISyntaxException) {
            throw IllegalArgumentException("Invalid catalogue endpoint")
        }
        val host = u.host ?: throw IllegalArgumentException("Invalid catalogue host")
        require(u.scheme == "https" && u.rawAuthority == host && u.port == -1 &&
            u.rawUserInfo == null && u.rawQuery == null && u.rawFragment == null &&
            host.length <= 253 && host == host.lowercase(java.util.Locale.ROOT) &&
            host.split('.').size >= 2 && host.split('.').all { HOST_LABEL.matches(it) } &&
            host.substringAfterLast('.').any { it in 'a'..'z' } &&
            !host.endsWith(".localhost") && !host.endsWith(".local")) { "Invalid catalogue origin" }
        val path = u.rawPath.orEmpty()
        require(path.startsWith('/') && path.drop(1).split('/').all {
            PATH_SEGMENT.matches(it) && it != "." && it != ".."
        }) { "Invalid catalogue endpoint path" }
        return u.toURL()
    }
    private companion object {
        val HOST_LABEL = Regex("[a-z0-9](?:[a-z0-9-]{0,61}[a-z0-9])?")
        val PATH_SEGMENT = Regex("[A-Za-z0-9_-][A-Za-z0-9._-]{0,127}")
    }
}

/** Blocking, inactive retrieval primitive. Call only on a background IO thread.
 * Returns an authenticated candidate, never writes cache or publishes voices.
 * Caller must obtain fresh installed/download snapshots at commit time and use
 * AuthenticatedCatalogueCache.accept under the publication owner's lock.
 * The default TLS provider and hostname verification are never overridden. */
internal class CatalogueRetrieval(
    private val endpoints: CatalogueEndpoints,
    private val ring: CatalogueTrustRing,
    private val open: (URL) -> HttpsURLConnection = { it.openConnection() as HttpsURLConnection },
    private val nanoTime: () -> Long = System::nanoTime,
) {
    class Rejected(message: String) : IOException(message)
    private companion object {
        const val CONNECT_MS = 10_000
        const val READ_MS = 10_000
        const val TOTAL_NANOS = 30_000_000_000L
    }

    fun fetch(): AuthenticatedCatalogue {
        if (ring.isEmpty) throw Rejected("Catalogue trust is not configured")
        val started = nanoTime()
        // Small sidecar first; no cache mutation even if the second request fails.
        val signature = read(endpoints.signatureUrl, AuthenticatedCatalogue.MAX_SIGNATURE_BYTES, started)
        val payload = read(endpoints.payloadUrl, StrictCatalogueJson.MAX_BYTES, started)
        checkBudget(started)
        val verified = AuthenticatedCatalogue.verify(payload, signature, ring)
        checkBudget(started)
        return verified
    }

    private fun checkBudget(started: Long) {
        if (Thread.currentThread().isInterrupted) throw InterruptedIOException("Catalogue retrieval interrupted")
        if (nanoTime() - started >= TOTAL_NANOS) throw SocketTimeoutException("Catalogue retrieval deadline exceeded")
    }

    private fun read(url: URL, limit: Int, started: Long): ByteArray {
        checkBudget(started)
        val connection = open(url)
        try {
            connection.instanceFollowRedirects = false
            connection.requestMethod = "GET"
            connection.connectTimeout = CONNECT_MS
            connection.readTimeout = READ_MS
            connection.useCaches = false
            connection.allowUserInteraction = false
            connection.doInput = true
            connection.doOutput = false
            connection.setRequestProperty("Accept-Encoding", "identity")
            connection.setRequestProperty("Cache-Control", "no-cache, no-store")
            checkBudget(started)
            val status = connection.responseCode
            checkBudget(started)
            if (status != 200 || connection.url.toExternalForm() != url.toExternalForm())
                throw Rejected("Unexpected catalogue HTTP response")
            // Inspect every occurrence: do not rely on the last value of a duplicate header.
            fun header(name: String): List<String> = connection.headerFields.entries
                .filter { it.key?.equals(name, ignoreCase = true) == true }.flatMap { it.value }
            val enc = header("Content-Encoding")
            if (enc.isNotEmpty() && (enc.size != 1 || !enc[0].equals("identity", ignoreCase = true)))
                throw Rejected("Unsupported catalogue content encoding")
            if (header("Content-Range").isNotEmpty()) throw Rejected("Partial catalogue response")
            val length = header("Content-Length")
            val transfer = header("Transfer-Encoding")
            if (transfer.isNotEmpty() && (length.isNotEmpty() || transfer.size != 1 ||
                    !transfer[0].equals("chunked", ignoreCase = true))) throw Rejected("Ambiguous catalogue framing")
            val expected = if (length.isEmpty()) null else {
                if (length.size != 1 || !length[0].matches(Regex("[0-9]{1,10}")))
                    throw Rejected("Invalid catalogue content length")
                val n = length[0].toLong()
                if (n !in 1L..limit.toLong()) throw Rejected("Catalogue response size outside bounds")
                n.toInt()
            }
            val output = ByteArrayOutputStream(minOf(expected ?: 8192, limit))
            val buffer = ByteArray(minOf(8192, limit + 1))
            connection.inputStream.use { stream ->
                while (true) {
                    checkBudget(started)
                    val n = stream.read(buffer, 0, minOf(buffer.size, limit - output.size() + 1))
                    checkBudget(started)
                    if (n == -1) break
                    if (n <= 0 || n > limit - output.size()) throw Rejected("Catalogue response size outside bounds")
                    output.write(buffer, 0, n)
                }
            }
            if (output.size() == 0 || (expected != null && output.size() != expected))
                throw Rejected("Incomplete catalogue response")
            return output.toByteArray()
        } finally {
            connection.disconnect()
        }
    }
}
