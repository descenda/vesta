package org.des.vesta

import org.des.vesta.crypto.CryptoEngine
import org.des.vesta.util.base64Decode
import org.des.vesta.util.base64Encode
import org.des.vesta.util.base64UrlDecode
import org.des.vesta.util.base64UrlEncode
import org.des.vesta.util.currentTimeMillis
import org.des.vesta.util.formatStickerDate
import org.des.vesta.util.formatStickerTime
import org.des.vesta.util.formatTime
import org.des.vesta.util.formatTimeShort
import org.des.vesta.util.randomHexId
import org.des.vesta.util.randomUuid
import androidx.compose.ui.graphics.luminance
import org.des.vesta.platform.formatDecimal
import org.des.vesta.platform.localizedShortMonthNames
import org.des.vesta.ui.theme.DarkColorScheme
import org.des.vesta.ui.theme.LightColorScheme
import org.des.vesta.ui.theme.effectiveContrastLevel
import org.des.vesta.ui.theme.withContrastBoost
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

class CryptoEngineTest {

    @Test
    fun testCryptoEngineKeyGeneration() {
        val crypto = CryptoEngine()
        assertTrue(crypto.getPublicKeyPem().contains("BEGIN PUBLIC KEY"))
        assertTrue(crypto.getPrivateKeyPem().contains("BEGIN PRIVATE KEY"))
    }

    @Test
    fun testRestoredKeyPairKeepsWorking() {
        val original = CryptoEngine()
        val restored = CryptoEngine(original.getPrivateKeyPem(), original.getPublicKeyPem())
        assertEquals(original.getPublicKeyPem(), restored.getPublicKeyPem())
        assertNotEquals(original.generateFernetKey(), restored.generateFernetKey())
    }

    @Test
    fun testFernetEncryptionDecryption() {
        val crypto = CryptoEngine()
        val fernetKey = crypto.generateFernetKey()

        val originalText = "Vesta Secure Test Message 12345!"
        val encrypted = crypto.encryptFernet(originalText, fernetKey)
        assertNotEquals(originalText, encrypted)

        val decrypted = crypto.decryptFernet(encrypted, fernetKey)
        assertEquals(originalText, decrypted)
    }

    @Test
    fun testFernetRejectsTamperedToken() {
        val crypto = CryptoEngine()
        val fernetKey = crypto.generateFernetKey()
        val encrypted = crypto.encryptFernet("authenticated payload", fernetKey)

        // Flip a payload byte: the trailing HMAC-SHA256 no longer verifies.
        val raw = base64UrlDecode(encrypted)
        raw[30] = (raw[30].toInt() xor 0x01).toByte()
        val tampered = base64UrlEncode(raw)

        assertFailsWith<Exception> { crypto.decryptFernet(tampered, fernetKey) }
    }

    @Test
    fun testFernetRejectsWrongKey() {
        val crypto = CryptoEngine()
        val encrypted = crypto.encryptFernet("for alice only", crypto.generateFernetKey())
        assertFailsWith<Exception> {
            crypto.decryptFernet(encrypted, crypto.generateFernetKey())
        }
    }

    @Test
    fun testFernetKeyExchange() {
        val alice = CryptoEngine()
        val bob = CryptoEngine()

        val fernetKey = alice.generateFernetKey()
        val encryptedKey = alice.encryptFernetKey(fernetKey, bob.getPublicKeyPem())
        assertNotEquals(fernetKey, encryptedKey)

        val decryptedKey = bob.decryptFernetKey(encryptedKey)
        assertEquals(fernetKey, decryptedKey)
    }
}

class Base64CodecTest {

    @Test
    fun testStandardRoundTrip() {
        // 0xFB 0xEF is the classic "+/" case; also cover 1- and 2-byte remainders.
        val samples = listOf(
            byteArrayOf(),
            byteArrayOf(0x66),
            byteArrayOf(0x66, 0x6F),
            byteArrayOf(0x66, 0x6F, 0x6F),
            byteArrayOf(0x66, 0x6F, 0x6F, 0x62),
            byteArrayOf(0xFB.toByte(), 0xEF.toByte())
        )
        for (sample in samples) {
            assertContentEquals(sample, base64Decode(base64Encode(sample)))
        }
        assertEquals("Zm9v", base64Encode("foo".encodeToByteArray()))
        assertEquals("Zm8=", base64Encode("fo".encodeToByteArray()))
        assertEquals("Zg==", base64Encode("f".encodeToByteArray()))
        assertEquals("+/8=", base64Encode(byteArrayOf(0xFB.toByte(), 0xFF.toByte())))
    }

    @Test
    fun testUrlSafeRoundTripWithoutPadding() {
        val sample = byteArrayOf(0xFB.toByte(), 0xEF.toByte(), 0xFF.toByte(), 0x01)
        val encoded = base64UrlEncode(sample)
        assertTrue('=' !in encoded)
        assertTrue('+' !in encoded)
        assertTrue('/' !in encoded)
        assertContentEquals(sample, base64UrlDecode(encoded))
        // Decoder also accepts padded input.
        assertContentEquals(sample, base64UrlDecode(encoded + "="))
    }

