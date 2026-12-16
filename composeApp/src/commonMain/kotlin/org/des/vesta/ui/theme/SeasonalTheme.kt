package org.des.vesta.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import org.des.vesta.resources.GoogleSans
import org.des.vesta.resources.GoogleSansFlex
import org.des.vesta.resources.Res
import org.des.vesta.resources.amatic_sc
import org.des.vesta.resources.andika
import org.des.vesta.resources.architects_daughter
import org.des.vesta.resources.balsamiq_sans
import org.des.vesta.resources.bungee
import org.des.vesta.resources.caveat
import org.des.vesta.resources.chewy
import org.des.vesta.resources.comic_neue
import org.des.vesta.resources.creepster
import org.des.vesta.resources.dekko
import org.des.vesta.resources.delius_unicase
import org.des.vesta.resources.fredoka
import org.des.vesta.resources.gochi_hand
import org.des.vesta.resources.inter
import org.des.vesta.resources.itim
import org.des.vesta.resources.kalam
import org.des.vesta.resources.lobster_two
import org.des.vesta.resources.lora
import org.des.vesta.resources.luckiest_guy
import org.des.vesta.resources.mali
import org.des.vesta.resources.mountains_of_christmas
import org.des.vesta.resources.nunito
import org.des.vesta.resources.pacifico
import org.des.vesta.resources.patrick_hand_cyrillic
import org.des.vesta.resources.permanent_marker
import org.des.vesta.resources.playfair_display
import org.des.vesta.resources.quicksand
import org.des.vesta.resources.rye
import org.des.vesta.resources.schoolbell
import org.des.vesta.resources.seasonal_theme_alzheimers
import org.des.vesta.resources.seasonal_theme_april_fools
import org.des.vesta.resources.seasonal_theme_april_fools_description
import org.des.vesta.resources.seasonal_theme_alzheimers_description
import org.des.vesta.resources.seasonal_theme_autumn_literacy
import org.des.vesta.resources.seasonal_theme_autumn_literacy_description
import org.des.vesta.resources.seasonal_theme_back_to_school
import org.des.vesta.resources.seasonal_theme_back_to_school_description
import org.des.vesta.resources.seasonal_theme_black_history
import org.des.vesta.resources.seasonal_theme_black_history_description
import org.des.vesta.resources.seasonal_theme_breast_cancer
import org.des.vesta.resources.seasonal_theme_breast_cancer_description
import org.des.vesta.resources.seasonal_theme_earth_autism
import org.des.vesta.resources.seasonal_theme_earth_autism_description
import org.des.vesta.resources.seasonal_theme_festive_new_year
import org.des.vesta.resources.seasonal_theme_festive_new_year_description
import org.des.vesta.resources.seasonal_theme_halloween
import org.des.vesta.resources.seasonal_theme_halloween_description
import org.des.vesta.resources.seasonal_theme_international_youth
import org.des.vesta.resources.seasonal_theme_international_youth_description
import org.des.vesta.resources.seasonal_theme_mental_health
import org.des.vesta.resources.seasonal_theme_mental_health_description
import org.des.vesta.resources.seasonal_theme_movember
import org.des.vesta.resources.seasonal_theme_material_you
import org.des.vesta.resources.seasonal_theme_material_you_description
import org.des.vesta.resources.seasonal_theme_movember_description
import org.des.vesta.resources.seasonal_theme_plastic_free
import org.des.vesta.resources.seasonal_theme_plastic_free_description
import org.des.vesta.resources.seasonal_theme_pride
import org.des.vesta.resources.seasonal_theme_pride_description
import org.des.vesta.resources.seasonal_theme_veganuary
import org.des.vesta.resources.seasonal_theme_veganuary_description
import org.des.vesta.resources.seasonal_theme_winter_frost
import org.des.vesta.resources.seasonal_theme_winter_frost_description
import org.des.vesta.resources.seasonal_theme_winter_holidays
import org.des.vesta.resources.seasonal_theme_winter_holidays_description
import org.des.vesta.resources.seasonal_theme_womens_history
import org.des.vesta.resources.seasonal_theme_womens_history_description
import org.des.vesta.resources.short_stack
import org.des.vesta.resources.sniglet
import org.des.vesta.resources.special_elite
import org.des.vesta.resources.titan_one
import org.jetbrains.compose.resources.FontResource
import org.jetbrains.compose.resources.stringResource

const val SEASONAL_THEME_AUTO = "auto"
const val SEASONAL_THEME_OFF = "off"

