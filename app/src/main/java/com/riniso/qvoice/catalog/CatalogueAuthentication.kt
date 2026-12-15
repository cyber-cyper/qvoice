package com.riniso.qvoice.catalog

import java.math.BigInteger
import java.security.GeneralSecurityException
import java.security.KeyFactory
import java.security.MessageDigest
import java.security.Signature
import java.security.interfaces.RSAPublicKey
import java.security.spec.X509EncodedKeySpec
import java.util.Base64

/** Only compiled-in, owner-reviewed SPKI DER keys may be passed here in production.
 * Never construct a trust ring from a network response or cache. */
internal class CatalogueTrustRing(pinnedSpki: List<ByteArray>) {
    private val keys: Map<String, RSAPublicKey>

    init {
        require(pinnedSpki.size <= 8) { "Too many catalogue pins" }
        val loaded = mutableMapOf<String, RSAPublicKey>()
        for (encoded in pinnedSpki) {
            require(encoded.size in 1..1024) { "Invalid catalogue pin size" }
            val der = encoded.copyOf()
            val key = KeyFactory.getInstance("RSA").generatePublic(X509EncodedKeySpec(der)) as? RSAPublicKey
                ?: throw IllegalArgumentException("Not an RSA catalogue key")
            require(key.modulus.bitLength() in setOf(3072, 4096) && key.publicExponent == BigInteger.valueOf(65537)) {
                "Unsupported catalogue key parameters"
            }
            require(key.encoded.contentEquals(der)) { "Noncanonical SPKI pin" }
            require(loaded.put(sha256Hex(der), key) == null) { "Duplicate catalogue pin" }
        }
        keys = loaded.toMap()
    }

    internal fun key(id: String): RSAPublicKey? = keys[id]
    internal val isEmpty: Boolean get() = keys.isEmpty()
}

/** Intentionally empty: no owner-approved production key exists. No remote trust
 * configuration, debug bypass, or implicit trust of a key sent by a publisher. */
internal object ProductionCatalogueTrust {
    fun ring(): CatalogueTrustRing = CatalogueTrustRing(emptyList())
}

internal class CatalogueAuthenticationException(message: String) : IllegalArgumentException(message)

/** Authenticated and schema-valid, NOT yet eligible for publication. Freshness,
 * rollback, per-pack compatibility and cache policy belong to later checkpoints. */
internal class AuthenticatedCatalogue private constructor(
    private val payload: ByteArray,
    private val detached: ByteArray,
    val signerId: String,
    val catalogue: Catalog,
) {
    val payloadSha256: String = sha256Hex(payload)
    fun payloadBytes(): ByteArray = payload.copyOf()
    fun signatureBytes(): ByteArray = detached.copyOf()

    companion object {
        const val HEADER = "QVOICE-CATALOGUE-SIG-V1"
        const val MAX_SIGNATURE_BYTES = 1024
        private val KEY_ID = Regex("[0-9a-f]{64}")
        private val BASE64 = Regex("[A-Za-z0-9+/]+={0,2}")

        /** Signature is SHA256withRSA over ASCII header + LF + key ID + LF +
         * exact payload bytes. All inputs are snapshotted before use. */
        fun verify(payload: ByteArray, detached: ByteArray, ring: CatalogueTrustRing): AuthenticatedCatalogue {
            if (payload.size !in 1..StrictCatalogueJson.MAX_BYTES) reject("Invalid catalogue size")
            if (detached.size !in 1..MAX_SIGNATURE_BYTES) reject("Invalid signature size")
            val bytes = payload.copyOf()
            val sigBytes = detached.copyOf()
            if (sigBytes.any { it.toInt() !in 32..126 && it != 10.toByte() }) reject("Invalid signature encoding")
            val lines = sigBytes.toString(Charsets.US_ASCII).split('\n')
            if (lines.size != 4 || lines[0] != HEADER || lines[3].isNotEmpty() || !KEY_ID.matches(lines[1]) ||
                !BASE64.matches(lines[2])) reject("Invalid signature format")
            val id = lines[1]
            val key = ring.key(id) ?: reject("Untrusted catalogue signer")
            val signature = try { Base64.getDecoder().decode(lines[2]) }
                catch (_: IllegalArgumentException) { reject("Invalid signature encoding") }
            if (signature.size != key.modulus.bitLength() / 8 || Base64.getEncoder().encodeToString(signature) != lines[2]) {
                reject("Invalid signature length or encoding")
            }
            val verified = try {
                Signature.getInstance("SHA256withRSA").run {
                    initVerify(key)
                    update("$HEADER\n$id\n".toByteArray(Charsets.US_ASCII))
                    update(bytes)
                    verify(signature)
                }
            } catch (_: GeneralSecurityException) { reject("Catalogue signature verification failed") }
              catch (_: java.security.ProviderException) { reject("Catalogue signature provider failed") }
            if (!verified) reject("Catalogue signature verification failed")
            // Do not parse attacker-supplied payloads until authenticated.
            return AuthenticatedCatalogue(bytes, sigBytes, id, RemoteCatalogueSchema.parseUntrusted(bytes).catalogue)
        }
        private fun reject(message: String): Nothing = throw CatalogueAuthenticationException(message)
    }
}

private fun sha256Hex(bytes: ByteArray): String = MessageDigest.getInstance("SHA-256").digest(bytes)
    .joinToString("") { (it.toInt() and 255).toString(16).padStart(2, '0') }
