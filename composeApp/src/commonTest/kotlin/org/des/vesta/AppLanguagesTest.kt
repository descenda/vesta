package org.des.vesta

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import org.des.vesta.localization.appLanguageEndonym
import org.des.vesta.localization.appLanguageOptions
import org.des.vesta.localization.supportedAppLanguageTags

class AppLanguagesTest {

    @Test
    fun coversEveryShippedLocale() {
        assertEquals(
            setOf("en", "en-CA", "en-GB", "es", "fr", "ru", "zh-CN"),
            supportedAppLanguageTags
        )
    }

    @Test
    fun systemDefaultIsFirstAndHasNoTag() {
        val first = appLanguageOptions.first()
        assertNull(first.tag)
        assertNull(first.endonym)
    }

    @Test
    fun explicitLanguagesHaveNonBlankEndonyms() {
        supportedAppLanguageTags.forEach { tag ->
            val endonym = appLanguageEndonym(tag)
            assertNotNull(endonym, "missing endonym for $tag")
            assertTrue(endonym.isNotBlank(), "blank endonym for $tag")
        }
        assertNull(appLanguageEndonym(null))
    }
}
