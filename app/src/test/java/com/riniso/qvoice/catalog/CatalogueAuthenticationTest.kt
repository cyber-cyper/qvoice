package com.riniso.qvoice.catalog

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import java.io.File
import java.security.KeyPair
import java.security.KeyPairGenerator
import java.security.MessageDigest
import java.security.Signature
import java.util.Base64

class CatalogueAuthenticationTest {
    companion object {
        // Ephemeral test keys. No private key material stored in source or artifacts.
        private val first by lazy { generate(3072) }
        private val second by lazy { generate(3072) }
        private fun generate(bits: Int) = KeyPairGenerator.getInstance("RSA").apply { initialize(bits) }.generateKeyPair()
    }
    private val payload = listOf(File("src/main/assets/catalog.json"), File("app/src/main/assets/catalog.json"))
        .first { it.isFile }.readBytes()
    private val ring get() = CatalogueTrustRing(listOf(first.public.encoded))
    private fun id(pair: KeyPair) = MessageDigest.getInstance("SHA-256").digest(pair.public.encoded)
        .joinToString("") { (it.toInt() and 255).toString(16).padStart(2, '0') }
    private fun sign(bytes: ByteArray = payload, pair: KeyPair = first, keyId: String = id(pair),
                     domain: String = "QVOICE-CATALOGUE-SIG-V1\n$keyId\n"): ByteArray {
        val signature = Signature.getInstance("SHA256withRSA").run {
            initSign(pair.private); update(domain.toByteArray(Charsets.US_ASCII)); update(bytes); sign()
        }
        return "QVOICE-CATALOGUE-SIG-V1\n$keyId\n${Base64.getEncoder().encodeToString(signature)}\n".toByteArray()
    }
    private fun reject(bytes: ByteArray = payload, sig: ByteArray = sign(), trust: CatalogueTrustRing = ring) {
        try { AuthenticatedCatalogue.verify(bytes, sig, trust); fail("expected authentication rejection") }
        catch (_: CatalogueAuthenticationException) { /* expected */ }
    }
    private fun badPin(pins: List<ByteArray>) {
        try { CatalogueTrustRing(pins); fail("expected invalid pin") }
        catch (_: IllegalArgumentException) { /* expected */ }
        catch (_: java.security.GeneralSecurityException) { /* expected */ }
    }
    @Test fun acceptsValidExactCatalogue() {
        val signed = sign()
        val result = AuthenticatedCatalogue.verify(payload, signed, ring)
        assertEquals(id(first), result.signerId)
        assertEquals(77, result.catalogue.entries.size)
        assertEquals(10, result.catalogue.version)
        assertEquals(64, result.payloadSha256.length)
        assertTrue(result.payloadBytes().contentEquals(payload))
        assertTrue(result.signatureBytes().contentEquals(signed))
    }
    @Test fun rejectsModifiedPayload() { reject(payload + 32.toByte()) }
    @Test fun rejectsAlteredSignature() {
        val sig = sign(); val pos = sig.indexOf(10) + 1 + 65
        sig[pos] = if (sig[pos] == 65.toByte()) 66 else 65
        reject(sig = sig)
    }
    @Test fun rejectsUnknownSigner() { reject(sig = sign(pair = second)) }
    @Test fun rejectsForgedSignerId() { reject(sig = sign(pair = second, keyId = id(first))) }
    @Test fun rejectsCrossProtocolSignature() { reject(sig = sign(domain = "OTHER\n")) }
    @Test fun rejectsUnsupportedVersion() { reject(sig = sign().decodeToString().replace("SIG-V1", "SIG-V2").toByteArray()) }
    @Test fun rejectsWhitespaceAndTrailingData() {
        val sig = sign(); reject(sig = sig + 10.toByte()); reject(sig = sig.decodeToString().replace("\n", "\r\n").toByteArray())
        reject(sig = sig.copyOf(sig.size - 1))
    }
    @Test fun rejectsWrongSignatureLengthAndInvalidBase64() {
        val prefix = "QVOICE-CATALOGUE-SIG-V1\n${id(first)}\n"
        reject(sig = (prefix + "AAAA\n").toByteArray()); reject(sig = (prefix + "!@#\n").toByteArray())
    }
    @Test fun rejectsOversizedOrEmptyInputs() {
        reject(bytes = ByteArray(0)); reject(bytes = ByteArray(StrictCatalogueJson.MAX_BYTES + 1))
        reject(sig = ByteArray(0)); reject(sig = ByteArray(1025))
    }
    @Test fun verifiesBeforeParsingAndStillRequiresSchema() {
        val malformed = "not JSON".toByteArray()
        reject(bytes = malformed)
        try { AuthenticatedCatalogue.verify(malformed, sign(malformed), ring); fail("expected schema rejection") }
        catch (_: InvalidRemoteCatalogue) { /* expected */ }
    }
    @Test fun rotationAndRemovalOfPin() {
        val both = CatalogueTrustRing(listOf(first.public.encoded, second.public.encoded))
        assertEquals(id(first), AuthenticatedCatalogue.verify(payload, sign(), both).signerId)
        assertEquals(id(second), AuthenticatedCatalogue.verify(payload, sign(pair = second), both).signerId)
        reject(trust = CatalogueTrustRing(listOf(second.public.encoded)))
    }
    @Test fun productionTrustIsEmpty() { reject(trust = ProductionCatalogueTrust.ring()) }
    @Test fun rejectsInvalidWeakAndDuplicatePins() {
        badPin(listOf(byteArrayOf(1, 2))); badPin(listOf(generate(2048).public.encoded))
        badPin(listOf(first.public.encoded, first.public.encoded))
        badPin(List(9) { first.public.encoded })
    }
    @Test fun inputsAndReturnedBytesAreDefensivelyCopied() {
        val der = first.public.encoded; val trust = CatalogueTrustRing(listOf(der)); der.fill(0)
        val bytes = payload.copyOf(); val sig = sign(bytes)
        val result = AuthenticatedCatalogue.verify(bytes, sig, trust)
        val originalSig = sig.copyOf(); bytes.fill(0); sig.fill(0)
        result.payloadBytes().fill(1); result.signatureBytes().fill(1)
        assertTrue(result.payloadBytes().contentEquals(payload))
        assertTrue(result.signatureBytes().contentEquals(originalSig))
        assertEquals(result.payloadSha256, AuthenticatedCatalogue.verify(result.payloadBytes(), result.signatureBytes(), trust).payloadSha256)
    }
    @Test fun accepts4096BitKey() {
        val pair = generate(4096)
        assertEquals(id(pair), AuthenticatedCatalogue.verify(payload, sign(pair = pair), CatalogueTrustRing(listOf(pair.public.encoded))).signerId)
    }
}
