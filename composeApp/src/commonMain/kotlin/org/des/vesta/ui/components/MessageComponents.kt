package org.des.vesta.ui.components

import androidx.compose.foundation.shape.RoundedCornerShape

import org.des.vesta.ui.theme.LocalDarkTheme
import org.des.vesta.ui.theme.usesCupertinoUi

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Reply
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Done
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Smartphone
import androidx.compose.material.icons.filled.StickyNote2
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.WavingHand
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.contentColorFor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp
import org.des.vesta.data.Message
import org.des.vesta.data.decodeMessageMetadata
import org.des.vesta.data.stableId
import org.des.vesta.platform.decodeImageBitmap
import org.des.vesta.platform.formatDecimal
import org.des.vesta.resources.Res
import org.des.vesta.resources.avatar_description
import org.des.vesta.resources.cancel
import org.des.vesta.resources.citation_accessibility
import org.des.vesta.resources.copied_to_clipboard
import org.des.vesta.resources.message_accessibility
import org.des.vesta.resources.open_external_link
import org.des.vesta.resources.open_link
import org.des.vesta.resources.open_link_warning
import org.des.vesta.resources.photo
import org.des.vesta.resources.reply
import org.des.vesta.resources.sent
import org.des.vesta.resources.shared_photo
import org.des.vesta.resources.sticker_battery
import org.des.vesta.resources.sticker_date
import org.des.vesta.resources.sticker_description
import org.des.vesta.resources.sticker_device
import org.des.vesta.resources.sticker_hello
import org.des.vesta.resources.sticker_location
import org.des.vesta.resources.sticker_preview
import org.des.vesta.resources.sticker_status
import org.des.vesta.resources.sticker_time
import org.des.vesta.resources.thread_replies
import org.des.vesta.resources.thread_reply_one
import org.des.vesta.resources.unknown_sender
import org.des.vesta.resources.you
import org.des.vesta.util.base64Decode
import org.des.vesta.util.formatTime
import org.des.vesta.util.currentTimeMillis
import org.jetbrains.compose.resources.stringResource
import kotlin.math.sqrt
import kotlin.random.Random

private val EntranceSpring = androidx.compose.animation.core.spring<Float>(
    dampingRatio = androidx.compose.animation.core.Spring.DampingRatioLowBouncy,
    stiffness = androidx.compose.animation.core.Spring.StiffnessLow
)

/**
 * Sizing for a single message row.
 *
 * Derived from the width of the conversation pane, not the raw window, so the
 * text grows on desktop/tablet while staying compact on a phone. The values are
 * deliberately generous at the top end: a 300dp bubble on a 780dp pane reads as
 * cramped, so wide panes get wider bubbles and a larger body size.
 */
@Immutable
data class MessageBubbleMetrics(
    val maxWidth: Dp,
    val bubblePadding: Dp,
    val cornerRadius: Dp,
    val itemSpacing: Dp,
    val listHorizontalPadding: Dp,
    val senderTextSize: TextUnit,
    val bodyTextSize: TextUnit,
    val timestampTextSize: TextUnit,
    val metaIconSize: Dp
)

/**
 * Creates a [Path] for an iMessage-style message bubble with a tail.
 * The tail points toward the sender's side:
 * - Outgoing (isMe=true): tail at bottom-right, pointing left
 * - Incoming (isMe=false): tail at bottom-left, pointing right
 */
fun messageBubbleGeometryPath(
    width: Dp,
    height: Dp,
    cornerRadius: Dp,
    tailLength: Dp = 12.dp,
    tailHeight: Dp = 8.dp,
    isMe: Boolean
): Shape = GenericShape { size, _ ->
    val widthPx = size.width
    val heightPx = size.height
    val radiusPx = cornerRadius.value
    val tailLengthPx = tailLength.value
    val tailHeightPx = tailHeight.value
    val radius = CornerRadius(radiusPx, radiusPx)

    if (isMe) {
        addRoundRect(
            RoundRect(
                rect = Rect(tailLengthPx, 0f, widthPx, heightPx),
                cornerRadius = radius
            )
        )
        moveTo(widthPx - tailLengthPx, heightPx - tailHeightPx)
        lineTo(widthPx - tailLengthPx / 2f, heightPx)
        lineTo(widthPx, heightPx - tailHeightPx)
        close()
    } else {
        addRoundRect(
            RoundRect(
                rect = Rect(0f, 0f, widthPx - tailLengthPx, heightPx),
                cornerRadius = radius
            )
        )
        moveTo(tailLengthPx / 2f, heightPx - tailHeightPx)
        lineTo(0f, heightPx)
        lineTo(tailLengthPx, heightPx - tailHeightPx)
        close()
    }
}

