package org.des.vesta

import org.des.vesta.platform.decodeImageFrames
import java.util.Base64
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ImagePlatformTest {

    // 8x6, 3 frames, 80/120/160ms, generated with Pillow.
    private val animatedGifBase64 =
        "R0lGODlhCAAGAIEAAP8AAAAAAAAAAAAAACH/C05FVFNDQVBFMi4wAwEAAAAh+QQACAAAACwAAAAACAAGAAAIDgABCBxIsKDBgwgTDgwIACH5BAEMAAEALAAAAAAIAAYAgQD/AAAAAAAAAAAAAAgOAAEIHEiwoMGDCBMODAgAIfkEARAAAQAsAAAAAAgABgCBAAD/AAAAAAAAAAAACA4AAQgcSLCgwYMIEw4MCAA7"

    private val staticPngBase64 =
        "iVBORw0KGgoAAAANSUhEUgAAAAMAAAACCAIAAAASFvFNAAAAFElEQVR4nGPkEpFjAAMmCMXAwAAABGAAQPJRTH0AAAAASUVORK5CYII="

    @Test
    fun decodesAnimatedGifIntoBoundedFrames() {
        val bytes = Base64.getDecoder().decode(animatedGifBase64)
        val frames = assertNotNull(decodeImageFrames(bytes))
        assertEquals(3, frames.frames.size)
        assertEquals(3, frames.durationsMs.size)
        assertTrue(frames.frames.all { it.width == 8 && it.height == 6 })
        assertTrue(frames.durationsMs.all { it in 20L..5000L })
    }

    @Test
    fun decodesStaticImageAsSingleFrame() {
        val bytes = Base64.getDecoder().decode(staticPngBase64)
        val frames = assertNotNull(decodeImageFrames(bytes))
        assertEquals(1, frames.frames.size)
        assertEquals(3, frames.frames.first().width)
        assertEquals(2, frames.frames.first().height)
        assertEquals(0L, frames.durationsMs.single())
    }

    @Test
    fun rejectsInvalidImagePayloads() {
        assertNull(decodeImageFrames(ByteArray(0)))
        assertNull(decodeImageFrames(byteArrayOf(1, 2, 3, 4)))
    }
}
