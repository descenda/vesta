package org.des.vesta.platform

import android.media.AudioAttributes
import android.media.SoundPool
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import org.des.vesta.AndroidPlatform
import org.des.vesta.resources.Res
import java.io.File

private class AndroidSoundEffects : SoundEffects {
    private val soundPool = SoundPool.Builder()
        .setMaxStreams(4)
        .setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
        )
        .build()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val lock = Any()
    private val readySampleIds = mutableSetOf<Int>()
    private var clickSampleId = 0
    private var incomingSampleId = 0

    init {
        soundPool.setOnLoadCompleteListener { _, sampleId, status ->
            if (status == 0) {
                synchronized(lock) { readySampleIds.add(sampleId) }
            }
        }
        scope.launch {
            val click = loadSample("files/sfx/click-soft.wav", "vesta_click_soft.wav")
            val incoming = loadSample("files/sfx/message-incoming.wav", "vesta_message_incoming.wav")
            synchronized(lock) {
                clickSampleId = click
                incomingSampleId = incoming
            }
        }
    }

    private suspend fun loadSample(resourcePath: String, cacheName: String): Int =
        runCatching {
            val context = AndroidPlatform.application
            val bytes = Res.readBytes(resourcePath)
            val file = File(context.cacheDir, cacheName).apply { writeBytes(bytes) }
            soundPool.load(file.absolutePath, 1)
        }.getOrDefault(0)

    private fun play(sampleId: Int) {
        if (sampleId == 0) return
        val isReady = synchronized(lock) { sampleId in readySampleIds }
        if (isReady) {
            runCatching { soundPool.play(sampleId, 1f, 1f, 1, 0, 1f) }
        }
    }

    override fun playClick() {
        play(synchronized(lock) { clickSampleId })
    }

    override fun playMessageIncoming() {
        play(synchronized(lock) { incomingSampleId })
    }
}

actual fun createSoundEffects(): SoundEffects = AndroidSoundEffects()
