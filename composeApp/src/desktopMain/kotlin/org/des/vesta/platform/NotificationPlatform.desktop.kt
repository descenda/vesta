package org.des.vesta.platform

private object DesktopNotifier : PlatformNotifier {
    override fun showMessageNotification(contactId: String, sender: String, text: String) {
        println("Vesta: new message from $sender ($contactId): $text")
    }
}

actual fun createPlatformNotifier(): PlatformNotifier = DesktopNotifier
