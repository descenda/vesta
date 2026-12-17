package org.des.vesta

import org.des.vesta.fonts.buildGoogleFontsCssUrl
import org.des.vesta.fonts.extractTruetypeUrl
import org.des.vesta.fonts.isLikelyTrueType
import org.des.vesta.fonts.normalizeFontKey
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class GoogleFontsTest {
    @Test
    fun cssUrlEncodesSpaces() {
        assertEquals(
            "https://fonts.googleapis.com/css2?family=Playfair+Display&display=swap",
            buildGoogleFontsCssUrl("Playfair Display")
        )
    }

    @Test
    fun extractsOnlyTruetypeUrlsFromCss() {
        val css = """
            /* latin */
            @font-face {
              font-family: 'Poppins';
              font-style: normal;
              font-weight: 400;
              src: url(https://fonts.gstatic.com/s/poppins/v20/pxiEyp8kv8JHgFVrJJfecg.ttf) format('truetype');
            }
        """.trimIndent()
        assertEquals(
            "https://fonts.gstatic.com/s/poppins/v20/pxiEyp8kv8JHgFVrJJfecg.ttf",
            extractTruetypeUrl(css)
        )
        assertNull(
            extractTruetypeUrl(
                "src: url(https://fonts.gstatic.com/s/poppins/v20/abc.woff2) format('woff2');"
            )
        )
    }

    @Test
    fun normalizesFontNamesAndRejectsUnsafeValues() {
        assertEquals("Playfair Display", normalizeFontKey("  Playfair   Display  "))
        assertNull(normalizeFontKey(null))
        assertNull(normalizeFontKey("   "))
        assertNull(normalizeFontKey("../evil"))
        assertNull(normalizeFontKey("A".repeat(65)))
    }

    @Test
    fun validatesTrueTypeMagicHeader() {
        val ttf = byteArrayOf(0x00, 0x01, 0x00, 0x00) + ByteArray(60)
        val otto = byteArrayOf(0x4F, 0x54, 0x54, 0x4F) + ByteArray(60)
        val html = "<!DOCTYPE html><html>error</html>".encodeToByteArray() + ByteArray(60)
        assertTrue(isLikelyTrueType(ttf))
        assertTrue(isLikelyTrueType(otto))
        assertFalse(isLikelyTrueType(html))
        assertFalse(isLikelyTrueType(byteArrayOf(0x00, 0x01, 0x00, 0x00)))
    }
}
