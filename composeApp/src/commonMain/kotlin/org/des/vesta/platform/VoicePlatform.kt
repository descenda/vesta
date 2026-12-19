package org.des.vesta.platform

import androidx.compose.runtime.Composable
import androidx.compose.runtime.State

/**
 * Controls voice-note recording. [start] begins capture (asking for the
 * microphone permission first on Android), [stop] finishes and delivers the
 * encoded WAV through the callback supplied to [rememberVoiceRecorderController],
 * and [cancel] discards the in-progress recording.
 */
interface VoiceRecorderController {
    val isRecording: State<Boolean>
    fun start()
    fun stop()
    fun cancel()
}

/**
 * Shared playback state for voice notes. Only one note plays at a time;
 * [toggle] starts a new note, pauses the active one or resumes a paused one.
 */
interface VoicePlayer {
    /** Stable id of the loaded note, or null when nothing is loaded. */
    val activeId: State<String?>
    val isPlaying: State<Boolean>
    val positionMs: State<Long>
    val durationMs: State<Long>
    val errorCounter: State<Int>
    val failedId: State<String?>
    fun toggle(messageId: String, wavBytes: ByteArray)
    fun stop()
}

/** Process-wide voice player so overlapping bubbles never play over each other. */
val appVoicePlayer: VoicePlayer by lazy { createVoicePlayer() }

@Composable
expect fun rememberVoiceRecorderController(
    onRecorded: (ByteArray) -> Unit,
    onPermissionDenied: () -> Unit,
    onError: () -> Unit
): VoiceRecorderController

expect fun createVoicePlayer(): VoicePlayer
