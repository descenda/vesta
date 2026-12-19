package org.des.vesta.data

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

const val CANVAS_KIND_TEXT = "text"
const val CANVAS_KIND_IMAGE = "image"
const val CANVAS_KIND_GIF = "gif"

const val CANVAS_DEFAULT_NOTE_WIDTH = 220f
const val CANVAS_DEFAULT_NOTE_HEIGHT = 132f
const val CANVAS_MIN_ITEM_SIZE = 64f
const val CANVAS_MAX_ITEM_SIZE = 4000f
const val MAX_CANVAS_TEXT_LENGTH = 2000
const val MAX_CANVAS_IMAGE_BYTES = 3 * 1024 * 1024
const val MAX_CANVAS_GIF_BYTES = 1_500_000
val MAX_CANVAS_IMAGE_BASE64_LENGTH: Int = ((MAX_CANVAS_IMAGE_BYTES + 2) / 3) * 4 + 8

val canvasNoteColorKeys: List<String> = listOf("butter", "rose", "sky", "mint", "lilac", "peach")

/**
 * A single collaborative canvas operation. `put` creates an item (including
 * its image payload), `patch` updates mutable fields, and `delete` removes it.
 * Only text/image kinds are persisted; patches never re-send image bytes.
 */
@Serializable
data class CanvasOperation(
    val op: String,
    val uid: String,
    val kind: String? = null,
    val text: String? = null,
    val image: String? = null,
    val x: Float? = null,
    val y: Float? = null,
    val width: Float? = null,
    val height: Float? = null,
    val zIndex: Int? = null,
    val color: String? = null,
    val authorId: String? = null,
    val authorName: String? = null,
    val createdAt: Long? = null,
    val updatedAt: Long? = null
)

private val CanvasOperationJson = Json {
    ignoreUnknownKeys = true
    isLenient = true
    encodeDefaults = false
    explicitNulls = false
}

fun encodeCanvasOperation(operation: CanvasOperation): String =
    CanvasOperationJson.encodeToString(CanvasOperation.serializer(), operation)

fun decodeCanvasOperation(raw: String): CanvasOperation? =
    runCatching { CanvasOperationJson.decodeFromString(CanvasOperation.serializer(), raw) }.getOrNull()

/**
 * Resolves an incoming/local `put` operation into a persisted item, returning
 * null when required fields are missing or malformed.
 */
fun CanvasOperation.resolveCanvasPut(
    contactId: String,
    existing: CanvasItem?,
    fallbackZIndex: Int,
    now: Long
): CanvasItem? {
    if (op != "put") return null
    val itemKind = kind ?: return null
    if (itemKind != CANVAS_KIND_TEXT && itemKind != CANVAS_KIND_IMAGE &&
        itemKind != CANVAS_KIND_GIF
    ) {
        return null
    }
    val itemId = uid.takeIf { it.isNotBlank() } ?: return null
    val px = x?.takeIf { it.isFinite() } ?: return null
    val py = y?.takeIf { it.isFinite() } ?: return null
    val rawWidth = width?.takeIf { it.isFinite() && it > 0f } ?: return null
    val rawHeight = height?.takeIf { it.isFinite() && it > 0f } ?: return null
    val resolvedWidth = rawWidth.coerceIn(CANVAS_MIN_ITEM_SIZE, CANVAS_MAX_ITEM_SIZE)
    val resolvedHeight = rawHeight.coerceIn(CANVAS_MIN_ITEM_SIZE, CANVAS_MAX_ITEM_SIZE)
    val resolvedText = if (itemKind == CANVAS_KIND_TEXT) {
        (text ?: existing?.text)
            ?.take(MAX_CANVAS_TEXT_LENGTH)
            ?.takeIf { it.isNotBlank() }
            ?: return null
    } else {
        null
    }
    val resolvedImage = if (itemKind == CANVAS_KIND_TEXT) {
        null
    } else {
        (image ?: existing?.image)?.takeIf { it.isNotBlank() } ?: return null
    }
    if (resolvedImage != null && resolvedImage.length > MAX_CANVAS_IMAGE_BASE64_LENGTH) return null
    return CanvasItem(
        uid = itemId,
        contactId = contactId,
        kind = itemKind,
        text = resolvedText,
        image = resolvedImage,
        x = px,
        y = py,
        width = resolvedWidth,
        height = resolvedHeight,
        zIndex = zIndex ?: existing?.zIndex ?: fallbackZIndex,
        color = color?.takeIf { it in canvasNoteColorKeys }
            ?: existing?.color
            ?: canvasNoteColorKeys.first(),
        authorId = authorId?.takeIf { it.isNotBlank() } ?: existing?.authorId ?: contactId,
        authorName = authorName?.takeIf { it.isNotBlank() } ?: existing?.authorName.orEmpty(),
        createdAt = createdAt ?: existing?.createdAt ?: now,
        updatedAt = updatedAt ?: now
    )
}

/** Applies a `patch` to an existing item, preserving unknown/omitted fields. */
fun CanvasOperation.resolveCanvasPatch(existing: CanvasItem, now: Long): CanvasItem? {
    if (op != "patch") return null
    val patchX = x?.takeIf { it.isFinite() } ?: existing.x
    val patchY = y?.takeIf { it.isFinite() } ?: existing.y
    val patchWidth = width?.takeIf { it.isFinite() && it > 0f }
        ?.coerceIn(CANVAS_MIN_ITEM_SIZE, CANVAS_MAX_ITEM_SIZE)
        ?: existing.width
    val patchHeight = height?.takeIf { it.isFinite() && it > 0f }
        ?.coerceIn(CANVAS_MIN_ITEM_SIZE, CANVAS_MAX_ITEM_SIZE)
        ?: existing.height
    val patchText = if (existing.kind == CANVAS_KIND_TEXT) {
        text?.take(MAX_CANVAS_TEXT_LENGTH)?.takeIf { it.isNotBlank() } ?: existing.text
    } else {
        existing.text
    }
    val patchColor = color?.takeIf { it in canvasNoteColorKeys } ?: existing.color
    return existing.copy(
        x = patchX,
        y = patchY,
        width = patchWidth,
        height = patchHeight,
        text = patchText,
        color = patchColor,
        updatedAt = updatedAt ?: now
    )
}
