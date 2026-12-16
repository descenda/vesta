package org.des.vesta.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.LocalContentColor as MaterialLocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.contentColorFor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import io.github.alexzhirkevich.cupertino.CupertinoBorderedTextField
import io.github.alexzhirkevich.cupertino.CupertinoButton
import io.github.alexzhirkevich.cupertino.CupertinoButtonDefaults
import io.github.alexzhirkevich.cupertino.CupertinoButtonSize
import io.github.alexzhirkevich.cupertino.CupertinoIcon
import io.github.alexzhirkevich.cupertino.CupertinoIconButton
import io.github.alexzhirkevich.cupertino.CupertinoSurface
import io.github.alexzhirkevich.cupertino.CupertinoTextFieldColors
import io.github.alexzhirkevich.cupertino.CupertinoTextFieldDefaults
import io.github.alexzhirkevich.cupertino.ExperimentalCupertinoApi
import io.github.alexzhirkevich.cupertino.theme.CupertinoTheme

/**
 * Shared Cupertino-styled input colors. Surfaces use the grouped background
 * roles so fields sit on white/dark grouped panels and labels follow the
 * contrast-aware Cupertino label hierarchy.
 */
@Composable
internal fun vestaCupertinoTextFieldColors(): CupertinoTextFieldColors {
    val scheme = CupertinoTheme.colorScheme
    return CupertinoTextFieldDefaults.colors(
        focusedTextColor = scheme.label,
        unfocusedTextColor = scheme.label,
        disabledTextColor = scheme.tertiaryLabel,
        errorTextColor = MaterialTheme.colorScheme.error,
        focusedContainerColor = scheme.secondarySystemBackground,
        unfocusedContainerColor = scheme.secondarySystemBackground,
        disabledContainerColor = scheme.tertiarySystemFill,
        errorContainerColor = scheme.secondarySystemBackground,
        cursorColor = scheme.accent,
        errorCursorColor = MaterialTheme.colorScheme.error,
        focusedBorderColor = scheme.accent,
        unfocusedBorderColor = scheme.separator,
        disabledBorderColor = scheme.separator,
        errorBorderColor = MaterialTheme.colorScheme.error,
        focusedLeadingIconColor = scheme.secondaryLabel,
        unfocusedLeadingIconColor = scheme.secondaryLabel,
        disabledLeadingIconColor = scheme.tertiaryLabel,
        errorLeadingIconColor = MaterialTheme.colorScheme.error,
        focusedTrailingIconColor = scheme.secondaryLabel,
        unfocusedTrailingIconColor = scheme.secondaryLabel,
        disabledTrailingIconColor = scheme.tertiaryLabel,
        errorTrailingIconColor = MaterialTheme.colorScheme.error,
        focusedPlaceholderColor = scheme.placeholderText,
        unfocusedPlaceholderColor = scheme.placeholderText,
        disabledPlaceholderColor = scheme.tertiaryLabel,
        errorPlaceholderColor = scheme.placeholderText
    )
}

@Composable
internal fun CupertinoVestaTextField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier,
    placeholder: @Composable (() -> Unit)?,
    label: @Composable (() -> Unit)?,
    leadingIcon: @Composable (() -> Unit)?,
    trailingIcon: @Composable (() -> Unit)?,
    singleLine: Boolean,
    maxLines: Int,
    visualTransformation: VisualTransformation,
    keyboardOptions: KeyboardOptions,
    keyboardActions: KeyboardActions,
    shape: Shape
) {
    val scheme = CupertinoTheme.colorScheme
    val fieldShape = if (shape == RoundedCornerShape(12.dp)) {
        CupertinoTheme.shapes.medium
    } else {
        shape
    }
    Column(modifier = modifier) {
        if (label != null) {
            CompositionLocalProvider(MaterialLocalContentColor provides scheme.secondaryLabel) {
                label()
            }
            Spacer(Modifier.height(4.dp))
        }
        CompositionLocalProvider(MaterialLocalContentColor provides scheme.label) {
            CupertinoBorderedTextField(
                value = value,
                onValueChange = onValueChange,
                modifier = Modifier.fillMaxWidth(),
                textStyle = CupertinoTheme.typography.body.copy(color = scheme.label),
                placeholder = placeholder?.let { content ->
                    @Composable {
                        CompositionLocalProvider(
                            MaterialLocalContentColor provides scheme.placeholderText
                        ) {
                            content()
                        }
                    }
                },
                leadingIcon = leadingIcon?.let { content ->
                    @Composable {
                        CompositionLocalProvider(
                            MaterialLocalContentColor provides scheme.secondaryLabel
                        ) {
                            content()
                        }
                    }
                },
                trailingIcon = trailingIcon?.let { content ->
                    @Composable {
                        CompositionLocalProvider(
                            MaterialLocalContentColor provides scheme.secondaryLabel
                        ) {
                            content()
                        }
                    }
                },
                visualTransformation = visualTransformation,
                keyboardOptions = keyboardOptions,
                keyboardActions = keyboardActions,
                singleLine = singleLine,
                maxLines = maxLines,
                shape = fieldShape,
                strokeWidth = 1.dp,
                paddingValues = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                colors = vestaCupertinoTextFieldColors()
            )
        }
    }
}

