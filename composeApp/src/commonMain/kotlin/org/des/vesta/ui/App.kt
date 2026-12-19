package org.des.vesta.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Brush
import androidx.compose.material.icons.filled.ChatBubbleOutline
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isAltPressed
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isMetaPressed
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import org.des.vesta.data.Chat
import org.des.vesta.platform.LocalSoundEnabled
import org.des.vesta.platform.PlatformBackHandler
import org.des.vesta.platform.appSoundEffects
import org.des.vesta.platform.usesCyrillicLocale
import org.des.vesta.resources.Res
import org.des.vesta.resources.add
import org.des.vesta.resources.add_contact_title
import org.des.vesta.resources.add_new_contact
import org.des.vesta.resources.app_name
import org.des.vesta.resources.back_to_chats_list
import org.des.vesta.resources.cancel
import org.des.vesta.resources.chat_fallback
import org.des.vesta.resources.connected_to_server
import org.des.vesta.resources.connecting_to_server
import org.des.vesta.resources.copy_user_id
import org.des.vesta.resources.id_copied_to_clipboard
import org.des.vesta.resources.id_label
import org.des.vesta.resources.no_chat_selected
import org.des.vesta.resources.open_canvas
import org.des.vesta.resources.open_chat
import org.des.vesta.resources.open_settings
import org.des.vesta.resources.select_chat_subtitle
import org.des.vesta.resources.select_chat_title
import org.des.vesta.resources.six_digit_id
import org.des.vesta.ui.components.VestaButton
import org.des.vesta.ui.components.VestaIconButton
import org.des.vesta.ui.components.VestaTextField
import org.des.vesta.ui.screens.AuthScreen
import org.des.vesta.ui.screens.ChatListPane
import org.des.vesta.ui.screens.ChatPane
import org.des.vesta.ui.screens.SettingsDialog
import org.des.vesta.ui.theme.VestaTheme
import org.des.vesta.ui.theme.resolveSeasonalTheme
import org.des.vesta.util.currentMonthNumber
import org.des.vesta.viewmodel.MessengerViewModel
import org.jetbrains.compose.resources.stringResource

