package org.des.vesta

import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import org.des.vesta.data.MessageMetadata
import org.des.vesta.data.decodeMessageMetadata
import org.des.vesta.data.encodeMessageMetadata
import org.des.vesta.data.parseIncomingMetadata
import org.des.vesta.data.putInto
import org.des.vesta.util.buildPcmWav
import org.des.vesta.util.formatVoiceDuration
import org.des.vesta.util.parsePcmWav
import org.des.vesta.util.parseWavDurationMs
import org.des.vesta.util.wavToMonoFloat
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class VoiceMessageTest {

    @Test
    fun wavHeaderRoundTripsDuration() {
        val pcm = ByteArray(32_000) // 1 second of 16 kHz mono 16-bit
        val wav = buildPcmWav(pcm, sampleRate = 16_000, channels = 1, bitsPerSample = 16)

        assertEquals(44 + pcm.size, wav.size)
        assertEquals(1000L, parseWavDurationMs(wav))
    }

    @Test
    fun formatVoiceDurationUsesMinuteSeconds() {
        assertEquals("0:00", formatVoiceDuration(0L))
        assertEquals("0:01", formatVoiceDuration(500L))
        assertEquals("0:05", formatVoiceDuration(5_000L))
        assertEquals("1:05", formatVoiceDuration(65_000L))
        assertEquals("2:00", formatVoiceDuration(120_000L))
    }

    @Test
    fun rejectsNonWavData() {
        assertEquals(0L, parseWavDurationMs(ByteArray(0)))
        assertEquals(0L, parseWavDurationMs(ByteArray(100) { 1 }))
    }

    @Test
    fun parsesPcmWavAndConvertsMonoToFloatSamples() {
        val pcm = pcm16(0, 16384, -16384, Short.MAX_VALUE, Short.MIN_VALUE)
        val wav = buildPcmWav(pcm, sampleRate = 8_000, channels = 1, bitsPerSample = 16)

        val parsed = parsePcmWav(wav)
        assertNotNull(parsed)
        assertEquals(8_000, parsed.sampleRate)
        assertEquals(1, parsed.channels)
        assertEquals(5 * 2, parsed.pcm.size)

        val converted = wavToMonoFloat(wav)
        assertNotNull(converted)
        val (samples, sampleRate) = converted
        assertEquals(8_000, sampleRate)
        assertEquals(5, samples.size)
        assertTrue(abs(samples[0]) < 0.0001f)
        assertTrue(abs(samples[1] - 0.5f) < 0.001f)
        assertTrue(abs(samples[2] + 0.5f) < 0.001f)
        assertTrue(samples[3] > 0.999f)
        assertTrue(abs(samples[4] + 1f) < 0.0001f)
    }

    @Test
    fun mixesStereoPcmToMonoSamples() {
        val pcm = pcm16(16384, -16384, 16384, 16384)
        val wav = buildPcmWav(pcm, sampleRate = 16_000, channels = 2, bitsPerSample = 16)

        val parsed = parsePcmWav(wav)
        assertNotNull(parsed)
        assertEquals(2, parsed.channels)

        val converted = wavToMonoFloat(wav)
        assertNotNull(converted)
        val (samples, sampleRate) = converted
        assertEquals(16_000, sampleRate)
        assertEquals(2, samples.size)
        assertTrue(abs(samples[0]) < 0.001f)
        assertTrue(abs(samples[1] - 0.5f) < 0.001f)
    }

    @Test
    fun rejectsMalformedOrUnsupportedPcmWav() {
        assertNull(parsePcmWav(ByteArray(10)))
        val corrupted = buildPcmWav(pcm16(1), 8_000, 1)
        corrupted[0] = 'X'.code.toByte()
        assertNull(parsePcmWav(corrupted))

        val pcm8 = buildPcmWav(ByteArray(16), 8_000, 1, bitsPerSample = 8)
        val parsed8 = parsePcmWav(pcm8)
        assertNotNull(parsed8)
        assertEquals(8, parsed8.bitsPerSample)
        assertNull(wavToMonoFloat(pcm8))
    }

    @Test
    fun voiceDurationTravelsInPacketAndStoredMetadata() {
        val metadata = MessageMetadata(uid = "voice-1", voiceDurationMs = 4_321L)
        val stored = decodeMessageMetadata(encodeMessageMetadata(metadata))
        assertNotNull(stored)
        assertEquals(4_321L, stored.voiceDurationMs)

        val outbound = buildJsonObject { metadata.putInto(this) }
        assertEquals("4321", outbound["voice_duration_ms"]?.toString())

        val incoming = parseIncomingMetadata(
            buildJsonObject {
                put("uid", "voice-2")
                put("voice_duration_ms", 2_500L)
            }
        )
        assertEquals(2_500L, incoming.voiceDurationMs)

        val missing = parseIncomingMetadata(buildJsonObject { put("uid", "text-1") })
        assertNull(missing.voiceDurationMs)
    }
}

private fun pcm16(vararg samples: Short): ByteArray {
    val out = ByteArray(samples.size * 2)
    samples.forEachIndexed { index, sample ->
        val value = sample.toInt()
        out[index * 2] = (value and 0xFF).toByte()
        out[index * 2 + 1] = ((value ushr 8) and 0xFF).toByte()
    }
    return out
}
