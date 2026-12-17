package org.des.vesta.service

import android.content.Intent
import android.os.Build
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import org.des.vesta.AndroidPlatform
import org.des.vesta.MessengerService
import org.des.vesta.data.AppDatabase
import org.des.vesta.network.Packet

internal data class PendingRegistration(
    val id: String,
    val password: String?,
    val name: String,
    val pubKey: String,
    val avatar: String?,
    val bio: String?,
    val banner: String?,
    val font: String?,
    val color: String?
)

internal object AndroidConnectionBridge {
    val incomingPackets = MutableSharedFlow<Packet>(extraBufferCapacity = 128)
    val isConnected = MutableStateFlow(false)

    @Volatile
    var service: MessengerService? = null

    @Volatile
    var appVisible: Boolean = false

    private var pendingRegistration: PendingRegistration? = null

    fun register(
        id: String,
        password: String?,
        name: String,
        pubKey: String,
        avatar: String?,
        bio: String?,
        banner: String?,
        font: String?,
        color: String?
    ) {
        synchronized(this) {
            val currentService = service
            if (currentService != null) {
                currentService.register(id, password, name, pubKey, avatar, bio, banner, font, color)
            } else {
                pendingRegistration = PendingRegistration(
                    id, password, name, pubKey, avatar, bio, banner, font, color
                )
            }
        }
    }

    fun consumePendingRegistration(): PendingRegistration? {
        return synchronized(this) {
            pendingRegistration.also { pendingRegistration = null }
        }
    }

    fun clearRegistration() {
        synchronized(this) {
            pendingRegistration = null
            service?.clearRegistration()
        }
    }
}

private object AndroidConnectionController : ConnectionController {
    override val isConnected: StateFlow<Boolean> = AndroidConnectionBridge.isConnected.asStateFlow()
    override val incomingPackets: SharedFlow<Packet> =
        AndroidConnectionBridge.incomingPackets.asSharedFlow()

    override fun start() {
        val context = AndroidPlatform.application
        val intent = Intent(context, MessengerService::class.java)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            context.startForegroundService(intent)
        } else {
            context.startService(intent)
        }
    }

    override fun stop() {
        val context = AndroidPlatform.application
        context.stopService(Intent(context, MessengerService::class.java))
    }

    override fun setAppVisible(visible: Boolean) {
        AndroidConnectionBridge.appVisible = visible
        AndroidConnectionBridge.service?.setAppVisible(visible)
    }

    override fun register(
        id: String,
        password: String?,
        name: String,
        pubKey: String,
        avatar: String?,
        bio: String?,
        banner: String?,
        font: String?,
        color: String?
    ) {
        AndroidConnectionBridge.register(id, password, name, pubKey, avatar, bio, banner, font, color)
    }

    override fun clearRegistration() {
        AndroidConnectionBridge.clearRegistration()
    }

    override suspend fun sendPacket(packet: Packet): Boolean {
        return AndroidConnectionBridge.service?.sendPacket(packet) ?: false
    }
}

actual fun createConnectionController(database: AppDatabase): ConnectionController =
    AndroidConnectionController
