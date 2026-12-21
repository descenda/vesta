package org.des.vesta.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Brush
import androidx.compose.material.icons.filled.CenterFocusStrong
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material.icons.filled.ZoomOut
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.des.vesta.data.CANVAS_DEFAULT_NOTE_HEIGHT
import org.des.vesta.data.CANVAS_DEFAULT_NOTE_WIDTH
import org.des.vesta.data.CANVAS_KIND_GIF
import org.des.vesta.data.CANVAS_KIND_IMAGE
import org.des.vesta.data.CANVAS_KIND_TEXT
import org.des.vesta.data.CANVAS_MAX_ITEM_SIZE
import org.des.vesta.data.CANVAS_MIN_ITEM_SIZE
import org.des.vesta.data.CanvasItem
import org.des.vesta.data.canvasNoteColorKeys
import org.des.vesta.data.MAX_CANVAS_GIF_BYTES
import org.des.vesta.data.MAX_CANVAS_IMAGE_BYTES
import org.des.vesta.data.MAX_CANVAS_IMAGE_BASE64_LENGTH
import org.des.vesta.data.MAX_CANVAS_TEXT_LENGTH
import org.des.vesta.platform.ImageFrames
import org.des.vesta.platform.LocalSoundEnabled
import org.des.vesta.platform.appSoundEffects
import org.des.vesta.platform.canvasWheelZoom
import org.des.vesta.platform.compressImageToJpeg
import org.des.vesta.platform.decodeImageBitmap
import org.des.vesta.platform.decodeImageFrames
import org.des.vesta.platform.ioDispatcher
import org.des.vesta.platform.rememberImagePickerLauncher
import org.des.vesta.resources.Res
import org.des.vesta.resources.add
import org.des.vesta.resources.cancel
import org.des.vesta.resources.canvas_add_media
import org.des.vesta.resources.canvas_add_note
import org.des.vesta.resources.canvas_color_option
import org.des.vesta.resources.canvas_delete_item
import org.des.vesta.resources.canvas_edit_note_title
import org.des.vesta.resources.canvas_empty_hint
import org.des.vesta.resources.canvas_empty_title
import org.des.vesta.resources.canvas_image_description
import org.des.vesta.resources.canvas_image_too_large
import org.des.vesta.resources.canvas_new_note_title
import org.des.vesta.resources.canvas_note_color
import org.des.vesta.resources.canvas_note_placeholder
import org.des.vesta.resources.canvas_reset_view
import org.des.vesta.resources.canvas_resize_item
import org.des.vesta.resources.canvas_zoom_in
import org.des.vesta.resources.canvas_zoom_out
import org.des.vesta.resources.close
import org.des.vesta.resources.image_processing_failed
import org.des.vesta.resources.save
import org.des.vesta.ui.components.VestaIconButton
import org.des.vesta.ui.components.VestaTextField
import org.des.vesta.util.base64Decode
import org.des.vesta.util.base64Encode
import org.des.vesta.util.fitCanvasMediaSize
import org.des.vesta.util.isGifBytes
import org.des.vesta.util.readGifDimensions
import org.des.vesta.viewmodel.MessengerViewModel
import org.jetbrains.compose.resources.stringResource
import kotlin.math.abs
import kotlin.math.roundToInt

private const val MIN_CANVAS_SCALE = 0.4f
private const val MAX_CANVAS_SCALE = 3f
private val CANVAS_NOTE_TEXT_COLOR = Color(0xFF2A2622)

private data class PreparedCanvasImage(
    val kind: String,
    val bytes: ByteArray,
    val width: Int,
    val height: Int
)

private sealed interface CanvasImageLoad {
    data object Loading : CanvasImageLoad
    data object Failed : CanvasImageLoad
    data class Ready(val frames: ImageFrames) : CanvasImageLoad
}

private fun canvasNoteColor(key: String?): Color = when (key) {
    "rose" -> Color(0xFFFFC6D3)
    "sky" -> Color(0xFFBFE1FF)
    "mint" -> Color(0xFFC4EED0)
    "lilac" -> Color(0xFFE0D0FF)
    "peach" -> Color(0xFFFFD4B8)
    else -> Color(0xFFFFE9A8)
}

/**
 * The world-space size of an item after applying an in-progress resize gesture.
 * Text notes resize freely; image/GIF items keep their aspect ratio.
 */
