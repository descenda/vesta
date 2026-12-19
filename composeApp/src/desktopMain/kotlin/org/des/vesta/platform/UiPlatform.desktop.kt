package org.des.vesta.platform

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.onPointerEvent
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.des.vesta.resources.Res
import org.des.vesta.resources.choose_image
import org.jetbrains.compose.resources.getString
import java.awt.FileDialog
import java.awt.Frame
import java.io.File

@OptIn(ExperimentalComposeUiApi::class)
actual fun Modifier.canvasWheelZoom(
    onScroll: (position: Offset, scrollDelta: Offset) -> Unit
): Modifier = this.onPointerEvent(PointerEventType.Scroll) { event ->
    val change = event.changes.firstOrNull() ?: return@onPointerEvent
    val delta = change.scrollDelta
    if (delta != Offset.Zero) {
        onScroll(change.position, delta)
        change.consume()
    }
}

@Composable
actual fun PlatformBackHandler(enabled: Boolean, onBack: () -> Unit) {
    // Desktop uses Esc handling in the shared UI instead.
}

@Composable
actual fun rememberImagePickerLauncher(onPicked: (ByteArray) -> Unit): () -> Unit {
    val scope = rememberCoroutineScope()
    val latestOnPicked by rememberUpdatedState(onPicked)

    return remember(scope) {
        {
            scope.launch {
                val dialogTitle = getString(Res.string.choose_image)
                val selectedFile = runCatching {
                    val dialog = FileDialog(null as Frame?, dialogTitle, FileDialog.LOAD)
                    dialog.isVisible = true
                    val fileName = dialog.file
                    if (fileName == null) {
                        null
                    } else {
                        File(dialog.directory ?: "", fileName)
                    }
                }.getOrNull()

                if (selectedFile != null && selectedFile.isFile) {
                    val bytes = withContext(ioDispatcher) {
                        runCatching { selectedFile.readBytes() }.getOrNull()
                    }
                    if (bytes != null) latestOnPicked(bytes)
                }
            }
        }
    }
}

@Composable
actual fun rememberLocationPermissionRequester(onResult: (Boolean) -> Unit): () -> Unit {
    val latestOnResult by rememberUpdatedState(onResult)
    return remember {
        { latestOnResult(true) }
    }
}
