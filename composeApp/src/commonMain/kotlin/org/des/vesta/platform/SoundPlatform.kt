package org.des.vesta.platform

import androidx.compose.runtime.staticCompositionLocalOf

/** Short app sound effects. Implementations degrade silently when audio is unavailable. */
interface SoundEffects {
    fun playClick()
    fun playMessageIncoming()
}

expect fun createSoundEffects(): SoundEffects

/** Process-wide sound player, loaded lazily on first use. */
val appSoundEffects: SoundEffects by lazy { createSoundEffects() }

/** Whether in-app sound effects are enabled in Settings. */
val LocalSoundEnabled = staticCompositionLocalOf { true }
