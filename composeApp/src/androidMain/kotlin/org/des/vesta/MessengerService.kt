package org.des.vesta

import android.app.Notification
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.IBinder
import android.os.PowerManager
import androidx.core.app.NotificationCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import org.des.vesta.di.AppGraph
import org.des.vesta.network.Packet
import org.des.vesta.platform.NOTIF_CHANNEL_ID
import org.des.vesta.platform.appLocalizedString
import org.des.vesta.platform.ensureNotificationChannels
import org.des.vesta.service.AndroidConnectionBridge
import org.des.vesta.service.MessengerConnectionCore

/**
 * Android foreground service that keeps the secure messenger connection alive
 * while the app is in the background.
 */
class MessengerService : Service() {
    private val serviceScope = CoroutineScope(Dispatchers.IO + SupervisorJob())

    private lateinit var core: MessengerConnectionCore
    private var wakeLock: PowerManager.WakeLock? = null

    override fun onCreate() {
        super.onCreate()

        ensureNotificationChannels(this)
        startForeground(
            1,
            createForegroundNotification(),
            ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
        )

        core = MessengerConnectionCore(AppGraph.database)
        core.isAppVisible = AndroidConnectionBridge.appVisible

        serviceScope.launch {
            core.isConnected.collect { AndroidConnectionBridge.isConnected.value = it }
        }
        serviceScope.launch {
            core.incomingPackets.collect { AndroidConnectionBridge.incomingPackets.emit(it) }
        }

        core.start()
        AndroidConnectionBridge.service = this

        AndroidConnectionBridge.consumePendingRegistration()?.let { registration ->
            core.register(
                registration.id,
                registration.password,
                registration.name,
                registration.pubKey,
                registration.avatar,
                registration.bio,
                registration.banner,
                registration.font,
                registration.color
            )
        }

        val powerManager = getSystemService(POWER_SERVICE) as PowerManager
        wakeLock = powerManager.newWakeLock(
            PowerManager.PARTIAL_WAKE_LOCK,
            "Vesta:NetworkLock"
        )
        wakeLock?.acquire(10 * 60 * 1000L) // 10 min auto-release safety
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
        core.register(id, password, name, pubKey, avatar, bio, banner, font, color)
    }

    fun setAppVisible(visible: Boolean) {
        AndroidConnectionBridge.appVisible = visible
        core.isAppVisible = visible
    }

    fun clearRegistration() {
        core.clearRegistration()
    }

    suspend fun sendPacket(packet: Packet): Boolean = core.sendPacket(packet)

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        return START_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        AndroidConnectionBridge.service = null
        AndroidConnectionBridge.isConnected.value = false
        wakeLock?.let { if (it.isHeld) it.release() }
        serviceScope.cancel()
        core.stop()
        super.onDestroy()
    }

    private fun createForegroundNotification(): Notification {
        return NotificationCompat.Builder(this, NOTIF_CHANNEL_ID)
            .setContentTitle(appLocalizedString(R.string.service_active_title))
            .setContentText(appLocalizedString(R.string.service_active_text))
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setOngoing(true)
            .setPriority(NotificationCompat.PRIORITY_MIN)
            .build()
    }
}
