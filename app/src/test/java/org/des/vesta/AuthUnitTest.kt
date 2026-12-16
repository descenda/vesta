package org.des.vesta

import org.des.vesta.crypto.CryptoEngine
import org.junit.Assert.*
import org.junit.Test

class AuthUnitTest {

    @Test
    fun testCryptoEngineKeyGeneration() {
        val crypto = CryptoEngine()
        assertNotNull(crypto.getPublicKeyPem())
        assertNotNull(crypto.getPrivateKeyPem())
        assertTrue(crypto.getPublicKeyPem().contains("BEGIN PUBLIC KEY"))
        assertTrue(crypto.getPrivateKeyPem().contains("BEGIN PRIVATE KEY"))
    }

    @Test
    fun testFernetEncryptionDecryption() {
        val crypto = CryptoEngine()
        val fernetKey = crypto.generateFernetKey()
        assertNotNull(fernetKey)

        val originalText = "Vesta Secure Test Message 12345!"
        val encrypted = crypto.encryptFernet(originalText, fernetKey)
        assertNotEquals(originalText, encrypted)

        val decrypted = crypto.decryptFernet(encrypted, fernetKey)
        assertEquals(originalText, decrypted)
    }

    @Test
    fun testFernetKeyExchange() {
        val alice = CryptoEngine()
        val bob = CryptoEngine()

        val fernetKey = alice.generateFernetKey()
        val encryptedKey = alice.encryptFernetKey(fernetKey, bob.getPublicKeyPem())
        assertNotNull(encryptedKey)

        val decryptedKey = bob.decryptFernetKey(encryptedKey)
        assertEquals(fernetKey, decryptedKey)
    }
}
