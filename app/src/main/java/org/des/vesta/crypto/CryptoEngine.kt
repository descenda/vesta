package org.des.vesta.crypto

import java.nio.ByteBuffer
import java.security.*
import java.security.spec.*
import javax.crypto.Cipher
import javax.crypto.Mac
import javax.crypto.spec.*

class CryptoEngine {
    private var keyPair: KeyPair

    constructor() {
        val kpg = KeyPairGenerator.getInstance("RSA")
        kpg.initialize(2048)
        keyPair = kpg.genKeyPair()
    }

    constructor(privateKeyPem: String, publicKeyPem: String) {
        val keyFactory = KeyFactory.getInstance("RSA")
        val privBytes = base64Decode(stripPemHeaders(privateKeyPem))
        val pubBytes = base64Decode(stripPemHeaders(publicKeyPem))
        
        val privateKey = keyFactory.generatePrivate(PKCS8EncodedKeySpec(privBytes))
        val publicKey = keyFactory.generatePublic(X509EncodedKeySpec(pubBytes))
        keyPair = KeyPair(publicKey, privateKey)
    }

    private fun stripPemHeaders(pem: String): String {
        return pem
            .replace("-----BEGIN PUBLIC KEY-----", "")
            .replace("-----END PUBLIC KEY-----", "")
            .replace("-----BEGIN PRIVATE KEY-----", "")
            .replace("-----END PRIVATE KEY-----", "")
            .replace("-----BEGIN RSA PUBLIC KEY-----", "")
            .replace("-----END RSA PUBLIC KEY-----", "")
            .replace("-----BEGIN RSA PRIVATE KEY-----", "")
            .replace("-----END RSA PRIVATE KEY-----", "")
            .replace("\\s".toRegex(), "")
            .trim()
    }

    fun getPublicKeyPem(): String {
        val pubKey = keyPair.public.encoded
        val b64 = base64Encode(pubKey)
        return "-----BEGIN PUBLIC KEY-----\n$b64\n-----END PUBLIC KEY-----"
    }
    
    fun getPrivateKeyPem(): String {
        val privKey = keyPair.private.encoded
        val b64 = base64Encode(privKey)
        return "-----BEGIN PRIVATE KEY-----\n$b64\n-----END PRIVATE KEY-----"
    }

    fun generateFernetKey(): String {
        val key = ByteArray(32)
        SecureRandom().nextBytes(key)
        return base64UrlEncode(key)
    }

    fun decryptFernetKey(encryptedB64: String): String {
        val encryptedData = base64Decode(encryptedB64)
        val cipher = Cipher.getInstance("RSA/ECB/OAEPWithSHA-256AndMGF1Padding")
        val oaepSpec = OAEPParameterSpec(
            "SHA-256", "MGF1", MGF1ParameterSpec.SHA256, PSource.PSpecified.DEFAULT
        )
        cipher.init(Cipher.DECRYPT_MODE, keyPair.private, oaepSpec)
        val decryptedBytes = cipher.doFinal(encryptedData)
        return String(decryptedBytes)
    }

    fun encryptFernetKey(fernetKeyB64: String, peerPublicKeyB64: String): String {
        val cleanKey = peerPublicKeyB64
            .replace("-----BEGIN PUBLIC KEY-----", "")
            .replace("-----END PUBLIC KEY-----", "")
            .replace("-----BEGIN RSA PUBLIC KEY-----", "")
            .replace("-----END RSA PUBLIC KEY-----", "")
            .replace("\\s".toRegex(), "")
            .replace("\\n", "")
            .replace("\\r", "")
            .trim()

        val fernetKeyBytes = fernetKeyB64.toByteArray()

        val peerKeyBytes = try {
            base64Decode(cleanKey)
        } catch (e: Exception) {
            throw Exception("Base64 decode failed: ${e.message}")
        }

        val keyFactory = KeyFactory.getInstance("RSA")
        val peerPublicKey = keyFactory.generatePublic(X509EncodedKeySpec(peerKeyBytes))

        val cipher = Cipher.getInstance("RSA/ECB/OAEPWithSHA-256AndMGF1Padding")
        val oaepSpec = OAEPParameterSpec(
            "SHA-256", "MGF1", MGF1ParameterSpec.SHA256, PSource.PSpecified.DEFAULT
        )
        cipher.init(Cipher.ENCRYPT_MODE, peerPublicKey, oaepSpec)
        val encrypted = cipher.doFinal(fernetKeyBytes)
        return base64Encode(encrypted)
    }

