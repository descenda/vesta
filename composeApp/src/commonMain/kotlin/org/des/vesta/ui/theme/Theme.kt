package org.des.vesta.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.LocalIndication
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import io.github.alexzhirkevich.cupertino.theme.ColorScheme as CupertinoColorScheme
import io.github.alexzhirkevich.cupertino.theme.CupertinoTheme
import io.github.alexzhirkevich.cupertino.theme.Shapes as CupertinoShapes
import io.github.alexzhirkevich.cupertino.theme.darkColorScheme as cupertinoDarkColorScheme
import io.github.alexzhirkevich.cupertino.theme.lightColorScheme as cupertinoLightColorScheme

internal val DarkColorScheme = darkColorScheme(
    primary = Purple80,
    secondary = PurpleGrey80,
    tertiary = Pink80
)

internal val LightColorScheme = lightColorScheme(
    primary = Purple40,
    secondary = PurpleGrey40,
    tertiary = Pink40
)

/**
 * True while the active seasonal theme is the April Fools Cupertino theme.
 * Screens branch on this to render Cupertino-native widgets while keeping
 * every other theme on the existing Material implementation.
 */
val LocalCupertinoUi = staticCompositionLocalOf { false }

@Composable
fun usesCupertinoUi(): Boolean = LocalCupertinoUi.current

/**
 * True while the in-app dark mode setting is active. Components that need
 * light/dark-aware colors should read this instead of [isSystemInDarkTheme],
 * which ignores the app's own toggle.
 */
val LocalDarkTheme = staticCompositionLocalOf { false }

/**
 * Material color scheme seeded from iOS system colors. It is used as the
 * compatibility layer for the few shared pieces that still read Material
 * roles (markdown code blocks, cards) and is converted into the real
 * Cupertino [CupertinoColorScheme] in [VestaTheme]. Contrast boosting is
 * applied on top by `platformColorScheme`, so the in-app high contrast toggle
 * and Android's system contrast level affect the Cupertino theme too.
 */
internal fun cupertinoMaterialColorScheme(darkTheme: Boolean): ColorScheme {
    return if (darkTheme) {
        darkColorScheme(
            primary = Color(0xFF0A84FF),
            onPrimary = Color.White,
            primaryContainer = Color(0xFF004A99),
            onPrimaryContainer = Color(0xFFD6EBFF),
            inversePrimary = Color(0xFF007AFF),
            secondary = Color(0xFF5E5CE6),
            onSecondary = Color.White,
            secondaryContainer = Color(0xFF32317A),
            onSecondaryContainer = Color(0xFFE5E5F7),
            tertiary = Color(0xFFFF375F),
            onTertiary = Color.White,
            tertiaryContainer = Color(0xFF7A1028),
            onTertiaryContainer = Color(0xFFFFDDE4),
            background = Color.Black,
            onBackground = Color.White,
            surface = Color(0xFF1C1C1E),
            onSurface = Color.White,
            surfaceVariant = Color(0xFF2C2C2E),
            onSurfaceVariant = Color(0xFFEBEBF5),
            surfaceTint = Color(0xFF0A84FF),
            inverseSurface = Color(0xFFF2F2F7),
            inverseOnSurface = Color(0xFF1C1C1E),
            error = Color(0xFFFF453A),
            onError = Color.White,
            errorContainer = Color(0xFF930006),
            onErrorContainer = Color(0xFFFFDAD6),
            outline = Color(0xFFC6C6C8),
            outlineVariant = Color(0xFF38383A),
            scrim = Color.Black,
            surfaceBright = Color(0xFF2C2C2E),
            surfaceDim = Color(0xFF1C1C1E),
            surfaceContainer = Color(0xFF1C1C1E),
            surfaceContainerHigh = Color(0xFF2C2C2E),
            surfaceContainerHighest = Color(0xFF3A3A3C),
            surfaceContainerLow = Color(0xFF1C1C1E),
            surfaceContainerLowest = Color.Black
        )
    } else {
        lightColorScheme(
            primary = Color(0xFF007AFF),
            onPrimary = Color.White,
            primaryContainer = Color(0xFFD6EBFF),
            onPrimaryContainer = Color(0xFF003566),
            inversePrimary = Color(0xFF64D2FF),
            secondary = Color(0xFF5856D6),
            onSecondary = Color.White,
            secondaryContainer = Color(0xFFE5E5F7),
            onSecondaryContainer = Color(0xFF1F1E5C),
            tertiary = Color(0xFFFF2D55),
            onTertiary = Color.White,
            tertiaryContainer = Color(0xFFFFDDE4),
            onTertiaryContainer = Color(0xFF5C0018),
            background = Color(0xFFF2F2F7),
            onBackground = Color.Black,
            surface = Color.White,
            onSurface = Color.Black,
            surfaceVariant = Color(0xFFE5E5EA),
            onSurfaceVariant = Color(0xFF3C3C43),
            surfaceTint = Color(0xFF007AFF),
            inverseSurface = Color(0xFF1C1C1E),
            inverseOnSurface = Color.White,
            error = Color(0xFFFF3B30),
            onError = Color.White,
            errorContainer = Color(0xFFFFDAD6),
            onErrorContainer = Color(0xFF410002),
            outline = Color(0xFFC6C6C8),
            outlineVariant = Color(0xFFC6C6C8),
            scrim = Color.Black,
            surfaceBright = Color.White,
            surfaceDim = Color(0xFFE5E5EA),
            surfaceContainer = Color.White,
            surfaceContainerHigh = Color(0xFFF9F9FB),
            surfaceContainerHighest = Color(0xFFE5E5EA),
            surfaceContainerLow = Color.White,
            surfaceContainerLowest = Color.White
        )
    }
}