@Composable
fun App(viewModel: MessengerViewModel, initialChatId: String? = null) {
    val isDarkMode by viewModel.isDarkMode.collectAsState()
    val highContrast by viewModel.highContrast.collectAsState()
    val soundEnabled by viewModel.soundEnabled.collectAsState()
    val fontMultiplier by viewModel.fontSizeMultiplier.collectAsState()
    val seasonalThemePreference by viewModel.seasonalThemePreference.collectAsState()
    val appLanguageTag by viewModel.appLanguageTag.collectAsState()
    val currentMonth = remember { currentMonthNumber() }
    val seasonalTheme = remember(seasonalThemePreference, currentMonth) {
        resolveSeasonalTheme(seasonalThemePreference, currentMonth)
    }
    val useCyrillicFont = remember(appLanguageTag) { usesCyrillicLocale() }

    // Text scale: multiply the platform density's font scale (which already
    // includes the OS font-size setting on Android) so every sp in the app,
    // theme typography included, scales uniformly.
    val baseDensity = LocalDensity.current
    val scaledDensity = remember(baseDensity, fontMultiplier) {
        Density(
            density = baseDensity.density,
            fontScale = baseDensity.fontScale * fontMultiplier.coerceIn(0.85f, 1.4f)
        )
    }

    LaunchedEffect(Unit) { appSoundEffects }
    CompositionLocalProvider(
        LocalDensity provides scaledDensity,
        LocalSoundEnabled provides soundEnabled
    ) {
        VestaTheme(
            darkTheme = isDarkMode,
            highContrast = highContrast,
            seasonalTheme = seasonalTheme,
            useCyrillicFont = useCyrillicFont
        ) {
            Surface(
                modifier = Modifier.fillMaxSize(),
                color = MaterialTheme.colorScheme.background
            ) {
                val isLoggedIn by viewModel.isLoggedIn.collectAsState()
                if (!isLoggedIn) {
                    AuthScreen(viewModel)
                } else {
                    MainScreen(viewModel, initialChatId)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(viewModel: MessengerViewModel, incomingChatId: String? = null) {
    val chats by viewModel.allChats.collectAsState()
    val myId by viewModel.myId.collectAsState()
    val isConnected by viewModel.isConnected.collectAsState()
    val authMessage by viewModel.authMessage.collectAsState()
    val hapticEnabled by viewModel.hapticEnabled.collectAsState()
    val reduceMotion by viewModel.reduceMotion.collectAsState()
    val appLanguageTag by viewModel.appLanguageTag.collectAsState()
    val fontSizeMultiplier by viewModel.fontSizeMultiplier.collectAsState()
    val clipboardManager = LocalClipboardManager.current
    val idCopiedText = stringResource(Res.string.id_copied_to_clipboard)

    var selectedChatId by remember { mutableStateOf<String?>(incomingChatId) }
    var canvasMode by remember { mutableStateOf(false) }
    var showAddContactDialog by remember { mutableStateOf(false) }
    var showSettingsDialog by remember { mutableStateOf(false) }
    var chatListSearchRequest by remember { mutableStateOf(0) }
    var messageSearchRequest by remember { mutableStateOf(0) }
    val soundEnabled = LocalSoundEnabled.current

    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val rootFocusRequester = remember { FocusRequester() }

    LaunchedEffect(appLanguageTag) {
        runCatching { rootFocusRequester.requestFocus() }
    }
    val showMessage: (String) -> Unit = { message ->
        scope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(message, duration = SnackbarDuration.Short)
        }
    }

    fun deselectChat() {
        selectedChatId = null
        canvasMode = false
        viewModel.setCurrentChat(null)
    }

    fun selectChat(id: String) {
        if (soundEnabled) appSoundEffects.playClick()
        if (selectedChatId != id) canvasMode = false
        selectedChatId = id
        viewModel.setCurrentChat(id)
    }

    val textScaleSteps = remember { listOf(0.9f, 1.0f, 1.15f, 1.3f) }
    fun stepTextScale(direction: Int) {
        val current = fontSizeMultiplier
        val next = if (direction > 0) {
            textScaleSteps.firstOrNull { it > current + 0.001f } ?: textScaleSteps.last()
        } else {
            textScaleSteps.lastOrNull { it < current - 0.001f } ?: textScaleSteps.first()
        }
        viewModel.setFontSizeMultiplier(next)
    }

    fun requestFocusSearch() {
        if (selectedChatId != null) {
            messageSearchRequest++
        } else {
            chatListSearchRequest++
        }
    }

    fun cycleChat(forward: Boolean) {
        if (chats.isEmpty()) return
        val currentIndex = chats.indexOfFirst { it.contactId == selectedChatId }
        val nextIndex = when {
            forward -> if (currentIndex == -1 || currentIndex >= chats.lastIndex) 0 else currentIndex + 1
            else -> if (currentIndex <= 0) chats.lastIndex else currentIndex - 1
        }
        selectChat(chats[nextIndex].contactId)
    }

    LaunchedEffect(authMessage) {
        val message = authMessage
        if (message != null) {
            showMessage(message)
            viewModel.clearAuthMessage()
        }
    }

    LaunchedEffect(incomingChatId) {
        if (incomingChatId != null) {
            if (selectedChatId != incomingChatId) canvasMode = false
            selectedChatId = incomingChatId
            viewModel.setCurrentChat(incomingChatId)
        }
    }

    PlatformBackHandler(enabled = selectedChatId != null) { deselectChat() }

    key(appLanguageTag) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .focusRequester(rootFocusRequester)
                .focusable()
                .onPreviewKeyEvent { event ->
                    if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                    val shortcut = event.isCtrlPressed || event.isMetaPressed
                    if (!shortcut || event.isAltPressed) return@onPreviewKeyEvent false
                    when {
                        event.key == Key.F -> {
                            if (event.isShiftPressed) {
                                chatListSearchRequest++
                            } else {
                                requestFocusSearch()
                            }
                            true
                        }
                        event.key == Key.Comma -> {
                            showSettingsDialog = true
                            true
                        }
                        event.key == Key.N -> {
                            showAddContactDialog = true
                            true
                        }
                        event.key == Key.Tab -> {
                            cycleChat(forward = !event.isShiftPressed)
                            true
                        }
                        event.key == Key.Equals ||
                            event.key == Key.Plus ||
                            event.key == Key.NumPadAdd -> {
                            stepTextScale(1)
                            true
                        }
                        event.key == Key.Minus || event.key == Key.NumPadSubtract -> {
                            stepTextScale(-1)
                            true
                        }
                        event.key == Key.Zero || event.key == Key.NumPad0 -> {
                            viewModel.setFontSizeMultiplier(1.0f)
                            true
                        }
                        else -> false
                    }
                }
                .onKeyEvent { event ->
                    if (event.type == KeyEventType.KeyDown &&
                        event.key == Key.Escape &&
                        selectedChatId != null
                    ) {
                        deselectChat()
                        true
                    } else {
                        false
                    }
                }
        ) {
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val wideLayout = maxWidth >= 600.dp

                if (wideLayout) {
                    Row(modifier = Modifier.fillMaxSize()) {
                        Column(
                            modifier = Modifier
                                .width(320.dp)
                                .fillMaxHeight()
                                .background(MaterialTheme.colorScheme.surfaceContainer)
                        ) {
                            SidebarHeader(
                                myId = myId,
                                isConnected = isConnected,
                                onCopyId = {
                                    clipboardManager.setText(AnnotatedString(myId))
                                    showMessage(idCopiedText)
                                },
                                onAddContact = { showAddContactDialog = true },
                                onOpenSettings = { showSettingsDialog = true }
                            )
                            HorizontalDivider()
                            ChatListPane(
                                chats = chats,
                                selectedChatId = selectedChatId,
                                hapticEnabled = hapticEnabled,
                                reduceMotion = reduceMotion,
                                focusSearchRequest = chatListSearchRequest,
                                modifier = Modifier.weight(1f),
                                onChatClick = { selectChat(it) },
                                onPinChat = { id, pinned -> viewModel.setChatPinned(id, pinned) },
                                onDeleteChat = { id -> viewModel.deleteChat(id) }
                            )
                        }

                        VerticalDivider(modifier = Modifier.fillMaxHeight())

                        val chatId = selectedChatId
                        Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                            if (chatId == null) {
                                EmptyConversationState()
                            } else {
                                ChatPane(
                                    chatId = chatId,
                                    viewModel = viewModel,
                                    showHeader = true,
                                    onShowMessage = showMessage,
                                    focusSearchRequest = messageSearchRequest,
                                    onSearchClosed = {
                                        runCatching { rootFocusRequester.requestFocus() }
                                    },
                                    modifier = Modifier.fillMaxSize(),
                                    canvasMode = canvasMode,
                                    onCanvasModeChange = { canvasMode = it }
                                )
                            }
                        }
                    }
                } else {
                    Scaffold(
                        topBar = {
                            MobileTopBar(
                                selectedChatId = selectedChatId,
                                chats = chats,
                                myId = myId,
                                isConnected = isConnected,
                                canvasMode = canvasMode,
                                onToggleCanvas = { canvasMode = !canvasMode },
                                onBack = { deselectChat() },
                                onCopyId = {
                                    clipboardManager.setText(AnnotatedString(myId))
                                    showMessage(idCopiedText)
                                },
                                onAddContact = { showAddContactDialog = true },
                                onOpenSettings = { showSettingsDialog = true }
                            )
                        }
                    ) { innerPadding ->
                        Box(
                            modifier = Modifier
                                .padding(innerPadding)
                                .fillMaxSize()
                        ) {
                            AnimatedContent(
                                targetState = selectedChatId,
                                transitionSpec = {
                                    if (reduceMotion) {
                                        (EnterTransition.None togetherWith ExitTransition.None) using
                                            SizeTransform(clip = false)
                                    } else if (targetState != null) {
                                        (slideInHorizontally { it } + fadeIn()) togetherWith
                                            (slideOutHorizontally { -it } + fadeOut()) using
                                            SizeTransform(clip = false)
                                    } else {
                                        (slideInHorizontally { -it } + fadeIn()) togetherWith
                                            (slideOutHorizontally { it } + fadeOut()) using
                                            SizeTransform(clip = false)
                                    }
                                },
                                label = "ScreenTransition"
                            ) { targetChatId ->
                                if (targetChatId == null) {
                                    ChatListPane(
                                        chats = chats,
                                        selectedChatId = selectedChatId,
                                        hapticEnabled = hapticEnabled,
                                        reduceMotion = reduceMotion,
                                        focusSearchRequest = chatListSearchRequest,
                                        modifier = Modifier.fillMaxSize(),
                                        onChatClick = { selectChat(it) },
                                        onPinChat = { id, pinned -> viewModel.setChatPinned(id, pinned) },
                                        onDeleteChat = { id -> viewModel.deleteChat(id) }
                                    )
                                } else {
                                    ChatPane(
                                        chatId = targetChatId,
                                        viewModel = viewModel,
                                        showHeader = false,
                                        onShowMessage = showMessage,
                                        focusSearchRequest = messageSearchRequest,
                                        onSearchClosed = {
                                            runCatching { rootFocusRequester.requestFocus() }
                                        },
                                        modifier = Modifier.fillMaxSize(),
                                        onBack = { deselectChat() },
                                        canvasMode = canvasMode,
                                        onCanvasModeChange = { canvasMode = it }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(16.dp)
            )
        }

        if (showAddContactDialog) {
            AddContactDialog(
                onDismiss = { showAddContactDialog = false },
                onAdd = { targetId ->
                    viewModel.addContact(targetId)
                    showAddContactDialog = false
                }
            )
        }

        if (showSettingsDialog) {
            SettingsDialog(
                viewModel = viewModel,
                onDismiss = { showSettingsDialog = false },
                onShowMessage = showMessage
            )
        }
    }
}

@Composable
private fun SidebarHeader(
    myId: String,
    isConnected: Boolean,
    onCopyId: () -> Unit,
    onAddContact: () -> Unit,
    onOpenSettings: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                ConnectionDot(isConnected)
                Spacer(Modifier.width(8.dp))
                Text(stringResource(Res.string.app_name), style = MaterialTheme.typography.titleLarge)
            }
            IdRow(myId = myId, onCopyId = onCopyId)
        }
        VestaIconButton(
            onClick = onAddContact,
            contentDescription = stringResource(Res.string.add_new_contact)
        ) {
            Icon(Icons.Default.Add, contentDescription = null)
        }
        VestaIconButton(
            onClick = onOpenSettings,
            contentDescription = stringResource(Res.string.open_settings)
        ) {
            Icon(Icons.Default.Settings, contentDescription = null)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MobileTopBar(
    selectedChatId: String?,
    chats: List<Chat>,
    myId: String,
    isConnected: Boolean,
    canvasMode: Boolean,
    onToggleCanvas: () -> Unit,
    onBack: () -> Unit,
    onCopyId: () -> Unit,
    onAddContact: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val backText = stringResource(Res.string.back_to_chats_list)
    val addContactText = stringResource(Res.string.add_new_contact)
    val settingsText = stringResource(Res.string.open_settings)
    val canvasToggleText = stringResource(
        if (canvasMode) Res.string.open_chat else Res.string.open_canvas
    )

    TopAppBar(
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                ConnectionDot(isConnected)
                Spacer(Modifier.width(8.dp))
                Column {
                    Text(
                        text = if (selectedChatId == null) {
                            stringResource(Res.string.app_name)
                        } else {
                            chats.firstOrNull { it.contactId == selectedChatId }?.displayName
                                ?: stringResource(Res.string.chat_fallback)
                        },
                        style = MaterialTheme.typography.titleLarge
                    )
                    if (selectedChatId == null) {
                        IdRow(myId = myId, onCopyId = onCopyId)
                    }
                }
            }
        },
        navigationIcon = {
            if (selectedChatId != null) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.semantics { contentDescription = backText }
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null)
                }
            }
        },
        actions = {
            if (selectedChatId == null) {
                IconButton(
                    onClick = onAddContact,
                    modifier = Modifier.semantics { contentDescription = addContactText }
                ) {
                    Icon(Icons.Default.Add, contentDescription = null)
                }
                IconButton(
                    onClick = onOpenSettings,
                    modifier = Modifier.semantics { contentDescription = settingsText }
                ) {
                    Icon(Icons.Default.Settings, contentDescription = null)
                }
            } else {
                IconButton(
                    onClick = onToggleCanvas,
                    modifier = Modifier.semantics { contentDescription = canvasToggleText }
                ) {
                    Icon(
                        if (canvasMode) Icons.AutoMirrored.Filled.Chat else Icons.Default.Brush,
                        contentDescription = null
                    )
                }
            }
        },
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer
        )
    )
}

