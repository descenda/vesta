package org.des.vesta.platform

import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.platform.Font as DynamicFont
import java.io.File

private fun fontDirectory(): File {
    val home = System.getProperty("user.home") ?: "."
    val osName = System.getProperty("os.name") ?: ""
    val dataDir = when {
        osName.startsWith("Windows", ignoreCase = true) -> {
            File(System.getenv("APPDATA") ?: home, "Vesta")
        }

        osName.contains("Mac", ignoreCase = true) -> {
            File(home, "Library/Application Support/Vesta")
        }

        else -> File(home, ".vesta")
    }
    return File(dataDir, "fonts").apply { mkdirs() }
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
        val weights = listOf(
            FontWeight.Normal,
            FontWeight.Medium,
            FontWeight.SemiBold,
            FontWeight.Bold,
            FontWeight.ExtraBold
        )
        FontFamily(weights.map { weight -> DynamicFont(identity = identity, data = bytes, weight = weight) })
    }.getOrNull()
}