/**
 * Converts the contrast-aware Material compatibility scheme into the
 * Cupertino semantic color roles used by Cupertino widgets. Foreground roles
 * come from the already contrast-boosted Material scheme so high contrast and
 * system accessibility settings flow through to every Cupertino surface.
 */
fun ColorScheme.toCupertinoColorScheme(darkTheme: Boolean): CupertinoColorScheme {
    val accentColor = primary
    val labelColor = onBackground
    val secondaryLabelColor = onSurfaceVariant
    val tertiaryLabelColor = outline
    val quaternaryLabelColor = outline.copy(alpha = 0.75f)
    val separatorColor = outlineVariant
    val opaqueSeparatorColor = outline
    val groupedBackground = background
    val secondaryGroupedBackground = surface
    val tertiaryGroupedBackground = surfaceVariant
    val fill = outlineVariant.copy(alpha = 0.45f)
    return if (darkTheme) {
        cupertinoDarkColorScheme(
            accent = accentColor,
            label = labelColor,
            secondaryLabel = secondaryLabelColor,
            tertiaryLabel = tertiaryLabelColor,
            quaternaryLabel = quaternaryLabelColor,
            systemFill = fill,
            secondarySystemFill = fill.copy(alpha = 0.36f),
            tertiarySystemFill = fill.copy(alpha = 0.28f),
            quaternarySystemFill = fill.copy(alpha = 0.20f),
            placeholderText = secondaryLabelColor,
            separator = separatorColor,
            opaqueSeparator = opaqueSeparatorColor,
            link = accentColor,
            systemGroupedBackground = groupedBackground,
            secondarySystemGroupedBackground = secondaryGroupedBackground,
            tertiarySystemGroupedBackground = tertiaryGroupedBackground,
            systemBackground = groupedBackground,
            secondarySystemBackground = secondaryGroupedBackground,
            tertiarySystemBackground = tertiaryGroupedBackground
        )
    } else {
        cupertinoLightColorScheme(
            accent = accentColor,
            label = labelColor,
            secondaryLabel = secondaryLabelColor,
            tertiaryLabel = tertiaryLabelColor,
            quaternaryLabel = quaternaryLabelColor,
            systemFill = fill,
            secondarySystemFill = fill.copy(alpha = 0.36f),
            tertiarySystemFill = fill.copy(alpha = 0.28f),
            quaternarySystemFill = fill.copy(alpha = 0.20f),
            placeholderText = secondaryLabelColor,
            separator = separatorColor,
            opaqueSeparator = opaqueSeparatorColor,
            link = accentColor,
            systemGroupedBackground = groupedBackground,
            secondarySystemGroupedBackground = secondaryGroupedBackground,
            tertiarySystemGroupedBackground = tertiaryGroupedBackground,
            systemBackground = groupedBackground,
            secondarySystemBackground = secondaryGroupedBackground,
            tertiarySystemBackground = tertiaryGroupedBackground
        )
    }
}