@OptIn(ExperimentalCupertinoApi::class)
@Composable
internal fun CupertinoVestaButton(
    onClick: () -> Unit,
    modifier: Modifier,
    enabled: Boolean,
    content: @Composable RowScope.() -> Unit
) {
    val scheme = CupertinoTheme.colorScheme
    val contentColor = MaterialTheme.colorScheme.onPrimary
    CupertinoButton(
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        size = CupertinoButtonSize.Regular,
        shape = CupertinoTheme.shapes.medium,
        colors = CupertinoButtonDefaults.filledButtonColors(
            contentColor = contentColor,
            containerColor = scheme.accent,
            disabledContentColor = scheme.tertiaryLabel,
            disabledContainerColor = scheme.quaternarySystemFill
        ),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp)
    ) {
        val rowScope = this
        CompositionLocalProvider(MaterialLocalContentColor provides contentColor) {
            with(rowScope) { content() }
        }
    }
}

@Composable
internal fun CupertinoVestaCard(
    modifier: Modifier,
    containerColor: Color,
    content: @Composable ColumnScope.() -> Unit
) {
    val contentColor = MaterialTheme.colorScheme.contentColorFor(containerColor)
    CupertinoSurface(
        modifier = modifier,
        shape = CupertinoTheme.shapes.medium,
        color = containerColor,
        contentColor = contentColor
    ) {
        CompositionLocalProvider(MaterialLocalContentColor provides contentColor) {
            Column(content = content)
        }
    }
}

@OptIn(ExperimentalCupertinoApi::class)
@Composable
internal fun CupertinoVestaIconButton(
    onClick: () -> Unit,
    modifier: Modifier,
    enabled: Boolean,
    contentDescription: String?,
    tint: Color = CupertinoTheme.colorScheme.accent,
    content: @Composable () -> Unit
) {
    CupertinoIconButton(
        onClick = onClick,
        modifier = modifier.then(
            if (contentDescription != null) {
                Modifier.semantics { this.contentDescription = contentDescription }
            } else {
                Modifier
            }
        ),
        enabled = enabled,
        colors = CupertinoButtonDefaults.plainButtonColors(contentColor = tint)
    ) {
        CompositionLocalProvider(MaterialLocalContentColor provides tint) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                content()
            }
        }
    }
}

/**
 * Rounded panel presented as a centered Cupertino dialog. Used for the
 * settings sheet and thread view, which need more room than the compact alert
 * sheet and therefore cannot use the fixed-width alert controller.
 */
@Composable
internal fun CupertinoPanelDialog(
    onDismissRequest: () -> Unit,
    maxWidth: Dp = 560.dp,
    maxHeight: Dp = 720.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    Dialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier.fillMaxSize().padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            CupertinoSurface(
                modifier = Modifier
                    .widthIn(max = maxWidth)
                    .fillMaxWidth()
                    .heightIn(max = maxHeight),
                shape = RoundedCornerShape(20.dp),
                color = CupertinoTheme.colorScheme.secondarySystemGroupedBackground,
                contentColor = CupertinoTheme.colorScheme.label,
                shadowElevation = 18.dp
            ) {
                CompositionLocalProvider(MaterialLocalContentColor provides CupertinoTheme.colorScheme.label) {
                    Column(content = content)
                }
            }
        }
    }
}

/** Plain text Cupertino button for secondary, cancel, and destructive actions. */
@OptIn(ExperimentalCupertinoApi::class)
@Composable
internal fun CupertinoVestaPlainButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    color: Color = CupertinoTheme.colorScheme.accent,
    content: @Composable RowScope.() -> Unit
) {
    CupertinoButton(
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        size = CupertinoButtonSize.Regular,
        shape = CupertinoTheme.shapes.small,
        colors = CupertinoButtonDefaults.plainButtonColors(contentColor = color),
        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp)
    ) {
        val rowScope = this
        CompositionLocalProvider(MaterialLocalContentColor provides color) {
            with(rowScope) { content() }
        }
    }
}

/** Circular filled Cupertino button used for the scroll-to-bottom FAB and send action. */
@Composable
internal fun CupertinoVestaCircleButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    containerColor: Color = CupertinoTheme.colorScheme.accent,
    contentColor: Color = MaterialTheme.colorScheme.onPrimary,
    contentDescription: String? = null,
    content: @Composable () -> Unit
) {
    CompositionLocalProvider(MaterialLocalContentColor provides contentColor) {
        CupertinoSurface(
            modifier = modifier
                .size(44.dp)
                .then(
                    if (contentDescription != null) {
                        Modifier.semantics { this.contentDescription = contentDescription }
                    } else {
                        Modifier
                    }
                ),
            shape = RoundedCornerShape(22.dp),
            color = containerColor,
            contentColor = contentColor
        ) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                content()
            }
        }
    }
}

/** Compact clickable Cupertino icon for inline affordances such as field clears. */
@Composable
internal fun CupertinoClickableIcon(
    imageVector: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color = CupertinoTheme.colorScheme.secondaryLabel
) {
    Box(
        modifier = modifier
            .size(28.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick)
            .semantics {
                this.contentDescription = contentDescription
                role = Role.Button
            },
        contentAlignment = Alignment.Center
    ) {
        CupertinoIcon(
            imageVector = imageVector,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
            tint = tint
        )
    }
}
