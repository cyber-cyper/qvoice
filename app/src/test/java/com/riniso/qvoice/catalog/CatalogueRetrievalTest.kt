package com.riniso.qvoice.catalog

import java.io.ByteArrayInputStream
import java.io.File
import java.io.IOException
import java.io.InputStream
import java.net.URL
import java.security.KeyPairGenerator
import java.security.MessageDigest
import java.security.Signature
import java.security.cert.Certificate
import java.util.Base64
import javax.net.ssl.HttpsURLConnection
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

class CatalogueRetrievalTest {
    companion object {
        private val pair by lazy { KeyPairGenerator.getInstance("RSA").apply { initialize(3072) }.generateKeyPair() }
        private val ring by lazy { CatalogueTrustRing(listOf(pair.public.encoded)) }
        private val id by lazy { MessageDigest.getInstance("SHA-256").digest(pair.public.encoded).joinToString("") { (it.toInt() and 255).toString(16).padStart(2, '0') } }
    }
    private val endpoints = CatalogueEndpoints("https://catalogue.example.org/v1/catalog.json", "https://catalogue.example.org/v1/catalog.sig")
    private val bytes = listOf(File("src/main/assets/catalog.json"), File("app/src/main/assets/catalog.json")).first { it.isFile }.readBytes()
    private fun sign(b: ByteArray): ByteArray {
        val prefix = "${AuthenticatedCatalogue.HEADER}\n$id\n"
        val sig = Signature.getInstance("SHA256withRSA").run { initSign(pair.private); update(prefix.toByteArray(Charsets.US_ASCII)); update(b); sign() }
        return (prefix + Base64.getEncoder().encodeToString(sig) + "\n").toByteArray()
    }
    private class Fake(url: URL, val body: ByteArray, val status: Int = 200, val headers: Map<String,List<String>> = emptyMap(), val factory: (() -> InputStream)? = null): HttpsURLConnection(url) {
        var disconnected = false; var opened = false; var closed = false
        override fun getResponseCode() = status
        override fun getHeaderFields() = headers
        override fun getInputStream(): InputStream {
            opened = true
            return factory?.invoke() ?: object: ByteArrayInputStream(body) { override fun close() { closed = true; super.close() } }
        }
        override fun disconnect() { disconnected = true }
        override fun connect() {}
        override fun usingProxy() = false
        override fun getCipherSuite() = "simulated"
        override fun getLocalCertificates(): Array<Certificate>? = null
        override fun getServerCertificates(): Array<Certificate> = emptyArray()
    }
    private fun sig(b: ByteArray = bytes) = Fake(endpoints.signatureUrl, sign(b))
    private fun data(b: ByteArray = bytes) = Fake(endpoints.payloadUrl,b)
    private fun fetch(s: Fake, d: Fake, clock: () -> Long = {0L}): AuthenticatedCatalogue {
        val requested = mutableListOf<String>()
        try { return CatalogueRetrieval(endpoints,ring,{u -> requested.add(u.toExternalForm()); if (u.toExternalForm() == endpoints.signatureUrl.toExternalForm()) s else d},clock).fetch() }
        finally { assertEquals(endpoints.signatureUrl.toExternalForm(),requested.first()); if (requested.size > 1) assertEquals(listOf(endpoints.signatureUrl.toExternalForm(),endpoints.payloadUrl.toExternalForm()),requested) }
    }
    private fun ioFailure(block: () -> Unit) { try { block(); fail("expected IO failure") } catch (_: IOException) {} }
    private fun invalid(block: () -> Unit) { try { block(); fail("expected rejection") } catch (_: IllegalArgumentException) {} }
    @Test fun validResponseAndRequestOptions() {
        val s=sig(); val d=Fake(endpoints.payloadUrl,bytes,headers=mapOf("Content-Length" to listOf(bytes.size.toString())))
        assertTrue(fetch(s,d).payloadBytes().contentEquals(bytes))
        for (f in listOf(s,d)) { assertTrue(f.closed && f.disconnected && !f.instanceFollowRedirects && !f.useCaches && !f.doOutput && !f.allowUserInteraction); assertEquals("GET",f.requestMethod); assertEquals("identity",f.getRequestProperty("Accept-Encoding")); assertEquals(10000,f.connectTimeout); assertEquals(10000,f.readTimeout) }
    }
    @Test fun unsafeEndpointsRejected() {
        for (u in listOf("http://catalogue.example.org/a","https://user@catalogue.example.org/a","https://catalogue.example.org:443/a","https://catalogue.example.org/a?x=1","https://catalogue.example.org/a#x","https://catalogue.example.org/a/../b","https://catalogue.example.org/%2e/a","https://catalogue.example.org/a//b","https://127.0.0.1/a","https://other.example.org/a","https://CATALOGUE.example.org/a")) invalid { CatalogueEndpoints(u,endpoints.signatureUrl.toExternalForm()) }
        invalid { CatalogueEndpoints(endpoints.signatureUrl.toExternalForm(),endpoints.signatureUrl.toExternalForm()) }
    }
    @Test fun emptyTrustDoesNotOpenConnection() { var opened=false; ioFailure { CatalogueRetrieval(endpoints,CatalogueTrustRing(emptyList()),{opened=true; error("unexpected")}).fetch() }; assertTrue(!opened) }
    @Test fun rejectsRedirectsAndNon200() { for (status in listOf(201,206,301,302,303,304,307,308,404,503)) { val s=Fake(endpoints.signatureUrl,sign(bytes),status); val d=data(); ioFailure {fetch(s,d)}; assertTrue(s.disconnected && !s.opened && !d.opened) } }
    @Test fun wrongFinalUrlRejected() { val s=Fake(java.net.URI("https://other.example.org/a").toURL(),sign(bytes)); ioFailure {fetch(s,data())}; assertTrue(s.disconnected && !s.opened) }
    @Test fun malformedOrOversizeDeclaredLengthRejected() { for (n in listOf("1025","0","-1","999999999999999999","1, 1")) { val s=Fake(endpoints.signatureUrl,sign(bytes),headers=mapOf("Content-Length" to listOf(n))); ioFailure {fetch(s,data())}; assertTrue(!s.opened && s.disconnected) } }
    @Test fun ambiguousHeadersRejected() { for (h in listOf(mapOf("Content-Length" to listOf("1","1")),mapOf("Content-Length" to listOf("1"),"content-length" to listOf("1")),mapOf("Content-Length" to listOf("1"),"Transfer-Encoding" to listOf("chunked")),mapOf("Transfer-Encoding" to listOf("gzip")),mapOf("Content-Range" to listOf("bytes 0-1/2")),mapOf("Content-Encoding" to listOf("gzip")))) { val s=Fake(endpoints.signatureUrl,sign(bytes),headers=h); ioFailure {fetch(s,data())}; assertTrue(!s.opened && s.disconnected) } }
    @Test fun oversizedUnknownLengthSignatureRejected() { val s=Fake(endpoints.signatureUrl,ByteArray(1025)); val d=data(); ioFailure {fetch(s,d)}; assertTrue(s.closed && s.disconnected && !d.opened) }
    @Test fun oversizedUnknownLengthPayloadRejected() { val d=data(ByteArray(StrictCatalogueJson.MAX_BYTES+1)); ioFailure {fetch(sig(),d)}; assertTrue(d.closed && d.disconnected) }
    @Test fun emptyAndTruncatedAndExcessDeclaredLengthRejected() { for (d in listOf(data(ByteArray(0)),Fake(endpoints.payloadUrl,bytes,headers=mapOf("Content-Length" to listOf((bytes.size+1).toString()))),Fake(endpoints.payloadUrl,bytes,headers=mapOf("Content-Length" to listOf((bytes.size-1).toString()))))) {ioFailure {fetch(sig(),d)}; assertTrue(d.closed && d.disconnected)} }
    @Test fun chunkedResponseAccepted() { val d=Fake(endpoints.payloadUrl,bytes,headers=mapOf("Transfer-Encoding" to listOf("chunked"),"Content-Encoding" to listOf("identity"))); assertTrue(fetch(sig(),d).payloadBytes().contentEquals(bytes)) }
    @Test fun timeoutDisconnects() { val d=Fake(endpoints.payloadUrl,bytes,factory={throw java.net.SocketTimeoutException("test")}); ioFailure {fetch(sig(),d)}; assertTrue(d.disconnected) }
    @Test fun deadlineRejectsSlowResponse() { var now=0L; val s=Fake(endpoints.signatureUrl,sign(bytes),factory={object: ByteArrayInputStream(sign(bytes)) {override fun read(b:ByteArray,o:Int,l:Int):Int {now=31_000_000_000L; return super.read(b,o,l)}}}); val d=data(); ioFailure {fetch(s,d){now}}; assertTrue(s.disconnected && !d.opened) }
    @Test fun tamperAndBadSignatureRejected() { invalid {fetch(sig(),data(bytes+byteArrayOf(32)))}; invalid {fetch(Fake(endpoints.signatureUrl,byteArrayOf(1)),data())} }
    @Test fun authenticatedMalformedSchemaRejected() { val b="{}".toByteArray(); invalid {fetch(sig(b),data(b))} }
    @Test fun fetchingDoesNotCommitAndFailurePreservesCommittedCache() {
        val dir = java.nio.file.Files.createTempDirectory("qvoice-fetch-cache").toFile()
        try {
            val version = RemoteCatalogueSchema.parseUntrusted(bytes).catalogue.version
            fun revision(v: Int) = bytes.toString(Charsets.UTF_8).replaceFirst("\"version\": $version", "\"version\": $v").toByteArray()
            val old = revision(version + 1); val next = revision(version + 2)
            val cache = AuthenticatedCatalogueCache(dir, bytes, ring)
            cache.accept(old,sign(old),emptyList(),emptyList())
            fun current() = (cache.load() as AuthenticatedCatalogueCache.State.Ready).catalogue.catalogue.version
            val verified = fetch(sig(next),data(next))
            assertEquals(version+1,current())
            ioFailure {fetch(sig(next),Fake(endpoints.payloadUrl,next,503))}
            invalid {fetch(sig(next),data(old))}
            assertEquals(version+1,current())
            cache.accept(verified.payloadBytes(),verified.signatureBytes(),emptyList(),emptyList())
            assertEquals(version+2,current())
            invalid {cache.accept(old,sign(old),emptyList(),emptyList())}
            assertEquals(version+2,current())
        } finally {dir.deleteRecursively()}
    }
}