/**
 * A monthly awareness, heritage, or seasonal palette with a dedicated display
 * and body typeface pair. Seeds are fed into [withSeasonalTheme] to derive
 * accessible accent tonal roles for both light and dark mode. Entries are
 * ordered by month; the primary theme for each month comes first so automatic
 * selection picks it, and the alternates remain available for manual preview.
 */
enum class SeasonalTheme(
    val id: String,
    val monthNumber: Int,
    val isDefaultForMonth: Boolean,
    val primarySeed: Color,
    val secondarySeed: Color,
    val tertiarySeed: Color,
    val displayFont: FontResource,
    val bodyFont: FontResource,
    val usesMonetColors: Boolean = false,
    val usesCupertinoTheme: Boolean = false
) {
    // Canonical Material You option: no custom palette seeds, just the
    // platform Monet scheme, with Google Sans Flex (or Google Sans for
    // Cyrillic locales) typography.
    MATERIAL_YOU(
        id = "material_you",
        monthNumber = 0,
        isDefaultForMonth = false,
        primarySeed = Color(0xFF6750A4),
        secondarySeed = Color(0xFF625B71),
        tertiarySeed = Color(0xFF7D5260),
        displayFont = Res.font.GoogleSansFlex,
        bodyFont = Res.font.GoogleSansFlex,
        usesMonetColors = true
    ),

    // January
    VEGANUARY(
        id = "veganuary",
        monthNumber = 1,
        isDefaultForMonth = true,
        primarySeed = Color(0xFF2E6B3E),
        secondarySeed = Color(0xFF5D8A66),
        tertiarySeed = Color(0xFF8C6D46),
        displayFont = Res.font.amatic_sc,
        bodyFont = Res.font.mali
    ),
    WINTER_FROST(
        id = "winter_frost",
        monthNumber = 1,
        isDefaultForMonth = false,
        primarySeed = Color(0xFF3B6E8C),
        secondarySeed = Color(0xFF7BA7C2),
        tertiarySeed = Color(0xFF8D99AE),
        displayFont = Res.font.delius_unicase,
        bodyFont = Res.font.short_stack
    ),

    // February
    BLACK_HISTORY(
        id = "black_history",
        monthNumber = 2,
        isDefaultForMonth = true,
        primarySeed = Color(0xFFC87D20),
        secondarySeed = Color(0xFF2B2B2B),
        tertiarySeed = Color(0xFFA63A2B),
        displayFont = Res.font.bungee,
        bodyFont = Res.font.comic_neue
    ),

    // March
    WOMENS_HISTORY(
        id = "womens_history",
        monthNumber = 3,
        isDefaultForMonth = true,
        primarySeed = Color(0xFF784BA0),
        secondarySeed = Color(0xFFB85D8E),
        tertiarySeed = Color(0xFFD99B52),
        displayFont = Res.font.caveat,
        bodyFont = Res.font.kalam
    ),

    // April
    EARTH_AUTISM(
        id = "earth_autism",
        monthNumber = 4,
        isDefaultForMonth = true,
        primarySeed = Color(0xFF1F7A8C),
        secondarySeed = Color(0xFF3A9D78),
        tertiarySeed = Color(0xFFE09F3E),
        displayFont = Res.font.sniglet,
        bodyFont = Res.font.balsamiq_sans
    ),

    // April Fools (manual override; never replaces the primary April theme)
    APRIL_FOOLS(
        id = "april_fools",
        monthNumber = 4,
        isDefaultForMonth = false,
        primarySeed = Color(0xFF007AFF),
        secondarySeed = Color(0xFF5856D6),
        tertiarySeed = Color(0xFFFF2D55),
        displayFont = Res.font.inter,
        bodyFont = Res.font.inter,
        usesCupertinoTheme = true
    ),

    // May
    MENTAL_HEALTH(
        id = "mental_health",
        monthNumber = 5,
        isDefaultForMonth = true,
        primarySeed = Color(0xFF4A7C6F),
        secondarySeed = Color(0xFF7A9E9F),
        tertiarySeed = Color(0xFFC49A6C),
        displayFont = Res.font.gochi_hand,
        bodyFont = Res.font.dekko
    ),

    // June
    PRIDE(
        id = "pride",
        monthNumber = 6,
        isDefaultForMonth = true,
        primarySeed = Color(0xFFC23B75),
        secondarySeed = Color(0xFF5B5EA6),
        tertiarySeed = Color(0xFFE08E45),
        displayFont = Res.font.luckiest_guy,
        bodyFont = Res.font.fredoka
    ),

    // July
    PLASTIC_FREE(
        id = "plastic_free",
        monthNumber = 7,
        isDefaultForMonth = true,
        primarySeed = Color(0xFF1B5E80),
        secondarySeed = Color(0xFF3D9CA8),
        tertiarySeed = Color(0xFFD4A373),
        displayFont = Res.font.permanent_marker,
        bodyFont = Res.font.architects_daughter
    ),

    // August
    BACK_TO_SCHOOL(
        id = "back_to_school",
        monthNumber = 8,
        isDefaultForMonth = true,
        primarySeed = Color(0xFF2B5B4E),
        secondarySeed = Color(0xFFD99B26),
        tertiarySeed = Color(0xFFB84A39),
        displayFont = Res.font.titan_one,
        bodyFont = Res.font.schoolbell
    ),
    INTERNATIONAL_YOUTH(
        id = "international_youth",
        monthNumber = 8,
        isDefaultForMonth = false,
        primarySeed = Color(0xFFE05A47),
        secondarySeed = Color(0xFF4A5899),
        tertiarySeed = Color(0xFFF2B138),
        displayFont = Res.font.chewy,
        bodyFont = Res.font.comic_neue
    ),

    // September
    ALZHEIMERS(
        id = "alzheimers",
        monthNumber = 9,
        isDefaultForMonth = true,
        primarySeed = Color(0xFF5E3A8C),
        secondarySeed = Color(0xFF8E6BB8),
        tertiarySeed = Color(0xFF7B8FA1),
        displayFont = Res.font.playfair_display,
        bodyFont = Res.font.andika
    ),
    AUTUMN_LITERACY(
        id = "autumn_literacy",
        monthNumber = 9,
        isDefaultForMonth = false,
        primarySeed = Color(0xFF8C4A27),
        secondarySeed = Color(0xFFB87D4B),
        tertiarySeed = Color(0xFF5C6B54),
        displayFont = Res.font.special_elite,
        bodyFont = Res.font.lora
    ),

    // October
    BREAST_CANCER(
        id = "breast_cancer",
        monthNumber = 10,
        isDefaultForMonth = true,
        primarySeed = Color(0xFFC94A7C),
        secondarySeed = Color(0xFFE58AA8),
        tertiarySeed = Color(0xFF8C6A78),
        displayFont = Res.font.pacifico,
        bodyFont = Res.font.quicksand
    ),
    HALLOWEEN(
        id = "halloween",
        monthNumber = 10,
        isDefaultForMonth = false,
        primarySeed = Color(0xFFD96B27),
        secondarySeed = Color(0xFF4A355C),
        tertiarySeed = Color(0xFF5E7A52),
        displayFont = Res.font.creepster,
        bodyFont = Res.font.patrick_hand_cyrillic
    ),

    // November
    MOVEMBER(
        id = "movember",
        monthNumber = 11,
        isDefaultForMonth = true,
        primarySeed = Color(0xFF6B4423),
        secondarySeed = Color(0xFF9C6B43),
        tertiarySeed = Color(0xFF4F6D7A),
        displayFont = Res.font.rye,
        bodyFont = Res.font.itim
    ),

    // December
    WINTER_HOLIDAYS(
        id = "winter_holidays",
        monthNumber = 12,
        isDefaultForMonth = true,
        primarySeed = Color(0xFF235D3A),
        secondarySeed = Color(0xFFB33A3A),
        tertiarySeed = Color(0xFFC99E48),
        displayFont = Res.font.mountains_of_christmas,
        bodyFont = Res.font.nunito
    ),
    FESTIVE_NEW_YEAR(
        id = "festive_new_year",
        monthNumber = 12,
        isDefaultForMonth = false,
        primarySeed = Color(0xFF263B6A),
        secondarySeed = Color(0xFFC79A3B),
        tertiarySeed = Color(0xFF7D5A82),
        displayFont = Res.font.lobster_two,
        bodyFont = Res.font.quicksand
    )
}

