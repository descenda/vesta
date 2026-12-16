package org.des.vesta.platform

import androidx.compose.ui.graphics.ImageBitmap

/** Decodes an encoded image payload (JPEG/PNG bytes) into a Compose ImageBitmap. */
expect fun decodeImageBitmap(bytes: ByteArray): ImageBitmap?

/**
 * Scales an encoded image down so its longer side is at most [maxDimension]
 * and re-encodes it as JPEG with the given [quality] (1..100).
 * Returns null if the image cannot be decoded or encoded.
 */
expect fun compressImageToJpeg(
    originalBytes: ByteArray,
    maxDimension: Int,
    quality: Int
): ByteArray?
