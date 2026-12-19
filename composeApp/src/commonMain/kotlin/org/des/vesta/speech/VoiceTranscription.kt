package org.des.vesta.speech

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.des.vesta.platform.SpeechToTextEngine
import org.des.vesta.platform.ioDispatcher
import org.des.vesta.util.base64Decode

/** Per-voice-message transcription result shown inside message bubbles. */
sealed interface VoiceTranscriptState {
    data object Loading : VoiceTranscriptState
    data class Ready(val text: String) : VoiceTranscriptState
    data object Failed : VoiceTranscriptState
}

/**
 * Caches speech-to-text results for voice messages and de-duplicates work when
 * the same message is shown in both the main pane and a thread dialog.
 */
class VoiceTranscriptionRepository(
    private val engine: SpeechToTextEngine,
    private val scope: CoroutineScope =
        CoroutineScope(SupervisorJob() + ioDispatcher)
) {
    private val _states = MutableStateFlow<Map<String, VoiceTranscriptState>>(emptyMap())
    val states: StateFlow<Map<String, VoiceTranscriptState>> = _states.asStateFlow()

    /** Requests a transcription once; repeated requests while loading/ready are ignored. */
    fun request(messageId: String, contentBase64: String) {
        while (true) {
            val currentStates = _states.value
            val current = currentStates[messageId]
            if (current is VoiceTranscriptState.Loading || current is VoiceTranscriptState.Ready) {
                return
            }
            if (_states.compareAndSet(
                    currentStates,
                    currentStates + (messageId to VoiceTranscriptState.Loading)
                )
            ) {
                break
            }
        }
        scope.launch {
            val text = try {
                engine.transcribeWav(base64Decode(contentBase64)).trim()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Throwable) {
                null
            }
            _states.update { states ->
                val next = if (text != null) {
                    VoiceTranscriptState.Ready(text)
                } else {
                    VoiceTranscriptState.Failed
                }
                states + (messageId to next)
            }
        }
    }

    /** Clears a previous failure and starts another transcription attempt. */
    fun retry(messageId: String, contentBase64: String) {
        val current = _states.value[messageId]
        if (current is VoiceTranscriptState.Loading || current is VoiceTranscriptState.Ready) {
            return
        }
        _states.update { states ->
            if (states[messageId] is VoiceTranscriptState.Failed) states - messageId else states
        }
        request(messageId, contentBase64)
    }
}