    fun encryptFernet(text: String, keyB64: String): String {
        val key = base64UrlDecode(keyB64)
        val signingKey = key.copyOfRange(0, 16)
        val encryptionKey = key.copyOfRange(16, 32)

        val iv = ByteArray(16)
        SecureRandom().nextBytes(iv)

        val cipher = Cipher.getInstance("AES/CBC/PKCS5Padding")
        cipher.init(Cipher.ENCRYPT_MODE, SecretKeySpec(encryptionKey, "AES"), IvParameterSpec(iv))
        val ciphertext = cipher.doFinal(text.toByteArray())

        val version = 0x80.toByte()
        val timestamp = (System.currentTimeMillis() / 1000)
        val timestampBytes = ByteBuffer.allocate(8).putLong(timestamp).array()

        val dataToSign = ByteBuffer.allocate(1 + 8 + 16 + ciphertext.size)
            .put(version)
            .put(timestampBytes)
            .put(iv)
            .put(ciphertext)
            .array()

        val mac = Mac.getInstance("HmacSHA256")
        mac.init(SecretKeySpec(signingKey, "HmacSHA256"))
        val hmac = mac.doFinal(dataToSign)

        val result = ByteBuffer.allocate(dataToSign.size + 32)
            .put(dataToSign)
            .put(hmac)
            .array()

        return base64UrlEncode(result)
    }

    fun decryptFernet(tokenB64: String, keyB64: String): String {
        val key = base64UrlDecode(keyB64)
        val signingKey = key.copyOfRange(0, 16)
        val encryptionKey = key.copyOfRange(16, 32)

        val token = base64UrlDecode(tokenB64)
        if (token[0] != 0x80.toByte()) throw Exception("Invalid version")

        val hmacReceived = token.copyOfRange(token.size - 32, token.size)
        val dataToVerify = token.copyOfRange(0, token.size - 32)

        val mac = Mac.getInstance("HmacSHA256")
        mac.init(SecretKeySpec(signingKey, "HmacSHA256"))
        val hmacCalculated = mac.doFinal(dataToVerify)

        if (!MessageDigest.isEqual(hmacReceived, hmacCalculated)) throw Exception("HMAC mismatch")

        val iv = dataToVerify.copyOfRange(9, 25)
        val ciphertext = dataToVerify.copyOfRange(25, dataToVerify.size)

        val cipher = Cipher.getInstance("AES/CBC/PKCS5Padding")
        cipher.init(Cipher.DECRYPT_MODE, SecretKeySpec(encryptionKey, "AES"), IvParameterSpec(iv))
        return String(cipher.doFinal(ciphertext))
    }

    companion object {
        fun base64Encode(bytes: ByteArray): String {
            return try {
                android.util.Base64.encodeToString(bytes, android.util.Base64.NO_WRAP)
                    ?: java.util.Base64.getEncoder().encodeToString(bytes)
            } catch (e: Throwable) {
                java.util.Base64.getEncoder().encodeToString(bytes)
            }
        }

        fun base64Decode(str: String): ByteArray {
            return try {
                android.util.Base64.decode(str, android.util.Base64.DEFAULT)
                    ?: java.util.Base64.getDecoder().decode(str)
            } catch (e: Throwable) {
                java.util.Base64.getDecoder().decode(str.replace("\n", "").replace("\r", "").trim())
            }
        }

        fun base64UrlEncode(bytes: ByteArray): String {
            return try {
                android.util.Base64.encodeToString(bytes, android.util.Base64.URL_SAFE or android.util.Base64.NO_WRAP)
                    ?: java.util.Base64.getUrlEncoder().withoutPadding().encodeToString(bytes)
            } catch (e: Throwable) {
                java.util.Base64.getUrlEncoder().withoutPadding().encodeToString(bytes)
            }
        }

        fun base64UrlDecode(str: String): ByteArray {
            return try {
                android.util.Base64.decode(str, android.util.Base64.URL_SAFE)
                    ?: java.util.Base64.getUrlDecoder().decode(str)
            } catch (e: Throwable) {
                java.util.Base64.getUrlDecoder().decode(str)
            }
        }
    }
}
