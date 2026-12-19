package org.des.vesta.platform

import com.k2fsa.sherpa.onnx.OfflineModelConfig
import com.k2fsa.sherpa.onnx.OfflineRecognizer
import com.k2fsa.sherpa.onnx.OfflineRecognizerConfig
import com.k2fsa.sherpa.onnx.OfflineWhisperModelConfig
import java.io.File

private fun desktopSpeechModelDirectory(): File {
    val home = System.getProperty("user.home") ?: "."
    val osName = System.getProperty("os.name") ?: ""
    val dataDir = when {
        osName.startsWith("Windows", ignoreCase = true) -> {
            File(System.getenv("APPDATA") ?: home, "Vesta")
        }
        osName.contains("Mac", ignoreCase = true) -> {
            File(home, "Library/Application Support/Vesta")
        }
        else -> File(home, ".vesta")
    }
    return File(File(dataDir, "speech-models"), "whisper-tiny")
}

actual fun createSpeechToTextEngine(): SpeechToTextEngine {
    val modelDir = desktopSpeechModelDirectory()
    return JvmSpeechToTextEngine(modelDir) { createDesktopRecognizer(modelDir) }
}

private fun createDesktopRecognizer(modelDir: File): OnDeviceSpeechRecognizer {
    val whisper = OfflineWhisperModelConfig.builder()
        .setEncoder(File(modelDir, "tiny-encoder.int8.onnx").absolutePath)
        .setDecoder(File(modelDir, "tiny-decoder.int8.onnx").absolutePath)
        .setLanguage("")
        .setTask("transcribe")
        .setTailPaddings(300)
        .build()
    val modelConfig = OfflineModelConfig.builder()
        .setWhisper(whisper)
        .setTokens(File(modelDir, "tiny-tokens.txt").absolutePath)
        .setNumThreads(2)
        .setDebug(false)
        .build()
    val config = OfflineRecognizerConfig.builder()
        .setOfflineModelConfig(modelConfig)
        .setDecodingMethod("greedy_search")
        .build()
    val recognizer = OfflineRecognizer(config)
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
