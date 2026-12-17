package org.des.vesta.ui.screens

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChatBubbleOutline
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import org.des.vesta.data.Chat
import org.des.vesta.resources.Res
import org.des.vesta.resources.chat_options
import org.des.vesta.resources.clear_chat_search
import org.des.vesta.resources.delete_chat
import org.des.vesta.resources.draft_label
import org.des.vesta.resources.no_chats_found
import org.des.vesta.resources.no_chats_icon
import org.des.vesta.resources.no_chats_yet
import org.des.vesta.resources.pending
import org.des.vesta.resources.pin
import org.des.vesta.resources.pinned_chat
import org.des.vesta.resources.search_chats
import org.des.vesta.resources.secure_tunnel
import org.des.vesta.resources.unpin
import org.des.vesta.ui.components.IdenticonAvatar
import org.des.vesta.ui.components.VestaCard
import org.des.vesta.ui.components.VestaTextField
import org.des.vesta.util.formatTimeShort
import org.jetbrains.compose.resources.stringResource

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ChatListPane(
    chats: List<Chat>,
    selectedChatId: String?,
    hapticEnabled: Boolean,
    reduceMotion: Boolean = false,
    focusSearchRequest: Int = 0,
    modifier: Modifier = Modifier,
    onChatClick: (String) -> Unit,
    onPinChat: (String, Boolean) -> Unit,
    onDeleteChat: (String) -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var chatToManage by remember { mutableStateOf<Chat?>(null) }
    val haptic = LocalHapticFeedback.current
    val searchFocusRequester = remember { FocusRequester() }

    LaunchedEffect(focusSearchRequest) {
        if (focusSearchRequest > 0) {
            runCatching { searchFocusRequester.requestFocus() }
        }
    }

    val filteredChats = remember(chats, searchQuery) {
        if (searchQuery.isBlank()) {
            chats
        } else {
            chats.filter { chat ->
                (chat.displayName ?: "").contains(searchQuery, ignoreCase = true) ||
                    chat.contactId.contains(searchQuery, ignoreCase = true) ||
                    (chat.lastMessage ?: "").contains(searchQuery, ignoreCase = true)
            }
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        VestaTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp)
                .focusRequester(searchFocusRequester)
                .onPreviewKeyEvent { event ->
                    if (event.type == KeyEventType.KeyDown &&
                        event.key == Key.Escape &&
                        searchQuery.isNotBlank()
                    ) {
                        searchQuery = ""
                        true
                    } else {
                        false
                    }
                },
            placeholder = {
                Text(
                    stringResource(Res.string.search_chats),
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            leadingIcon = {
                Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(18.dp))
            },
            trailingIcon = if (searchQuery.isNotBlank()) {
                {
                    IconButton(onClick = { searchQuery = "" }) {
                        Icon(
                            Icons.Default.Close,
                            contentDescription = stringResource(Res.string.clear_chat_search),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            } else {
                null
            },
            singleLine = true
        )

        if (filteredChats.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        Icons.Default.ChatBubbleOutline,
                        contentDescription = stringResource(Res.string.no_chats_icon),
                        modifier = Modifier.size(64.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = stringResource(
                            if (chats.isEmpty()) Res.string.no_chats_yet else Res.string.no_chats_found
                        ),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                items(filteredChats, key = { it.contactId }) { chat ->
                    val selected = chat.contactId == selectedChatId
                    VestaCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .then(if (reduceMotion) Modifier else Modifier.animateItem())
                            .combinedClickable(
                                onClick = { onChatClick(chat.contactId) },
                                onLongClick = {
                                    if (hapticEnabled) {
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    }
                                    chatToManage = chat
                                }
                            ),
                        containerColor = if (selected) {
                            MaterialTheme.colorScheme.secondaryContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerLow
                        }
                    ) {
                        ListItem(
                            headlineContent = {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = chat.displayName ?: chat.contactId,
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                    if (chat.isPinned) {
                                        Spacer(Modifier.width(4.dp))
                                        Icon(
                                            Icons.Default.PushPin,
                                            contentDescription = stringResource(Res.string.pinned_chat),
                                            modifier = Modifier.size(14.dp),
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            },
                            supportingContent = {
                                val draftText = chat.draft
                                if (!draftText.isNullOrBlank()) {
                                    Text(
                                        text = stringResource(Res.string.draft_label, draftText),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.tertiary
                                    )
                                } else {
                                    Text(
                                        text = chat.lastMessage
                                            ?: stringResource(
                                                if (chat.status == "active") {
                                                    Res.string.secure_tunnel
                                                } else {
                                                    Res.string.pending
                                                }
                                            ),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = if (chat.unreadCount > 0) {
                                            MaterialTheme.colorScheme.onSurface
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        }
                                    )
                                }
                            },
                            leadingContent = {
                                IdenticonAvatar(
                                    id = chat.contactId,
                                    name = chat.displayName,
                                    avatarBase64 = chat.avatar
                                )
                            },
                            trailingContent = {
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        text = formatTimeShort(chat.lastMsgTs.toLongOrNull() ?: 0L),
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                    if (chat.unreadCount > 0) {
                                        Badge(containerColor = MaterialTheme.colorScheme.primary) {
                                            Text(
                                                chat.unreadCount.toString(),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onPrimary
                                            )
                                        }
                                    }
                                }
                            },
                            colors = ListItemDefaults.colors(containerColor = Color.Transparent)
                        )
                    }
                }
            }
        }
    }

    if (chatToManage != null) {
        val managedChat = chatToManage!!
        AlertDialog(
            onDismissRequest = { chatToManage = null },
            title = {
                Text(
                    managedChat.displayName ?: managedChat.contactId,
                    style = MaterialTheme.typography.titleLarge
                )
            },
            text = {
                Text(
                    stringResource(Res.string.chat_options),
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                Column {
                    TextButton(onClick = {
                        onPinChat(managedChat.contactId, !managedChat.isPinned)
                        chatToManage = null
                    }) {
                        Text(
                            stringResource(
                                if (managedChat.isPinned) Res.string.unpin else Res.string.pin
                            ),
                            style = MaterialTheme.typography.labelLarge
                        )
                    }

                    TextButton(
                        onClick = {
                            onDeleteChat(managedChat.contactId)
                            chatToManage = null
                        },
                        colors = ButtonDefaults.textButtonColors(contentColor = Color.Red)
                    ) {
                        Text(
                            stringResource(Res.string.delete_chat),
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }
        )
    }
}