fun messageBubbleMetricsFor(paneWidth: Dp): MessageBubbleMetrics = when {
    paneWidth < 420.dp -> MessageBubbleMetrics(
        maxWidth = 300.dp,
        bubblePadding = 12.dp,
        cornerRadius = 16.dp,
        itemSpacing = 4.dp,
        listHorizontalPadding = 8.dp,
        senderTextSize = 12.sp,
        bodyTextSize = 16.sp,
        timestampTextSize = 10.sp,
        metaIconSize = 12.dp
    )

    paneWidth < 700.dp -> MessageBubbleMetrics(
        maxWidth = 420.dp,
        bubblePadding = 14.dp,
        cornerRadius = 18.dp,
        itemSpacing = 6.dp,
        listHorizontalPadding = 12.dp,
        senderTextSize = 13.sp,
        bodyTextSize = 18.sp,
        timestampTextSize = 11.sp,
        metaIconSize = 13.dp
    )

    paneWidth < 1000.dp -> MessageBubbleMetrics(
        maxWidth = 560.dp,
        bubblePadding = 16.dp,
        cornerRadius = 20.dp,
        itemSpacing = 8.dp,
        listHorizontalPadding = 20.dp,
        senderTextSize = 14.sp,
        bodyTextSize = 20.sp,
        timestampTextSize = 12.sp,
        metaIconSize = 14.dp
    )

    else -> MessageBubbleMetrics(
        maxWidth = 680.dp,
        bubblePadding = 20.dp,
        cornerRadius = 22.dp,
        itemSpacing = 10.dp,
        listHorizontalPadding = 28.dp,
        senderTextSize = 15.sp,
        bodyTextSize = 22.sp,
        timestampTextSize = 13.sp,
        metaIconSize = 16.dp
    )
}

@Composable
fun IdenticonAvatar(
    id: String,
    name: String?,
    size: Dp = 48.dp,
    avatarBase64: String? = null
) {
    val bitmap = remember(avatarBase64) {
        avatarBase64?.let {
            runCatching { decodeImageBitmap(base64Decode(it)) }.getOrNull()
        }
    }

    val avatarDescription = stringResource(Res.string.avatar_description, name ?: id)

    Surface(
        modifier = Modifier
            .size(size)
            .avatarBorder(color = MaterialTheme.colorScheme.outline)
            .semantics { contentDescription = avatarDescription },
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceVariant
    ) {
        if (bitmap != null) {
            Image(
                bitmap = bitmap,
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )
        } else {
            val color = remember(id) {
                val hash = id.hashCode()
                Color(
                    red = ((hash shr 16) and 0xFF) / 255f * 0.4f + 0.3f,
                    green = ((hash shr 8) and 0xFF) / 255f * 0.4f + 0.3f,
                    blue = (hash and 0xFF) / 255f * 0.4f + 0.3f,
                    alpha = 1f
                )
            }
            Box(
                modifier = Modifier.fillMaxSize().background(color),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = (name ?: id).take(1).uppercase(),
                    color = MaterialTheme.colorScheme.onSurface,
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontSize = (size.value * 0.4f).sp
                    )
                )
            }
        }
    }
}

/**
 * Subtle hand-drawn diagonal lines behind the conversation: each line is a
 * slightly wobbly polyline with jittered points. All lines are baked into one
 * cached Path and drawn with a single stroke call so scrolling stays cheap.
 * April Fools uses a blank, iMessage-like background instead.
 */
