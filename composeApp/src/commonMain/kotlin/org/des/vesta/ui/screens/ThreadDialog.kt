package org.des.vesta.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import org.des.vesta.data.Message
import org.des.vesta.data.stableId
import org.des.vesta.di.AppGraph
import org.des.vesta.platform.LocalSoundEnabled
import org.des.vesta.platform.appSoundEffects
import org.des.vesta.resources.Res
import org.des.vesta.resources.close
import org.des.vesta.resources.message_placeholder
import org.des.vesta.resources.photo
import org.des.vesta.resources.reply_to_label
import org.des.vesta.resources.send_message
import org.des.vesta.resources.sticker_preview
import org.des.vesta.resources.thread
import org.des.vesta.resources.thread_no_replies
import org.des.vesta.resources.unknown_sender
import org.des.vesta.resources.voice_message
import org.des.vesta.resources.you
import org.des.vesta.speech.VoiceTranscriptState
import org.des.vesta.ui.components.MessageBubble
import org.des.vesta.ui.components.MessageBubbleMetrics
import org.des.vesta.ui.components.ReplyContextBar
import org.des.vesta.ui.components.VestaIconButton
import org.des.vesta.ui.components.VestaTextField
import org.des.vesta.ui.components.markdownToPlainText
import org.jetbrains.compose.resources.stringResource

/**
 * Shows one thread: the root message plus every reply that shares its
 * `threadRoot` id. Replying inside this dialog keeps the new message attached
 * to the same root regardless of which reply was selected.
 */
@Composable
fun ThreadDialog(
    root: Message,
    replies: List<Message>,
    myId: String,
    reduceMotion: Boolean,
    showLinkWarning: Boolean,
    metrics: MessageBubbleMetrics,
    onDismiss: () -> Unit,
    onSend: (String, Message?) -> Unit,
    onImageClick: (String) -> Unit,
    onShowMessage: (String) -> Unit
) {
    var threadText by remember(root.id) { mutableStateOf("") }
    var threadReplyTarget by remember(root.id) { mutableStateOf<Message?>(null) }
    val listState = rememberLazyListState()
    val rootScrollState = rememberScrollState()
    val scope = rememberCoroutineScope()
    val soundEnabled = LocalSoundEnabled.current
    val transcriptStates by AppGraph.voiceTranscriptions.states.collectAsState()

    val photoText = stringResource(Res.string.photo)
    val voiceText = stringResource(Res.string.voice_message)
    val stickerPreviewText = stringResource(Res.string.sticker_preview)
    val youText = stringResource(Res.string.you)
    val unknownSenderText = stringResource(Res.string.unknown_sender)

    fun senderLabel(message: Message): String =
        if (message.senderId == myId) youText else message.senderName.ifBlank { unknownSenderText }

    fun previewOf(message: Message): String = when (message.msgType) {
        "text" -> markdownToPlainText(message.content).ifBlank { message.content }
        "image" -> photoText
        "voice" -> (transcriptStates[message.stableId()] as? VoiceTranscriptState.Ready)
            ?.text
            ?.takeIf { it.isNotBlank() } ?: voiceText
        else -> stickerPreviewText
    }

    fun sendThreadMessage(withClick: Boolean = true) {
        if (threadText.isBlank()) return
        if (withClick && soundEnabled) appSoundEffects.playClick()
        onSend(threadText, threadReplyTarget ?: root)
        threadText = ""
        threadReplyTarget = null
    }

    LaunchedEffect(replies.size) {
        if (replies.isNotEmpty()) {
            val lastIndex = replies.size - 1
            if (reduceMotion) {
                listState.scrollToItem(lastIndex)
            } else {
                listState.animateScrollToItem(lastIndex)
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.widthIn(max = 680.dp),
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.Default.Forum,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = stringResource(Res.string.thread),
                    style = MaterialTheme.typography.titleLarge
                )
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 190.dp)
                        .verticalScroll(rootScrollState)
                ) {
                    MessageBubble(
                        msg = root,
                        isMe = root.senderId == myId,
                        myId = myId,
                        reduceMotion = reduceMotion,
                        showLinkWarning = showLinkWarning,
                        metrics = metrics,
                        onImageClick = onImageClick,
                        onShowMessage = onShowMessage,
                        onReply = { threadReplyTarget = root }
                    )
                }

                HorizontalDivider()

                if (replies.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = stringResource(Res.string.thread_no_replies),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 320.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        items(replies, key = { it.id }) { reply ->
                            MessageBubble(
                                msg = reply,
                                isMe = reply.senderId == myId,
                                myId = myId,
                                reduceMotion = reduceMotion,
                                showLinkWarning = showLinkWarning,
                                metrics = metrics,
                                onImageClick = onImageClick,
                                onShowMessage = onShowMessage,
                                onReply = { threadReplyTarget = reply },
                                onJumpToReply = { targetUid ->
                                    if (targetUid == root.stableId()) {
                                        scope.launch {
                                            if (reduceMotion) {
                                                rootScrollState.scrollTo(0)
                                            } else {
                                                rootScrollState.animateScrollTo(0)
                                            }
                                        }
                                    } else {
                                        val targetIndex = replies.indexOfFirst {
                                            it.stableId() == targetUid
                                        }
                                        if (targetIndex >= 0) {
                                            scope.launch {
                                                if (reduceMotion) {
                                                    listState.scrollToItem(targetIndex)
                                                } else {
                                                    listState.animateScrollToItem(targetIndex)
                                                }
                                            }
                                        }
                                    }
                                }
                            )
                        }
                    }
                }

                threadReplyTarget?.let { target ->
                    ReplyContextBar(
                        title = stringResource(
                            Res.string.reply_to_label,
                            senderLabel(target)
                        ),
                        preview = previewOf(target),
                        onCancel = { threadReplyTarget = null }
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Bottom
                ) {
                    VestaTextField(
                        value = threadText,
                        onValueChange = { threadText = it },
                        modifier = Modifier
                            .weight(1f)
                            .onPreviewKeyEvent { event ->
                                if (event.type == KeyEventType.KeyDown &&
                                    (event.key == Key.Enter || event.key == Key.NumPadEnter)
                                ) {
                                    if (event.isShiftPressed) {
                                        false
                                    } else {
                                        sendThreadMessage()
                                        true
                                    }
                                } else {
                                    false
                                }
                            },
                        placeholder = {
                            Text(
                                stringResource(Res.string.message_placeholder),
                                style = MaterialTheme.typography.bodyMedium
                            )
                        },
                        singleLine = false,
                        maxLines = 4,
                        shape = RoundedCornerShape(18.dp),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                        keyboardActions = KeyboardActions(onSend = { sendThreadMessage() })
                    )
                    Spacer(Modifier.width(6.dp))
                    VestaIconButton(
                        onClick = { sendThreadMessage(withClick = false) },
                        enabled = threadText.isNotBlank(),
                        contentDescription = stringResource(Res.string.send_message)
                    ) {
                        Icon(
                            Icons.AutoMirrored.Filled.Send,
                            contentDescription = null
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(Res.string.close))
            }
        }
    )
}
