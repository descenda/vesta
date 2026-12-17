package org.des.vesta.profile

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance

/**
 * Curated profile color seeds. Each seed is persisted as a `#RRGGBB` string
 * and expanded into a small profile palette at render time so profiles keep a
 * consistent accent across banners, avatars and bio cards.
 */
val profileColorSeeds: List<String> = listOf(
    "#7C3AED",
    "#3B82F6",
    "#06B6D4",
    "#10B981",
    "#84CC16",
    "#F59E0B",
    "#F97316",
    "#EF4444",
    "#EC4899",
    "#A855F7",
    "#64748B"
)

private val profileColorRegex = Regex("^#[0-9A-Fa-f]{6}$")

/** Returns a normalized `#RRGGBB` seed, or null when [raw] is not a valid seed. */
fun normalizeProfileColorSeed(raw: String?): String? {
    val trimmed = raw?.trim().orEmpty()
    if (!profileColorRegex.matches(trimmed)) return null
    return trimmed.uppercase()
}

/** Parses a stored `#RRGGBB` profile color seed into a Compose [Color]. */
fun parseProfileColorSeed(raw: String?): Color? {
    val normalized = normalizeProfileColorSeed(raw) ?: return null
    val rgb = normalized.substring(1).toInt(16)
    return Color(
        red = ((rgb shr 16) and 0xFF) / 255f,
        green = ((rgb shr 8) and 0xFF) / 255f,
        blue = (rgb and 0xFF) / 255f,
        alpha = 1f
    )
}

data class ProfilePalette(
    val seed: Color,
    val accent: Color,
    val container: Color,
    val onAccent: Color,
    val onContainer: Color,
    val bannerColors: List<Color>
)

/**
 * Expands a profile color seed into accessible accent/container roles. Returns
 * null when the profile has no valid seed, letting callers fall back to the
 * active theme's colors.
 */
fun profilePalette(seedHex: String?, darkTheme: Boolean): ProfilePalette? {
    val seed = parseProfileColorSeed(seedHex) ?: return null
    val (hue, saturation, _) = seed.toProfileHsl()
    val safeSaturation = saturation.coerceIn(0f, 0.78f)
    val accent = if (darkTheme) {
        profileHslColor(hue, safeSaturation, 0.76f)
    } else {
        profileHslColor(hue, safeSaturation, 0.38f)
    }
    val container = if (darkTheme) {
        profileHslColor(hue, safeSaturation * 0.72f, 0.26f)
    } else {
        profileHslColor(hue, safeSaturation * 0.78f, 0.91f)
    }
    val bannerEnd = if (darkTheme) accent else container
    return ProfilePalette(
        seed = seed,
        accent = accent,
        container = container,
        onAccent = accent.profileContrastOn(),
        onContainer = container.profileContrastOn(),
        bannerColors = listOf(seed, bannerEnd)
    )
}

private fun Color.toProfileHsl(): Triple<Float, Float, Float> {
    val maxChannel = maxOf(red, green, blue)
    val minChannel = minOf(red, green, blue)
    val lightness = (maxChannel + minChannel) / 2f
    if (maxChannel == minChannel) return Triple(0f, 0f, lightness)
    val delta = maxChannel - minChannel
    val saturation = if (lightness > 0.5f) {
        delta / (2f - maxChannel - minChannel)
    } else {
        delta / (maxChannel + minChannel)
    }
    val hue = when (maxChannel) {
        red -> (green - blue) / delta + (if (green < blue) 6f else 0f)
        green -> (blue - red) / delta + 2f
        else -> (red - green) / delta + 4f
    } / 6f
    return Triple(hue, saturation, lightness)
}

private fun profileHslColor(hue: Float, saturation: Float, lightness: Float): Color {
    val h = ((hue % 1f) + 1f) % 1f
    val s = saturation.coerceIn(0f, 1f)
    val l = lightness.coerceIn(0f, 1f)
    if (s == 0f) return Color(l, l, l)
    val q = if (l < 0.5f) l * (1f + s) else l + s - l * s
    val p = 2f * l - q
    fun channel(t0: Float): Float {
        var t = t0
        if (t < 0f) t += 1f
        if (t > 1f) t -= 1f
        return when {
            t < 1f / 6f -> p + (q - p) * 6f * t
            t < 1f / 2f -> q
            t < 2f / 3f -> p + (q - p) * (2f / 3f - t) * 6f
            else -> p
        }
    }
    return Color(
        red = channel(h + 1f / 3f),
        green = channel(h),
        blue = channel(h - 1f / 3f)
    )
}

private fun Color.profileContrastOn(): Color {
    val whiteContrast = profileContrastRatio(this, Color.White)
    val darkContrast = profileContrastRatio(this, Color.Black)
    return if (whiteContrast >= darkContrast) Color.White else Color.Black
}

private fun profileContrastRatio(first: Color, second: Color): Float {
    val firstLuminance = first.luminance()
    val secondLuminance = second.luminance()
    val lighter = maxOf(firstLuminance, secondLuminance)
    val darker = minOf(firstLuminance, secondLuminance)
    return (lighter + 0.05f) / (darker + 0.05f)
}