@Composable
fun ChatBackground() {
    if (usesCupertinoUi()) return
    val lineColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.05f)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .drawWithCache {
                val spacingPx = 26.dp.toPx()
                val stepPx = 10.dp.toPx()
                val jitterPx = 1.dp.toPx()
                val strokeWidthPx = 1.dp.toPx()
                val random = Random(1337)
                val lines = Path()

                val dx = size.height
                val dy = size.height
                val length = sqrt(dx * dx + dy * dy)
                val dirX = dx / length
                val dirY = dy / length
                val perpX = -dirY
                val perpY = dirX
                val steps = (length / stepPx).toInt().coerceAtLeast(1)

                var x = -size.height
                while (x < size.width) {
                    var jitter = (random.nextFloat() * 2f - 1f) * jitterPx
                    lines.moveTo(x + perpX * jitter, perpY * jitter)
                    for (i in 1..steps) {
                        val pos = length * i / steps
                        jitter = (random.nextFloat() * 2f - 1f) * jitterPx
                        lines.lineTo(
                            x + dirX * pos + perpX * jitter,
                            dirY * pos + perpY * jitter
                        )
                    }
                    x += spacingPx
                }

                onDrawBehind {
                    drawPath(
                        path = lines,
                        color = lineColor,
                        style = Stroke(
                            width = strokeWidthPx,
                            cap = StrokeCap.Round,
                            join = StrokeJoin.Round
                        )
                    )
                }
            }
    )
}

/**
 * Hand-drawn replacement for Modifier.border: traces the rounded outline as a
 * wobbly polyline with varying pen width so bubble outlines look pen-drawn.
 */
