package org.des.vesta.platform

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import org.des.vesta.AndroidPlatform
import org.des.vesta.MainActivity
import org.des.vesta.R

internal const val NOTIF_CHANNEL_ID = "messenger_service"
internal const val MSG_CHANNEL_ID = "new_messages"

internal fun ensureNotificationChannels(context: Context) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return

    val serviceChannel = NotificationChannel(
        NOTIF_CHANNEL_ID,
        context.appLocalizedString(R.string.channel_service_name),
        NotificationManager.IMPORTANCE_LOW
    ).apply {
        setSound(null, null)
    }

    val messageChannel = NotificationChannel(
        MSG_CHANNEL_ID,
        context.appLocalizedString(R.string.channel_messages_name),
        NotificationManager.IMPORTANCE_HIGH
    ).apply {
        enableLights(true)
        enableVibration(true)
        lockscreenVisibility = Notification.VISIBILITY_PUBLIC
    }

    val manager = context.getSystemService(NotificationManager::class.java)
    manager.createNotificationChannel(serviceChannel)
    manager.createNotificationChannel(messageChannel)
}

private class AndroidNotifier : PlatformNotifier {
    override fun showMessageNotification(contactId: String, sender: String, text: String) {
        val context = AndroidPlatform.application
        ensureNotificationChannels(context)

        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra("OPEN_CHAT_ID", contactId)
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            contactId.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, MSG_CHANNEL_ID)
            .setContentTitle(sender)
            .setContentText(text)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_MESSAGE)
            .setDefaults(Notification.DEFAULT_ALL)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .build()

        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.notify(contactId.hashCode(), notification)
    }
}

actual fun createPlatformNotifier(): PlatformNotifier = AndroidNotifier()
