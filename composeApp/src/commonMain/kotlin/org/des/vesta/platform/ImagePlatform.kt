package org.des.vesta.platform

import androidx.compose.ui.graphics.ImageBitmap

/** Decodes an encoded image payload (JPEG/PNG bytes) into a Compose ImageBitmap. */
expect fun decodeImageBitmap(bytes: ByteArray): ImageBitmap?

/**
 * A decoded image ready to render. Static images contain one frame; animated
 * images contain the sampled frames and their per-frame delays in milliseconds.
 */
class ImageFrames(
    val frames: List<ImageBitmap>,
    val durationsMs: List<Long>
)

/**
 * Decodes an encoded image (or animated GIF) into bounded frames suitable for
 * rendering inside canvas items. Returns null when the payload cannot be
 * decoded or is empty.
 */
expect fun decodeImageFrames(bytes: ByteArray): ImageFrames?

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
