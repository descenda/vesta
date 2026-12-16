package org.des.vesta.crypto

import dev.whyoleg.cryptography.BinarySize.Companion.bits
import dev.whyoleg.cryptography.CryptographyProvider
import dev.whyoleg.cryptography.DelicateCryptographyApi
import dev.whyoleg.cryptography.algorithms.AES
import dev.whyoleg.cryptography.algorithms.HMAC
import dev.whyoleg.cryptography.algorithms.RSA
import dev.whyoleg.cryptography.algorithms.SHA256
import dev.whyoleg.cryptography.random.CryptographyRandom
import org.des.vesta.util.base64Decode
import org.des.vesta.util.base64Encode
import org.des.vesta.util.base64UrlDecode
import org.des.vesta.util.base64UrlEncode
import org.des.vesta.util.currentTimeMillis

/**
 * Multiplatform Fernet + RSA-OAEP implementation.
 *
 * The wire format is identical to the old Android-only JCA implementation:
 *  - RSA keys are exchanged as PEM (PKCS#8 private, SubjectPublicKeyInfo public).
 *  - Session keys are Fernet keys (32 random bytes, URL-safe Base64).
 *  - Messages are Fernet tokens: version | timestamp | IV | AES-CBC/PKCS7 | HMAC-SHA256.
 *
 * All platform crypto is delegated to cryptography-kotlin; no javax.crypto or
 * android.* imports exist in common code.
 */
@OptIn(DelicateCryptographyApi::class)
class CryptoEngine {
    private val provider = CryptographyProvider.Default
    private val rsa = provider.get(RSA.OAEP)
    private val aes = provider.get(AES.CBC)
    private val hmac = provider.get(HMAC)

    private val publicKey: RSA.OAEP.PublicKey
    private val privateKey: RSA.OAEP.PrivateKey

    constructor() {
        val keyPair = rsa.keyPairGenerator(2048.bits, SHA256).generateKeyBlocking()
        publicKey = keyPair.publicKey
        privateKey = keyPair.privateKey
    }

    constructor(privateKeyPem: String, publicKeyPem: String) {
        privateKey = rsa.privateKeyDecoder(SHA256).decodeFromByteArrayBlocking(
            RSA.PrivateKey.Format.PEM.Generic,
            normalizePem(privateKeyPem).encodeToByteArray()
        )
        publicKey = rsa.publicKeyDecoder(SHA256).decodeFromByteArrayBlocking(
            RSA.PublicKey.Format.PEM.Generic,
            normalizePem(publicKeyPem).encodeToByteArray()
        )
    }

    fun getPublicKeyPem(): String = publicKey
        .encodeToByteArrayBlocking(RSA.PublicKey.Format.PEM.Generic)
        .decodeToString()

    fun getPrivateKeyPem(): String = privateKey
        .encodeToByteArrayBlocking(RSA.PrivateKey.Format.PEM.Generic)
        .decodeToString()

    fun generateFernetKey(): String {
        val key = CryptographyRandom.Default.nextBytes(32)
        return base64UrlEncode(key)
    }

    fun decryptFernetKey(encryptedB64: String): String {
        val encryptedData = base64Decode(encryptedB64)
        val decryptedBytes = privateKey.decryptor().decryptBlocking(encryptedData)
        return decryptedBytes.decodeToString()
    }

    fun encryptFernetKey(fernetKeyB64: String, peerPublicKeyB64: String): String {
        val peerKey = rsa.publicKeyDecoder(SHA256).decodeFromByteArrayBlocking(
            RSA.PublicKey.Format.PEM.Generic,
            normalizePem(peerPublicKeyB64).encodeToByteArray()
        )
        val fernetKeyBytes = fernetKeyB64.encodeToByteArray()
        val encrypted = peerKey.encryptor().encryptBlocking(fernetKeyBytes)
        return base64Encode(encrypted)
    }

