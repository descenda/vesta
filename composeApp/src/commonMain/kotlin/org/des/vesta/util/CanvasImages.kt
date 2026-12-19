package org.des.vesta.util

/** True when [bytes] starts with a GIF87a/GIF89a header. */
fun isGifBytes(bytes: ByteArray): Boolean {
    if (bytes.size < 6) return false
    return bytes[0] == 'G'.code.toByte() && bytes[1] == 'I'.code.toByte() &&
        bytes[2] == 'F'.code.toByte() && bytes[3] == '8'.code.toByte() &&
        (bytes[4] == '7'.code.toByte() || bytes[4] == '9'.code.toByte()) &&
        bytes[5] == 'a'.code.toByte()
}

/** Reads the logical screen dimensions from a GIF header, or null if invalid. */
fun readGifDimensions(bytes: ByteArray): Pair<Int, Int>? {
    if (!isGifBytes(bytes)) return null
    val width = (bytes[6].toInt() and 0xFF) or ((bytes[7].toInt() and 0xFF) shl 8)
    val height = (bytes[8].toInt() and 0xFF) or ((bytes[9].toInt() and 0xFF) shl 8)
    if (width <= 0 || height <= 0) return null
    return width to height
}

/**
 * Default on-canvas size (in canvas/world dp) for a photo or GIF while keeping
 * its aspect ratio and making tiny images comfortably visible.
 */
fun fitCanvasMediaSize(
    width: Int,
    height: Int,
    maxSide: Float = 240f,
    minSize: Float = 64f
): Pair<Float, Float> {
    val safeWidth = width.coerceAtLeast(1).toFloat()
    val safeHeight = height.coerceAtLeast(1).toFloat()
    val longest = maxOf(safeWidth, safeHeight)
    var factor = maxSide / longest
    if (longest * factor < 96f) factor = 96f / longest
    var outWidth = safeWidth * factor
    var outHeight = safeHeight * factor
    if (outWidth < minSize) {
        outHeight *= minSize / outWidth
        outWidth = minSize
    }
    if (outHeight < minSize) {
        outWidth *= minSize / outHeight
        outHeight = minSize
    }
    return outWidth to outHeight
}
