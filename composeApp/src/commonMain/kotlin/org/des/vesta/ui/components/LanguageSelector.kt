package org.des.vesta.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Language
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.alexzhirkevich.cupertino.CupertinoButton
import io.github.alexzhirkevich.cupertino.CupertinoButtonDefaults
import io.github.alexzhirkevich.cupertino.CupertinoDropdownMenu
import io.github.alexzhirkevich.cupertino.CupertinoIcon
import io.github.alexzhirkevich.cupertino.CupertinoIconButton
import io.github.alexzhirkevich.cupertino.CupertinoText
import io.github.alexzhirkevich.cupertino.ExperimentalCupertinoApi
import io.github.alexzhirkevich.cupertino.CupertinoMenuScope
import io.github.alexzhirkevich.cupertino.MenuAction
import io.github.alexzhirkevich.cupertino.icons.CupertinoIcons
import io.github.alexzhirkevich.cupertino.icons.outlined.Character
import io.github.alexzhirkevich.cupertino.icons.outlined.Checkmark
import io.github.alexzhirkevich.cupertino.icons.outlined.ChevronDown
import io.github.alexzhirkevich.cupertino.theme.CupertinoTheme
import org.des.vesta.localization.appLanguageEndonym
import org.des.vesta.localization.appLanguageOptions
import org.des.vesta.resources.Res
import org.des.vesta.resources.language
import org.des.vesta.resources.language_system_default
import org.des.vesta.ui.theme.usesCupertinoUi
import org.jetbrains.compose.resources.stringResource

/**
 * Full-width language picker used by the settings dialog. Shows the current
 * language and opens a menu with every shipped locale plus "System default".
 */
@Composable
fun LanguageSelector(
    selectedTag: String?,
    onSelect: (String?) -> Unit,
    modifier: Modifier = Modifier
) {
    if (usesCupertinoUi()) {
        CupertinoLanguageSelector(
            selectedTag = selectedTag,
            onSelect = onSelect,
            modifier = modifier
        )
    } else {
    var expanded by remember { mutableStateOf(false) }
    val systemDefault = stringResource(Res.string.language_system_default)
    val selectedLabel = appLanguageEndonym(selectedTag) ?: systemDefault

    Box(modifier = modifier.fillMaxWidth()) {
        OutlinedButton(
            onClick = { expanded = true },
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(
                Icons.Default.Language,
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
        LanguageMenu(
            expanded = expanded,
            selectedTag = selectedTag,
            systemDefaultLabel = systemDefault,
            onDismiss = { expanded = false },
            onSelect = onSelect
        )
    }
    }
}

/**
 * Compact globe button with the same language menu, used on the sign-in screen
 * so the language can be changed before an account exists.
 */
@Composable
fun LanguageMenuButton(
    selectedTag: String?,
    onSelect: (String?) -> Unit,
    modifier: Modifier = Modifier
) {
    if (usesCupertinoUi()) {
        CupertinoLanguageMenuButton(
            selectedTag = selectedTag,
            onSelect = onSelect,
            modifier = modifier
        )
    } else {
    var expanded by remember { mutableStateOf(false) }
    val systemDefault = stringResource(Res.string.language_system_default)

    Box(modifier = modifier) {
        IconButton(onClick = { expanded = true }) {
            Icon(
                Icons.Default.Language,
                contentDescription = stringResource(Res.string.language)
            )
        }
        LanguageMenu(
            expanded = expanded,
            selectedTag = selectedTag,
            systemDefaultLabel = systemDefault,
            onDismiss = { expanded = false },
            onSelect = onSelect
        )
    }
    }
}

@Composable
private fun LanguageMenu(
    expanded: Boolean,
    selectedTag: String?,
    systemDefaultLabel: String,
    onDismiss: () -> Unit,
    onSelect: (String?) -> Unit
) {
    DropdownMenu(expanded = expanded, onDismissRequest = onDismiss) {
        appLanguageOptions.forEach { option ->
            val label = option.endonym ?: systemDefaultLabel
            DropdownMenuItem(
                text = { Text(label, style = MaterialTheme.typography.bodyLarge) },
                onClick = {
                    onDismiss()
                    if (option.tag != selectedTag) {
                        onSelect(option.tag)
                    }
                },
                trailingIcon = {
                    if (option.tag == selectedTag) {
                        Icon(Icons.Default.Check, contentDescription = null)
                    }
                }
            )
        }
    }
}


@OptIn(ExperimentalCupertinoApi::class)
@Composable
private fun CupertinoLanguageSelector(
    selectedTag: String?,
    onSelect: (String?) -> Unit,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }
    val systemDefault = stringResource(Res.string.language_system_default)
    val selectedLabel = appLanguageEndonym(selectedTag) ?: systemDefault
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
                    imageVector = CupertinoIcons.Outlined.Character,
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
            width = 260.dp
        ) {
            CupertinoLanguageMenuItems(
                selectedTag = selectedTag,
                systemDefaultLabel = systemDefault,
                onSelect = { tag ->
                    expanded = false
                    onSelect(tag)
                }
            )
        }
    }
}

@OptIn(ExperimentalCupertinoApi::class)
@Composable
private fun CupertinoLanguageMenuButton(
    selectedTag: String?,
    onSelect: (String?) -> Unit,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }
    val systemDefault = stringResource(Res.string.language_system_default)
    val scheme = CupertinoTheme.colorScheme
    val languageLabel = stringResource(Res.string.language)

    Box(modifier = modifier) {
        CupertinoIconButton(
            onClick = { expanded = true },
            colors = CupertinoButtonDefaults.plainButtonColors(contentColor = scheme.accent)
        ) {
            CupertinoIcon(
                imageVector = CupertinoIcons.Outlined.Character,
                contentDescription = languageLabel,
                modifier = Modifier.size(22.dp),
                tint = scheme.accent
            )
        }
        CupertinoDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            width = 230.dp
        ) {
            CupertinoLanguageMenuItems(
                selectedTag = selectedTag,
                systemDefaultLabel = systemDefault,
                onSelect = { tag ->
                    expanded = false
                    onSelect(tag)
                }
            )
        }
    }
}

@Composable
private fun CupertinoMenuScope.CupertinoLanguageMenuItems(
    selectedTag: String?,
    systemDefaultLabel: String,
    onSelect: (String?) -> Unit
) {
    appLanguageOptions.forEach { option ->
        val label = option.endonym ?: systemDefaultLabel
        val selected = option.tag == selectedTag
        MenuAction(
            onClick = { if (!selected) onSelect(option.tag) },
            title = {
                CupertinoText(
                    text = label,
                    style = CupertinoTheme.typography.body
                )
            },
            icon = {
                if (selected) {
                    CupertinoIcon(
                        imageVector = CupertinoIcons.Outlined.Checkmark,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                        tint = CupertinoTheme.colorScheme.accent
                    )
                }
            }
        )
    }
}