private fun canvasDisplaySize(item: CanvasItem, rawResize: Offset): Pair<Float, Float> {
    if (item.kind == CANVAS_KIND_TEXT) {
        val width = (item.width + rawResize.x)
            .coerceIn(CANVAS_MIN_ITEM_SIZE, CANVAS_MAX_ITEM_SIZE)
        val height = (item.height + rawResize.y)
            .coerceIn(CANVAS_MIN_ITEM_SIZE, CANVAS_MAX_ITEM_SIZE)
        return width to height
    }
    val aspect = if (item.height > 0f) item.width / item.height else 1f
    val widthCandidate = if (abs(rawResize.x) * aspect >= abs(rawResize.y)) {
        item.width + rawResize.x
    } else {
        (item.height + rawResize.y) * aspect
    }
    val width = widthCandidate.coerceIn(CANVAS_MIN_ITEM_SIZE, CANVAS_MAX_ITEM_SIZE)
    val height = (width / aspect).coerceIn(CANVAS_MIN_ITEM_SIZE, CANVAS_MAX_ITEM_SIZE)
    return width to height
}

private fun prepareCanvasImage(bytes: ByteArray): PreparedCanvasImage? {
    if (bytes.isEmpty()) return null
    if (isGifBytes(bytes)) {
        if (bytes.size > MAX_CANVAS_GIF_BYTES) return null
        val dimensions = readGifDimensions(bytes) ?: return null
        return PreparedCanvasImage(
            kind = CANVAS_KIND_GIF,
            bytes = bytes,
            width = dimensions.first,
            height = dimensions.second
        )
    }
    val jpeg = compressImageToJpeg(bytes, maxDimension = 640, quality = 62) ?: return null
    if (jpeg.size > MAX_CANVAS_IMAGE_BYTES) return null
    val bitmap = decodeImageBitmap(jpeg) ?: return null
    return PreparedCanvasImage(
        kind = CANVAS_KIND_IMAGE,
        bytes = jpeg,
        width = bitmap.width,
        height = bitmap.height
    )
}

/**
 * Collaborative infinite-ish canvas for a chat. Items are stored locally and
 * synced as encrypted canvas operations over the existing message transport.
 */
