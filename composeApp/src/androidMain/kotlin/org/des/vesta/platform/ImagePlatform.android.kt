package org.des.vesta.platform

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Movie
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import java.io.ByteArrayOutputStream
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

private const val MAX_FRAME_DIMENSION = 640
private const val MAX_GIF_FRAMES = 24
private const val FRAME_MEMORY_BUDGET = 24L * 1024L * 1024L
private const val DEFAULT_GIF_FRAME_MS = 100L

actual fun decodeImageBitmap(bytes: ByteArray): ImageBitmap? {
    return runCatching {
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
    }.getOrNull()
}

actual fun compressImageToJpeg(
    originalBytes: ByteArray,
    maxDimension: Int,
    quality: Int
): ByteArray? {
    val original = BitmapFactory.decodeByteArray(originalBytes, 0, originalBytes.size) ?: return null
    val longestSide = max(original.width, original.height).coerceAtLeast(1)
    val scale = min(1f, maxDimension.toFloat() / longestSide)
    val bitmap = if (scale < 1f) {
        Bitmap.createScaledBitmap(
            original,
            (original.width * scale).toInt().coerceAtLeast(1),
            (original.height * scale).toInt().coerceAtLeast(1),
            true
        )
    } else {
        original
    }

    val output = ByteArrayOutputStream()
    val compressed = bitmap.compress(Bitmap.CompressFormat.JPEG, quality, output)
    if (bitmap !== original) bitmap.recycle()
    if (original !== bitmap) original.recycle()
    return if (compressed) output.toByteArray() else null
}

actual fun decodeImageFrames(bytes: ByteArray): ImageFrames? {
    if (bytes.isEmpty()) return null
    return if (isGifPayload(bytes)) decodeGifFrames(bytes) else decodeStaticFrames(bytes)
}

private fun isGifPayload(bytes: ByteArray): Boolean {
    if (bytes.size < 6) return false
    return bytes[0] == 'G'.code.toByte() && bytes[1] == 'I'.code.toByte() &&
        bytes[2] == 'F'.code.toByte() && bytes[3] == '8'.code.toByte() &&
        (bytes[4] == '7'.code.toByte() || bytes[4] == '9'.code.toByte()) &&
        bytes[5] == 'a'.code.toByte()
}

private fun decodeStaticFrames(bytes: ByteArray): ImageFrames? = runCatching {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

    var sampleSize = 1
    while (max(bounds.outWidth, bounds.outHeight) / sampleSize > MAX_FRAME_DIMENSION) {
        sampleSize *= 2
    }
    val options = BitmapFactory.Options().apply {
        inSampleSize = sampleSize
        inPreferredConfig = Bitmap.Config.ARGB_8888
    }
    val decoded = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options) ?: return null
    val longest = max(decoded.width, decoded.height)
    val bounded = if (longest > MAX_FRAME_DIMENSION) {
        val scale = MAX_FRAME_DIMENSION.toFloat() / longest
        Bitmap.createScaledBitmap(
            decoded,
            (decoded.width * scale).roundToInt().coerceAtLeast(1),
            (decoded.height * scale).roundToInt().coerceAtLeast(1),
            true
        )
    } else {
        decoded
    }
    ImageFrames(listOf(bounded.asImageBitmap()), listOf(0L))
}.getOrNull()

@Suppress("DEPRECATION")
private fun decodeGifFrames(bytes: ByteArray): ImageFrames? = runCatching {
    val movie = Movie.decodeByteArray(bytes, 0, bytes.size) ?: return null
    val sourceWidth = movie.width()
    val sourceHeight = movie.height()
    if (sourceWidth <= 0 || sourceHeight <= 0) return null

    val duration = movie.duration().coerceAtLeast(20)
    val scale = min(1f, MAX_FRAME_DIMENSION.toFloat() / max(sourceWidth, sourceHeight))
    val outWidth = (sourceWidth * scale).roundToInt().coerceAtLeast(1)
    val outHeight = (sourceHeight * scale).roundToInt().coerceAtLeast(1)
    val frameBytes = outWidth.toLong() * outHeight.toLong() * 4L
    val budgetFrames = if (frameBytes > 0L) {
        (FRAME_MEMORY_BUDGET / frameBytes).coerceAtLeast(1L).toInt()
    } else {
        1
    }
    val frameCount = minOf(
        MAX_GIF_FRAMES,
        budgetFrames,
        (duration / 40).coerceAtLeast(1)
    ).coerceAtLeast(1)
    val frameDuration = (duration / frameCount).coerceAtLeast(20).toLong()

    val frames = ArrayList<ImageBitmap>(frameCount)
    val durations = ArrayList<Long>(frameCount)
    val scaleX = outWidth.toFloat() / sourceWidth
    val scaleY = outHeight.toFloat() / sourceHeight
    for (index in 0 until frameCount) {
        val bitmap = Bitmap.createBitmap(outWidth, outHeight, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.scale(scaleX, scaleY)
        movie.setTime(index * duration / frameCount)
        movie.draw(canvas, 0f, 0f)
        frames.add(bitmap.asImageBitmap())
        durations.add(frameDuration)
    }
    if (frames.isEmpty()) {
        ImageFrames(emptyList(), emptyList())
    } else {
        ImageFrames(frames, durations.ifEmpty { listOf(DEFAULT_GIF_FRAME_MS) })
    }
}.getOrNull()