fun seasonalThemeForMonth(monthNumber: Int): SeasonalTheme? =
    SeasonalTheme.entries.firstOrNull { it.monthNumber == monthNumber && it.isDefaultForMonth }
        ?: SeasonalTheme.entries.firstOrNull { it.monthNumber == monthNumber }

fun seasonalThemeForId(id: String?): SeasonalTheme? =
    SeasonalTheme.entries.firstOrNull { it.id == id }

/** Keeps persisted values safe when a catalog or an older build is involved. */
fun normalizeSeasonalThemePreference(value: String?): String {
    return when {
        value == SEASONAL_THEME_OFF -> SEASONAL_THEME_OFF
        seasonalThemeForId(value) != null -> value!!
        else -> SEASONAL_THEME_AUTO
    }
}

/**
 * Resolves the active theme for a month. `auto` follows the calendar, `off`
 * disables seasonal colors and fonts, and any theme id is a manual override.
 */
fun resolveSeasonalTheme(preference: String?, monthNumber: Int): SeasonalTheme? {
    val normalized = normalizeSeasonalThemePreference(preference)
    return when (normalized) {
        SEASONAL_THEME_OFF -> null
        SEASONAL_THEME_AUTO -> seasonalThemeForMonth(monthNumber)
        else -> seasonalThemeForId(normalized)
    }
}