@Composable
fun CanvasPane(
    chatId: String,
    viewModel: MessengerViewModel,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val items by viewModel.getCanvasItems(chatId).collectAsState(initial = emptyList())
    val reduceMotion by viewModel.reduceMotion.collectAsState()
    val hapticEnabled by viewModel.hapticEnabled.collectAsState()
    val soundEnabled = LocalSoundEnabled.current
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current.density
    val scope = rememberCoroutineScope()

    val imageFailedText = stringResource(Res.string.image_processing_failed)
    val imageTooLargeText = stringResource(Res.string.canvas_image_too_large)
    val resizeDescription = stringResource(Res.string.canvas_resize_item)
    val deleteDescription = stringResource(Res.string.canvas_delete_item)
    val closeDescription = stringResource(Res.string.close)
    val noteColorLabel = stringResource(Res.string.canvas_note_color)

    var scale by remember(chatId) { mutableStateOf(1f) }
    var pan by remember(chatId) { mutableStateOf(Offset.Zero) }
    var viewportSize by remember { mutableStateOf(IntSize.Zero) }
    var selectedUid by remember(chatId) { mutableStateOf<String?>(null) }
    var editingItem by remember(chatId) { mutableStateOf<CanvasItem?>(null) }
    var addingNote by remember(chatId) { mutableStateOf(false) }
    var addingWidget by remember(chatId) { mutableStateOf(false) }

    val selectedItem = selectedUid?.let { uid -> items.firstOrNull { it.uid == uid } }

    fun click() {
        if (soundEnabled) appSoundEffects.playClick()
    }

    fun hapticTap() {
        if (hapticEnabled) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
    }

    fun viewportCenter(): Offset =
        Offset(viewportSize.width / 2f, viewportSize.height / 2f)

    fun screenToWorldDp(screen: Offset): Offset =
        Offset(
            (screen.x - pan.x) / (scale * density),
            (screen.y - pan.y) / (scale * density)
        )

    fun zoomAround(focus: Offset, factor: Float) {
        val oldScale = scale
        val nextScale = (oldScale * factor).coerceIn(MIN_CANVAS_SCALE, MAX_CANVAS_SCALE)
        if (nextScale == oldScale) return
        pan = focus + (pan - focus) * (nextScale / oldScale)
        scale = nextScale
    }

    fun jitterFor(index: Int): Offset {
        val slot = index % 6
        val x = (slot - 2.5f) * 18f
        val y = (((slot * 3) % 5) - 2f) * 14f
        return Offset(x, y)
    }

    val imagePicker = rememberImagePickerLauncher { bytes ->
        scope.launch {
            val isOversizedGif = isGifBytes(bytes) && bytes.size > MAX_CANVAS_GIF_BYTES
            val prepared = if (isOversizedGif) {
                null
            } else {
                withContext(ioDispatcher) { prepareCanvasImage(bytes) }
            }
            if (prepared == null) {
                onShowMessage(if (isOversizedGif) imageTooLargeText else imageFailedText)
            } else {
                val center = screenToWorldDp(viewportCenter())
                val (width, height) = fitCanvasMediaSize(prepared.width, prepared.height)
                val jitter = jitterFor(items.size)
                viewModel.addCanvasImage(
                    contactId = chatId,
                    kind = prepared.kind,
                    imageBase64 = base64Encode(prepared.bytes),
                    x = center.x - width / 2f + jitter.x,
                    y = center.y - height / 2f + jitter.y,
                    width = width,
                    height = height
                )
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .clipToBounds()
            .background(MaterialTheme.colorScheme.surfaceContainerLowest)
            .onSizeChanged { viewportSize = it }
            .pointerInput(chatId) {
                detectTransformGestures { centroid, panChange, zoomChange, _ ->
                    val oldScale = scale
                    val nextScale = (oldScale * zoomChange)
                        .coerceIn(MIN_CANVAS_SCALE, MAX_CANVAS_SCALE)
                    if (nextScale != oldScale) {
                        pan = centroid + (pan - centroid) * (nextScale / oldScale)
                        scale = nextScale
                    }
                    pan += panChange
                }
            }
            .canvasWheelZoom { position, scrollDelta ->
                if (scrollDelta.y != 0f) {
                    zoomAround(position, if (scrollDelta.y < 0f) 1.12f else 1f / 1.12f)
                }
            }
    ) {
        val dotColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
        Canvas(modifier = Modifier.fillMaxSize()) {
            val spacing = 32.dp.toPx() * scale
            if (spacing >= 8f) {
                val radius = 1.4.dp.toPx().coerceAtMost(2.2f)
                val startY = ((pan.y % spacing) + spacing) % spacing
                val startX = ((pan.x % spacing) + spacing) % spacing
                var y = startY
                while (y < size.height) {
                    var x = startX
                    while (x < size.width) {
                        drawCircle(dotColor, radius, Offset(x, y))
                        x += spacing
                    }
                    y += spacing
                }
            }
        }

        items.forEach { item ->
            key(item.uid) {
                CanvasItemView(
                    item = item,
                    pan = pan,
                    scale = scale,
                    density = density,
                    selected = item.uid == selectedUid,
                    reduceMotion = reduceMotion,
                    resizeDescription = resizeDescription,
                    deleteDescription = deleteDescription,
                    onSelect = { selectedUid = item.uid },
                    onDoubleTap = {
                        if (item.kind == CANVAS_KIND_TEXT) {
                            editingItem = item
                        }
                    },
                    onMove = { newX, newY ->
                        viewModel.updateCanvasItem(chatId, item.copy(x = newX, y = newY))
                    },
                    onResize = { newWidth, newHeight ->
                        viewModel.updateCanvasItem(
                            chatId,
                            item.copy(width = newWidth, height = newHeight)
                        )
                    },
                    onDelete = {
                        click()
                        hapticTap()
                        selectedUid = null
                        viewModel.deleteCanvasItem(chatId, item.uid)
                    }
                )
            }
        }

        if (items.isEmpty()) {
            Column(
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(32.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(
                    Icons.Default.Brush,
                    contentDescription = null,
                    modifier = Modifier.size(56.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
                )
                Spacer(Modifier.height(12.dp))
                Text(
                    text = stringResource(Res.string.canvas_empty_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = stringResource(Res.string.canvas_empty_hint),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Surface(
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(12.dp),
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            tonalElevation = 2.dp,
            shadowElevation = 3.dp
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                VestaIconButton(
                    onClick = { zoomAround(viewportCenter(), 1.25f) },
                    contentDescription = stringResource(Res.string.canvas_zoom_in)
                ) {
                    Icon(Icons.Default.ZoomIn, contentDescription = null)
                }
                VestaIconButton(
                    onClick = { zoomAround(viewportCenter(), 0.8f) },
                    contentDescription = stringResource(Res.string.canvas_zoom_out)
                ) {
                    Icon(Icons.Default.ZoomOut, contentDescription = null)
                }
                VestaIconButton(
                    onClick = {
                        scale = 1f
                        pan = Offset.Zero
                    },
                    contentDescription = stringResource(Res.string.canvas_reset_view)
                ) {
                    Icon(Icons.Default.CenterFocusStrong, contentDescription = null)
                }
            }
        }

        val currentSelected = selectedItem
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(16.dp)
        ) {
            if (currentSelected == null) {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    tonalElevation = 3.dp,
                    shadowElevation = 6.dp
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CanvasToolbarButton(
                            icon = Icons.Default.Add,
                            label = stringResource(Res.string.canvas_add_note),
                            onClick = {
                                click()
                                addingNote = true
                            }
                        )
                        CanvasToolbarButton(
                            icon = Icons.Default.Image,
                            label = stringResource(Res.string.canvas_add_media),
                            onClick = {
                                click()
                                imagePicker()
                            }
                        )
                        androidx.compose.material3.TextButton(
                            onClick = {
                                click()
                                addingWidget = true
                            }
                        ) {
                            Text("Widget")
                        }
                    }
                }
            } else {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    tonalElevation = 3.dp,
                    shadowElevation = 6.dp
                ) {
                    Row(
                        modifier = Modifier
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                            .semantics { contentDescription = noteColorLabel },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (currentSelected.kind == CANVAS_KIND_TEXT) {
                            canvasNoteColorKeys.forEachIndexed { index, colorKey ->
                                val isSelectedColor =
                                    currentSelected.color == colorKey ||
                                        (currentSelected.color == null && index == 0)
                                val colorDescription =
                                    stringResource(Res.string.canvas_color_option, index + 1)
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .clickable {
                                            click()
                                            viewModel.updateCanvasItem(
                                                chatId,
                                                currentSelected.copy(color = colorKey)
                                            )
                                        }
                                        .semantics {
                                            contentDescription = colorDescription
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(22.dp)
                                            .clip(CircleShape)
                                            .background(canvasNoteColor(colorKey))
                                            .border(
                                                width = if (isSelectedColor) 2.dp else 1.dp,
                                                color = if (isSelectedColor) {
                                                    MaterialTheme.colorScheme.primary
                                                } else {
                                                    MaterialTheme.colorScheme.outline
                                                },
                                                shape = CircleShape
                                            )
                                    )
                                }
                            }
                            Spacer(Modifier.width(4.dp))
                            VestaIconButton(
                                onClick = { editingItem = currentSelected },
                                contentDescription = stringResource(Res.string.canvas_edit_note_title)
                            ) {
                                Icon(Icons.Default.Edit, contentDescription = null)
                            }
                        }
                        VestaIconButton(
                            onClick = {
                                click()
                                hapticTap()
                                selectedUid = null
                                viewModel.deleteCanvasItem(chatId, currentSelected.uid)
                            },
                            contentDescription = deleteDescription
                        ) {
                            Icon(Icons.Default.Delete, contentDescription = null)
                        }
                        VestaIconButton(
                            onClick = { selectedUid = null },
                            contentDescription = closeDescription
                        ) {
                            Icon(Icons.Default.Close, contentDescription = null)
                        }
                    }
                }
            }
        }
    }

    if (addingNote) {
        CanvasNoteDialog(
            title = stringResource(Res.string.canvas_new_note_title),
            initialText = "",
            confirmLabel = stringResource(Res.string.add),
            onDismiss = { addingNote = false },
            onConfirm = { text ->
                addingNote = false
                val center = screenToWorldDp(viewportCenter())
                val jitter = jitterFor(items.size)
                val colorKey = canvasNoteColorKeys[items.size % canvasNoteColorKeys.size]
                click()
                viewModel.addCanvasNote(
                    contactId = chatId,
                    text = text,
                    x = center.x - CANVAS_DEFAULT_NOTE_WIDTH / 2f + jitter.x,
                    y = center.y - CANVAS_DEFAULT_NOTE_HEIGHT / 2f + jitter.y,
                    color = colorKey
                )
            }
        )
    }

    if (addingWidget) {
        addingWidget = false
        click()
        hapticTap()
    }

    val editTarget = editingItem
    if (editTarget != null) {
        CanvasNoteDialog(
            title = stringResource(Res.string.canvas_edit_note_title),
            initialText = editTarget.text.orEmpty(),
            confirmLabel = stringResource(Res.string.save),
            onDismiss = { editingItem = null },
            onConfirm = { text ->
                val latest = items.firstOrNull { it.uid == editTarget.uid } ?: editTarget
                editingItem = null
                viewModel.updateCanvasItem(chatId, latest.copy(text = text))
            }
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun CanvasItemView(
    item: CanvasItem,
    pan: Offset,
    scale: Float,
    density: Float,
    selected: Boolean,
    reduceMotion: Boolean,
    resizeDescription: String,
    deleteDescription: String,
    onSelect: () -> Unit,
    onDoubleTap: () -> Unit,
    onMove: (Float, Float) -> Unit,
    onResize: (Float, Float) -> Unit,
    onDelete: () -> Unit
) {
    val dragState = remember(item.uid) { mutableStateOf(Offset.Zero) }
    val resizeState = remember(item.uid) { mutableStateOf(Offset.Zero) }

    val currentItem by rememberUpdatedState(item)
    val currentScale by rememberUpdatedState(scale)
    val currentDensity by rememberUpdatedState(density)
    val currentOnSelect by rememberUpdatedState(onSelect)
    val currentOnDoubleTap by rememberUpdatedState(onDoubleTap)
    val currentOnMove by rememberUpdatedState(onMove)
    val currentOnResize by rememberUpdatedState(onResize)
    val currentOnDelete by rememberUpdatedState(onDelete)

    LaunchedEffect(item.x, item.y) { dragState.value = Offset.Zero }
    LaunchedEffect(item.width, item.height) { resizeState.value = Offset.Zero }

    val dragDelta = dragState.value
    val (displayWidth, displayHeight) = canvasDisplaySize(item, resizeState.value)
    val screenLeftPx = pan.x + (item.x + dragDelta.x) * density * scale
    val screenTopPx = pan.y + (item.y + dragDelta.y) * density * scale

    Box(
        modifier = Modifier
            .offset { IntOffset(screenLeftPx.roundToInt(), screenTopPx.roundToInt()) }
            .size((displayWidth * scale).dp, (displayHeight * scale).dp)
            .pointerInput(item.uid) {
                detectDragGestures(
                    onDragStart = { currentOnSelect() },
                    onDragEnd = {
                        val delta = dragState.value
                        if (delta != Offset.Zero) {
                            currentOnMove(
                                currentItem.x + delta.x,
                                currentItem.y + delta.y
                            )
                        }
                    },
                    onDragCancel = { dragState.value = Offset.Zero },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        dragState.value += dragAmount / (currentDensity * currentScale)
                    }
                )
            }
            .combinedClickable(
                onClick = { currentOnSelect() },
                onDoubleClick = {
                    currentOnSelect()
                    currentOnDoubleTap()
                }
            )
    ) {
        Box(
            modifier = Modifier.wrapContentSize(Alignment.TopStart, unbounded = true)
        ) {
        Box(
            modifier = Modifier
                .requiredSize(displayWidth.dp, displayHeight.dp)
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                    transformOrigin = TransformOrigin(0f, 0f)
                }
        ) {
            when (item.kind) {
                CANVAS_KIND_TEXT -> {
                    Surface(
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(RoundedCornerShape(6.dp)),
                        shape = RoundedCornerShape(6.dp),
                        color = canvasNoteColor(item.color),
                        shadowElevation = if (selected) 6.dp else 2.dp,
                        tonalElevation = 0.dp
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 12.dp, vertical = 10.dp)
                        ) {
                            Text(
                                text = item.text.orEmpty(),
                                color = CANVAS_NOTE_TEXT_COLOR,
                                style = MaterialTheme.typography.bodyLarge,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }
                }

                else -> {
                    Surface(
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(RoundedCornerShape(8.dp)),
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLowest,
                        shadowElevation = if (selected) 6.dp else 2.dp,
                        tonalElevation = 0.dp
                    ) {
                        CanvasImageContent(
                            bytesBase64 = item.image.orEmpty(),
                            itemKey = item.uid,
                            reduceMotion = reduceMotion,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }
            }
        }
        }

        if (selected) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .border(
                        width = 2.dp,
                        color = MaterialTheme.colorScheme.primary,
                        shape = RoundedCornerShape(8.dp)
                    )
            )
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(4.dp)
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.error)
                    .clickable { currentOnDelete() }
                    .semantics { contentDescription = deleteDescription },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Default.Close,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onError,
                    modifier = Modifier.size(16.dp)
                )
            }
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(4.dp)
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary)
                    .pointerInput(item.uid) {
                        detectDragGestures(
                            onDragStart = { currentOnSelect() },
                            onDragEnd = {
                                val (newWidth, newHeight) = canvasDisplaySize(
                                    currentItem,
                                    resizeState.value
                                )
                                currentOnResize(newWidth, newHeight)
                            },
                            onDragCancel = { resizeState.value = Offset.Zero },
                            onDrag = { change, dragAmount ->
                                change.consume()
                                resizeState.value +=
                                    dragAmount / (currentDensity * currentScale)
                            }
                        )
                    }
                    .semantics { contentDescription = resizeDescription },
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(MaterialTheme.colorScheme.onPrimary)
                )
            }
        }
    }
}

