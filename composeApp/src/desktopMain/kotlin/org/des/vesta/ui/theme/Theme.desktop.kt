package org.des.vesta.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.runtime.Composable
import org.des.vesta.platform.getSystemContrastLevel

/**
 * Desktop has no Monet palette, so the static scheme is used and the
 * contrast boost is derived from it (system level is always standard here).
 */
@Composable
actual fun platformColorScheme(
    darkTheme: Boolean,
    highContrast: Boolean,
    seasonalTheme: SeasonalTheme?
): ColorScheme {
    val baseScheme = if (seasonalTheme?.usesCupertinoTheme == true) {
        cupertinoMaterialColorScheme(darkTheme)
    } else if (darkTheme) {
        DarkColorScheme
    } else {
        LightColorScheme
    }
    val seasonalScheme = if (seasonalTheme != null && !seasonalTheme.usesMonetColors && !seasonalTheme.usesCupertinoTheme) {
        baseScheme.withSeasonalTheme(seasonalTheme, darkTheme)
    } else {
        baseScheme
    }
    return seasonalScheme.withContrastBoost(
        effectiveContrastLevel(highContrast, getSystemContrastLevel())
    )
}