private fun Modifier.handDrawnOutline(
    width: Dp,
    color: Color,
    topStart: Dp,
    topEnd: Dp,
    bottomStart: Dp,
    bottomEnd: Dp
): Modifier = drawWithCache {
    val strokePx = width.toPx()
    val jitterPx = 0.8.dp.toPx()
    val inset = strokePx / 2f + jitterPx
    val outline = Path().apply {
        addRoundRect(
            RoundRect(
                left = inset,
                top = inset,
                right = size.width - inset,
                bottom = size.height - inset,
                topLeftCornerRadius = CornerRadius(topStart.toPx()),
                topRightCornerRadius = CornerRadius(topEnd.toPx()),
                bottomRightCornerRadius = CornerRadius(bottomEnd.toPx()),
                bottomLeftCornerRadius = CornerRadius(bottomStart.toPx())
            )
        )
    }
    val measure = PathMeasure().apply { setPath(outline, false) }
    val length = measure.length
    val wobbly = Path()
    if (length > 0f) {
        val random = Random(4242)
        val steps = (length / 8.dp.toPx()).toInt().coerceAtLeast(8)
        for (i in 0 until steps) {
            val point = measure.getPosition(length * i / steps)
            val jitteredX = point.x + (random.nextFloat() * 2f - 1f) * jitterPx
            val jitteredY = point.y + (random.nextFloat() * 2f - 1f) * jitterPx
            if (i == 0) {
                wobbly.moveTo(jitteredX, jitteredY)
            } else {
                wobbly.lineTo(jitteredX, jitteredY)
            }
        }
        wobbly.close()
    }
    onDrawBehind {
        if (!wobbly.isEmpty) {
            drawPath(
                path = wobbly,
                color = color,
                style = Stroke(
                    width = strokePx,
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round
                )
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun MessageBubble(
    msg: Message,
    isMe: Boolean,
    myId: String,
    reduceMotion: Boolean,
    showLinkWarning: Boolean,
    metrics: MessageBubbleMetrics,
    threadReplyCount: Int = 0,
    highlighted: Boolean = false,
    showClusterTimestamp: Boolean = false,
    onImageClick: (String) -> Unit,
    onShowMessage: (String) -> Unit,
    onReply: (Message) -> Unit = {},
    onViewThread: (String) -> Unit = {},
    onJumpToReply: (String) -> Unit = {}
) {
    // Detect April Fools/Cupertino mode via composition local
    val isCupertino = usesCupertinoUi()
    val isDark = LocalDarkTheme.current
    val bubbleColor = if (isCupertino) {
        if (isMe) {
            // iMessage blue for outgoing
            Color(0xFF007AFF)
        } else {
            // Canonical iMessage incoming gray, adaptive to light/dark mode
            if (isDark) {
                Color(0xFF262629) // iMessage dark gray
            } else {
                Color(0xFFE9E9EB) // iMessage light gray
            }
        }
    } else {
        // Original Material coloring
        if (isMe) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceVariant
        }
    }
    val textColor = if (isCupertino) {
        if (isMe) {
            Color(0xFFFFFFFF) // white text on blue
        } else {
            // Canonical iMessage incoming text: black on light gray, white on dark gray
            if (isDark) {
                Color(0xFFFFFFFF)
            } else {
                Color(0xFF000000)
            }
        }
    } else {
        if (isMe) {
            MaterialTheme.colorScheme.onPrimaryContainer
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        }
    }
    val borderStrokeColor = if (isCupertino) {
        if (isMe) {
            Color(0xFF007AFF) // blue border for outgoing
        } else {
            MaterialTheme.colorScheme.outline // gray border for incoming
        }
    } else {
        if (isMe) {
            MaterialTheme.colorScheme.primary
        } else {
            MaterialTheme.colorScheme.outline
        }
    }

    val clipboard = LocalClipboardManager.current
    val uriHandler = LocalUriHandler.current
    var pendingUrl by remember { mutableStateOf<String?>(null) }

    val animScale = remember { androidx.compose.animation.core.Animatable(if (reduceMotion) 1f else 0.7f) }
    LaunchedEffect(reduceMotion) {
        if (reduceMotion) {
            animScale.snapTo(1f)
        } else {
            animScale.animateTo(1f, EntranceSpring)
        }
    }

    val meta = remember(msg.metadata) { decodeMessageMetadata(msg.metadata) }
    val replyToUid = meta?.replyTo?.takeIf { it.isNotBlank() }
    val unknownSenderText = stringResource(Res.string.unknown_sender)
    val quotedSender = if (
        meta?.replySenderId != null &&
        myId.isNotBlank() &&
        meta.replySenderId == myId
    ) {
        stringResource(Res.string.you)
    } else {
        meta?.replySender?.takeIf { it.isNotBlank() } ?: unknownSenderText
    }
    val quotedPreview = when (meta?.replyType) {
        "image" -> stringResource(Res.string.photo)
        "sticker" -> stringResource(Res.string.sticker_preview)
        else -> meta?.replyPreview.orEmpty()
    }
    val citationDescription = if (replyToUid != null) {
        stringResource(Res.string.citation_accessibility, quotedSender, quotedPreview)
    } else {
        ""
    }
    val threadLabel = if (threadReplyCount == 1) {
        stringResource(Res.string.thread_reply_one)
    } else {
        stringResource(Res.string.thread_replies, threadReplyCount)
    }

    val formattedTime = formatTime(msg.timestamp.toLongOrNull() ?: currentTimeMillis())
    val speaker = if (isMe) stringResource(Res.string.you) else msg.senderName
    val body = if (msg.msgType == "image") stringResource(Res.string.photo) else msg.content
    val accessibilityDescription =
        stringResource(Res.string.message_accessibility, speaker, formattedTime, body)
    val copiedMessage = stringResource(Res.string.copied_to_clipboard)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = metrics.itemSpacing)
    ) {
        if (isCupertino && showClusterTimestamp) {
            Text(
                text = formattedTime,
                color = Color(0xFF8E8E93),
                fontSize = 11.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 6.dp)
            )
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .graphicsLayer {
                    scaleX = animScale.value
                    scaleY = animScale.value
                    alpha = ((animScale.value - 0.7f) / 0.3f).coerceIn(0f, 1f)
                    transformOrigin = TransformOrigin(if (isMe) 1f else 0f, 1f)
                },
            horizontalArrangement = if (isMe) Arrangement.End else Arrangement.Start,
            verticalAlignment = Alignment.Bottom
        ) {
            if (isMe) {
                ReplySideButton(onClick = { onReply(msg) })
            }

            Box(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .widthIn(max = metrics.maxWidth)
                    .semantics { contentDescription = accessibilityDescription }
                    .then(
                        if (msg.msgType == "sticker") {
                            Modifier
                        } else {
                            Modifier
                                .clip(
                                    RoundedCornerShape(
                                        topStart = 18.dp,
                                        topEnd = 18.dp,
                                        bottomStart = if (isMe) 18.dp else 4.dp,
                                        bottomEnd = if (isMe) 4.dp else 18.dp
                                    )
                                )
                                .background(bubbleColor)
                                .then(
                                    // iMessage bubbles have no outline; keep only the highlight ring
                                    if (isCupertino && !highlighted) {
                                        Modifier
                                    } else {
                                        Modifier.handDrawnOutline(
                                            width = if (highlighted) 3.dp else 1.5.dp,
                                            color = if (highlighted) {
                                                MaterialTheme.colorScheme.primary
                                            } else {
                                                borderStrokeColor
                                            },
                                            topStart = 18.dp,
                                            topEnd = 18.dp,
                                            bottomStart = if (isMe) 18.dp else 4.dp,
                                            bottomEnd = if (isMe) 4.dp else 18.dp
                                        )
                                    }
                                )
                        }
                    )
                    .combinedClickable(
                        onClick = {
                            if (msg.msgType == "image") onImageClick(msg.content)
                        },
                        onLongClick = {
                            if (msg.msgType == "text") {
                                clipboard.setText(AnnotatedString(msg.content))
                                onShowMessage(copiedMessage)
                            }
                        }
                    )
                    .padding(if (msg.msgType == "sticker") 0.dp else metrics.bubblePadding)
            ) {
                Column {
                    if (replyToUid != null) {
                        CitationBlock(
                            sender = quotedSender,
                            preview = quotedPreview,
                            textColor = textColor,
                            description = citationDescription,
                            onClick = { onJumpToReply(replyToUid) }
                        )
                        Spacer(Modifier.height(6.dp))
                    }
                    if (!isMe && !isCupertino && msg.msgType != "sticker") {
                        Text(
                            text = msg.senderName,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = metrics.senderTextSize
                            ),
                            color = textColor.copy(alpha = 0.7f)
                        )
                    }
                    when (msg.msgType) {
                        "image" -> {
                            val bitmap = remember(msg.content) {
                                runCatching { decodeImageBitmap(base64Decode(msg.content)) }.getOrNull()
                            }
                            if (bitmap != null) {
                                Image(
                                    bitmap = bitmap,
                                    contentDescription = stringResource(Res.string.shared_photo),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(max = 400.dp)
                                        .clip(RoundedCornerShape(8.dp)),
                                    contentScale = ContentScale.FillWidth
                                )
                            }
                        }

                        "sticker" -> StickerView(msg.content)

                        else -> MarkdownText(
                            text = msg.content,
                            linkColor = MaterialTheme.colorScheme.primary,
                            style = MaterialTheme.typography.bodyLarge.copy(
                                color = textColor,
                                fontSize = metrics.bodyTextSize,
                                lineHeight = metrics.bodyTextSize * 1.4f
                            ),
                            onLinkClick = { fullUrl ->
                                if (showLinkWarning) {
                                    pendingUrl = fullUrl
                                } else {
                                    runCatching { uriHandler.openUri(fullUrl) }
                                }
                            }
                        )
                    }
                    if (threadReplyCount > 0 && !isCupertino) {
                        Spacer(Modifier.height(6.dp))
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.45f))
                                .clickable { onViewThread(msg.stableId()) }
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Default.Forum,
                                contentDescription = null,
                                modifier = Modifier.size(14.dp),
                                tint = textColor
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = threadLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = textColor
                            )
                        }
                    }
                    if (msg.msgType != "sticker" && !isCupertino) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.align(Alignment.End)
                        ) {
                            Text(
                                text = formattedTime,
                                color = textColor.copy(alpha = 0.6f),
                                style = MaterialTheme.typography.labelSmall,
                                fontSize = metrics.timestampTextSize
                            )
                            if (isMe) {
                                Spacer(Modifier.width(4.dp))
                                Icon(
                                    Icons.Default.Done,
                                    contentDescription = stringResource(Res.string.sent),
                                    modifier = Modifier.size(metrics.metaIconSize),
                                    tint = textColor.copy(alpha = 0.6f)
                                )
                            }
                        }
                    }
                }
            }

            if (!isMe) {
                ReplySideButton(onClick = { onReply(msg) })
            }
        }
    }

    if (pendingUrl != null) {
        AlertDialog(
            onDismissRequest = { pendingUrl = null },
            title = {
                Text(
                    stringResource(Res.string.open_external_link),
                    style = MaterialTheme.typography.titleLarge
                )
            },
            text = {
                Column {
                    Text(
                        stringResource(Res.string.open_link_warning),
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Spacer(Modifier.heightIn(min = 12.dp))
                    Text(
                        pendingUrl!!,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            },
            confirmButton = {
                VestaButton(onClick = {
                    val url = pendingUrl
                    pendingUrl = null
                    if (url != null) runCatching { uriHandler.openUri(url) }
                }) {
                    Text(
                        stringResource(Res.string.open_link),
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingUrl = null }) {
                    Text(
                        stringResource(Res.string.cancel),
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        )
    }
}

@Composable
private fun ReplySideButton(onClick: () -> Unit) {
    val replyDescription = stringResource(Res.string.reply)
    IconButton(
        onClick = onClick,
        modifier = Modifier
            .size(40.dp)
            .semantics { contentDescription = replyDescription }
    ) {
        Icon(
            Icons.AutoMirrored.Filled.Reply,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f),
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
private fun CitationBlock(
    sender: String,
    preview: String,
    textColor: Color,
    description: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
            .clip(RoundedCornerShape(8.dp))
            .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.45f))
            .semantics { contentDescription = description }
            .clickable(onClick = onClick)
            .padding(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .width(3.dp)
                .fillMaxHeight()
                .background(textColor.copy(alpha = 0.6f), RoundedCornerShape(2.dp))
        )
        Spacer(Modifier.width(8.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = sender,
                style = MaterialTheme.typography.labelMedium,
                color = textColor.copy(alpha = 0.9f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = preview,
                style = MaterialTheme.typography.bodySmall,
                color = textColor.copy(alpha = 0.75f),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun StickerView(content: String) {
    val type = content.takeWhile { it != ':' }
    val value = content.dropWhile { it != ':' }.drop(1)
    val color = when (type) {
        "TIME", "BATT", "STAT" -> MaterialTheme.colorScheme.primaryContainer
        "DATE", "DEV" -> MaterialTheme.colorScheme.secondaryContainer
        "LOC", "GREET" -> MaterialTheme.colorScheme.tertiaryContainer
        else -> MaterialTheme.colorScheme.surfaceVariant
    }
    val icon = when (type) {
        "TIME" -> Icons.Default.Schedule
        "DATE" -> Icons.Default.CalendarToday
        "LOC" -> Icons.Default.LocationOn
        "BATT" -> Icons.Default.BatteryChargingFull
        "DEV" -> Icons.Default.Smartphone
        "GREET" -> Icons.Default.WavingHand
        "STAT" -> Icons.Default.VerifiedUser
        else -> Icons.Default.StickyNote2
    }
    val typeLabel = when (type) {
        "TIME" -> stringResource(Res.string.sticker_time)
        "DATE" -> stringResource(Res.string.sticker_date)
        "LOC" -> stringResource(Res.string.sticker_location)
        "BATT" -> stringResource(Res.string.sticker_battery)
        "DEV" -> stringResource(Res.string.sticker_device)
        "GREET" -> stringResource(Res.string.sticker_hello)
        "STAT" -> stringResource(Res.string.sticker_status)
        else -> type
    }
    val stickerDescription = stringResource(Res.string.sticker_description, typeLabel, value)
    VestaCard(
        modifier = Modifier
            .padding(4.dp)
            .wrapContentWidth()
            .semantics { contentDescription = stickerDescription }
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                icon,
                contentDescription = null,
                tint = contentColorFor(color),
                modifier = Modifier.size(26.dp)
            )
            AutoScalingText(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                color = contentColorFor(color)
            )
        }
    }
}

@Composable
fun AutoScalingText(text: String, style: TextStyle, color: Color) {
    var multiplier by remember { mutableStateOf(1f) }
    Text(
        text = text,
        style = style.copy(fontSize = style.fontSize * multiplier),
        color = color,
        maxLines = 1,
        softWrap = false,
        overflow = TextOverflow.Clip,
        onTextLayout = { result ->
            if (result.hasVisualOverflow && multiplier > 0.5f) {
                multiplier *= 0.9f
            }
        },
        textAlign = TextAlign.Center
    )
}

fun formatScale(multiplier: Float): String = formatDecimal(multiplier, 2)
