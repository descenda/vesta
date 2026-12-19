package org.des.vesta.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.draw.clip
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Autorenew
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.des.vesta.di.AppGraph
import org.des.vesta.fonts.DynamicFontState
import org.des.vesta.fonts.MAX_PROFILE_BIO_LENGTH
import org.des.vesta.fonts.googleFontCatalog
import org.des.vesta.fonts.rememberDynamicFontFamily
import org.des.vesta.platform.SpeechModelState
import org.des.vesta.platform.compressImageToJpeg
import org.des.vesta.platform.getSystemContrastLevel
import org.des.vesta.platform.ioDispatcher
import org.des.vesta.platform.rememberImagePickerLauncher
import org.des.vesta.profile.normalizeProfileColorSeed
import org.des.vesta.profile.parseProfileColorSeed
import org.des.vesta.profile.profileColorSeeds
import org.des.vesta.profile.profilePalette
import org.des.vesta.resources.Res
import org.des.vesta.resources.accessibility_display
import org.des.vesta.resources.account_credentials
import org.des.vesta.resources.assigned_password
import org.des.vesta.resources.cancel
import org.des.vesta.resources.change_profile_picture
import org.des.vesta.resources.contrast_system_default
import org.des.vesta.resources.contrast_system_high
import org.des.vesta.resources.contrast_system_reduced
import org.des.vesta.resources.copy_password
import org.des.vesta.resources.copy_user_id
import org.des.vesta.resources.dark_mode
import org.des.vesta.resources.edit_photo
import org.des.vesta.resources.haptic_feedback
import org.des.vesta.resources.hide_password
import org.des.vesta.resources.high_contrast
import org.des.vesta.resources.id_copied_to_clipboard
import org.des.vesta.resources.image_processing_failed
import org.des.vesta.resources.language
import org.des.vesta.resources.language_supporting
import org.des.vesta.resources.link_warning
import org.des.vesta.resources.log_out
import org.des.vesta.resources.password_copied_to_clipboard
import org.des.vesta.resources.profile_banner
import org.des.vesta.resources.profile_banner_hint
import org.des.vesta.resources.profile_banner_preset_description
import org.des.vesta.resources.profile_bio
import org.des.vesta.resources.profile_bio_counter
import org.des.vesta.resources.profile_bio_placeholder
import org.des.vesta.resources.profile_change_banner
import org.des.vesta.resources.profile_color
import org.des.vesta.resources.profile_color_default
import org.des.vesta.resources.profile_color_hint
import org.des.vesta.resources.profile_color_seed_description
import org.des.vesta.resources.profile_customization
import org.des.vesta.resources.profile_font
import org.des.vesta.resources.profile_font_default
import org.des.vesta.resources.profile_font_failed
import org.des.vesta.resources.profile_font_hint
import org.des.vesta.resources.profile_font_loading
import org.des.vesta.resources.profile_font_retry
import org.des.vesta.resources.profile_remove_banner
import org.des.vesta.resources.reduce_motion
import org.des.vesta.resources.reduce_motion_supporting
import org.des.vesta.resources.rotate_now
import org.des.vesta.resources.rotate_password
import org.des.vesta.resources.rotate_password_message
import org.des.vesta.resources.rotate_password_title
import org.des.vesta.resources.save
import org.des.vesta.resources.seasonal_theme_active
import org.des.vesta.resources.seasonal_theme_none
import org.des.vesta.resources.seasonal_theme_off_supporting
import org.des.vesta.resources.seasonal_themes
import org.des.vesta.resources.seasonal_themes_supporting
import org.des.vesta.resources.settings
import org.des.vesta.resources.show_password
import org.des.vesta.resources.speech_model_cancel
import org.des.vesta.resources.speech_model_downloading
import org.des.vesta.resources.speech_model_failed
import org.des.vesta.resources.speech_model_install
import org.des.vesta.resources.speech_model_installing
import org.des.vesta.resources.speech_model_ready
import org.des.vesta.resources.speech_model_remove
import org.des.vesta.resources.speech_retry
import org.des.vesta.resources.speech_to_text
import org.des.vesta.resources.speech_to_text_supporting
import org.des.vesta.resources.sound_effects
import org.des.vesta.resources.text_scale
import org.des.vesta.resources.text_scale_large
import org.des.vesta.resources.text_scale_normal
import org.des.vesta.resources.text_scale_small
import org.des.vesta.resources.text_scale_xl
import org.des.vesta.resources.user_id
import org.des.vesta.resources.your_name
import org.des.vesta.ui.components.IdenticonAvatar
import org.des.vesta.ui.components.LanguageSelector
import org.des.vesta.ui.components.ProfileBanner
import org.des.vesta.ui.components.SeasonalThemeSelector
import org.des.vesta.ui.components.bannerPresetFor
import org.des.vesta.ui.components.bannerPresets
import org.des.vesta.ui.components.encodeBannerPreset
import org.des.vesta.ui.components.VestaButton
import org.des.vesta.ui.components.VestaCard
import org.des.vesta.ui.components.VestaTextField
import org.des.vesta.ui.components.formatScale
import org.des.vesta.ui.theme.SEASONAL_THEME_OFF
import org.des.vesta.ui.theme.resolveSeasonalTheme
import org.des.vesta.ui.theme.seasonalThemeName
import org.des.vesta.util.currentMonthNumber
import org.des.vesta.util.base64Encode
import org.des.vesta.viewmodel.MessengerViewModel
import org.jetbrains.compose.resources.stringResource

