package org.des.vesta.network

import io.ktor.client.*
import io.ktor.client.plugins.websocket.*
import io.ktor.client.request.*
import io.ktor.http.*
import io.ktor.serialization.kotlinx.*
import io.ktor.serialization.kotlinx.json.*
import io.ktor.websocket.*
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import org.des.vesta.platform.ioDispatcher

@Serializable
data class Packet(
    val action: String,
    val id: String? = null,
    val password: String? = null,
    val new_password: String? = null,
    val name: String? = null,
    val avatar: String? = null,
    val bio: String? = null,
    val banner: String? = null,
    val font: String? = null,
    val color: String? = null,
    val pub_key: String? = null,
    val target: String? = null,
    val to: String? = null,
    val from: String? = null,
    val data: JsonObject? = null,
    val message: String? = null
)

class MessengerClient(private val host: String) {
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        isLenient = true
    }

    private val client = createHttpClient(json)

    private var session: DefaultClientWebSocketSession? = null
    private val sendMutex = Mutex()

    private val _incomingPackets = MutableSharedFlow<Packet>(extraBufferCapacity = 128)
    val incomingPackets = _incomingPackets.asSharedFlow()

    private val _onConnected = MutableSharedFlow<Unit>(extraBufferCapacity = 4)
    val onConnected = _onConnected.asSharedFlow()

    private val _isConnected = MutableStateFlow(false)
    val isConnected = _isConnected.asStateFlow()

    private val scope = CoroutineScope(ioDispatcher + SupervisorJob())

    fun connect() {
        scope.launch {
            var retryDelay = 1000L
            while (isActive) {
                var sessionEstablished = false
                try {
                    println("WS: Connecting to wss://$host...")
                    client.wss(
                        method = HttpMethod.Get,
                        host = host,
                        path = "/",
                        request = {
                            headers {
                                append("ngrok-skip-browser-warning", "true")
                                append("tuna-skip-browser-warning", "true")
                            }
                        }
                    ) {
                        println("WS: Connected")
                        sessionEstablished = true
                        session = this
                        _isConnected.value = true
                        _onConnected.emit(Unit)

                        try {
                            for (frame in incoming) {
                                if (frame is Frame.Text) {
                                    try {
                                        val packet = json.decodeFromString<Packet>(frame.readText())
                                        _incomingPackets.emit(packet)
                                    } catch (e: Exception) {
                                        println("WS Parse Error: ${e.message}")
                                    }
                                }
                            }
                        } catch (e: CancellationException) {
                            throw e
                        } catch (e: Exception) {
                            println("WS Session Error: ${e.message}")
                        } finally {
                            println("WS: Disconnected")
                            _isConnected.value = false
                            session = null
                        }
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    println("WS Connection Error: ${e.message}")
                    _isConnected.value = false
                    session = null
                }

                if (!isActive) break

                // Always back off between attempts, including a normal remote
                // close, so a flapping server cannot create a tight loop.
                if (sessionEstablished) {
                    retryDelay = 1000L
                }
                delay(retryDelay)
                retryDelay = (retryDelay * 2).coerceAtMost(30000L)
            }
        }
    }

    suspend fun sendPacket(packet: Packet): Boolean {
        val currentSession = session ?: return false
        if (!currentSession.isActive) return false

        return try {
            withTimeout(15_000) {
                sendMutex.withLock {
                    currentSession.sendSerialized(packet)
                    true
                }
            }
        } catch (e: Exception) {
            println("WS Send Failure (${packet.action}): ${e.message}")
            try {
                currentSession.close(CloseReason(CloseReason.Codes.INTERNAL_ERROR, "Send failure"))
            } catch (_: Exception) {
            }
            false
        }
    }

    /** Closes the current socket so the reconnect loop establishes a clean one. */
    fun reconnect() {
        scope.launch {
            session?.let { current ->
                runCatching {
                    current.close(CloseReason(CloseReason.Codes.NORMAL, "Reconnect"))
                }
            }
        }
    }

    fun close() {
        scope.cancel()
        runCatching { client.close() }
    }
}
