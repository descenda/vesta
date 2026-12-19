package org.des.vesta.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.Brush
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Smartphone
import androidx.compose.material.icons.filled.StickyNote2
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.WavingHand
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.des.vesta.data.Message
import org.des.vesta.data.stableId
import org.des.vesta.data.threadRepliesFor
import org.des.vesta.data.threadReplyCounts
import org.des.vesta.di.AppGraph
import org.des.vesta.platform.LocalSoundEnabled
import org.des.vesta.platform.appSoundEffects
import org.des.vesta.platform.appVoicePlayer
import org.des.vesta.platform.compressImageToJpeg
import org.des.vesta.platform.decodeImageBitmap
import org.des.vesta.platform.ioDispatcher
import org.des.vesta.platform.rememberImagePickerLauncher
import org.des.vesta.platform.rememberLocationPermissionRequester
import org.des.vesta.platform.rememberVoiceRecorderController
import org.des.vesta.resources.Res
import org.des.vesta.resources.attach_photo
import org.des.vesta.resources.cancel_recording
import org.des.vesta.resources.microphone_permission_required
import org.des.vesta.resources.record_voice_message
import org.des.vesta.resources.recording_voice_message
import org.des.vesta.resources.stop_recording_voice
import org.des.vesta.resources.voice_message
import org.des.vesta.resources.voice_recording_failed
import org.des.vesta.resources.back_to_chats_list
import org.des.vesta.resources.close
import org.des.vesta.resources.close_search
import org.des.vesta.resources.close_stickers
import org.des.vesta.resources.full_size_image_preview
import org.des.vesta.resources.image_processing_failed
import org.des.vesta.resources.location_permission_required
import org.des.vesta.resources.message_placeholder
import org.des.vesta.resources.open_canvas
import org.des.vesta.resources.open_chat
import org.des.vesta.resources.open_profile
import org.des.vesta.resources.open_stickers
import org.des.vesta.resources.pending
import org.des.vesta.resources.photo
import org.des.vesta.resources.reply_to_label
import org.des.vesta.resources.scroll_to_bottom
import org.des.vesta.resources.search_messages
import org.des.vesta.resources.search_messages_placeholder
import org.des.vesta.resources.secure_tunnel
import org.des.vesta.resources.send_message
import org.des.vesta.resources.sticker_battery
import org.des.vesta.resources.sticker_date
import org.des.vesta.resources.sticker_device
import org.des.vesta.resources.sticker_hello
import org.des.vesta.resources.sticker_location
import org.des.vesta.resources.sticker_preview
import org.des.vesta.resources.sticker_status
import org.des.vesta.resources.sticker_time
import org.des.vesta.resources.unknown_sender
import org.des.vesta.resources.you
import org.des.vesta.speech.VoiceTranscriptState
import org.des.vesta.profile.profilePalette
import org.des.vesta.ui.components.IdenticonAvatar
import org.des.vesta.ui.components.MessageBubble
import org.des.vesta.ui.components.markdownToPlainText
import org.des.vesta.ui.theme.LocalDarkTheme
import org.des.vesta.ui.components.messageBubbleMetricsFor
import org.des.vesta.ui.components.ReplyContextBar
import org.des.vesta.ui.components.ChatBackground
import org.des.vesta.ui.components.VestaCard
import org.des.vesta.ui.components.VestaIconButton
import org.des.vesta.ui.components.VestaTextField
import org.des.vesta.util.base64Decode
import org.des.vesta.util.MAX_VOICE_RECORDING_MS
import org.des.vesta.util.base64Encode
import org.des.vesta.util.currentTimeMillis
import org.des.vesta.util.formatVoiceDuration
import org.des.vesta.util.parseWavDurationMs
import org.des.vesta.viewmodel.MessengerViewModel
import org.jetbrains.compose.resources.stringResource
import kotlinx.coroutines.withContext

