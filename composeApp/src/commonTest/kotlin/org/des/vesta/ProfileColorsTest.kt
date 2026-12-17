package org.des.vesta

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import org.des.vesta.profile.normalizeProfileColorSeed
import org.des.vesta.profile.parseProfileColorSeed
import org.des.vesta.profile.profileColorSeeds
import org.des.vesta.profile.profilePalette
import kotlin.math.max
import kotlin.math.min
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ProfileColorsTest {
    private fun contrast(first: Color, second: Color): Float {
        val lighter = max(first.luminance(), second.luminance())
        val darker = min(first.luminance(), second.luminance())
        return (lighter + 0.05f) / (darker + 0.05f)
    }

    @Test
    fun normalizesAndValidatesColorSeeds() {
        assertEquals("#7C3AED", normalizeProfileColorSeed(" #7c3aed "))
        assertNull(normalizeProfileColorSeed(null))
        assertNull(normalizeProfileColorSeed(""))
        assertNull(normalizeProfileColorSeed("purple"))
        assertNull(normalizeProfileColorSeed("#12345"))
        assertNotNull(parseProfileColorSeed("#10b981"))
    }

    @Test
    fun allPresetSeedsProduceAccessiblePalettes() {
        profileColorSeeds.forEach { seed ->
            assertNotNull(normalizeProfileColorSeed(seed), "Invalid preset seed $seed")
            listOf(false, true).forEach { darkTheme ->
                val palette = assertNotNull(profilePalette(seed, darkTheme))
                assertTrue(
                    contrast(palette.onAccent, palette.accent) >= 4.5f,
                    "Accent contrast failed for $seed (dark=$darkTheme)"
                )
                assertTrue(
                    contrast(palette.onContainer, palette.container) >= 4.5f,
                    "Container contrast failed for $seed (dark=$darkTheme)"
                )
                assertEquals(2, palette.bannerColors.size)
            }
        }
    }

    @Test
    fun missingOrInvalidSeedFallsBackToNullPalette() {
        assertNull(profilePalette(null, false))
        assertNull(profilePalette("not-a-color", true))
    }
}