@Composable
private fun CanvasImageContent(
    bytesBase64: String,
    itemKey: String,
    reduceMotion: Boolean,
    modifier: Modifier = Modifier
) {
    val loadState by produceState<CanvasImageLoad>(
        initialValue = CanvasImageLoad.Loading,
        key1 = itemKey
    ) {
        value = withContext(ioDispatcher) {
            val decoded = runCatching {
                decodeImageFrames(base64Decode(bytesBase64))
            }.getOrNull()
            if (decoded == null || decoded.frames.isEmpty()) {
                CanvasImageLoad.Failed
            } else {
                CanvasImageLoad.Ready(decoded)
            }
        }
    }

    when (val state = loadState) {
        CanvasImageLoad.Loading -> {
            Box(modifier = modifier.background(MaterialTheme.colorScheme.surfaceVariant))
        }

        CanvasImageLoad.Failed -> {
            Box(
                modifier = modifier.background(MaterialTheme.colorScheme.surfaceVariant),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Default.Image,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                )
            }
        }

        is CanvasImageLoad.Ready -> {
            val frames = state.frames
            var frameIndex by remember(state) { mutableStateOf(0) }
            LaunchedEffect(state, reduceMotion) {
                if (frames.frames.size <= 1 || reduceMotion) {
                    frameIndex = 0
                    return@LaunchedEffect
                }
                while (true) {
                    val delayMs = frames.durationsMs
                        .getOrElse(frameIndex) { 100L }
                        .coerceIn(20L, 5000L)
                    delay(delayMs)
                    frameIndex = (frameIndex + 1) % frames.frames.size
                }
            }
            Image(
                bitmap = frames.frames[frameIndex.coerceIn(0, frames.frames.lastIndex)],
                contentDescription = stringResource(Res.string.canvas_image_description),
                modifier = modifier,
                contentScale = ContentScale.Fit
            )
        }
    }
}

@Composable
private fun CanvasToolbarButton(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit
) {
    TextButton(
        onClick = onClick,
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
    ) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(6.dp))
        Text(label, style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
private fun CanvasNoteDialog(
    title: String,
    initialText: String,
    confirmLabel: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var text by remember(initialText) { mutableStateOf(initialText) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            BoxWithConstraints {
                VestaTextField(
                    value = text,
                    onValueChange = { if (it.length <= MAX_CANVAS_TEXT_LENGTH) text = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(140.dp),
                    placeholder = {
                        Text(
                            stringResource(Res.string.canvas_note_placeholder),
                            style = MaterialTheme.typography.bodyMedium
                        )
                    },
                    singleLine = false
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onConfirm(text.trim()) },
                enabled = text.isNotBlank()
            ) {
                Text(confirmLabel)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(Res.string.cancel))
            }
        }
    )
}