/**
 * Platform color scheme source.
 *
 * Android returns the Monet dynamic scheme for the device wallpaper and folds
 * in the system contrast level; desktop returns the static scheme. The
 * in-app high-contrast setting is applied on top via [withContrastBoost].
 */
@Composable
expect fun platformColorScheme(
    darkTheme: Boolean,
    highContrast: Boolean,
    seasonalTheme: SeasonalTheme?
): ColorScheme

@Composable
fun VestaTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    highContrast: Boolean = false,
    seasonalTheme: SeasonalTheme? = null,
    useCyrillicFont: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = platformColorScheme(
        darkTheme = darkTheme,
        highContrast = highContrast,
        seasonalTheme = seasonalTheme
    )
    val typography = vestaTypography(seasonalTheme, useCyrillicFont)
    val cupertino = seasonalTheme?.usesCupertinoTheme == true

    MaterialTheme(
        colorScheme = colorScheme,
        typography = typography
    ) {
        CompositionLocalProvider(
            LocalCupertinoUi provides cupertino,
            LocalDarkTheme provides darkTheme
        ) {
            if (cupertino) {
                CupertinoTheme(
                    colorScheme = colorScheme.toCupertinoColorScheme(darkTheme),
                    shapes = CupertinoShapes(),
                    typography = vestaCupertinoTypography(),
                ) {
                    CompositionLocalProvider(
                        LocalIndication provides androidx.compose.material3.ripple()
                    ) {
                        content()
                    }
                }
            } else {
                content()
            }
        }
    }
}

/**
 * Replaces the accent roles of [this] scheme with an accessible palette
 * derived from [theme]'s campaign colors. Surfaces/backgrounds stay from the
 * platform scheme (Monet on Android), so the seasonal layer composes with the
 * user's wallpaper and system contrast rather than fighting it.
 */
fun ColorScheme.withSeasonalTheme(
    theme: SeasonalTheme,
    darkTheme: Boolean
): ColorScheme {
    if (theme.usesMonetColors || theme.usesCupertinoTheme) return this

    fun tone(seed: Color, container: Boolean): Pair<Color, Color> {
        val (hue, seedSaturation, _) = seed.toHsl()
        val saturation = seedSaturation.coerceIn(0f, 0.78f)
        val background = when {
            darkTheme && container -> hslColor(hue, saturation * 0.72f, 0.27f)
            darkTheme -> hslColor(hue, saturation * 0.85f, 0.76f)
            container -> hslColor(hue, saturation * 0.78f, 0.90f)
            else -> hslColor(hue, saturation * 0.90f, 0.37f)
        }
        return background to background.contrastOn()
    }

    val (seasonalPrimary, onSeasonalPrimary) = tone(theme.primarySeed, container = false)
    val (seasonalPrimaryContainer, onSeasonalPrimaryContainer) =
        tone(theme.primarySeed, container = true)
    val (seasonalSecondary, onSeasonalSecondary) = tone(theme.secondarySeed, container = false)
    val (seasonalSecondaryContainer, onSeasonalSecondaryContainer) =
        tone(theme.secondarySeed, container = true)
    val (seasonalTertiary, onSeasonalTertiary) = tone(theme.tertiarySeed, container = false)
    val (seasonalTertiaryContainer, onSeasonalTertiaryContainer) =
        tone(theme.tertiarySeed, container = true)

    val inversePrimary = if (darkTheme) {
        hslColor(
            theme.primarySeed.toHsl().first,
            theme.primarySeed.toHsl().second.coerceIn(0f, 0.78f) * 0.90f,
            0.37f
        )
    } else {
        hslColor(
            theme.primarySeed.toHsl().first,
            theme.primarySeed.toHsl().second.coerceIn(0f, 0.78f) * 0.85f,
            0.76f
        )
    }

    return copy(
        primary = seasonalPrimary,
        onPrimary = onSeasonalPrimary,
        primaryContainer = seasonalPrimaryContainer,
        onPrimaryContainer = onSeasonalPrimaryContainer,
        inversePrimary = inversePrimary,
        secondary = seasonalSecondary,
        onSecondary = onSeasonalSecondary,
        secondaryContainer = seasonalSecondaryContainer,
        onSecondaryContainer = onSeasonalSecondaryContainer,
        tertiary = seasonalTertiary,
        onTertiary = onSeasonalTertiary,
        tertiaryContainer = seasonalTertiaryContainer,
        onTertiaryContainer = onSeasonalTertiaryContainer
    )
}

