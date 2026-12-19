package org.des.vesta.platform

import com.k2fsa.sherpa.onnx.OfflineModelConfig
import com.k2fsa.sherpa.onnx.OfflineRecognizer
import com.k2fsa.sherpa.onnx.OfflineRecognizerConfig
import com.k2fsa.sherpa.onnx.OfflineWhisperModelConfig
import org.des.vesta.AndroidPlatform
import java.io.File

actual fun createSpeechToTextEngine(): SpeechToTextEngine {
    val app = runCatching { AndroidPlatform.application }.getOrNull()
    val base = app?.filesDir ?: File(System.getProperty("java.io.tmpdir") ?: ".")
    val modelDir = File(File(base, "speech-models"), "whisper-tiny")
    return JvmSpeechToTextEngine(modelDir) { createAndroidRecognizer(modelDir) }
}

private fun createAndroidRecognizer(modelDir: File): OnDeviceSpeechRecognizer {
    val config = OfflineRecognizerConfig(
        modelConfig = OfflineModelConfig(
            whisper = OfflineWhisperModelConfig(
                encoder = File(modelDir, "tiny-encoder.int8.onnx").absolutePath,
                decoder = File(modelDir, "tiny-decoder.int8.onnx").absolutePath,
                language = "",
                task = "transcribe",
                tailPaddings = 300
            ),
            tokens = File(modelDir, "tiny-tokens.txt").absolutePath,
            numThreads = 2,
            debug = false
        ),
        decodingMethod = "greedy_search"
    )
    val recognizer = OfflineRecognizer(config = config)
    return object : OnDeviceSpeechRecognizer {
        override fun transcribe(samples: FloatArray, sampleRate: Int): String {
            val stream = recognizer.createStream()
            return try {
                stream.acceptWaveform(samples, sampleRate)
                recognizer.decode(stream)
                recognizer.getResult(stream).text
            } finally {
                runCatching { stream.release() }
            }
        }

        override fun release() {
            runCatching { recognizer.release() }
        }
    }
}