    @Test
    fun testDecodeRejectsInvalidLength() {
        assertFailsWith<IllegalArgumentException> { base64Decode("A") }
    }

    @Test
    fun testDecodeIgnoresWhitespaceInPemBodies() {
        val bytes = byteArrayOf(1, 2, 3, 4, 5)
        val encoded = base64Encode(bytes)
        val withBreaks = encoded.chunked(2).joinToString("\n")
        assertContentEquals(bytes, base64Decode(withBreaks))
    }
}

class TimeAndIdTest {

    @Test
    fun testRandomIds() {
        assertEquals(32, randomHexId().length)
        assertTrue(randomHexId().all { it in "0123456789abcdef" })
        val uuid = randomUuid()
        assertEquals(36, uuid.length)
        assertEquals(4, uuid.count { it == '-' })
        assertNotEquals(randomUuid(), randomUuid())
    }

    @Test
    fun testStickerFormatting() {
        assertTrue(Regex("\\d{2}:\\d{2}").matches(formatStickerTime()))

        val months = localizedShortMonthNames()
        assertEquals(12, months.size)
        assertTrue(months.all { it.isNotEmpty() })

        val stickerDate = formatStickerDate()
        assertTrue(
            months.any { stickerDate.startsWith(it) },
            "sticker date should use a localized month: $stickerDate"
        )
        assertTrue(Regex(".+ \\d{2}").matches(stickerDate))
    }

    @Test
    fun testMessageTimeFormatting() {
        val now = currentTimeMillis()
        assertTrue(Regex("\\d{2}:\\d{2}").matches(formatTime(now)))
        assertTrue(Regex("\\d{2}:\\d{2}").matches(formatTimeShort(now)))

        val longAgo = now - 3L * 86_400_000L
        assertTrue(Regex(".+ \\d{2}, \\d{2}:\\d{2}").matches(formatTime(longAgo)))
        assertTrue(Regex(".+ \\d{2}").matches(formatTimeShort(longAgo)))
        assertEquals("", formatTimeShort(0L))
    }

    @Test
    fun testLocaleAwareDecimalFormatting() {
        val formatted = formatDecimal(1.0f, 2)
        assertTrue(
            Regex("1[.,]00").matches(formatted),
            "unexpected locale decimal format: $formatted"
        )
    }
}

class ContrastBoostTest {

    @Test
    fun testZeroLevelLeavesSchemeUnchanged() {
        val boosted = LightColorScheme.withContrastBoost(0f)
        assertEquals(LightColorScheme.onSurface, boosted.onSurface)
        assertEquals(LightColorScheme.onPrimaryContainer, boosted.onPrimaryContainer)
        // Non-finite levels are treated as "no boost" as well.
        assertEquals(
            LightColorScheme.onSurface,
            LightColorScheme.withContrastBoost(Float.NaN).onSurface
        )
    }

    @Test
    fun testHighContrastDarkensForegroundOnLightScheme() {
        val boosted = LightColorScheme.withContrastBoost(1f)
        assertTrue(
            boosted.onSurface.luminance() < LightColorScheme.onSurface.luminance(),
            "onSurface should move toward black on a light scheme"
        )
        assertTrue(
            boosted.onPrimaryContainer.luminance() <
                LightColorScheme.onPrimaryContainer.luminance()
        )
        // Backgrounds themselves are untouched.
        assertEquals(LightColorScheme.surface, boosted.surface)
        assertEquals(LightColorScheme.primaryContainer, boosted.primaryContainer)
    }

    @Test
    fun testHighContrastLightensForegroundOnDarkScheme() {
        val boosted = DarkColorScheme.withContrastBoost(1f)
        assertTrue(
            boosted.onSurface.luminance() > DarkColorScheme.onSurface.luminance(),
            "onSurface should move toward white on a dark scheme"
        )
        assertTrue(
            boosted.onPrimaryContainer.luminance() >
                DarkColorScheme.onPrimaryContainer.luminance()
        )
    }

    @Test
    fun testReducedContrastSoftensForeground() {
        val softened = LightColorScheme.withContrastBoost(-1f)
        val before = kotlin.math.abs(
            LightColorScheme.onSurface.luminance() - LightColorScheme.surface.luminance()
        )
        val after = kotlin.math.abs(
            softened.onSurface.luminance() - softened.surface.luminance()
        )
        assertTrue(after < before, "negative level should reduce foreground/background distance")
    }

    @Test
    fun testEffectiveContrastLevelPrecedence() {
        // In-app toggle forces at least high; otherwise the system level wins.
        assertEquals(1f, effectiveContrastLevel(highContrast = true, systemLevel = 0f))
        assertEquals(1f, effectiveContrastLevel(highContrast = true, systemLevel = -1f))
        assertEquals(0.5f, effectiveContrastLevel(highContrast = false, systemLevel = 0.5f))
        assertEquals(-1f, effectiveContrastLevel(highContrast = false, systemLevel = -1f))
        assertEquals(0f, effectiveContrastLevel(highContrast = false, systemLevel = Float.NaN))
    }
}
