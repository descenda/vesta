package org.des.vesta.service

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.launch
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.contentOrNull
import org.des.vesta.config.VestaConfig
import org.des.vesta.crypto.CryptoEngine
import org.des.vesta.data.AppDatabase
import org.des.vesta.network.MessengerClient
import org.des.vesta.network.Packet
import org.des.vesta.platform.createPlatformNotifier
import org.des.vesta.platform.ioDispatcher
import org.des.vesta.resources.Res
import org.des.vesta.resources.canvas_updated_preview
import org.des.vesta.resources.notification_new_message
import org.des.vesta.resources.notification_sent_photo
import org.des.vesta.resources.notification_sent_sticker
import org.des.vesta.resources.notification_sent_voice
import org.des.vesta.ui.components.markdownToPlainText
import org.jetbrains.compose.resources.getString

/**
 * Cross-platform facade over the persistent WebSocket connection.
 *
 * Android backs this with a foreground Service; desktop runs the connection
 * directly inside the application lifecycle.
 */
interface ConnectionController {
    val isConnected: StateFlow<Boolean>
    val incomingPackets: SharedFlow<Packet>

    fun start()
    fun stop()
    fun setAppVisible(visible: Boolean)

    fun register(
        id: String,
        password: String?,
        name: String,
        pubKey: String,
        avatar: String?,
        bio: String? = null,
        banner: String? = null,
        font: String? = null,
        color: String? = null
    )

    /** Clears the signed-in identity and opens a fresh unauthenticated socket. */
    fun clearRegistration()

    suspend fun sendPacket(packet: Packet): Boolean
}

expect fun createConnectionController(database: AppDatabase): ConnectionController

/**
 * Shared connection implementation: WebSocket client, reconnect registration,
 * background notification decryption and packet fan-out.
 */
class MessengerConnectionCore(
    private val database: AppDatabase,
    private val client: MessengerClient = MessengerClient(VestaConfig.SERVER_HOST)
) {
    private val scope = CoroutineScope(ioDispatcher + SupervisorJob())
    private val dao = database.messengerDao()
    private val notifier = createPlatformNotifier()

    private var crypto = CryptoEngine()
    private var started = false

    var isAppVisible: Boolean = false

    private var regId: String? = null
    private var regPassword: String? = null
    private var regName: String? = null
    private var regPubKey: String? = null
    private var regAvatar: String? = null
    private var regBio: String? = null
    private var regBanner: String? = null
    private var regFont: String? = null
    private var regColor: String? = null

    val isConnected: StateFlow<Boolean> = client.isConnected

    private val _incomingPackets = MutableSharedFlow<Packet>(extraBufferCapacity = 128)
    val incomingPackets: SharedFlow<Packet> = _incomingPackets.asSharedFlow()

    fun start() {
        if (started) return
        started = true

        scope.launch {
            // Re-register every time the socket connects.
            client.onConnected.collect {
                val id = regId
                if (id != null) {
                    client.sendPacket(
                        Packet(
                            action = "register",
                            id = id,
                            password = regPassword,
                            name = regName,
                            avatar = regAvatar,
                            bio = regBio,
                            banner = regBanner,
                            font = regFont,
                            color = regColor,
                            pub_key = regPubKey
                        )
                    )
                }
            }
        }

        scope.launch {
            client.incomingPackets.collect { packet ->
                if (packet.action == "incoming") {
                    handleIncomingPacketInBackground(packet)
                }
                _incomingPackets.emit(packet)
            }
        }

        client.connect()
    }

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
        regId = id
        regPassword = password
        regName = name
        regPubKey = pubKey
        regAvatar = avatar
        regBio = bio
        regBanner = banner
        regFont = font
        regColor = color

        scope.launch {
            val privPem = runCatching { dao.getSetting("private_key_pem") }.getOrNull()
            if (privPem != null) {
                runCatching { crypto = CryptoEngine(privPem, pubKey) }
            }
            client.sendPacket(
                Packet(
                    action = "register",
                    id = id,
                    password = password,
                    name = name,
                    avatar = avatar,
                    bio = bio,
                    banner = banner,
                    font = font,
                    color = color,
                    pub_key = pubKey
                )
            )
        }
    }

    fun clearRegistration() {
        regId = null
        regPassword = null
        regName = null
        regPubKey = null
        regAvatar = null
        regBio = null
        regBanner = null
        regFont = null
        regColor = null
        crypto = CryptoEngine()
        client.reconnect()
    }

    suspend fun sendPacket(packet: Packet): Boolean = client.sendPacket(packet)

    fun stop() {
        scope.cancel()
        runCatching { client.close() }
    }

    private suspend fun handleIncomingPacketInBackground(packet: Packet) {
        val from = packet.from ?: return
        val data = packet.data ?: return
        val type = data["type"]?.jsonPrimitive?.contentOrNull ?: return

        if (type == "msg" || type == "sticker") {
            val chat = dao.getChat(from) ?: return
            val encrypted = data["content"]?.jsonPrimitive?.contentOrNull ?: return
            val key = chat.fernetKey ?: return

            val decrypted = try {
                crypto.decryptFernet(encrypted, key)
            } catch (e: Exception) {
                null
            }
            val senderName = data["sender_name"]?.jsonPrimitive?.contentOrNull
                ?: chat.displayName ?: from

            if (!isAppVisible) {
                val msgType = data["msg_type"]?.jsonPrimitive?.contentOrNull
                val preview = when {
                    type == "sticker" -> getString(Res.string.notification_sent_sticker)
                    msgType == "image" -> getString(Res.string.notification_sent_photo)
                    msgType == "voice" -> getString(Res.string.notification_sent_voice)
                    msgType == "canvas" -> getString(Res.string.canvas_updated_preview)
                    else -> decrypted?.let { markdownToPlainText(it).ifBlank { it } }
                        ?: getString(Res.string.notification_new_message)
                }
                notifier.showMessageNotification(from, senderName, preview)
            }
        }
    }
}
