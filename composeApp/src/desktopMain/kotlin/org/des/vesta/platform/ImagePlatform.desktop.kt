package org.des.vesta.platform

import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.toComposeImageBitmap
import org.jetbrains.skia.Bitmap
import org.jetbrains.skia.Codec
import org.jetbrains.skia.Data
import org.jetbrains.skia.Image
import org.jetbrains.skia.Rect
import org.jetbrains.skia.SamplingMode
import org.jetbrains.skia.Surface
import java.awt.Color
import java.awt.RenderingHints
import java.awt.image.BufferedImage
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import javax.imageio.IIOImage
import javax.imageio.ImageIO
import javax.imageio.ImageWriteParam
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

actual fun decodeImageBitmap(bytes: ByteArray): ImageBitmap? {
    return runCatching {
        org.jetbrains.skia.Image.makeFromEncoded(bytes).toComposeImageBitmap()
    }.getOrNull()
}

actual fun decodeImageFrames(bytes: ByteArray): ImageFrames? {
    if (bytes.isEmpty()) return null
    return runCatching {
        val codec = Codec.makeFromData(Data.makeFromBytes(bytes))
        val sourceWidth = codec.width
        val sourceHeight = codec.height
        if (sourceWidth <= 0 || sourceHeight <= 0) return null

        val frameCount = codec.frameCount.coerceAtLeast(1)
        val scale = min(1f, MAX_FRAME_DIMENSION.toFloat() / max(sourceWidth, sourceHeight))
        val targetWidth = (sourceWidth * scale).roundToInt().coerceAtLeast(1)
        val targetHeight = (sourceHeight * scale).roundToInt().coerceAtLeast(1)
        val frameBytes = targetWidth.toLong() * targetHeight.toLong() * 4L
        val budgetFrames = if (frameBytes > 0L) {
            (FRAME_MEMORY_BUDGET / frameBytes).coerceAtLeast(1L).toInt()
        } else {
            1
        }
        val maxFrames = min(frameCount, min(MAX_ANIMATED_FRAMES, budgetFrames)).coerceAtLeast(1)
        val indices = if (frameCount <= maxFrames) {
            (0 until frameCount).toList()
        } else {
            List(maxFrames) { index -> (index.toLong() * frameCount / maxFrames).toInt() }
                .map { it.coerceIn(0, frameCount - 1) }
        }

        val fullBitmap = Bitmap().apply { allocN32Pixels(sourceWidth, sourceHeight, true) }
        val surface = Surface.makeRasterN32Premul(targetWidth, targetHeight)
        val canvas = surface.canvas
        val frames = ArrayList<ImageBitmap>(indices.size)
        val durations = ArrayList<Long>(indices.size)
        val srcRect = Rect.makeWH(sourceWidth.toFloat(), sourceHeight.toFloat())
        val dstRect = Rect.makeWH(targetWidth.toFloat(), targetHeight.toFloat())

        for (frameIndex in indices) {
            codec.readPixels(fullBitmap, frameIndex)
            val frameImage = Image.makeFromBitmap(fullBitmap)
            canvas.clear(0)
            if (targetWidth == sourceWidth && targetHeight == sourceHeight) {
                canvas.drawImage(frameImage, 0f, 0f)
            } else {
                canvas.drawImageRect(
                    frameImage,
                    srcRect,
                    dstRect,
                    SamplingMode.LINEAR,
                    null,
                    true
                )
            }
            frames.add(surface.makeImageSnapshot().toComposeImageBitmap())
            val duration = if (frameCount > 1) {
                codec.getFrameInfo(frameIndex).duration.toLong().coerceIn(20L, 5000L)
            } else {
                0L
            }
            durations.add(if (duration <= 0L && frameCount > 1) 100L else duration)
        }
        if (frames.isEmpty()) null else ImageFrames(frames, durations)
    }.getOrNull()
}

private const val MAX_FRAME_DIMENSION = 640
private const val MAX_ANIMATED_FRAMES = 24
private const val FRAME_MEMORY_BUDGET = 24L * 1024L * 1024L

actual fun compressImageToJpeg(
    originalBytes: ByteArray,
    maxDimension: Int,
    quality: Int
): ByteArray? {
    val source = ImageIO.read(ByteArrayInputStream(originalBytes)) ?: return null
    val longestSide = max(source.width, source.height).coerceAtLeast(1)
    val scale = min(1f, maxDimension.toFloat() / longestSide)
    val targetWidth = (source.width * scale).toInt().coerceAtLeast(1)
    val targetHeight = (source.height * scale).toInt().coerceAtLeast(1)

    val rgb = BufferedImage(targetWidth, targetHeight, BufferedImage.TYPE_INT_RGB)
    val graphics = rgb.createGraphics()
    graphics.setRenderingHint(
        RenderingHints.KEY_INTERPOLATION,
        RenderingHints.VALUE_INTERPOLATION_BILINEAR
    )
    graphics.drawImage(source, 0, 0, targetWidth, targetHeight, Color.WHITE, null)
    graphics.dispose()

    val writer = ImageIO.getImageWritersByFormatName("jpg").next()
    val output = ByteArrayOutputStream()
    val imageOutput = ImageIO.createImageOutputStream(output) ?: return null
    writer.output = imageOutput

    return try {
        val params = writer.defaultWriteParam
        if (params.canWriteCompressed()) {
            params.compressionMode = ImageWriteParam.MODE_EXPLICIT
            params.compressionQuality = quality.coerceIn(1, 100) / 100f
        }
        writer.write(null, IIOImage(rgb, null, null), params)
        output.toByteArray()
    } catch (e: Exception) {
        null
    } finally {
        writer.dispose()
        runCatching { imageOutput.close() }
    }
}
