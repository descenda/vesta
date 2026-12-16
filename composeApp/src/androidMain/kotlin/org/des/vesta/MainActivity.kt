package org.des.vesta

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.launch
import org.des.vesta.di.AppGraph
import org.des.vesta.resources.Res
import org.des.vesta.resources.notifications_required
import org.des.vesta.ui.App
import org.des.vesta.viewmodel.MessengerViewModel

class MainActivity : ComponentActivity() {
    private val incomingChatId = mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        handleIntent(intent)
        AppGraph.connection.start()

        setContent {
            val viewModel: MessengerViewModel = viewModel { MessengerViewModel() }
            val scope = rememberCoroutineScope()

            val permissionLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.RequestPermission()
            ) { isGranted ->
                if (!isGranted) {
                    scope.launch {
                        viewModel.showNotice(
                            org.jetbrains.compose.resources.getString(
                                Res.string.notifications_required
                            )
                        )
                    }
                }
            }

            LaunchedEffect(Unit) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                    ContextCompat.checkSelfPermission(
                        this@MainActivity,
                        Manifest.permission.POST_NOTIFICATIONS
                    ) != PackageManager.PERMISSION_GRANTED
                ) {
                    permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
            }

            App(viewModel = viewModel, initialChatId = incomingChatId.value)
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIntent(intent)
    }

    private fun handleIntent(intent: Intent?) {
        incomingChatId.value = intent?.getStringExtra("OPEN_CHAT_ID")
    }

    override fun onResume() {
        super.onResume()
        AppGraph.connection.setAppVisible(true)
    }

    override fun onPause() {
        super.onPause()
        AppGraph.connection.setAppVisible(false)
    }
}
