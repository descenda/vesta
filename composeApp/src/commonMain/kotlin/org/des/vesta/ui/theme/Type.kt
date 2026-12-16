package org.des.vesta.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import io.github.alexzhirkevich.cupertino.theme.Typography as CupertinoTypography
import org.des.vesta.resources.GoogleSans
import org.des.vesta.resources.GoogleSansFlex
import org.des.vesta.resources.inter
import org.des.vesta.resources.Res
import org.des.vesta.resources.patrick_hand_cyrillic
import org.des.vesta.resources.shantell_sans
import org.jetbrains.compose.resources.Font
import org.jetbrains.compose.resources.FontResource

/**
 * Shantell Sans for headers and titles. The shipped file already contains
 * Cyrillic glyphs, so no separate fallback face is needed.
 */
@Composable
fun shantellSansFamily(): FontFamily = FontFamily(
    Font(Res.font.shantell_sans, FontWeight.Normal),
    Font(Res.font.shantell_sans, FontWeight.Medium),
    Font(Res.font.shantell_sans, FontWeight.SemiBold),
    Font(Res.font.shantell_sans, FontWeight.Bold),
    Font(Res.font.shantell_sans, FontWeight.ExtraBold)
)

/**
 * Patrick Hand for body text.
 *
 * Patrick Hand has no Cyrillic glyphs, and a Compose [FontFamily] list is a
 * weight/style selector rather than a per-script fallback chain: the platform
 * resolves it to one typeface and fills missing glyphs from the system font
 * (Noto Sans). [Res.font.patrick_hand_cyrillic] is therefore a single merged
 * font — Latin glyphs from Patrick Hand, Cyrillic glyphs from Neucha
 * (the former `fallbackcyrillic`) — so one typeface covers both scripts.
 */
@Composable
fun patrickHandFamily(): FontFamily = FontFamily(
    Font(Res.font.patrick_hand_cyrillic, FontWeight.Normal),
    Font(Res.font.patrick_hand_cyrillic, FontWeight.Medium),
    Font(Res.font.patrick_hand_cyrillic, FontWeight.SemiBold),
    Font(Res.font.patrick_hand_cyrillic, FontWeight.Bold)
)

/**
 * Wraps a single shipped font file so it satisfies every Material weight
 * request without depending on synthetic bolding. Seasonal themes pair one
 * display face for titles with one body face for content and labels.
 */
@Composable
private fun seasonalFontFamily(resource: FontResource): FontFamily = FontFamily(
    Font(resource, FontWeight.Normal),
    Font(resource, FontWeight.Medium),
    Font(resource, FontWeight.SemiBold),
    Font(resource, FontWeight.Bold),
    Font(resource, FontWeight.ExtraBold)
)

/**
 * Google Sans Flex has five variable axes (ROND, opsz, slnt, wdth, wght).
 * Body text uses the default reading configuration while headings request a
 * larger optical size, slightly tighter width, and a rounder personality
 * from the same shipped file rather than a separate font.
 */
@Composable
private fun googleSansFlexFont(weight: FontWeight, display: Boolean): androidx.compose.ui.text.font.Font {
    val settings = FontVariation.Settings(
        FontVariation.Setting("opsz", if (display) 48f else 18f),
        FontVariation.Setting("wdth", if (display) 96f else 100f),
        FontVariation.Setting("ROND", if (display) 20f else 0f),
        FontVariation.Setting("slnt", 0f),
        FontVariation.Setting("wght", weight.weight.toFloat())
    )
    return Font(
        resource = Res.font.GoogleSansFlex,
        weight = weight,
        variationSettings = settings
    )
}

@Composable
private fun googleSansFlexFamily(display: Boolean): FontFamily = FontFamily(
    googleSansFlexFont(FontWeight.Normal, display),
    googleSansFlexFont(FontWeight.Medium, display),
    googleSansFlexFont(FontWeight.SemiBold, display),
    googleSansFlexFont(FontWeight.Bold, display),
    googleSansFlexFont(FontWeight.ExtraBold, display)
)

/**
 * Google Sans carries the Cyrillic glyphs for the canonical Material You
 * theme. It has three variable axes (GRAD, opsz, wght) and stays a separate
 * resource from Google Sans Flex — the files are never merged.
 */
@Composable
private fun googleSansFont(weight: FontWeight, display: Boolean): androidx.compose.ui.text.font.Font {
    val settings = FontVariation.Settings(
        FontVariation.Setting("opsz", if (display) 18f else 17f),
        FontVariation.Setting("GRAD", if (display) 30f else 0f),
        FontVariation.Setting("wght", weight.weight.coerceIn(400, 700).toFloat())
    )
    return Font(
        resource = Res.font.GoogleSans,
        weight = weight,
        variationSettings = settings
    )
}

/**
 * Inter is the April Fools theme face for both headers and body. It ships as
 * one variable font with weight (100-900) and optical size (14-32) axes, so
 * every requested weight maps to a real variation of the same file instead of
 * a synthetic bold.
 */
@Composable
private fun interFont(weight: FontWeight, display: Boolean): androidx.compose.ui.text.font.Font {
    val settings = FontVariation.Settings(
        FontVariation.Setting("opsz", if (display) 32f else 14f),
        FontVariation.Setting("wght", weight.weight.toFloat())
    )
    return Font(
        resource = Res.font.inter,
        weight = weight,
        variationSettings = settings
    )
}

