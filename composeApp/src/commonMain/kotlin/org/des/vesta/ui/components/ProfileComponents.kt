package org.des.vesta.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import org.des.vesta.platform.decodeImageBitmap
import org.des.vesta.profile.profilePalette
import org.des.vesta.ui.theme.LocalDarkTheme
import org.des.vesta.util.base64Decode

const val BANNER_PRESET_PREFIX = "preset:"

data class BannerPreset(
    val id: String,
    val colors: List<Color>
)

/** Discord-style gradient banners available without uploading a custom image. */
val bannerPresets: List<BannerPreset> = listOf(
    BannerPreset("sunset", listOf(Color(0xFFFF6B6B), Color(0xFFFFD93D))),
    BannerPreset("ocean", listOf(Color(0xFF2193B0), Color(0xFF6DD5ED))),
    BannerPreset("aurora", listOf(Color(0xFF7F5AF0), Color(0xFF2CB67D))),
    BannerPreset("forest", listOf(Color(0xFF134E5E), Color(0xFF71B280))),
    BannerPreset("candy", listOf(Color(0xFFFF5F9E), Color(0xFFA78BFA))),
    BannerPreset("midnight", listOf(Color(0xFF0F172A), Color(0xFF5B21B6)))
)

fun encodeBannerPreset(id: String): String = "$BANNER_PRESET_PREFIX$id"

fun bannerPresetFor(value: String?): BannerPreset? {
    val raw = value?.trim().orEmpty()
    if (!raw.startsWith(BANNER_PRESET_PREFIX)) return null
    val id = raw.removePrefix(BANNER_PRESET_PREFIX)
    return bannerPresets.firstOrNull { it.id == id }
}

/**
 * Renders a profile banner: a chosen gradient preset, an uploaded base64 JPEG,
 * a profile color seed gradient when the profile has a color but no banner, or
 * a theme-colored fallback.
 */
@Composable
fun ProfileBanner(
    banner: String?,
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(14.dp),
    contentDescription: String? = null,
    colorSeed: String? = null
) {
    val darkTheme = LocalDarkTheme.current
    val preset = remember(banner) { bannerPresetFor(banner) }
    val bitmap = remember(banner, preset) {
        if (preset != null || banner.isNullOrBlank()) {
            null
        } else {
            runCatching { decodeImageBitmap(base64Decode(banner)) }.getOrNull()
        }
    }
    val palette = remember(colorSeed, darkTheme) { profilePalette(colorSeed, darkTheme) }
    val colors = preset?.colors ?: palette?.bannerColors ?: listOf(
        MaterialTheme.colorScheme.primaryContainer,
        MaterialTheme.colorScheme.tertiaryContainer
    )
    val brush = remember(colors) { Brush.linearGradient(colors = colors) }
    val descriptionModifier = if (contentDescription != null) {
        Modifier.semantics { this.contentDescription = contentDescription }
    } else {
        Modifier
    }

    Box(
        modifier = modifier
            .clip(shape)
            .background(brush)
            .then(descriptionModifier)
    ) {
        if (bitmap != null) {
            Image(
                bitmap = bitmap,
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )
        }
    }
}