@Composable
fun seasonalThemeName(theme: SeasonalTheme): String = stringResource(
    when (theme) {
        SeasonalTheme.MATERIAL_YOU -> Res.string.seasonal_theme_material_you
        SeasonalTheme.VEGANUARY -> Res.string.seasonal_theme_veganuary
        SeasonalTheme.WINTER_FROST -> Res.string.seasonal_theme_winter_frost
        SeasonalTheme.BLACK_HISTORY -> Res.string.seasonal_theme_black_history
        SeasonalTheme.WOMENS_HISTORY -> Res.string.seasonal_theme_womens_history
        SeasonalTheme.EARTH_AUTISM -> Res.string.seasonal_theme_earth_autism
        SeasonalTheme.APRIL_FOOLS -> Res.string.seasonal_theme_april_fools
        SeasonalTheme.MENTAL_HEALTH -> Res.string.seasonal_theme_mental_health
        SeasonalTheme.PRIDE -> Res.string.seasonal_theme_pride
        SeasonalTheme.PLASTIC_FREE -> Res.string.seasonal_theme_plastic_free
        SeasonalTheme.BACK_TO_SCHOOL -> Res.string.seasonal_theme_back_to_school
        SeasonalTheme.INTERNATIONAL_YOUTH -> Res.string.seasonal_theme_international_youth
        SeasonalTheme.ALZHEIMERS -> Res.string.seasonal_theme_alzheimers
        SeasonalTheme.AUTUMN_LITERACY -> Res.string.seasonal_theme_autumn_literacy
        SeasonalTheme.BREAST_CANCER -> Res.string.seasonal_theme_breast_cancer
        SeasonalTheme.HALLOWEEN -> Res.string.seasonal_theme_halloween
        SeasonalTheme.MOVEMBER -> Res.string.seasonal_theme_movember
        SeasonalTheme.WINTER_HOLIDAYS -> Res.string.seasonal_theme_winter_holidays
        SeasonalTheme.FESTIVE_NEW_YEAR -> Res.string.seasonal_theme_festive_new_year
    }
)

@Composable
fun seasonalThemeDescription(theme: SeasonalTheme): String = stringResource(
    when (theme) {
        SeasonalTheme.MATERIAL_YOU -> Res.string.seasonal_theme_material_you_description
        SeasonalTheme.VEGANUARY -> Res.string.seasonal_theme_veganuary_description
        SeasonalTheme.WINTER_FROST -> Res.string.seasonal_theme_winter_frost_description
        SeasonalTheme.BLACK_HISTORY -> Res.string.seasonal_theme_black_history_description
        SeasonalTheme.WOMENS_HISTORY -> Res.string.seasonal_theme_womens_history_description
        SeasonalTheme.EARTH_AUTISM -> Res.string.seasonal_theme_earth_autism_description
        SeasonalTheme.APRIL_FOOLS -> Res.string.seasonal_theme_april_fools_description
        SeasonalTheme.MENTAL_HEALTH -> Res.string.seasonal_theme_mental_health_description
        SeasonalTheme.PRIDE -> Res.string.seasonal_theme_pride_description
        SeasonalTheme.PLASTIC_FREE -> Res.string.seasonal_theme_plastic_free_description
        SeasonalTheme.BACK_TO_SCHOOL -> Res.string.seasonal_theme_back_to_school_description
        SeasonalTheme.INTERNATIONAL_YOUTH -> Res.string.seasonal_theme_international_youth_description
        SeasonalTheme.ALZHEIMERS -> Res.string.seasonal_theme_alzheimers_description
        SeasonalTheme.AUTUMN_LITERACY -> Res.string.seasonal_theme_autumn_literacy_description
        SeasonalTheme.BREAST_CANCER -> Res.string.seasonal_theme_breast_cancer_description
        SeasonalTheme.HALLOWEEN -> Res.string.seasonal_theme_halloween_description
        SeasonalTheme.MOVEMBER -> Res.string.seasonal_theme_movember_description
        SeasonalTheme.WINTER_HOLIDAYS -> Res.string.seasonal_theme_winter_holidays_description
        SeasonalTheme.FESTIVE_NEW_YEAR -> Res.string.seasonal_theme_festive_new_year_description
    }
)
