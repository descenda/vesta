package org.des.vesta.platform

import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.toComposeImageBitmap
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

actual fun decodeImageBitmap(bytes: ByteArray): ImageBitmap? {
    return runCatching {
        org.jetbrains.skia.Image.makeFromEncoded(bytes).toComposeImageBitmap()
    }.getOrNull()
}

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
