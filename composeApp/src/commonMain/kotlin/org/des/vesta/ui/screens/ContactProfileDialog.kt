package org.des.vesta.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import org.des.vesta.data.Chat
import org.des.vesta.di.AppGraph
import org.des.vesta.fonts.DynamicFontState
import org.des.vesta.fonts.rememberDynamicFontFamily
import org.des.vesta.profile.profilePalette
import org.des.vesta.resources.Res
import org.des.vesta.resources.close
import org.des.vesta.resources.id_label
import org.des.vesta.resources.pending
import org.des.vesta.resources.profile_banner
import org.des.vesta.resources.profile_bio
import org.des.vesta.resources.profile_no_bio
import org.des.vesta.resources.profile_title
import org.des.vesta.resources.secure_tunnel
import org.des.vesta.ui.components.IdenticonAvatar
import org.des.vesta.ui.components.ProfileBanner
import org.des.vesta.ui.components.VestaButton
import org.des.vesta.ui.theme.LocalDarkTheme
import org.jetbrains.compose.resources.stringResource

/**
 * Discord-style profile card for a contact: banner, avatar, display name and a
 * bio card tinted by the contact's color seed and rendered in their chosen
 * Google Font. The custom font is intentionally scoped to the bio text only.
 */
@Composable
fun ContactProfileDialog(
    chat: Chat,
    contactId: String,
    onDismiss: () -> Unit
) {
    val fontState = rememberDynamicFontFamily(chat.font, AppGraph.googleFonts)
    val bioFontFamily = (fontState as? DynamicFontState.Loaded)?.family
    val darkTheme = LocalDarkTheme.current
    val palette = remember(chat.color, darkTheme) { profilePalette(chat.color, darkTheme) }
    val displayName = chat.displayName ?: contactId
    val bio = chat.bio?.takeIf { it.isNotBlank() }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                stringResource(Res.string.profile_title),
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                ProfileBanner(
                    banner = chat.banner,
                    colorSeed = chat.color,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(110.dp),
                    shape = RoundedCornerShape(14.dp),
                    contentDescription = stringResource(Res.string.profile_banner)
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    val accent = palette?.accent
                    if (accent != null) {
                        Box(
                            modifier = Modifier
                                .background(accent, CircleShape)
                                .padding(3.dp)
                        ) {
                            IdenticonAvatar(
                                id = contactId,
                                name = chat.displayName,
                                size = 58.dp,
                                avatarBase64 = chat.avatar
                            )
                        }
                    } else {
                        IdenticonAvatar(
                            id = contactId,
                            name = chat.displayName,
                            size = 64.dp,
                            avatarBase64 = chat.avatar
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = displayName,
                            style = MaterialTheme.typography.titleLarge,
                            maxLines = 2
                        )
                        Text(
                            text = stringResource(Res.string.id_label, contactId),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = stringResource(
                                if (chat.status == "active") {
                                    Res.string.secure_tunnel
                                } else {
                                    Res.string.pending
                                }
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(
                            palette?.container
                                ?: MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
                        )
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        stringResource(Res.string.profile_bio),
                        style = MaterialTheme.typography.titleSmall,
                        color = palette?.onContainer ?: MaterialTheme.colorScheme.primary
                    )
                    if (bio != null) {
                        Text(
                            text = bio,
                            style = MaterialTheme.typography.bodyMedium,
                            fontFamily = bioFontFamily,
                            color = palette?.onContainer ?: MaterialTheme.colorScheme.onSurface
                        )
                    } else {
                        Text(
                            text = stringResource(Res.string.profile_no_bio),
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette?.onContainer ?: MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        },
        confirmButton = {
            VestaButton(onClick = onDismiss) {
                Text(
                    stringResource(Res.string.close),
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    )
}
