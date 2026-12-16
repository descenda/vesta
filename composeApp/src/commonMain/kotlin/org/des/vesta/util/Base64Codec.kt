package org.des.vesta.util

/**
 * Small, dependency-free Base64 codec used from common code.
 *
 * Standard Base64 is used for PEM/DER and image payloads, URL-safe Base64 without
 * padding is used for Fernet keys/tokens (matching the original implementation).
 */
object Base64Codec {
    private const val STANDARD_ALPHABET =
        "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789+/"
    private const val URL_ALPHABET =
        "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789-_"

    fun encode(bytes: ByteArray): String = encodeInternal(bytes, STANDARD_ALPHABET, pad = true)

    fun encodeUrl(bytes: ByteArray): String = encodeInternal(bytes, URL_ALPHABET, pad = false)

    fun decode(text: String): ByteArray = decodeInternal(text)

    fun decodeUrl(text: String): ByteArray = decodeInternal(text)

    private fun encodeInternal(bytes: ByteArray, alphabet: String, pad: Boolean): String {
        if (bytes.isEmpty()) return ""
        val output = StringBuilder((bytes.size + 2) / 3 * 4)
        var index = 0
        while (index < bytes.size) {
            val b0 = bytes[index].toInt() and 0xFF
            val hasSecond = index + 1 < bytes.size
            val hasThird = index + 2 < bytes.size
            val b1 = if (hasSecond) bytes[index + 1].toInt() and 0xFF else 0
            val b2 = if (hasThird) bytes[index + 2].toInt() and 0xFF else 0

            output.append(alphabet[b0 ushr 2])
            output.append(alphabet[((b0 and 0x03) shl 4) or (b1 ushr 4)])
            if (hasSecond) {
                output.append(alphabet[((b1 and 0x0F) shl 2) or (b2 ushr 6)])
            } else if (pad) {
                output.append('=')
            }
            if (hasThird) {
                output.append(alphabet[b2 and 0x3F])
            } else if (pad) {
                output.append('=')
            }
            index += 3
        }
        return output.toString()
    }

    private fun decodeInternal(text: String): ByteArray {
        val cleaned = text
            .filterNot { it.isWhitespace() }
            .replace('-', '+')
            .replace('_', '/')

        if (cleaned.isEmpty()) return ByteArray(0)

        val withoutPadding = cleaned.trimEnd('=')
        val remainder = withoutPadding.length % 4
        if (remainder == 1) {
            throw IllegalArgumentException("Invalid Base64 length")
        }
        // Size the output from the padded length, but decode only the data
        // characters: the synthetic '=' padding must not be fed to valueOf().
        val paddedLength = when (remainder) {
            0 -> withoutPadding.length
            2 -> withoutPadding.length + 2
            else -> withoutPadding.length + 1
        }

        val output = ByteArray(paddedLength / 4 * 3)
        var outputIndex = 0
        var buffer = 0
        var bitsInBuffer = 0

        for (character in withoutPadding) {
            val value = valueOf(character)
            if (value < 0) throw IllegalArgumentException("Invalid Base64 character: $character")
            buffer = (buffer shl 6) or value
            bitsInBuffer += 6
            if (bitsInBuffer >= 8) {
                bitsInBuffer -= 8
                output[outputIndex++] = ((buffer ushr bitsInBuffer) and 0xFF).toByte()
            }
        }

        return if (outputIndex == output.size) output else output.copyOf(outputIndex)
    }

    private fun valueOf(character: Char): Int = when (character) {
        in 'A'..'Z' -> character - 'A'
        in 'a'..'z' -> character - 'a' + 26
        in '0'..'9' -> character - '0' + 52
        '+' -> 62
        '/' -> 63
        else -> -1
    }
}

fun base64Encode(bytes: ByteArray): String = Base64Codec.encode(bytes)

fun base64Decode(text: String): ByteArray = Base64Codec.decode(text)

fun base64UrlEncode(bytes: ByteArray): String = Base64Codec.encodeUrl(bytes)

fun base64UrlDecode(text: String): ByteArray = Base64Codec.decodeUrl(text)
