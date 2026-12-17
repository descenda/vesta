package org.des.vesta.service

import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import org.des.vesta.data.AppDatabase
import org.des.vesta.network.Packet

private class DesktopConnectionController(database: AppDatabase) : ConnectionController {
    private val core = MessengerConnectionCore(database)

    override val isConnected: StateFlow<Boolean> = core.isConnected
    override val incomingPackets: SharedFlow<Packet> = core.incomingPackets

    override fun start() {
        core.start()
    }

    override fun stop() {
        core.stop()
    }

    override fun setAppVisible(visible: Boolean) {
        core.isAppVisible = visible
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
        core.register(id, password, name, pubKey, avatar, bio, banner, font, color)
    }

    override fun clearRegistration() {
        core.clearRegistration()
    }

    override suspend fun sendPacket(packet: Packet): Boolean = core.sendPacket(packet)
}

private var desktopController: DesktopConnectionController? = null

actual fun createConnectionController(database: AppDatabase): ConnectionController {
    return desktopController ?: DesktopConnectionController(database).also {
        desktopController = it
    }
}
