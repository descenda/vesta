package org.des.vesta.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.alexzhirkevich.cupertino.CupertinoButton
import io.github.alexzhirkevich.cupertino.CupertinoButtonDefaults
import io.github.alexzhirkevich.cupertino.CupertinoDropdownMenu
import io.github.alexzhirkevich.cupertino.CupertinoIcon
import io.github.alexzhirkevich.cupertino.CupertinoMenuScope
import io.github.alexzhirkevich.cupertino.CupertinoText
import io.github.alexzhirkevich.cupertino.ExperimentalCupertinoApi
import io.github.alexzhirkevich.cupertino.MenuAction
import io.github.alexzhirkevich.cupertino.icons.CupertinoIcons
import io.github.alexzhirkevich.cupertino.icons.outlined.ChevronDown
import io.github.alexzhirkevich.cupertino.icons.outlined.Checkmark
import io.github.alexzhirkevich.cupertino.icons.outlined.Paintpalette
import io.github.alexzhirkevich.cupertino.theme.CupertinoTheme
import org.des.vesta.resources.Res
import org.des.vesta.resources.seasonal_theme_automatic
import org.des.vesta.resources.seasonal_theme_off
import org.des.vesta.ui.theme.SEASONAL_THEME_AUTO
import org.des.vesta.ui.theme.SEASONAL_THEME_OFF
import org.des.vesta.ui.theme.SeasonalTheme
import org.des.vesta.ui.theme.normalizeSeasonalThemePreference
import org.des.vesta.ui.theme.seasonalThemeDescription
import org.des.vesta.ui.theme.seasonalThemeForId
import org.des.vesta.ui.theme.seasonalThemeName
import org.des.vesta.ui.theme.usesCupertinoUi
import org.jetbrains.compose.resources.stringResource

/**
 * Full-width seasonal theme picker. Automatic follows the current month, Off
 * disables seasonal colors, and selecting a theme previews it immediately.
 */
@Composable
fun SeasonalThemeSelector(
    selectedPreference: String,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    if (usesCupertinoUi()) {
        CupertinoSeasonalThemeSelector(
            selectedPreference = selectedPreference,
            onSelect = onSelect,
            modifier = modifier
        )
    } else {
    var expanded by remember { mutableStateOf(false) }
    val normalized = normalizeSeasonalThemePreference(selectedPreference)
    val automaticLabel = stringResource(Res.string.seasonal_theme_automatic)
    val offLabel = stringResource(Res.string.seasonal_theme_off)
    val selectedTheme = seasonalThemeForId(normalized)
    val selectedLabel = when {
        selectedTheme != null -> seasonalThemeName(selectedTheme)
        normalized == SEASONAL_THEME_OFF -> offLabel
        else -> automaticLabel
    }

    Box(modifier = modifier.fillMaxWidth()) {
        OutlinedButton(
            onClick = { expanded = true },
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(
                Icons.Default.Palette,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(10.dp))
            Text(
                text = selectedLabel,
                modifier = Modifier.weight(1f),
                textAlign = TextAlign.Start,
                style = MaterialTheme.typography.bodyLarge
            )
            Icon(Icons.Default.ArrowDropDown, contentDescription = null)
        }

        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            modifier = Modifier.widthIn(min = 260.dp, max = 360.dp)
        ) {
            DropdownMenuItem(
                text = { Text(automaticLabel, style = MaterialTheme.typography.bodyLarge) },
                onClick = {
                    expanded = false
                    if (normalized != SEASONAL_THEME_AUTO) onSelect(SEASONAL_THEME_AUTO)
                },
                trailingIcon = {
                    if (normalized == SEASONAL_THEME_AUTO) {
                        Icon(Icons.Default.Check, contentDescription = null)
                    }
                }
            )
            DropdownMenuItem(
                text = { Text(offLabel, style = MaterialTheme.typography.bodyLarge) },
                onClick = {
                    expanded = false
                    if (normalized != SEASONAL_THEME_OFF) onSelect(SEASONAL_THEME_OFF)
                },
                trailingIcon = {
                    if (normalized == SEASONAL_THEME_OFF) {
                        Icon(Icons.Default.Check, contentDescription = null)
                    }
                }
            )
            SeasonalTheme.entries.forEach { theme ->
                DropdownMenuItem(
                    text = {
                        Column {
                            Text(
                                text = seasonalThemeName(theme),
                                style = MaterialTheme.typography.bodyLarge
                            )
                            Text(
                                text = seasonalThemeDescription(theme),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    },
                    onClick = {
                        expanded = false
                        if (normalized != theme.id) onSelect(theme.id)
                    },
                    leadingIcon = {
                        Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                            val colors = if (theme.usesMonetColors) {
                                listOf(
                                    MaterialTheme.colorScheme.primary,
                                    MaterialTheme.colorScheme.secondary,
                                    MaterialTheme.colorScheme.tertiary
                                )
                            } else {
                                listOf(
                                    theme.primarySeed,
                                    theme.secondarySeed,
                                    theme.tertiarySeed
                                )
                            }
                            colors.forEach { seed ->
                                Box(
                                    modifier = Modifier
                                        .size(9.dp)
                                        .clip(CircleShape)
                                        .background(seed)
                                )
                            }
                        }
                    },
                    trailingIcon = {
                        if (normalized == theme.id) {
                            Icon(Icons.Default.Check, contentDescription = null)
                        }
                    }
                )
            }
        }
    }
    }
}

