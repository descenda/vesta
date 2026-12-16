package org.des.vesta.platform

/** Platform notification sink used for background incoming message alerts. */
interface PlatformNotifier {
    fun showMessageNotification(contactId: String, sender: String, text: String)
}

expect fun createPlatformNotifier(): PlatformNotifier
