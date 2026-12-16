package org.des.vesta

import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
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
        title = "Vesta",
        state = rememberWindowState(width = 1100.dp, height = 750.dp)
    ) {
        val viewModel = remember { MessengerViewModel() }
        App(viewModel = viewModel)
    }
}
