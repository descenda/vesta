package org.des.vesta

import org.des.vesta.data.CANVAS_KIND_GIF
import org.des.vesta.data.CANVAS_KIND_IMAGE
import org.des.vesta.data.CANVAS_KIND_TEXT
import org.des.vesta.data.CANVAS_MAX_ITEM_SIZE
import org.des.vesta.data.CANVAS_MIN_ITEM_SIZE
import org.des.vesta.data.CanvasItem
import org.des.vesta.data.CanvasOperation
import org.des.vesta.data.MAX_CANVAS_IMAGE_BASE64_LENGTH
import org.des.vesta.data.MAX_CANVAS_TEXT_LENGTH
import org.des.vesta.data.canvasNoteColorKeys
import org.des.vesta.data.decodeCanvasOperation
import org.des.vesta.data.encodeCanvasOperation
import org.des.vesta.data.resolveCanvasPatch
import org.des.vesta.data.resolveCanvasPut
import org.des.vesta.util.fitCanvasMediaSize
import org.des.vesta.util.isGifBytes
import org.des.vesta.util.readGifDimensions
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class CanvasModelsTest {

    @Test
    fun encodesAndDecodesCanvasOperations() {
        val operation = CanvasOperation(
            op = "put",
            uid = "item-1",
            kind = CANVAS_KIND_TEXT,
            text = "hello",
            x = 12f,
            y = 34f,
            width = 220f,
            height = 132f,
            zIndex = 2,
            color = "sky",
            authorId = "123456",
            authorName = "Ada",
            createdAt = 10L,
            updatedAt = 11L
        )
        val encoded = encodeCanvasOperation(operation)
        assertFalse(encoded.contains("image"))
        val decoded = decodeCanvasOperation(encoded)
        assertEquals(operation, decoded)
        assertNull(decodeCanvasOperation("not json"))
    }

    @Test
    fun resolvesValidTextPutAndRejectsInvalidPayloads() {
        val put = CanvasOperation(
            op = "put",
            uid = "note-1",
            kind = CANVAS_KIND_TEXT,
            text = "a".repeat(MAX_CANVAS_TEXT_LENGTH + 25),
            x = 10f,
            y = 20f,
            width = 1f,
            height = 50_000f,
            color = "mint",
            authorId = "1",
            authorName = "Me"
        )
        val resolved = assertNotNull(put.resolveCanvasPut("chat", null, fallbackZIndex = 7, now = 99L))
        assertEquals(MAX_CANVAS_TEXT_LENGTH, resolved.text?.length)
        assertEquals(CANVAS_MIN_ITEM_SIZE, resolved.width)
        assertEquals(CANVAS_MAX_ITEM_SIZE, resolved.height)
        assertEquals(7, resolved.zIndex)
        assertEquals("mint", resolved.color)
        assertEquals(99L, resolved.updatedAt)
        assertEquals(put.uid, resolved.uid)

        assertNull(
            put.copy(kind = null).resolveCanvasPut("chat", null, fallbackZIndex = 0, now = 1L)
        )
        assertNull(
            put.copy(kind = "drawing").resolveCanvasPut("chat", null, fallbackZIndex = 0, now = 1L)
        )
        assertNull(
            put.copy(text = "   ").resolveCanvasPut("chat", null, fallbackZIndex = 0, now = 1L)
        )
        assertNull(
            put.copy(x = Float.NaN).resolveCanvasPut("chat", null, fallbackZIndex = 0, now = 1L)
        )
        assertNull(
            put.copy(uid = " ").resolveCanvasPut("chat", null, fallbackZIndex = 0, now = 1L)
        )
    }

    @Test
    fun resolvesImagePutsAndEnforcesPayloadCap() {
        val imagePut = CanvasOperation(
            op = "put",
            uid = "img-1",
            kind = CANVAS_KIND_IMAGE,
            image = "abc",
            x = 0f,
            y = 0f,
            width = 100f,
            height = 80f
        )
        val resolved = assertNotNull(
            imagePut.resolveCanvasPut("chat", null, fallbackZIndex = 1, now = 5L)
        )
        assertEquals(CANVAS_KIND_IMAGE, resolved.kind)
        assertNull(resolved.text)
        assertEquals("abc", resolved.image)
        assertEquals(canvasNoteColorKeys.first(), resolved.color)

        assertNull(
            imagePut.copy(image = " ").resolveCanvasPut("chat", null, fallbackZIndex = 0, now = 1L)
        )
        assertNull(
            imagePut.copy(image = null).resolveCanvasPut("chat", null, fallbackZIndex = 0, now = 1L)
        )
        assertNull(
            imagePut.copy(image = "A".repeat(MAX_CANVAS_IMAGE_BASE64_LENGTH + 1)).resolveCanvasPut("chat", null, fallbackZIndex = 0, now = 1L)
        )
        assertNull(
            imagePut.copy(kind = CANVAS_KIND_GIF, image = "  ").resolveCanvasPut("chat", null, fallbackZIndex = 0, now = 1L)
        )
        assertEquals(
            CANVAS_KIND_GIF,
            imagePut.copy(kind = CANVAS_KIND_GIF).resolveCanvasPut("chat", null, fallbackZIndex = 1, now = 1L)?.kind
        )
    }

    @Test
    fun patchesExistingItemsWithoutTouchingImageData() {
        val existing = CanvasItem(
            uid = "img-1",
            contactId = "chat",
            kind = CANVAS_KIND_IMAGE,
            text = null,
            image = "payload",
            x = 10f,
            y = 20f,
            width = 100f,
            height = 80f,
            zIndex = 4,
            color = "rose",
            authorId = "1",
            authorName = "Me",
            createdAt = 50L,
            updatedAt = 60L
        )
        val patch = CanvasOperation(
            op = "patch",
            uid = "img-1",
            x = 30f,
            width = 10_000f,
            text = "ignored",
            color = "not-a-color",
            updatedAt = 70L
        )
        val patched = assertNotNull(patch.resolveCanvasPatch(existing, now = 100L))
        assertEquals(30f, patched.x)
        assertEquals(20f, patched.y)
        assertEquals(CANVAS_MAX_ITEM_SIZE, patched.width)
        assertEquals(80f, patched.height)
        assertEquals("payload", patched.image)
        assertEquals("rose", patched.color)
        assertNull(patched.text)
        assertEquals(4, patched.zIndex)
        assertEquals(50L, patched.createdAt)
        assertEquals(70L, patched.updatedAt)

        val textExisting = existing.copy(
            kind = CANVAS_KIND_TEXT,
            text = "old",
            image = null
        )
        val textPatch = CanvasOperation(
            op = "patch",
            uid = "img-1",
            text = "new text",
            color = "lilac",
            y = 55f
        )
        val patchedText = assertNotNull(textPatch.resolveCanvasPatch(textExisting, now = 200L))
        assertEquals("new text", patchedText.text)
        assertEquals("lilac", patchedText.color)
        assertEquals(55f, patchedText.y)
        assertEquals(200L, patchedText.updatedAt)

        val blankTextPatch = CanvasOperation(op = "patch", uid = "img-1", text = "  ")
        val patchedBlank = assertNotNull(blankTextPatch.resolveCanvasPatch(textExisting, now = 300L))
        assertEquals("old", patchedBlank.text)

        val wrongOp = CanvasOperation(op = "delete", uid = "img-1")
        assertNull(wrongOp.resolveCanvasPatch(existing, now = 1L))
    }

    @Test
    fun gifHeaderHelpersAndMediaFit() {
        val header = "GIF89a".encodeToByteArray() +
            byteArrayOf(0x20, 0x00, 0x10, 0x00) // 32 x 16 little-endian
        assertTrue(isGifBytes(header))
        assertEquals(32 to 16, readGifDimensions(header))
        assertFalse(isGifBytes("GIF88a".encodeToByteArray()))
        assertNull(readGifDimensions(byteArrayOf(1, 2, 3)))

        val (wideW, wideH) = fitCanvasMediaSize(320, 160)
        assertEquals(240f, wideW)
        assertEquals(120f, wideH)
        val (tallW, tallH) = fitCanvasMediaSize(500, 1000)
        assertEquals(120f, tallW)
        assertEquals(240f, tallH)
        val (smallW, smallH) = fitCanvasMediaSize(20, 10, maxSide = 40f, minSize = 64f)
        assertTrue(smallW >= 64f && smallH >= 64f)
        assertTrue(smallW / smallH == 2f)
        assertEquals(6, canvasNoteColorKeys.size)
    }
}