@Composable
fun SettingsDialog(
    viewModel: MessengerViewModel,
    onDismiss: () -> Unit,
    onShowMessage: (String) -> Unit
) {
    val myId by viewModel.myId.collectAsState()
    val myName by viewModel.userName.collectAsState()
    val myPassword by viewModel.myPassword.collectAsState()
    val myAvatar by viewModel.userAvatar.collectAsState()
    val myBio by viewModel.userBio.collectAsState()
    val myBanner by viewModel.userBanner.collectAsState()
    val myFont by viewModel.userFont.collectAsState()
    val myColor by viewModel.userColor.collectAsState()
    val isDarkMode by viewModel.isDarkMode.collectAsState()
    val showLinkWarning by viewModel.showLinkWarning.collectAsState()
    val fontMultiplier by viewModel.fontSizeMultiplier.collectAsState()
    val highContrast by viewModel.highContrast.collectAsState()
    val reduceMotion by viewModel.reduceMotion.collectAsState()
    val hapticEnabled by viewModel.hapticEnabled.collectAsState()
    val soundEnabled by viewModel.soundEnabled.collectAsState()
    val appLanguageTag by viewModel.appLanguageTag.collectAsState()
    val seasonalThemePreference by viewModel.seasonalThemePreference.collectAsState()
    val speechModelState by AppGraph.speechToText.modelState.collectAsState()
    val currentMonth = remember { currentMonthNumber() }
    val activeSeasonalTheme = remember(seasonalThemePreference, currentMonth) {
        resolveSeasonalTheme(seasonalThemePreference, currentMonth)
    }
    // Force dialog to fill available screen height on mobile
    val dialogModifier = remember { Modifier.fillMaxSize() }

    var tempName by remember { mutableStateOf(myName) }
    var tempBio by remember(myBio) { mutableStateOf(myBio.orEmpty()) }
    var tempBanner by remember(myBanner) { mutableStateOf(myBanner?.takeIf { it.isNotBlank() }) }
    var tempFont by remember(myFont) { mutableStateOf(myFont?.takeIf { it.isNotBlank() }) }
    var tempColor by remember(myColor) { mutableStateOf(normalizeProfileColorSeed(myColor)) }
    var fontRetryToken by remember { mutableStateOf(0) }
    var showPassword by remember { mutableStateOf(false) }
    var showRotateConfirm by remember { mutableStateOf(false) }

    val clipboardManager = LocalClipboardManager.current
    val scope = rememberCoroutineScope()

    // Pre-resolve strings used from non-composable callbacks.
    val imageFailedText = stringResource(Res.string.image_processing_failed)
    val idCopiedText = stringResource(Res.string.id_copied_to_clipboard)
    val passwordCopiedText = stringResource(Res.string.password_copied_to_clipboard)
    val changePictureText = stringResource(Res.string.change_profile_picture)
    val systemContrast = getSystemContrastLevel()

    val pfpLauncher = rememberImagePickerLauncher { bytes ->
        scope.launch {
            val jpeg = withContext(ioDispatcher) {
                compressImageToJpeg(bytes, maxDimension = 300, quality = 70)
            }
            if (jpeg != null) {
                viewModel.updateAvatar(base64Encode(jpeg))
            } else {
                onShowMessage(imageFailedText)
            }
        }
    }

    val bannerLauncher = rememberImagePickerLauncher { bytes ->
        scope.launch {
            val jpeg = withContext(ioDispatcher) {
                compressImageToJpeg(bytes, maxDimension = 720, quality = 60)
            }
            if (jpeg != null) {
                tempBanner = base64Encode(jpeg)
            } else {
                onShowMessage(imageFailedText)
            }
        }
    }

    val fontPreviewState = rememberDynamicFontFamily(
        fontKey = tempFont,
        repository = AppGraph.googleFonts,
        attempt = fontRetryToken
    )
    val previewPalette = remember(tempColor, isDarkMode) {
        profilePalette(tempColor, isDarkMode)
    }
    val bioPreviewText = tempBio.ifBlank {
        stringResource(Res.string.profile_bio_placeholder)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = dialogModifier,
        title = {
            Text(
                stringResource(Res.string.settings),
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Profile avatar & name
                Box(
                    modifier = Modifier
                        .size(90.dp)
                        .clickable { pfpLauncher() }
                        .semantics { contentDescription = changePictureText }
                ) {
                    IdenticonAvatar(
                        id = myId,
                        name = myName,
                        size = 90.dp,
                        avatarBase64 = myAvatar
                    )
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .background(MaterialTheme.colorScheme.primary, CircleShape)
                            .padding(6.dp)
                    ) {
                        Icon(
                            Icons.Default.Edit,
                            contentDescription = stringResource(Res.string.edit_photo),
                            modifier = Modifier.size(16.dp),
                            tint = MaterialTheme.colorScheme.onPrimary
                        )
                    }
                }

                VestaTextField(
                    value = tempName,
                    onValueChange = { tempName = it },
                    label = {
                        Text(
                            stringResource(Res.string.your_name),
                            style = MaterialTheme.typography.labelMedium
                        )
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                HorizontalDivider()

                // Profile customization section
                Text(
                    stringResource(Res.string.profile_customization),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary
                )

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        stringResource(Res.string.profile_color),
                        style = MaterialTheme.typography.titleSmall
                    )
                    Text(
                        stringResource(Res.string.profile_color_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val defaultColorDescription = stringResource(Res.string.profile_color_default)
                        val isDefaultColorSelected = tempColor == null
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .border(
                                    if (isDefaultColorSelected) 3.dp else 1.dp,
                                    if (isDefaultColorSelected) {
                                        MaterialTheme.colorScheme.onSurface
                                    } else {
                                        MaterialTheme.colorScheme.outlineVariant
                                    },
                                    CircleShape
                                )
                                .padding(4.dp)
                                .clip(CircleShape)
                                .background(
                                    Brush.linearGradient(
                                        listOf(
                                            MaterialTheme.colorScheme.primaryContainer,
                                            MaterialTheme.colorScheme.tertiaryContainer
                                        )
                                    )
                                )
                                .clickable { tempColor = null }
                                .semantics { contentDescription = defaultColorDescription }
                        )
                        profileColorSeeds.forEachIndexed { index, seed ->
                            val normalizedSeed = normalizeProfileColorSeed(seed)
                            val selected = tempColor == normalizedSeed
                            val swatchColor = parseProfileColorSeed(seed) ?: Color.Unspecified
                            val description = stringResource(
                                Res.string.profile_color_seed_description,
                                index + 1
                            )
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .border(
                                        if (selected) 3.dp else 1.dp,
                                        if (selected) {
                                            MaterialTheme.colorScheme.onSurface
                                        } else {
                                            MaterialTheme.colorScheme.outlineVariant
                                        },
                                        CircleShape
                                    )
                                    .padding(4.dp)
                                    .clip(CircleShape)
                                    .background(swatchColor)
                                    .clickable { tempColor = normalizedSeed }
                                    .semantics { contentDescription = description }
                            )
                        }
                    }

                    Text(
                        stringResource(Res.string.profile_banner),
                        style = MaterialTheme.typography.titleSmall
                    )
                    ProfileBanner(
                        banner = tempBanner,
                        colorSeed = tempColor,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(92.dp),
                        shape = RoundedCornerShape(12.dp),
                        contentDescription = stringResource(Res.string.profile_banner)
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        VestaButton(
                            onClick = { bannerLauncher() },
                            modifier = Modifier
                                .weight(1f)
                                .height(40.dp)
                        ) {
                            Text(
                                stringResource(Res.string.profile_change_banner),
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                        if (tempBanner != null) {
                            TextButton(onClick = { tempBanner = null }) {
                                Text(
                                    stringResource(Res.string.profile_remove_banner),
                                    style = MaterialTheme.typography.labelMedium
                                )
                            }
                        }
                    }
                    Text(
                        stringResource(Res.string.profile_banner_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        bannerPresets.forEachIndexed { index, preset ->
                            val selected = bannerPresetFor(tempBanner)?.id == preset.id
                            val presetShape = RoundedCornerShape(8.dp)
                            val description = stringResource(
                                Res.string.profile_banner_preset_description,
                                index + 1
                            )
                            Box(
                                modifier = Modifier
                                    .size(width = 44.dp, height = 30.dp)
                                    .clip(presetShape)
                                    .background(Brush.linearGradient(colors = preset.colors))
                                    .then(
                                        if (selected) {
                                            Modifier.border(
                                                2.dp,
                                                MaterialTheme.colorScheme.primary,
                                                presetShape
                                            )
                                        } else {
                                            Modifier
                                        }
                                    )
                                    .clickable { tempBanner = encodeBannerPreset(preset.id) }
                                    .semantics { contentDescription = description }
                            )
                        }
                    }

                    VestaTextField(
                        value = tempBio,
                        onValueChange = { tempBio = it.take(MAX_PROFILE_BIO_LENGTH) },
                        label = {
                            Text(
                                stringResource(Res.string.profile_bio),
                                style = MaterialTheme.typography.labelMedium
                            )
                        },
                        placeholder = {
                            Text(
                                stringResource(Res.string.profile_bio_placeholder),
                                style = MaterialTheme.typography.bodyMedium
                            )
                        },
                        singleLine = false,
                        maxLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text(
                        stringResource(
                            Res.string.profile_bio_counter,
                            tempBio.length,
                            MAX_PROFILE_BIO_LENGTH
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.End,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Text(
                        stringResource(Res.string.profile_font),
                        style = MaterialTheme.typography.titleSmall
                    )
                    Text(
                        stringResource(Res.string.profile_font_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = tempFont.isNullOrBlank(),
                            onClick = {
                                tempFont = null
                                fontRetryToken++
                            },
                            label = {
                                Text(
                                    stringResource(Res.string.profile_font_default),
                                    style = MaterialTheme.typography.labelMedium
                                )
                            }
                        )
                        googleFontCatalog.forEach { option ->
                            FilterChip(
                                selected = tempFont == option.key,
                                onClick = {
                                    tempFont = option.key
                                    fontRetryToken++
                                },
                                label = {
                                    Text(
                                        option.displayName,
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                }
                            )
                        }
                    }
                    val previewFamily = (fontPreviewState as? DynamicFontState.Loaded)?.family
                    val previewContentColor = previewPalette?.onContainer
                        ?: MaterialTheme.colorScheme.onSurface
                    VestaCard(
                        modifier = Modifier.fillMaxWidth(),
                        containerColor = previewPalette?.container
                            ?: MaterialTheme.colorScheme.surfaceContainerLow
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            when (fontPreviewState) {
                                DynamicFontState.Loading -> Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(16.dp),
                                        strokeWidth = 2.dp
                                    )
                                    Text(
                                        stringResource(Res.string.profile_font_loading),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = previewContentColor
                                    )
                                }

                                DynamicFontState.Failed -> {
                                    Text(
                                        stringResource(Res.string.profile_font_failed),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.error
                                    )
                                    TextButton(onClick = { fontRetryToken++ }) {
                                        Text(
                                            stringResource(Res.string.profile_font_retry),
                                            style = MaterialTheme.typography.labelMedium
                                        )
                                    }
                                }

                                else -> Unit
                            }
                            Text(
                                text = bioPreviewText,
                                style = MaterialTheme.typography.bodyMedium,
                                fontFamily = previewFamily,
                                color = previewContentColor
                            )
                        }
                    }
                }

                HorizontalDivider()

                // Account credentials section
                Text(
                    stringResource(Res.string.account_credentials),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            stringResource(Res.string.user_id),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            myId,
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    IconButton(onClick = {
                        clipboardManager.setText(AnnotatedString(myId))
                        onShowMessage(idCopiedText)
                    }) {
                        Icon(
                            Icons.Default.ContentCopy,
                            contentDescription = stringResource(Res.string.copy_user_id)
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            stringResource(Res.string.assigned_password),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            if (showPassword) myPassword else "••••••••",
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Row {
                        IconButton(onClick = { showPassword = !showPassword }) {
                            Icon(
                                if (showPassword) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                                contentDescription = stringResource(
                                    if (showPassword) {
                                        Res.string.hide_password
                                    } else {
                                        Res.string.show_password
                                    }
                                )
                            )
                        }
                        IconButton(onClick = {
                            clipboardManager.setText(AnnotatedString(myPassword))
                            onShowMessage(passwordCopiedText)
                        }) {
                            Icon(
                                Icons.Default.ContentCopy,
                                contentDescription = stringResource(Res.string.copy_password)
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    VestaButton(
                        onClick = { showRotateConfirm = true },
                        modifier = Modifier.weight(1f).height(40.dp)
                    ) {
                        Icon(
                            Icons.Default.Autorenew,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            stringResource(Res.string.rotate_password),
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    TextButton(
                        onClick = {
                            viewModel.logout()
                            onDismiss()
                        },
                        colors = ButtonDefaults.textButtonColors(contentColor = Color.Red)
                    ) {
                        Text(
                            stringResource(Res.string.log_out),
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                }

                HorizontalDivider()

                // Language section
                Text(
                    stringResource(Res.string.language),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary
                )

                LanguageSelector(
                    selectedTag = appLanguageTag,
                    onSelect = { viewModel.setAppLanguage(it) }
                )

                Text(
                    stringResource(Res.string.language_supporting),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                HorizontalDivider()

                // Seasonal themes section
                Text(
                    stringResource(Res.string.seasonal_themes),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary
                )

                Text(
                    stringResource(Res.string.seasonal_themes_supporting),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                SeasonalThemeSelector(
                    selectedPreference = seasonalThemePreference,
                    onSelect = { viewModel.setSeasonalThemePreference(it) }
                )

                val seasonalStatus = when {
                    seasonalThemePreference == SEASONAL_THEME_OFF ->
                        stringResource(Res.string.seasonal_theme_off_supporting)
                    activeSeasonalTheme != null -> stringResource(
                        Res.string.seasonal_theme_active,
                        seasonalThemeName(activeSeasonalTheme)
                    )
                    else -> stringResource(Res.string.seasonal_theme_none)
                }
                Text(
                    seasonalStatus,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                HorizontalDivider()

                // Accessibility & preferences section
                Text(
                    stringResource(Res.string.accessibility_display),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary
                )

                SwitchRow(
                    label = stringResource(Res.string.dark_mode),
                    checked = isDarkMode,
                    onCheckedChange = { viewModel.toggleTheme(it) }
                )
                SwitchRow(
                    label = stringResource(Res.string.high_contrast),
                    supportingText = stringResource(
                        when {
                            systemContrast >= 0.99f -> Res.string.contrast_system_high
                            systemContrast <= -0.99f -> Res.string.contrast_system_reduced
                            else -> Res.string.contrast_system_default
                        }
                    ),
                    checked = highContrast,
                    onCheckedChange = { viewModel.setHighContrast(it) }
                )
                SwitchRow(
                    label = stringResource(Res.string.reduce_motion),
                    supportingText = stringResource(Res.string.reduce_motion_supporting),
                    checked = reduceMotion,
                    onCheckedChange = { viewModel.setReduceMotion(it) }
                )
                SwitchRow(
                    label = stringResource(Res.string.haptic_feedback),
                    checked = hapticEnabled,
                    onCheckedChange = { viewModel.setHapticEnabled(it) }
                )
                SwitchRow(
                    label = stringResource(Res.string.sound_effects),
                    checked = soundEnabled,
                    onCheckedChange = { viewModel.setSoundEnabled(it) }
                )
                SwitchRow(
                    label = stringResource(Res.string.link_warning),
                    checked = showLinkWarning,
                    onCheckedChange = { viewModel.toggleLinkWarning(it) }
                )

                Column(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        stringResource(Res.string.text_scale, formatScale(fontMultiplier)),
                        style = MaterialTheme.typography.bodyLarge
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = fontMultiplier == 0.9f,
                            onClick = { viewModel.setFontSizeMultiplier(0.9f) },
                            label = { Text(stringResource(Res.string.text_scale_small)) }
                        )
                        FilterChip(
                            selected = fontMultiplier == 1.0f,
                            onClick = { viewModel.setFontSizeMultiplier(1.0f) },
                            label = { Text(stringResource(Res.string.text_scale_normal)) }
                        )
                        FilterChip(
                            selected = fontMultiplier == 1.15f,
                            onClick = { viewModel.setFontSizeMultiplier(1.15f) },
                            label = { Text(stringResource(Res.string.text_scale_large)) }
                        )
                        FilterChip(
                            selected = fontMultiplier == 1.3f,
                            onClick = { viewModel.setFontSizeMultiplier(1.3f) },
                            label = { Text(stringResource(Res.string.text_scale_xl)) }
                        )
                    }
                }

                HorizontalDivider()

                // On-device speech-to-text model management
                Text(
                    stringResource(Res.string.speech_to_text),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    stringResource(Res.string.speech_to_text_supporting),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                when (val state = speechModelState) {
                    SpeechModelState.NotInstalled -> {
                        VestaButton(
                            onClick = { AppGraph.speechToText.installWhisperTiny() },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(40.dp)
                        ) {
                            Text(
                                stringResource(Res.string.speech_model_install),
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                    }

                    is SpeechModelState.Downloading -> {
                        val totalBytes = state.totalBytes.coerceAtLeast(1L)
                        val progress =
                            (state.downloadedBytes.toFloat() / totalBytes.toFloat())
                                .coerceIn(0f, 1f)
                        val percent = (progress * 100f).toInt().coerceIn(0, 100)
                        LinearProgressIndicator(
                            progress = { progress },
                            modifier = Modifier.fillMaxWidth()
                        )
                        Text(
                            stringResource(Res.string.speech_model_downloading, percent),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        TextButton(onClick = {
                            scope.launch {
                                withContext(ioDispatcher) {
                                    AppGraph.speechToText.removeModel()
                                }
                            }
                        }) {
                            Text(
                                stringResource(Res.string.speech_model_cancel),
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                    }

                    SpeechModelState.Installing -> {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp
                            )
                            Text(
                                stringResource(Res.string.speech_model_installing),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(onClick = {
                                scope.launch {
                                    withContext(ioDispatcher) {
                                        AppGraph.speechToText.removeModel()
                                    }
                                }
                            }) {
                                Text(
                                    stringResource(Res.string.cancel),
                                    style = MaterialTheme.typography.labelMedium
                                )
                            }
                        }
                    }

                    SpeechModelState.Ready -> {
                        Text(
                            stringResource(Res.string.speech_model_ready),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        TextButton(onClick = {
                            scope.launch {
                                withContext(ioDispatcher) {
                                    AppGraph.speechToText.removeModel()
                                }
                            }
                        }) {
                            Text(
                                stringResource(Res.string.speech_model_remove),
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                    }

                    SpeechModelState.Failed -> {
                        Text(
                            stringResource(Res.string.speech_model_failed),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                        VestaButton(
                            onClick = { AppGraph.speechToText.installWhisperTiny() },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(40.dp)
                        ) {
                            Text(
                                stringResource(Res.string.speech_retry),
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            VestaButton(onClick = {
                viewModel.updateProfile(tempName, tempBio, tempBanner, tempFont, tempColor)
                onDismiss()
            }) {
                Text(
                    stringResource(Res.string.save),
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    )

    if (showRotateConfirm) {
        AlertDialog(
            onDismissRequest = { showRotateConfirm = false },
            title = {
                Text(
                    stringResource(Res.string.rotate_password_title),
                    style = MaterialTheme.typography.titleLarge
                )
            },
            text = {
                Text(
                    stringResource(Res.string.rotate_password_message),
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                VestaButton(onClick = {
                    viewModel.rotatePassword()
                    showRotateConfirm = false
                }) {
                    Text(
                        stringResource(Res.string.rotate_now),
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showRotateConfirm = false }) {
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
private fun SwitchRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    supportingText: String? = null
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(label, style = MaterialTheme.typography.bodyLarge)
            if (supportingText != null) {
                Text(
                    supportingText,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