private fun Color.toHsl(): Triple<Float, Float, Float> {
    val red = this.red
    val green = this.green
    val blue = this.blue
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

private fun hslColor(hue: Float, saturation: Float, lightness: Float): Color {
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

private fun Color.contrastOn(): Color {
    val dark = Color.Black
    val white = Color.White
    val whiteContrast = contrastRatio(this, white)
    val darkContrast = contrastRatio(this, dark)
    return if (whiteContrast >= darkContrast) white else dark
}

private fun contrastRatio(first: Color, second: Color): Float {
    val firstLuminance = first.luminance()
    val secondLuminance = second.luminance()
    val lighter = maxOf(firstLuminance, secondLuminance)
    val darker = minOf(firstLuminance, secondLuminance)
    return (lighter + 0.05f) / (darker + 0.05f)
}

/**
 * Effective contrast: the in-app toggle forces at least the high level,
 * otherwise the system (Monet) level wins.
 */
internal fun effectiveContrastLevel(highContrast: Boolean, systemLevel: Float): Float {
    val system = if (systemLevel.isFinite()) systemLevel.coerceIn(-1f, 1f) else 0f
    return if (highContrast) maxOf(system, 1f) else system
}

/**
 * Shifts every foreground/background color pair in the scheme away from (or,
 * for negative levels, toward) each other along the luminance axis.
 *
 * The endpoints are derived from the scheme itself, so boosting a Monet
 * dynamic palette intensifies the wallpaper colors instead of replacing them
 * with fixed values. Level 0 returns the scheme unchanged.
 */
fun ColorScheme.withContrastBoost(level: Float): ColorScheme {
    if (!level.isFinite() || level == 0f) return this
    val amount = level.coerceIn(-1f, 1f)

    fun adjusted(foreground: Color, background: Color): Color {
        if (amount > 0f) {
            val fgLuminance = foreground.luminance()
            val bgLuminance = background.luminance()
            val target = when {
                fgLuminance < bgLuminance -> Color.Black
                fgLuminance > bgLuminance -> Color.White
                bgLuminance > 0.5f -> Color.Black
                else -> Color.White
            }
            return lerp(foreground, target, amount * 0.45f)
        }
        return lerp(foreground, background, -amount * 0.25f)
    }

    return copy(
        onPrimary = adjusted(onPrimary, primary),
        onPrimaryContainer = adjusted(onPrimaryContainer, primaryContainer),
        onSecondary = adjusted(onSecondary, secondary),
        onSecondaryContainer = adjusted(onSecondaryContainer, secondaryContainer),
        onTertiary = adjusted(onTertiary, tertiary),
        onTertiaryContainer = adjusted(onTertiaryContainer, tertiaryContainer),
        onBackground = adjusted(onBackground, background),
        onSurface = adjusted(onSurface, surface),
        onSurfaceVariant = adjusted(onSurfaceVariant, surfaceVariant),
        onError = adjusted(onError, error),
        onErrorContainer = adjusted(onErrorContainer, errorContainer),
        outline = adjusted(outline, surface)
    )
}
