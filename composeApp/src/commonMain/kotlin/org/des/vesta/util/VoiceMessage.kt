package org.des.vesta.util

/** Longest voice note that can be recorded in one go. */
const val MAX_VOICE_RECORDING_MS: Long = 120_000L

/** Canonical 44-byte WAV header constants for 16-bit PCM. */
private const val WAV_HEADER_SIZE = 44

/**
 * Wraps raw little-endian PCM samples in a minimal PCM WAV container so the
 * audio can be decrypted on the other side and played without extra codecs.
 */
fun buildPcmWav(
    pcm: ByteArray,
    sampleRate: Int,
    channels: Int,
    bitsPerSample: Int = 16
): ByteArray {
    val blockAlign = channels * bitsPerSample / 8
    val byteRate = sampleRate * blockAlign
    val dataSize = pcm.size
    val out = ByteArray(WAV_HEADER_SIZE + dataSize)

    writeAscii(out, 0, "RIFF")
    writeIntLe(out, 4, 36 + dataSize)
    writeAscii(out, 8, "WAVE")
    writeAscii(out, 12, "fmt ")
    writeIntLe(out, 16, 16)
    writeShortLe(out, 20, 1) // PCM
    writeShortLe(out, 22, channels)
    writeIntLe(out, 24, sampleRate)
    writeIntLe(out, 28, byteRate)
    writeShortLe(out, 32, blockAlign)
    writeShortLe(out, 34, bitsPerSample)
    writeAscii(out, 36, "data")
    writeIntLe(out, 40, dataSize)
    pcm.copyInto(out, WAV_HEADER_SIZE)
    return out
}

/** Reads the playback duration of a PCM WAV payload in milliseconds, or 0. */
fun parseWavDurationMs(wav: ByteArray): Long {
    if (wav.size < WAV_HEADER_SIZE) return 0L
    if (!matchesAscii(wav, 0, "RIFF") || !matchesAscii(wav, 8, "WAVE")) return 0L

    var byteRate = 0L
    var dataSize = -1L
    var pos = 12
    while (pos + 8 <= wav.size) {
        val chunkId = String(wav, pos, 4, Charsets.US_ASCII)
        val chunkSize = readIntLe(wav, pos + 4).toLong() and 0xFFFFFFFFL
        val body = pos + 8
        when (chunkId) {
            "fmt " -> {
                if (body + 16 <= wav.size) {
                    val channels = readShortLe(wav, body + 2)
                    val sampleRate = readIntLe(wav, body + 4)
                    val bitsPerSample = readShortLe(wav, body + 14)
                    val fromFormat = channels.toLong() * sampleRate.toLong() *
                        bitsPerSample.toLong() / 8L
                    val headerByteRate = readIntLe(wav, body + 8).toLong() and 0xFFFFFFFFL
                    byteRate = if (fromFormat > 0L) fromFormat else headerByteRate
                }
            }
            "data" -> {
                dataSize = if (chunkSize > 0L && body + chunkSize <= wav.size) {
                    chunkSize
                } else {
                    (wav.size - body).toLong().coerceAtLeast(0L)
                }
                if (byteRate > 0L) break
            }
        }
        if (chunkSize < 0L) break
        val next = body.toLong() + chunkSize + (chunkSize and 1L)
        if (next > Int.MAX_VALUE || next >= wav.size) break
        pos = next.toInt()
    }

    if (byteRate <= 0L || dataSize <= 0L) return 0L
    return dataSize * 1000L / byteRate
}

/** Formats a voice note duration as `m:ss`. */
fun formatVoiceDuration(durationMs: Long): String {
    val totalSeconds = if (durationMs <= 0L) {
        0L
    } else {
        ((durationMs + 500L) / 1000L).coerceAtLeast(1L)
    }
    val minutes = totalSeconds / 60L
    val seconds = totalSeconds % 60L
    return "$minutes:${seconds.toString().padStart(2, '0')}"
}

private fun matchesAscii(bytes: ByteArray, offset: Int, text: String): Boolean {
    if (offset + text.length > bytes.size) return false
    for (i in text.indices) {
        if (bytes[offset + i].toInt() and 0xFF != text[i].code) return false
    }
    return true
}

private fun writeAscii(bytes: ByteArray, offset: Int, text: String) {
    for (i in text.indices) {
        bytes[offset + i] = text[i].code.toByte()
    }
}

private fun writeShortLe(bytes: ByteArray, offset: Int, value: Int) {
    bytes[offset] = (value and 0xFF).toByte()
    bytes[offset + 1] = ((value ushr 8) and 0xFF).toByte()
}