@Composable
fun ChatPane(
    chatId: String,
    viewModel: MessengerViewModel,
    showHeader: Boolean,
    onShowMessage: (String) -> Unit,
    focusSearchRequest: Int = 0,
    onSearchClosed: () -> Unit = {},
    modifier: Modifier = Modifier,
    onBack: (() -> Unit)? = null,
    canvasMode: Boolean = false,
    onCanvasModeChange: ((Boolean) -> Unit)? = null
) {
    val messages by viewModel.getMessages(chatId).collectAsState(initial = emptyList())
    val chats by viewModel.allChats.collectAsState()
    val chat = chats.firstOrNull { it.contactId == chatId }
    val myId by viewModel.myId.collectAsState()
    val reduceMotion by viewModel.reduceMotion.collectAsState()
    val showLinkWarning by viewModel.showLinkWarning.collectAsState()
    val hapticEnabled by viewModel.hapticEnabled.collectAsState()
    val soundEnabled = LocalSoundEnabled.current
    val transcriptStates by AppGraph.voiceTranscriptions.states.collectAsState()

    val haptic = LocalHapticFeedback.current
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()

    var messageText by remember(chatId) { mutableStateOf("") }
    var draftInitialized by remember(chatId) { mutableStateOf(false) }
    var showStickers by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var isSearching by remember { mutableStateOf(false) }
    var zoomedImageB64 by remember { mutableStateOf<String?>(null) }
    var replyTarget by remember(chatId) { mutableStateOf<Message?>(null) }
    var recordingElapsedMs by remember { mutableStateOf(0L) }
    var openThreadRootId by remember(chatId) { mutableStateOf<String?>(null) }
    var highlightedMessageId by remember(chatId) { mutableStateOf<String?>(null) }
    var pendingScrollMessageId by remember(chatId) { mutableStateOf<String?>(null) }
    val searchFocusRequester = remember { FocusRequester() }

    fun closeSearch() {
        isSearching = false
        searchQuery = ""
        onSearchClosed()
    }

    LaunchedEffect(focusSearchRequest) {
        if (focusSearchRequest > 0 && !canvasMode) {
            isSearching = true
        }
    }

    LaunchedEffect(isSearching) {
        if (isSearching) {
            withFrameNanos { }
            runCatching { searchFocusRequester.requestFocus() }
        }
    }

    // Pre-resolve strings that are reported from non-composable callbacks.
    val imageFailedText = stringResource(Res.string.image_processing_failed)
    val locationPermissionText = stringResource(Res.string.location_permission_required)
    val microphonePermissionText =
        stringResource(Res.string.microphone_permission_required)
    val voiceRecordingFailedText = stringResource(Res.string.voice_recording_failed)
    val photoPreviewText = stringResource(Res.string.photo)
    val voicePreviewText = stringResource(Res.string.voice_message)
    val stickerPreviewText = stringResource(Res.string.sticker_preview)
    val youText = stringResource(Res.string.you)
    val unknownSenderText = stringResource(Res.string.unknown_sender)

    fun senderLabelFor(message: Message): String =
        if (message.senderId == myId) {
            youText
        } else {
            message.senderName.ifBlank { unknownSenderText }
        }

    fun voiceTranscriptFor(message: Message): String? =
        (transcriptStates[message.stableId()] as? VoiceTranscriptState.Ready)
            ?.text
            ?.takeIf { it.isNotBlank() }

    fun attachmentPreviewFor(message: Message): String = when (message.msgType) {
        "image" -> photoPreviewText
        "voice" -> voiceTranscriptFor(message) ?: voicePreviewText
        "sticker" -> stickerPreviewText
        else -> markdownToPlainText(message.content).ifBlank { message.content }
    }

    fun sendStickerWithReply(stickerType: String) {
        val target = replyTarget
        if (soundEnabled) appSoundEffects.playClick()
        viewModel.sendSticker(chatId, stickerType, replyTo = target)
        replyTarget = null
    }

    LaunchedEffect(chat?.draft) {
        if (!draftInitialized && chat != null) {
            messageText = chat.draft ?: ""
            draftInitialized = true
        }
    }

    fun sendText() {
        if (messageText.isNotBlank()) {
            if (hapticEnabled) {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            }
            val target = replyTarget
            if (soundEnabled) appSoundEffects.playClick()
            viewModel.sendMessage(chatId, messageText, replyTo = target)
            messageText = ""
            replyTarget = null
            viewModel.updateDraft(chatId, "")
        }
    }

    val imagePickerLauncher = rememberImagePickerLauncher { bytes ->
        scope.launch {
            val jpeg = withContext(ioDispatcher) {
                compressImageToJpeg(bytes, maxDimension = 480, quality = 30)
            }
            if (jpeg != null) {
                val target = replyTarget
                viewModel.sendMessage(chatId, base64Encode(jpeg), isImage = true, replyTo = target)
                replyTarget = null
            } else {
                onShowMessage(imageFailedText)
            }
        }
    }

    val recorder = rememberVoiceRecorderController(
        onRecorded = { wav ->
            val durationMs = parseWavDurationMs(wav)
            if (durationMs <= 0L) {
                onShowMessage(voiceRecordingFailedText)
            } else {
                val target = replyTarget
                viewModel.sendMessage(
                    chatId,
                    base64Encode(wav),
                    isVoice = true,
                    voiceDurationMs = durationMs,
                    replyTo = target
                )
                replyTarget = null
            }
        },
        onPermissionDenied = { onShowMessage(microphonePermissionText) },
        onError = { onShowMessage(voiceRecordingFailedText) }
    )
    val isRecording = recorder.isRecording.value

    DisposableEffect(chatId) {
        onDispose {
            recorder.cancel()
            appVoicePlayer.stop()
        }
    }

    LaunchedEffect(isRecording) {
        if (!isRecording) return@LaunchedEffect
        val startedAt = currentTimeMillis()
        recordingElapsedMs = 0L
        while (recorder.isRecording.value) {
            delay(100L)
            val elapsed = currentTimeMillis() - startedAt
            recordingElapsedMs = elapsed.coerceAtMost(MAX_VOICE_RECORDING_MS)
            if (elapsed >= MAX_VOICE_RECORDING_MS) {
                recorder.stop()
                break
            }
        }
    }

    val locationRequester = rememberLocationPermissionRequester { granted ->
        if (granted) {
            sendStickerWithReply("location")
        } else {
            onShowMessage(locationPermissionText)
        }
    }

    LaunchedEffect(canvasMode) {
        if (canvasMode) {
            recorder.cancel()
            appVoicePlayer.stop()
            showStickers = false
            if (isSearching) closeSearch()
        }
    }

    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            val lastIndex = messages.size - 1
            if (reduceMotion) {
                listState.scrollToItem(lastIndex)
            } else {
                listState.animateScrollToItem(lastIndex)
            }
        }
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val bubbleMetrics = remember(maxWidth) { messageBubbleMetricsFor(maxWidth) }

        Column(modifier = Modifier.fillMaxSize()) {
        if (showHeader) {
            ChatHeader(
                chatId = chatId,
                viewModel = viewModel,
                onBack = onBack,
                canvasMode = canvasMode,
                onToggleCanvas = { onCanvasModeChange?.invoke(!canvasMode) }
            )
        }

        if (canvasMode) {
            CanvasPane(
                chatId = chatId,
                viewModel = viewModel,
                onShowMessage = onShowMessage,
                modifier = Modifier.weight(1f)
            )
        } else {
        AnimatedVisibility(
            visible = isSearching,
            enter = if (reduceMotion) EnterTransition.None
            else fadeIn() + expandVertically(),
            exit = if (reduceMotion) ExitTransition.None
            else shrinkVertically() + fadeOut()
        ) {
            VestaTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(8.dp)
                    .focusRequester(searchFocusRequester)
                    .onPreviewKeyEvent { event ->
                        if (event.type == KeyEventType.KeyDown && event.key == Key.Escape) {
                            closeSearch()
                            true
                        } else {
                            false
                        }
                    },
                placeholder = {
                    Text(
                        stringResource(Res.string.search_messages_placeholder),
                        style = MaterialTheme.typography.bodyMedium
                    )
                },
                trailingIcon = {
                    VestaIconButton(
                        onClick = { closeSearch() },
                        contentDescription = stringResource(Res.string.close_search)
                    ) {
                        Icon(Icons.Default.Close, contentDescription = null)
                    }
                }
            )
        }

        Box(modifier = Modifier.weight(1f)) {
            ChatBackground()

            val displayMessages = if (searchQuery.isBlank()) {
                messages
            } else {
                messages.filter { message ->
                    if (message.msgType == "voice") {
                        voiceTranscriptFor(message)
                            ?.contains(searchQuery, ignoreCase = true) == true
                    } else {
                        message.content.contains(searchQuery, ignoreCase = true)
                    }
                }
            }
            val threadCounts = remember(messages) { threadReplyCounts(messages) }

            fun jumpToMessage(uid: String) {
                if (messages.none { it.stableId() == uid }) return
                if (displayMessages.none { it.stableId() == uid }) {
                    searchQuery = ""
                }
                highlightedMessageId = uid
                pendingScrollMessageId = uid
            }

            LaunchedEffect(highlightedMessageId) {
                if (highlightedMessageId != null) {
                    delay(1800)
                    highlightedMessageId = null
                }
            }

            LaunchedEffect(pendingScrollMessageId, displayMessages) {
                val uid = pendingScrollMessageId ?: return@LaunchedEffect
                val targetIndex = displayMessages.indexOfFirst { it.stableId() == uid }
                if (targetIndex >= 0) {
                    if (reduceMotion) {
                        listState.scrollToItem(targetIndex)
                    } else {
                        listState.animateScrollToItem(targetIndex)
                    }
                    pendingScrollMessageId = null
                }
            }

            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = bubbleMetrics.listHorizontalPadding)
            ) {
                itemsIndexed(displayMessages, key = { _, msg -> msg.id }) { index, msg ->
                    val timestamp = msg.timestamp.toLongOrNull() ?: 0L
                    val previousTimestamp =
                        displayMessages.getOrNull(index - 1)?.timestamp?.toLongOrNull() ?: 0L
                    MessageBubble(
                        msg = msg,
                        isMe = msg.senderId == myId,
                        myId = myId,
                        reduceMotion = reduceMotion,
                        showLinkWarning = showLinkWarning,
                        metrics = bubbleMetrics,
                        threadReplyCount = threadCounts[msg.stableId()] ?: 0,
                        highlighted = highlightedMessageId == msg.stableId(),
                        showClusterTimestamp = index == 0 ||
                            (timestamp > 0L && previousTimestamp > 0L &&
                                timestamp - previousTimestamp >= 15 * 60 * 1000L),
                        onImageClick = { imageB64 -> zoomedImageB64 = imageB64 },
                        onShowMessage = onShowMessage,
                        onReply = { replyTarget = it },
                        onViewThread = { rootId -> openThreadRootId = rootId },
                        onJumpToReply = { uid -> jumpToMessage(uid) }
                    )
                }
            }

            if (!isSearching) {
                VestaIconButton(
                    onClick = { isSearching = true },
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(8.dp),
                    contentDescription = stringResource(Res.string.search_messages)
                ) {
                    Icon(
                        Icons.Default.Search,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.3f)
                    )
                }
            }

            // QoL: jump back to the newest message.
            if (listState.firstVisibleItemIndex > 2) {
                SmallFloatingActionButton(
                    onClick = {
                        scope.launch {
                            val lastIndex = (messages.size - 1).coerceAtLeast(0)
                            if (reduceMotion) {
                                listState.scrollToItem(lastIndex)
                            } else {
                                listState.animateScrollToItem(lastIndex)
                            }
                        }
                    },
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(16.dp),
                    containerColor = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Icon(
                        Icons.Default.KeyboardArrowDown,
                        contentDescription = stringResource(Res.string.scroll_to_bottom)
                    )
                }
            }
        }

        AnimatedVisibility(
            visible = showStickers,
            enter = if (reduceMotion) EnterTransition.None
            else expandVertically(),
            exit = if (reduceMotion) ExitTransition.None
            else shrinkVertically()
        ) {
            Surface(tonalElevation = 4.dp, modifier = Modifier.fillMaxWidth()) {
                LazyRow(
                    modifier = Modifier.padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        StickerPickerItem(
                            Icons.Default.Schedule,
                            stringResource(Res.string.sticker_time),
                            MaterialTheme.colorScheme.primaryContainer
                        ) {
                            sendStickerWithReply("time")
                            showStickers = false
                        }
                    }
                    item {
                        StickerPickerItem(
                            Icons.Default.CalendarToday,
                            stringResource(Res.string.sticker_date),
                            MaterialTheme.colorScheme.secondaryContainer
                        ) {
                            sendStickerWithReply("date")
                            showStickers = false
                        }
                    }
                    item {
                        StickerPickerItem(
                            Icons.Default.LocationOn,
                            stringResource(Res.string.sticker_location),
                            MaterialTheme.colorScheme.tertiaryContainer
                        ) {
                            locationRequester()
                            showStickers = false
                        }
                    }
                    item {
                        StickerPickerItem(
                            Icons.Default.BatteryChargingFull,
                            stringResource(Res.string.sticker_battery),
                            MaterialTheme.colorScheme.primaryContainer
                        ) {
                            sendStickerWithReply("battery")
                            showStickers = false
                        }
                    }
                    item {
                        StickerPickerItem(
                            Icons.Default.Smartphone,
                            stringResource(Res.string.sticker_device),
                            MaterialTheme.colorScheme.secondaryContainer
                        ) {
                            sendStickerWithReply("device")
                            showStickers = false
                        }
                    }
                    item {
                        StickerPickerItem(
                            Icons.Default.WavingHand,
                            stringResource(Res.string.sticker_hello),
                            MaterialTheme.colorScheme.tertiaryContainer
                        ) {
                            sendStickerWithReply("greet")
                            showStickers = false
                        }
                    }
                    item {
                        StickerPickerItem(
                            Icons.Default.VerifiedUser,
                            stringResource(Res.string.sticker_status),
                            MaterialTheme.colorScheme.primaryContainer
                        ) {
                            sendStickerWithReply("status")
                            showStickers = false
                        }
                    }
                }
            }
        }

        Surface(tonalElevation = 2.dp) {
            Column {
                replyTarget?.let { target ->
                    ReplyContextBar(
                        title = stringResource(
                            Res.string.reply_to_label,
                            senderLabelFor(target)
                        ),
                        preview = attachmentPreviewFor(target),
                        onCancel = { replyTarget = null }
                    )
                }
                if (isRecording) {
                    Row(
                        modifier = Modifier
                            .padding(8.dp)
                            .fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        VestaIconButton(
                            onClick = { recorder.cancel() },
                            contentDescription = stringResource(Res.string.cancel_recording)
                        ) {
                            Icon(Icons.Default.Close, contentDescription = null)
                        }
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.error)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = stringResource(
                                Res.string.recording_voice_message,
                                formatVoiceDuration(recordingElapsedMs)
                            ),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f),
                            maxLines = 1
                        )
                        Spacer(Modifier.width(8.dp))
                        VestaCard(
                            modifier = Modifier
                                .size(48.dp)
                                .clickable {
                                    if (hapticEnabled) {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    }
                                    if (soundEnabled) appSoundEffects.playClick()
                                    recorder.stop()
                                },
                            containerColor = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                Icon(
                                    Icons.AutoMirrored.Filled.Send,
                                    contentDescription = stringResource(Res.string.stop_recording_voice),
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                        }
                    }
                } else {
                    Row(
                        modifier = Modifier
                            .padding(8.dp)
                            .fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        VestaIconButton(
                            onClick = { showStickers = !showStickers },
                            contentDescription = stringResource(
                                if (showStickers) Res.string.close_stickers else Res.string.open_stickers
                            )
                        ) {
                            Icon(
                                if (showStickers) Icons.Default.Close else Icons.Default.StickyNote2,
                                contentDescription = null
                            )
                        }
                        VestaIconButton(
                            onClick = { imagePickerLauncher() },
                            contentDescription = stringResource(Res.string.attach_photo)
                        ) {
                            Icon(Icons.Default.Image, contentDescription = null)
                        }
                        VestaIconButton(
                            onClick = {
                                if (hapticEnabled) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                }
                                if (soundEnabled) appSoundEffects.playClick()
                                showStickers = false
                                appVoicePlayer.stop()
                                recorder.start()
                            },
                            contentDescription = stringResource(Res.string.record_voice_message)
                        ) {
                            Icon(Icons.Default.Mic, contentDescription = null)
                        }
                        VestaTextField(
                            value = messageText,
                            onValueChange = {
                                messageText = it
                                viewModel.updateDraft(chatId, it)
                            },
                            modifier = Modifier
                                .weight(1f)
                                .onPreviewKeyEvent { event ->
                                    if (event.type == KeyEventType.KeyDown &&
                                        (event.key == Key.Enter || event.key == Key.NumPadEnter)
                                    ) {
                                        if (event.isShiftPressed) {
                                            false
                                        } else {
                                            sendText()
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
                            maxLines = 5,
                            shape = RoundedCornerShape(20.dp),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                            keyboardActions = KeyboardActions(onSend = { sendText() })
                        )
                        Spacer(Modifier.width(8.dp))
                        VestaCard(
                            modifier = Modifier
                                .size(48.dp)
                                .clickable { sendText() },
                            containerColor = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                Icon(
                                    Icons.AutoMirrored.Filled.Send,
                                    contentDescription = stringResource(Res.string.send_message),
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                        }
                    }
                }
            }
        }
        }
        }

        val threadRoot = openThreadRootId?.let { rootId ->
            messages.firstOrNull { it.stableId() == rootId }
        }
        if (threadRoot != null) {
            val threadReplies = remember(messages, threadRoot.id) {
                threadRepliesFor(messages, threadRoot)
            }
            ThreadDialog(
                root = threadRoot,
                replies = threadReplies,
                myId = myId,
                reduceMotion = reduceMotion,
                showLinkWarning = showLinkWarning,
                metrics = bubbleMetrics,
                onDismiss = { openThreadRootId = null },
                onSend = { text, target ->
                    viewModel.sendMessage(chatId, text, replyTo = target)
                },
                onImageClick = { imageB64 -> zoomedImageB64 = imageB64 },
                onShowMessage = onShowMessage
            )
        }
    }

    val imageToShow = zoomedImageB64
    if (imageToShow != null) {
        val bitmap = remember(imageToShow) {
            runCatching { decodeImageBitmap(base64Decode(imageToShow)) }.getOrNull()
        }
        AlertDialog(
            onDismissRequest = { zoomedImageB64 = null },
            confirmButton = {
                TextButton(onClick = { zoomedImageB64 = null }) {
                    Text(stringResource(Res.string.close))
                }
            },
            text = {
                if (bitmap != null) {
                    Image(
                        bitmap = bitmap,
                        contentDescription = stringResource(Res.string.full_size_image_preview),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 500.dp),
                        contentScale = ContentScale.Fit
                    )
                }
            }
        )
    }
}