@Composable
fun interFamily(display: Boolean): FontFamily = FontFamily(
    interFont(FontWeight.Normal, display),
    interFont(FontWeight.Medium, display),
    interFont(FontWeight.SemiBold, display),
    interFont(FontWeight.Bold, display),
    interFont(FontWeight.ExtraBold, display)
)

/**
 * Cupertino type ramp in the SF-like proportions of the Cupertino theme,
 * rendered entirely with the Inter resource for April Fools.
 */
@Composable
fun vestaCupertinoTypography(): CupertinoTypography {
    val base = CupertinoTypography()
    val display = interFamily(display = true)
    val body = interFamily(display = false)
    return CupertinoTypography(
        largeTitle = base.largeTitle.copy(fontFamily = display, fontWeight = FontWeight.Bold),
        title1 = base.title1.copy(fontFamily = display, fontWeight = FontWeight.Bold),
        title2 = base.title2.copy(fontFamily = display, fontWeight = FontWeight.SemiBold),
        title3 = base.title3.copy(fontFamily = display, fontWeight = FontWeight.SemiBold),
        headline = base.headline.copy(fontFamily = display, fontWeight = FontWeight.SemiBold),
        body = base.body.copy(fontFamily = body, fontWeight = FontWeight.Normal),
        callout = base.callout.copy(fontFamily = body, fontWeight = FontWeight.Normal),
        subhead = base.subhead.copy(fontFamily = body, fontWeight = FontWeight.Normal),
        footnote = base.footnote.copy(fontFamily = body, fontWeight = FontWeight.Normal),
        caption1 = base.caption1.copy(fontFamily = body, fontWeight = FontWeight.Normal),
        caption2 = base.caption2.copy(fontFamily = body, fontWeight = FontWeight.Normal)
    )
}

@Composable
private fun googleSansCyrillicFamily(display: Boolean): FontFamily = FontFamily(
    googleSansFont(FontWeight.Normal, display),
    googleSansFont(FontWeight.Medium, display),
    googleSansFont(FontWeight.SemiBold, display),
    googleSansFont(FontWeight.Bold, display),
    googleSansFont(FontWeight.ExtraBold, display)
)

@Composable
fun vestaTypography(
    seasonalTheme: SeasonalTheme? = null,
    useCyrillicFont: Boolean = false
): Typography {
    val displayFamily = when {
        seasonalTheme == SeasonalTheme.MATERIAL_YOU && useCyrillicFont ->
            googleSansCyrillicFamily(display = true)
        seasonalTheme == SeasonalTheme.MATERIAL_YOU ->
            googleSansFlexFamily(display = true)
        seasonalTheme == SeasonalTheme.APRIL_FOOLS ->
            interFamily(display = true)
        seasonalTheme != null ->
            seasonalFontFamily(seasonalTheme.displayFont)
        else -> shantellSansFamily()
    }
    val bodyFamily = when {
        seasonalTheme == SeasonalTheme.MATERIAL_YOU && useCyrillicFont ->
            googleSansCyrillicFamily(display = false)
        seasonalTheme == SeasonalTheme.MATERIAL_YOU ->
            googleSansFlexFamily(display = false)
        seasonalTheme == SeasonalTheme.APRIL_FOOLS ->
            interFamily(display = false)
        seasonalTheme != null ->
            seasonalFontFamily(seasonalTheme.bodyFont)
        else -> patrickHandFamily()
    }

    return Typography(
        // Headers and titles: seasonal display face, or Shantell Sans
        displayLarge = TextStyle(
            fontFamily = displayFamily,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 57.sp
        ),
        displayMedium = TextStyle(
            fontFamily = displayFamily,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 45.sp
        ),
        displaySmall = TextStyle(
            fontFamily = displayFamily,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 36.sp
        ),
        headlineLarge = TextStyle(
            fontFamily = displayFamily,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 32.sp
        ),
        headlineMedium = TextStyle(
            fontFamily = displayFamily,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 28.sp
        ),
        headlineSmall = TextStyle(
            fontFamily = displayFamily,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 24.sp
        ),
        titleLarge = TextStyle(
            fontFamily = displayFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 22.sp
        ),
        titleMedium = TextStyle(
            fontFamily = displayFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 16.sp
        ),
        titleSmall = TextStyle(
            fontFamily = displayFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 14.sp
        ),

        // Body and labels: seasonal body face, or Patrick Hand
        bodyLarge = TextStyle(
            fontFamily = bodyFamily,
            fontWeight = FontWeight.Normal,
            fontSize = 18.sp
        ),
        bodyMedium = TextStyle(
            fontFamily = bodyFamily,
            fontWeight = FontWeight.Normal,
            fontSize = 16.sp
        ),
        bodySmall = TextStyle(
            fontFamily = bodyFamily,
            fontWeight = FontWeight.Normal,
            fontSize = 14.sp
        ),
        labelLarge = TextStyle(
            fontFamily = bodyFamily,
            fontWeight = FontWeight.Medium,
            fontSize = 15.sp
        ),
        labelMedium = TextStyle(
            fontFamily = bodyFamily,
            fontWeight = FontWeight.Medium,
            fontSize = 13.sp
        ),
        labelSmall = TextStyle(
            fontFamily = bodyFamily,
            fontWeight = FontWeight.Medium,
            fontSize = 12.sp
        )
    )
}
