package org.des.vesta

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.des.vesta.platform.SpeechModelState
import org.des.vesta.platform.SpeechToTextEngine
import org.des.vesta.speech.VoiceTranscriptState
import org.des.vesta.speech.VoiceTranscriptionRepository
import org.des.vesta.util.base64Encode
import kotlin.test.Test
import kotlin.test.assertEquals

class VoiceTranscriptionTest {

    private class FakeEngine(
        private val transcribe: suspend (ByteArray) -> String
    ) : SpeechToTextEngine {
        override val modelState = MutableStateFlow<SpeechModelState>(SpeechModelState.Ready)
        override fun refreshModelState() = Unit
        override fun installWhisperTiny() = Unit
        override fun removeModel() = Unit
        override suspend fun transcribeWav(wavBytes: ByteArray): String = transcribe(wavBytes)
    }

    @Test
    fun cachesAndDeduplicatesRequests() = runBlocking {
        var calls = 0
        val engine = FakeEngine { wav ->
            calls += 1
            assertEquals(3, wav.size)
            "  hello world  "
        }
        val repository = VoiceTranscriptionRepository(engine, this)
        val content = base64Encode(byteArrayOf(1, 2, 3))

        repository.request("voice-1", content)
        repository.request("voice-1", content)

        val states = withTimeout(5_000) {
            repository.states.first { it["voice-1"] is VoiceTranscriptState.Ready }
        }
        val ready = states["voice-1"] as VoiceTranscriptState.Ready
        assertEquals("hello world", ready.text)
        assertEquals(1, calls)

        repository.request("voice-1", content)
        assertEquals(1, calls)
    }

    @Test
    fun retriesAfterFailure() = runBlocking {
        var calls = 0
        val engine = FakeEngine {
            calls += 1
            if (calls == 1) error("model failed") else "recovered"
        }
        val repository = VoiceTranscriptionRepository(engine, this)
        val content = base64Encode(byteArrayOf(9))

        repository.request("voice-2", content)
        val failed = withTimeout(5_000) {
            repository.states.first { it["voice-2"] is VoiceTranscriptState.Failed }
        }
        assertEquals(VoiceTranscriptState.Failed, failed["voice-2"])

        repository.retry("voice-2", content)
        val ready = withTimeout(5_000) {
            repository.states.first { it["voice-2"] is VoiceTranscriptState.Ready }
        }
        assertEquals("recovered", (ready["voice-2"] as VoiceTranscriptState.Ready).text)
        assertEquals(2, calls)
    }
}