private fun writeIntLe(bytes: ByteArray, offset: Int, value: Int) {
    bytes[offset] = (value and 0xFF).toByte()
    bytes[offset + 1] = ((value ushr 8) and 0xFF).toByte()
    bytes[offset + 2] = ((value ushr 16) and 0xFF).toByte()
    bytes[offset + 3] = ((value ushr 24) and 0xFF).toByte()
}

private fun readShortLe(bytes: ByteArray, offset: Int): Int {
    return (bytes[offset].toInt() and 0xFF) or
        ((bytes[offset + 1].toInt() and 0xFF) shl 8)
}

private fun readIntLe(bytes: ByteArray, offset: Int): Int {
    return (bytes[offset].toInt() and 0xFF) or
        ((bytes[offset + 1].toInt() and 0xFF) shl 8) or
        ((bytes[offset + 2].toInt() and 0xFF) shl 16) or
        ((bytes[offset + 3].toInt() and 0xFF) shl 24)
}

/** Decoded PCM payload of a WAV file together with its audio format. */
data class PcmWav(
    val pcm: ByteArray,
    val sampleRate: Int,
    val channels: Int,
    val bitsPerSample: Int
)

/**
 * Parses an uncompressed PCM WAV file. Returns `null` for non-PCM, truncated
 * or malformed files so callers can degrade gracefully instead of crashing.
 */
fun parsePcmWav(wav: ByteArray): PcmWav? {
    if (wav.size < WAV_HEADER_SIZE) return null
    if (!matchesAscii(wav, 0, "RIFF") || !matchesAscii(wav, 8, "WAVE")) return null

    var audioFormat = 0
    var channels = 0
    var sampleRate = 0
    var bitsPerSample = 0
    var dataOffset = -1
    var dataSize = 0
    var pos = 12
    while (pos + 8 <= wav.size) {
        val chunkId = String(wav, pos, 4, Charsets.US_ASCII)
        val chunkSize = readIntLe(wav, pos + 4).toLong() and 0xFFFFFFFFL
        val body = pos + 8
        when (chunkId) {
            "fmt " -> {
                if (body + 16 <= wav.size) {
                    audioFormat = readShortLe(wav, body)
                    channels = readShortLe(wav, body + 2)
                    sampleRate = readIntLe(wav, body + 4)
                    bitsPerSample = readShortLe(wav, body + 14)
                }
            }
            "data" -> {
                if (dataOffset < 0) {
                    val available = (wav.size - body).toLong().coerceAtLeast(0L)
                    val size = if (chunkSize in 1..available) chunkSize else available
                    if (size > 0L && size <= Int.MAX_VALUE) {
                        dataOffset = body
                        dataSize = size.toInt()
                    }
                }
            }
        }
        if (audioFormat == 1 && channels > 0 && sampleRate > 0 &&
            bitsPerSample > 0 && dataOffset >= 0 && dataSize > 0
        ) {
            return PcmWav(
                pcm = wav.copyOfRange(dataOffset, dataOffset + dataSize),
                sampleRate = sampleRate,
                channels = channels,
                bitsPerSample = bitsPerSample
            )
        }
        val next = body.toLong() + chunkSize + (chunkSize and 1L)
        if (next > Int.MAX_VALUE || next >= wav.size) break
        pos = next.toInt()
    }
    return null
}

/**
 * Converts a 16-bit PCM WAV payload into mono floating-point samples in the
 * range [-1, 1] for speech recognition. Returns the samples and sample rate,
 * or `null` when the payload is not 16-bit PCM.
 */
fun wavToMonoFloat(wav: ByteArray): Pair<FloatArray, Int>? {
    val parsed = parsePcmWav(wav) ?: return null
    if (parsed.bitsPerSample != 16 || parsed.channels <= 0) return null
    val bytesPerFrame = 2 * parsed.channels
    val frameCount = parsed.pcm.size / bytesPerFrame
    if (frameCount <= 0) return null
    val samples = FloatArray(frameCount)
    var offset = 0
    for (frame in 0 until frameCount) {
        var sum = 0f
        for (channel in 0 until parsed.channels) {
            val low = parsed.pcm[offset].toInt() and 0xFF
            val high = parsed.pcm[offset + 1].toInt() shl 8
            val sample = (high or low).toShort().toInt()
            sum += sample / 32768f
            offset += 2
        }
        samples[frame] = sum / parsed.channels
    }
    return samples to parsed.sampleRate
}
