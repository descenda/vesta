package org.des.vesta.platform

import org.des.vesta.resources.Res
import java.io.BufferedInputStream
import java.net.URI
import javax.sound.sampled.AudioSystem
import javax.sound.sampled.Clip

private class DesktopSoundEffects : SoundEffects {
    private val lock = Any()
    private val clickClip: Clip? = loadClip("files/sfx/click-soft.wav")
    private val incomingClip: Clip? = loadClip("files/sfx/message-incoming.wav")

    private fun loadClip(path: String): Clip? = runCatching {
        val url = URI(Res.getUri(path)).toURL()
        val stream = AudioSystem.getAudioInputStream(BufferedInputStream(url.openStream()))
        AudioSystem.getClip().apply {
            open(stream)
            stream.close()
        }
    }.getOrNull()

    private fun play(clip: Clip?) {
        if (clip == null) return
        synchronized(lock) {
            runCatching {
                clip.stop()
                clip.framePosition = 0
                clip.start()
            }
        }
    }

    override fun playClick() = play(clickClip)

    override fun playMessageIncoming() = play(incomingClip)
}

actual fun createSoundEffects(): SoundEffects = DesktopSoundEffects()