    fun encryptFernet(text: String, keyB64: String): String {
        val key = base64UrlDecode(keyB64)
        require(key.size == 32) { "Fernet key must be 32 bytes" }
        val signingKey = key.copyOfRange(0, 16)
        val encryptionKey = key.copyOfRange(16, 32)

        val iv = CryptographyRandom.Default.nextBytes(16)
        val aesKey = aes.keyDecoder().decodeFromByteArrayBlocking(AES.Key.Format.RAW, encryptionKey)
        val ciphertext = aesKey.cipher(padding = true).encryptWithIvBlocking(iv, text.encodeToByteArray())

        val timestampBytes = longToBytes(currentTimeMillis() / 1000)
        val dataToSign = ByteArray(1 + 8 + 16 + ciphertext.size)
        dataToSign[0] = 0x80.toByte()
        timestampBytes.copyInto(dataToSign, destinationOffset = 1)
        iv.copyInto(dataToSign, destinationOffset = 9)
        ciphertext.copyInto(dataToSign, destinationOffset = 25)

        val hmacKey = hmac.keyDecoder(SHA256)
            .decodeFromByteArrayBlocking(HMAC.Key.Format.RAW, signingKey)
        val signature = hmacKey.signatureGenerator().generateSignatureBlocking(dataToSign)

        val result = ByteArray(dataToSign.size + signature.size)
        dataToSign.copyInto(result)
        signature.copyInto(result, destinationOffset = dataToSign.size)
        return base64UrlEncode(result)
    }

    fun decryptFernet(tokenB64: String, keyB64: String): String {
        val key = base64UrlDecode(keyB64)
        require(key.size == 32) { "Fernet key must be 32 bytes" }
        val signingKey = key.copyOfRange(0, 16)
        val encryptionKey = key.copyOfRange(16, 32)

        val token = base64UrlDecode(tokenB64)
        require(token.size >= 1 + 8 + 16 + 16 + 32) { "Invalid Fernet token" }
        require(token[0] == 0x80.toByte()) { "Invalid version" }

        val hmacReceived = token.copyOfRange(token.size - 32, token.size)
        val dataToVerify = token.copyOfRange(0, token.size - 32)

        val hmacKey = hmac.keyDecoder(SHA256)
            .decodeFromByteArrayBlocking(HMAC.Key.Format.RAW, signingKey)
        val hmacCalculated = hmacKey.signatureGenerator().generateSignatureBlocking(dataToVerify)

        if (!constantTimeEquals(hmacReceived, hmacCalculated)) throw IllegalStateException("HMAC mismatch")

        val iv = dataToVerify.copyOfRange(9, 25)
        val ciphertext = dataToVerify.copyOfRange(25, dataToVerify.size)
        val aesKey = aes.keyDecoder().decodeFromByteArrayBlocking(AES.Key.Format.RAW, encryptionKey)
        val plaintext = aesKey.cipher(padding = true).decryptWithIvBlocking(iv, ciphertext)
        return plaintext.decodeToString()
    }

    private fun normalizePem(pem: String): String {
        val trimmed = pem.trim()
        if (trimmed.contains("-----BEGIN")) return trimmed
        // Backwards compatibility: accept a bare Base64/DER payload as well.
        val header = if (pem.contains("PRIVATE", ignoreCase = true)) {
            "-----BEGIN PRIVATE KEY-----"
        } else {
            "-----BEGIN PUBLIC KEY-----"
        }
        val footer = header.replace("BEGIN", "END")
        val body = trimmed.chunked(64).joinToString("\n")
        return "$header\n$body\n$footer"
    }

    private fun longToBytes(value: Long): ByteArray {
        val output = ByteArray(8)
        for (index in 0 until 8) {
            output[index] = ((value ushr (56 - index * 8)) and 0xFF).toByte()
        }
        return output
    }

    private fun constantTimeEquals(first: ByteArray, second: ByteArray): Boolean {
        if (first.size != second.size) return false
        var difference = 0
        for (index in first.indices) {
            difference = difference or (first[index].toInt() xor second[index].toInt())
        }
        return difference == 0
    }
}
