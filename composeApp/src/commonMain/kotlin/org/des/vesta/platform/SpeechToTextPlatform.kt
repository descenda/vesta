package org.des.vesta.platform

import kotlinx.coroutines.flow.StateFlow

/** Public download URL for the optional Whisper Tiny speech model archive. */
const val WHISPER_TINY_ARCHIVE_URL: String =
    "https://github.com/k2-fsa/sherpa-onnx/releases/download/asr-models/sherpa-onnx-whisper-tiny.tar.bz2"

/** Approximate archive size used as a progress fallback when headers omit it. */
const val WHISPER_TINY_ARCHIVE_BYTES: Long = 116_204_861L

/** Lifecycle of the optional on-device speech recognition model. */
sealed interface SpeechModelState {
    /** No model files exist yet; the user can choose to download them. */
    data object NotInstalled : SpeechModelState

    /** Downloading the model archive from the network. */
    data class Downloading(
        val downloadedBytes: Long,
        val totalBytes: Long
    ) : SpeechModelState

    /** Unpacking the downloaded archive into app storage. */
    data object Installing : SpeechModelState

    /** Model files are present and speech recognition can run offline. */
    data object Ready : SpeechModelState

    /** Installation failed and can be retried. */
    data object Failed : SpeechModelState
}

/**
 * On-device speech-to-text backed by sherpa-onnx. The model itself is never
 * bundled with the app; callers can download it on demand through
 * [installWhisperTiny] and observe progress through [modelState].
 */
interface SpeechToTextEngine {
    val modelState: StateFlow<SpeechModelState>

    /** Re-checks the stored model files without interrupting active work. */
    fun refreshModelState()

    /** Starts downloading and installing the Whisper Tiny model. */
    fun installWhisperTiny()

    /** Cancels installation and removes all downloaded model files. */
    fun removeModel()

    /**
     * Transcribes a PCM WAV voice note into plain text. Throws when the model
     * is not installed or the audio cannot be decoded.
     */
    suspend fun transcribeWav(wavBytes: ByteArray): String
}

expect fun createSpeechToTextEngine(): SpeechToTextEngine