@Composable
private fun ChatHeader(
    chatId: String,
    viewModel: MessengerViewModel,
    onBack: (() -> Unit)?,
    canvasMode: Boolean,
    onToggleCanvas: () -> Unit
) {
    val chats by viewModel.allChats.collectAsState()
    val chat = chats.firstOrNull { it.contactId == chatId }
    var showProfile by remember { mutableStateOf(false) }
    val darkTheme = LocalDarkTheme.current
    val palette = remember(chat?.color, darkTheme) { profilePalette(chat?.color, darkTheme) }

    Surface(tonalElevation = 1.dp, modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(enabled = chat != null) { showProfile = true }
                .padding(horizontal = 12.dp, vertical = 20.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (onBack != null) {
                VestaIconButton(
                    onClick = onBack,
                    contentDescription = stringResource(Res.string.back_to_chats_list)
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null)
                }
            }
            IdenticonAvatar(
                id = chatId,
                name = chat?.displayName,
                size = 40.dp,
                avatarBase64 = chat?.avatar
            )
            Spacer(Modifier.width(12.dp))
            if (palette != null) {
                Box(
                    modifier = Modifier
                        .width(4.dp)
                        .height(28.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(palette.accent)
                )
                Spacer(Modifier.width(10.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = chat?.displayName ?: chatId,
                    style = MaterialTheme.typography.titleLarge,
                    maxLines = 1
                )
                Text(
                    text = stringResource(
                        if (chat?.status == "active") Res.string.secure_tunnel else Res.string.pending
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            VestaIconButton(
                onClick = onToggleCanvas,
                contentDescription = stringResource(
                    if (canvasMode) Res.string.open_chat else Res.string.open_canvas
                )
            ) {
                Icon(
                    if (canvasMode) Icons.AutoMirrored.Filled.Chat else Icons.Default.Brush,
                    contentDescription = null
                )
            }
            if (chat != null) {
                VestaIconButton(
                    onClick = { showProfile = true },
                    contentDescription = stringResource(Res.string.open_profile)
                ) {
                    Icon(Icons.Default.Person, contentDescription = "Profile avatar")
                }
            }
        }
    }

    if (showProfile && chat != null) {
        ContactProfileDialog(
            chat = chat,
            contactId = chatId,
            onDismiss = { showProfile = false }
        )
    }
}

@Composable
fun StickerPickerItem(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    color: androidx.compose.ui.graphics.Color,
    onClick: () -> Unit
) {
    VestaCard(
        modifier = Modifier
            .size(80.dp)
            .clickable(onClick = onClick),
        containerColor = color
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(icon, contentDescription = null)
            Text(label, style = MaterialTheme.typography.labelSmall)
        }
    }
}
