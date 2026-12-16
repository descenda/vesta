package org.des.vesta

import kotlinx.coroutines.runBlocking
import org.des.vesta.platform.applyAppLocale
import org.des.vesta.resources.Res
import org.des.vesta.resources.language
import org.jetbrains.compose.resources.getString
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * Verifies that the in-app language override actually reaches the Compose
 * resource loader, not just the settings UI.
 */
class AppLocaleResourcesTest {

    @AfterTest
    fun resetLocale() {
        applyAppLocale(null)
    }

    @Test
    fun loadsFrenchCatalog() = runBlocking {
        applyAppLocale("fr")
        assertEquals("Langue", getString(Res.string.language))
    }

    @Test
    fun loadsRussianCatalog() = runBlocking {
        applyAppLocale("ru")
        assertEquals("Язык", getString(Res.string.language))
    }

    @Test
    fun loadsRegionSpecificEnglishCatalog() = runBlocking {
        applyAppLocale("en-CA")
        assertEquals("Language", getString(Res.string.language))
    }

    @Test
    fun systemDefaultRestoresTheStartLocale() = runBlocking {
        val startLabel = getString(Res.string.language)
        applyAppLocale("ru")
        assertEquals("Язык", getString(Res.string.language))
        applyAppLocale(null)
        assertEquals(startLabel, getString(Res.string.language))
    }
}