@OptIn(ExperimentalCupertinoApi::class)
@Composable
private fun CupertinoSeasonalThemeSelector(
    selectedPreference: String,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }
    val normalized = normalizeSeasonalThemePreference(selectedPreference)
    val automaticLabel = stringResource(Res.string.seasonal_theme_automatic)
    val offLabel = stringResource(Res.string.seasonal_theme_off)
    val selectedTheme = seasonalThemeForId(normalized)
    val selectedLabel = when {
        selectedTheme != null -> seasonalThemeName(selectedTheme)
        normalized == SEASONAL_THEME_OFF -> offLabel
        else -> automaticLabel
    }
    val scheme = CupertinoTheme.colorScheme

    Box(modifier = modifier.fillMaxWidth()) {
        CupertinoButton(
            onClick = { expanded = true },
            modifier = Modifier.fillMaxWidth(),
            shape = CupertinoTheme.shapes.medium,
            colors = CupertinoButtonDefaults.tintedButtonColors(
                contentColor = scheme.label,
                containerColor = scheme.secondarySystemBackground
            ),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                CupertinoIcon(
                    imageVector = CupertinoIcons.Outlined.Paintpalette,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                    tint = scheme.accent
                )
                CupertinoText(
                    text = selectedLabel,
                    modifier = Modifier.weight(1f),
                    style = CupertinoTheme.typography.body,
                    color = scheme.label,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                CupertinoIcon(
                    imageVector = CupertinoIcons.Outlined.ChevronDown,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                    tint = scheme.secondaryLabel
                )
            }
        }

        CupertinoDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            width = 300.dp
        ) {
            CupertinoThemeMenuItem(
                label = automaticLabel,
                description = null,
                selected = normalized == SEASONAL_THEME_AUTO,
                swatches = emptyList(),
                onClick = {
                    expanded = false
                    if (normalized != SEASONAL_THEME_AUTO) onSelect(SEASONAL_THEME_AUTO)
                }
            )
            CupertinoThemeMenuItem(
                label = offLabel,
                description = null,
                selected = normalized == SEASONAL_THEME_OFF,
                swatches = emptyList(),
                onClick = {
                    expanded = false
                    if (normalized != SEASONAL_THEME_OFF) onSelect(SEASONAL_THEME_OFF)
                }
            )
            SeasonalTheme.entries.forEach { theme ->
                val colors = if (theme.usesMonetColors) {
                    listOf(
                        MaterialTheme.colorScheme.primary,
                        MaterialTheme.colorScheme.secondary,
                        MaterialTheme.colorScheme.tertiary
                    )
                } else {
                    listOf(theme.primarySeed, theme.secondarySeed, theme.tertiarySeed)
                }
                CupertinoThemeMenuItem(
                    label = seasonalThemeName(theme),
                    description = seasonalThemeDescription(theme),
                    selected = normalized == theme.id,
                    swatches = colors,
                    onClick = {
                        expanded = false
                        if (normalized != theme.id) onSelect(theme.id)
                    }
                )
            }
        }
    }
}

@Composable
private fun CupertinoMenuScope.CupertinoThemeMenuItem(
    label: String,
    description: String?,
    selected: Boolean,
    swatches: List<androidx.compose.ui.graphics.Color>,
    onClick: () -> Unit
) {
    val scheme = CupertinoTheme.colorScheme
    MenuAction(
        onClick = onClick,
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (swatches.isNotEmpty()) {
                        Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                            swatches.forEach { seed ->
                                Box(
                                    modifier = Modifier
                                        .size(9.dp)
                                        .clip(CircleShape)
                                        .background(seed)
                                )
                            }
                        }
                    }
                    CupertinoText(
                        text = label,
                        style = CupertinoTheme.typography.body,
                        color = scheme.label
                    )
                }
                if (description != null) {
                    CupertinoText(
                        text = description,
                        style = CupertinoTheme.typography.caption1,
                        color = scheme.secondaryLabel,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        },
        icon = {
            if (selected) {
                CupertinoIcon(
                    imageVector = CupertinoIcons.Outlined.Checkmark,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                    tint = scheme.accent
                )
            }
        }
    )
}
