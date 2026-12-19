package org.des.vesta

import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isMetaPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.type
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import org.des.vesta.di.AppGraph
import org.des.vesta.ui.App
import org.des.vesta.viewmodel.MessengerViewModel

fun main() = application {
    val connection = remember { AppGraph.connection }

    LaunchedEffect(Unit) {
        connection.start()
        connection.setAppVisible(true)
    }

    Window(
        onCloseRequest = {
            connection.setAppVisible(false)
            connection.stop()
            exitApplication()
        },
        title = "vesta",
        state = rememberWindowState(width = 1100.dp, height = 750.dp),
        onPreviewKeyEvent = { event ->
            if (event.type == KeyEventType.KeyDown &&
                (event.isCtrlPressed || event.isMetaPressed) &&
                event.key == Key.Q
            ) {
                connection.setAppVisible(false)
                connection.stop()
                exitApplication()
                true
            } else {
                false
            }
        }
    ) {
        val viewModel = remember { MessengerViewModel() }
        App(viewModel = viewModel)
    }
}
