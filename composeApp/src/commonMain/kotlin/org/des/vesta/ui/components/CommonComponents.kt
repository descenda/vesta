package org.des.vesta.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import org.des.vesta.platform.LocalSoundEnabled
import org.des.vesta.platform.appSoundEffects
import org.des.vesta.ui.theme.usesCupertinoUi
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.RowScope
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

val NineSidedShape = GenericShape { size, _ ->
    val centerX = size.width / 2f
    val centerY = size.height / 2f
    val radius = size.width.coerceAtMost(size.height) / 2f
    val sides = 9
    val amplitude = radius * 0.05f
    val steps = 72
    for (i in 0 until steps) {
        val angle = 2.0 * PI * i / steps
        val r = radius - amplitude + amplitude * cos(sides * angle).toFloat()
        val x = centerX + (r * cos(angle)).toFloat()
        val y = centerY + (r * sin(angle)).toFloat()
        if (i == 0) moveTo(x, y) else lineTo(x, y)
    }
    close()
}

fun Modifier.avatarBorder(color: Color = Color.Gray): Modifier =
    border(1.5.dp, color, CircleShape)

@Composable
fun VestaTextField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: @Composable (() -> Unit)? = null,
    label: @Composable (() -> Unit)? = null,
    leadingIcon: @Composable (() -> Unit)? = null,
    trailingIcon: @Composable (() -> Unit)? = null,
    singleLine: Boolean = true,
    maxLines: Int = if (singleLine) 1 else Int.MAX_VALUE,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    shape: Shape = RoundedCornerShape(12.dp)
) {
    if (usesCupertinoUi()) {
        CupertinoVestaTextField(
            value = value,
            onValueChange = onValueChange,
            modifier = modifier,
            placeholder = placeholder,
            label = label,
            leadingIcon = leadingIcon,
            trailingIcon = trailingIcon,
            singleLine = singleLine,
            maxLines = maxLines,
            visualTransformation = visualTransformation,
            keyboardOptions = keyboardOptions,
            keyboardActions = keyboardActions,
            shape = shape
        )
    } else {
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            modifier = modifier,
            placeholder = placeholder,
            label = label,
            leadingIcon = leadingIcon,
            trailingIcon = trailingIcon,
            singleLine = singleLine,
            maxLines = maxLines,
            visualTransformation = visualTransformation,
            keyboardOptions = keyboardOptions,
            keyboardActions = keyboardActions,
            shape = shape
        )
    }
}

@Composable
fun VestaButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    content: @Composable RowScope.() -> Unit
) {
    val soundEnabled = LocalSoundEnabled.current
    val handleClick = {
        if (soundEnabled) appSoundEffects.playClick()
        onClick()
    }
    if (usesCupertinoUi()) {
        CupertinoVestaButton(
            onClick = handleClick,
            modifier = modifier,
            enabled = enabled,
            content = content
        )
    } else {
        Button(
            onClick = handleClick,
            modifier = modifier,
            enabled = enabled,
            shape = RoundedCornerShape(12.dp),
            content = content
        )
    }
}

@Composable
fun VestaCard(
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainerLow,
    content: @Composable ColumnScope.() -> Unit
) {
    if (usesCupertinoUi()) {
        CupertinoVestaCard(
            modifier = modifier,
            containerColor = containerColor,
            content = content
        )
    } else {
        Card(
            modifier = modifier,
            shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(containerColor = containerColor),
            content = content
        )
    }
}

@Composable
fun VestaIconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    contentDescription: String? = null,
    content: @Composable () -> Unit
) {
    val soundEnabled = LocalSoundEnabled.current
    val handleClick = {
        if (soundEnabled) appSoundEffects.playClick()
        onClick()
    }
    if (usesCupertinoUi()) {
        CupertinoVestaIconButton(
            onClick = handleClick,
            modifier = modifier,
            enabled = enabled,
            contentDescription = contentDescription,
            content = content
        )
    } else {
        IconButton(
            onClick = handleClick,
            modifier = modifier.minimumInteractiveComponentSize(),
            enabled = enabled
        ) {
            Box(
                modifier = if (contentDescription != null) {
                    Modifier
                        .background(Color.Transparent)
                        .semantics { this.contentDescription = contentDescription }
                } else {
                    Modifier
                }
            ) {
                content()
            }
        }
    }
}
