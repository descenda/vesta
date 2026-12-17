package org.des.vesta.platform

import androidx.compose.ui.text.font.FontFamily

/**
 * Reads downloaded font bytes from the platform's persistent cache directory.
 * Returns null when the font has not been cached yet.
 */
expect fun readCachedFont(cacheKey: String): ByteArray?

/** Persists downloaded font bytes so they survive app restarts. */
expect fun writeCachedFont(cacheKey: String, bytes: ByteArray)

/**
 * Builds a Compose [FontFamily] from downloaded TrueType/OpenType bytes.
 * Returns null if the bytes cannot be loaded by the platform font engine.
 */
expect fun createDynamicFontFamily(identity: String, bytes: ByteArray): FontFamily?
