package org.des.vesta.platform

import androidx.compose.ui.text.font.Font as ComposeFont
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import org.des.vesta.AndroidPlatform
import java.io.File

private fun fontDirectory(): File {
    val context = runCatching { AndroidPlatform.application }.getOrNull()
    val base = context?.filesDir ?: File(System.getProperty("java.io.tmpdir") ?: ".")
    return File(base, "fonts").apply { mkdirs() }
}

private fun safeFontFileName(key: String): String = key
    .lowercase()
    .replace(Regex("[^a-z0-9]+"), "_")
    .trim('_')
    .ifBlank { "font" }

actual fun readCachedFont(cacheKey: String): ByteArray? {
    return runCatching {
        val file = File(fontDirectory(), "${safeFontFileName(cacheKey)}.ttf")
        if (file.isFile) file.readBytes() else null
    }.getOrNull()
}

actual fun writeCachedFont(cacheKey: String, bytes: ByteArray) {
    runCatching {
        val file = File(fontDirectory(), "${safeFontFileName(cacheKey)}.ttf")
        file.writeBytes(bytes)
    }
}

actual fun createDynamicFontFamily(identity: String, bytes: ByteArray): FontFamily? {
    if (bytes.isEmpty()) return null
    return runCatching {
        val file = File(fontDirectory(), "${safeFontFileName(identity)}.ttf")
        if (!file.isFile || file.length() != bytes.size.toLong()) {
            file.writeBytes(bytes)
        }
        val weights = listOf(
            FontWeight.Normal,
            FontWeight.Medium,
            FontWeight.SemiBold,
            FontWeight.Bold,
            FontWeight.ExtraBold
        )
        FontFamily(weights.map { weight -> ComposeFont(file = file, weight = weight) })
    }.getOrNull()
}
