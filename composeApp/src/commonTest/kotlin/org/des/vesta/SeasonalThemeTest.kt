package org.des.vesta

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import org.des.vesta.platform.isCyrillicLanguage
import org.des.vesta.ui.theme.SEASONAL_THEME_AUTO
import org.des.vesta.ui.theme.SEASONAL_THEME_OFF
import org.des.vesta.ui.theme.SeasonalTheme
import org.des.vesta.ui.theme.normalizeSeasonalThemePreference
import org.des.vesta.ui.theme.resolveSeasonalTheme
import org.des.vesta.ui.theme.seasonalThemeForMonth
import org.des.vesta.ui.theme.withSeasonalTheme
import org.des.vesta.viewmodel.accountScopedSettingKeys
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class SeasonalThemeTest {

    @Test
    fun mapsEachMonthToItsPrimaryTheme() {
        assertEquals(SeasonalTheme.VEGANUARY, seasonalThemeForMonth(1))
        assertEquals(SeasonalTheme.BLACK_HISTORY, seasonalThemeForMonth(2))
        assertEquals(SeasonalTheme.WOMENS_HISTORY, seasonalThemeForMonth(3))
        assertEquals(SeasonalTheme.EARTH_AUTISM, seasonalThemeForMonth(4))
        assertEquals(SeasonalTheme.MENTAL_HEALTH, seasonalThemeForMonth(5))
        assertEquals(SeasonalTheme.PRIDE, seasonalThemeForMonth(6))
        assertEquals(SeasonalTheme.PLASTIC_FREE, seasonalThemeForMonth(7))
        assertEquals(SeasonalTheme.BACK_TO_SCHOOL, seasonalThemeForMonth(8))
        assertEquals(SeasonalTheme.ALZHEIMERS, seasonalThemeForMonth(9))
        assertEquals(SeasonalTheme.BREAST_CANCER, seasonalThemeForMonth(10))
        assertEquals(SeasonalTheme.MOVEMBER, seasonalThemeForMonth(11))
        assertEquals(SeasonalTheme.WINTER_HOLIDAYS, seasonalThemeForMonth(12))
    }

    @Test
    fun autoFollowsTheCalendarAndOffDisablesThemes() {
        assertEquals(
            SeasonalTheme.PRIDE,
            resolveSeasonalTheme(SEASONAL_THEME_AUTO, 6)
        )
        assertEquals(
            SeasonalTheme.WINTER_HOLIDAYS,
            resolveSeasonalTheme(SEASONAL_THEME_AUTO, 12)
        )
        assertNull(resolveSeasonalTheme(SEASONAL_THEME_OFF, 6))
    }

    @Test
    fun alternativesAreSelectableManually() {
        val alternatives = listOf(
            SeasonalTheme.WINTER_FROST,
            SeasonalTheme.INTERNATIONAL_YOUTH,
            SeasonalTheme.AUTUMN_LITERACY,
            SeasonalTheme.HALLOWEEN,
            SeasonalTheme.FESTIVE_NEW_YEAR
        )
        alternatives.forEach { theme ->
            assertFalse(theme.isDefaultForMonth)
            assertEquals(theme, resolveSeasonalTheme(theme.id, 1))
        }
        assertEquals(SeasonalTheme.BACK_TO_SCHOOL, seasonalThemeForMonth(8))
        assertEquals(SeasonalTheme.ALZHEIMERS, seasonalThemeForMonth(9))
        assertEquals(SeasonalTheme.BREAST_CANCER, seasonalThemeForMonth(10))
        assertEquals(SeasonalTheme.WINTER_HOLIDAYS, seasonalThemeForMonth(12))
    }

    @Test
    fun materialYouIsManualAndUsesDynamicPlatformColors() {
        val materialYou = SeasonalTheme.MATERIAL_YOU
        assertTrue(materialYou.usesMonetColors)
        assertFalse(materialYou.isDefaultForMonth)
        assertEquals(0, materialYou.monthNumber)
        assertEquals(materialYou, resolveSeasonalTheme(materialYou.id, 1))
        assertEquals(materialYou, resolveSeasonalTheme(materialYou.id, 12))
        assertEquals(materialYou, resolveSeasonalTheme("material_you", 6))
        assertTrue(SeasonalTheme.entries.none { it.isDefaultForMonth && it.usesMonetColors })
        // No seasonal palette is applied when the platform Monet scheme is used.
        val base = lightColorScheme()
        assertTrue(base.withSeasonalTheme(materialYou, darkTheme = false) === base)
    }

    @Test
    fun detectsCyrillicLanguageCodes() {
        assertTrue(isCyrillicLanguage("ru"))
        assertTrue(isCyrillicLanguage("uk"))
        assertTrue(isCyrillicLanguage("bg"))
        assertFalse(isCyrillicLanguage("en"))
        assertFalse(isCyrillicLanguage("zh"))
    }

    @Test
    fun allThemesHaveUniqueIdsAndMonthDefaults() {
        assertEquals(19, SeasonalTheme.entries.size)
        assertEquals(
            SeasonalTheme.entries.size,
            SeasonalTheme.entries.map { it.id }.distinct().size
        )
        val defaultMonths = SeasonalTheme.entries
            .filter { it.isDefaultForMonth }
            .map { it.monthNumber }
        assertEquals((1..12).toList(), defaultMonths.sorted())
    }

    @Test
    fun normalizesUnknownOrMissingPreferencesToAuto() {
        assertEquals(SEASONAL_THEME_AUTO, normalizeSeasonalThemePreference(null))
        assertEquals(SEASONAL_THEME_AUTO, normalizeSeasonalThemePreference(""))
        assertEquals(SEASONAL_THEME_AUTO, normalizeSeasonalThemePreference("unknown"))
        assertEquals(SEASONAL_THEME_OFF, normalizeSeasonalThemePreference(SEASONAL_THEME_OFF))
        assertEquals(SeasonalTheme.PRIDE.id, normalizeSeasonalThemePreference(SeasonalTheme.PRIDE.id))
        assertEquals(
            SeasonalTheme.FESTIVE_NEW_YEAR.id,
            normalizeSeasonalThemePreference(SeasonalTheme.FESTIVE_NEW_YEAR.id)
        )
    }

    @Test
    fun seasonalPalettesKeepAccentContrast() {
        fun contrast(first: Color, second: Color): Float {
            val lighter = maxOf(first.luminance(), second.luminance())
            val darker = minOf(first.luminance(), second.luminance())
            return (lighter + 0.05f) / (darker + 0.05f)
        }

        SeasonalTheme.entries.filterNot { it.usesMonetColors }.forEach { theme ->
            val light = lightColorScheme().withSeasonalTheme(theme, darkTheme = false)
            val dark = darkColorScheme().withSeasonalTheme(theme, darkTheme = true)
            listOf(light, dark).forEach { scheme ->
                val pairs = listOf(
                    scheme.onPrimary to scheme.primary,
                    scheme.onPrimaryContainer to scheme.primaryContainer,
                    scheme.onSecondary to scheme.secondary,
                    scheme.onSecondaryContainer to scheme.secondaryContainer,
                    scheme.onTertiary to scheme.tertiary,
                    scheme.onTertiaryContainer to scheme.tertiaryContainer
                )
                pairs.forEach { (foreground, background) ->
                    assertTrue(
                        contrast(foreground, background) >= 4.5f,
                        "${theme.id} pair contrast ${contrast(foreground, background)}"
                    )
                }
            }
        }
    }

    @Test
    fun seasonalPreferenceIsNotClearedOnLogout() {
        assertFalse("seasonal_theme" in accountScopedSettingKeys)
        assertTrue(SeasonalTheme.entries.filterNot { it.usesMonetColors }.all { it.monthNumber in 1..12 })
    }
}