@Composable
private fun ConnectionDot(isConnected: Boolean) {
    val statusDescription = stringResource(
        if (isConnected) Res.string.connected_to_server else Res.string.connecting_to_server
    )
    Box(
        modifier = Modifier
            .size(10.dp)
            .clip(CircleShape)
            .background(if (isConnected) Color(0xFF4CAF50) else Color(0xFFFFC107))
            .semantics { contentDescription = statusDescription }
    )
}

@Composable
private fun IdRow(myId: String, onCopyId: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(stringResource(Res.string.id_label, myId), style = MaterialTheme.typography.labelSmall)
        Spacer(Modifier.width(4.dp))
        Icon(
            Icons.Default.ContentCopy,
            contentDescription = stringResource(Res.string.copy_user_id),
            modifier = Modifier
                .size(12.dp)
                .clickable(onClick = onCopyId),
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun EmptyConversationState() {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
                Icons.Default.ChatBubbleOutline,
                contentDescription = stringResource(Res.string.no_chat_selected),
                modifier = Modifier.size(72.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
            )
            Spacer(Modifier.height(12.dp))
            Text(
                stringResource(Res.string.select_chat_title),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(Modifier.height(4.dp))
            Text(
                stringResource(Res.string.select_chat_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun AddContactDialog(
    onDismiss: () -> Unit,
    onAdd: (String) -> Unit
) {
    var targetId by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                stringResource(Res.string.add_contact_title),
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            VestaTextField(
                value = targetId,
                onValueChange = { targetId = it.uppercase() },
                placeholder = {
                    Text(
                        stringResource(Res.string.six_digit_id),
                        style = MaterialTheme.typography.bodyMedium
                    )
                },
                singleLine = true
            )
        },
        confirmButton = {
            VestaButton(
                onClick = { if (targetId.length == 6) onAdd(targetId) },
                enabled = targetId.length == 6
            ) {
                Text(stringResource(Res.string.add), style = MaterialTheme.typography.labelLarge)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(Res.string.cancel), style = MaterialTheme.typography.labelLarge)
            }
        }
    )
}
