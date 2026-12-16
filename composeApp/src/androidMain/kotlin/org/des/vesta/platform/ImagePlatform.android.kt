package org.des.vesta.platform

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import java.io.ByteArrayOutputStream
import kotlin.math.max
import kotlin.math.min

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
