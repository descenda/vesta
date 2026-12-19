package org.des.vesta

import com.sun.net.httpserver.HttpServer
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.apache.commons.compress.archivers.tar.TarArchiveEntry
import org.apache.commons.compress.archivers.tar.TarArchiveOutputStream
import org.apache.commons.compress.compressors.bzip2.BZip2CompressorOutputStream
import org.des.vesta.platform.JvmSpeechToTextEngine
import org.des.vesta.platform.OnDeviceSpeechRecognizer
import org.des.vesta.platform.SpeechModelState
import org.des.vesta.util.buildPcmWav
import java.io.ByteArrayOutputStream
import java.io.File
import java.net.InetSocketAddress
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class SpeechToTextEngineTest {

    @Test
    fun downloadsExtractsTranscribesAndRemovesModel() = runBlocking {
        val archive = testArchive(
            mapOf(
                "tiny-encoder.int8.onnx" to "encoder-bytes".toByteArray(),
                "tiny-decoder.int8.onnx" to "decoder-bytes".toByteArray(),
                "tiny-tokens.txt" to "token-bytes".toByteArray(),
                "ignored-extra.txt" to "ignored".toByteArray()
            )
        )
        val server = serveBytes(archive)
        val modelDir = Files.createTempDirectory("vesta-stt-model").toFile()
        val created = mutableListOf<FakeRecognizer>()
        val engine = JvmSpeechToTextEngine(
            modelDir = modelDir,
            archiveUrl = "http://127.0.0.1:${server.address.port}/model.tar.bz2"
        ) {
            FakeRecognizer().also { created += it }
        }
        try {
            assertEquals(SpeechModelState.NotInstalled, engine.modelState.value)
            engine.installWhisperTiny()
            withTimeout(10_000) {
                engine.modelState.first { it is SpeechModelState.Ready }
            }
            assertTrue(File(modelDir, "tiny-encoder.int8.onnx").readText() == "encoder-bytes")
            assertTrue(File(modelDir, "tiny-decoder.int8.onnx").readText() == "decoder-bytes")
            assertTrue(File(modelDir, "tiny-tokens.txt").readText() == "token-bytes")
            assertFalse(File(modelDir, "ignored-extra.txt").exists())
            assertTrue(modelDir.listFiles().orEmpty().none { it.name.contains(".part") })

            val wav = buildPcmWav(ByteArray(320), sampleRate = 16_000, channels = 1)
            val transcript = engine.transcribeWav(wav)
            assertEquals("fake transcript", transcript)
            assertEquals(1, created.size)
            assertEquals(160, created.single().lastSampleCount)
            assertEquals(16_000, created.single().lastSampleRate)

            // Reuses the loaded recognizer across requests.
            assertEquals("fake transcript", engine.transcribeWav(wav))
            assertEquals(1, created.size)

            engine.removeModel()
            assertEquals(SpeechModelState.NotInstalled, engine.modelState.value)
            assertEquals(1, created.single().releaseCount)
            val remaining = modelDir.listFiles().orEmpty().map { it.name }
            assertTrue(remaining.isEmpty(), "model files left behind: $remaining")

            // A fresh engine sees no model files.
            val fresh = JvmSpeechToTextEngine(modelDir) { error("should not load") }
            assertEquals(SpeechModelState.NotInstalled, fresh.modelState.value)
        } finally {
            server.stop(0)
            modelDir.deleteRecursively()
        }
    }

    @Test
    fun failedDownloadShowsFailedAndCleansUp() = runBlocking {
        val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        server.createContext("/model.tar.bz2") { exchange ->
            exchange.sendResponseHeaders(404, -1)
            exchange.close()
        }
        server.start()
        val modelDir = Files.createTempDirectory("vesta-stt-fail").toFile()
        val engine = JvmSpeechToTextEngine(
            modelDir = modelDir,
            archiveUrl = "http://127.0.0.1:${server.address.port}/model.tar.bz2"
        ) { error("should not load") }
        try {
            engine.installWhisperTiny()
            withTimeout(10_000) {
                engine.modelState.first { it is SpeechModelState.Failed }
            }
            val remaining = modelDir.listFiles().orEmpty().map { it.name }
            assertTrue(remaining.isEmpty(), "partial files left behind: $remaining")
        } finally {
            server.stop(0)
            modelDir.deleteRecursively()
        }
    }

    @Test
    fun archiveMissingRequiredFilesShowsFailed() = runBlocking {
        val archive = testArchive(mapOf("tiny-encoder.int8.onnx" to "only-one".toByteArray()))
        val server = serveBytes(archive)
        val modelDir = Files.createTempDirectory("vesta-stt-incomplete").toFile()
        val engine = JvmSpeechToTextEngine(
            modelDir = modelDir,
            archiveUrl = "http://127.0.0.1:${server.address.port}/model.tar.bz2"
        ) { error("should not load") }
        try {
            engine.installWhisperTiny()
            withTimeout(10_000) {
                engine.modelState.first { it is SpeechModelState.Failed }
            }
            val remaining = modelDir.listFiles().orEmpty().map { it.name }
            assertTrue(remaining.isEmpty(), "partial files left behind: $remaining")
        } finally {
            server.stop(0)
            modelDir.deleteRecursively()
        }
    }

    @Test
    fun detectsExistingModelFilesOnStartup() {
        val modelDir = Files.createTempDirectory("vesta-stt-existing").toFile()
        try {
            File(modelDir, "tiny-encoder.int8.onnx").writeText("encoder")
            File(modelDir, "tiny-decoder.int8.onnx").writeText("decoder")
            File(modelDir, "tiny-tokens.txt").writeText("tokens")
            val engine = JvmSpeechToTextEngine(modelDir) { error("not loaded yet") }
            assertEquals(SpeechModelState.Ready, engine.modelState.value)
        } finally {
            modelDir.deleteRecursively()
        }
    }

    private class FakeRecognizer : OnDeviceSpeechRecognizer {
        var lastSampleCount = 0
        var lastSampleRate = 0
        var releaseCount = 0

        override fun transcribe(samples: FloatArray, sampleRate: Int): String {
            lastSampleCount = samples.size
            lastSampleRate = sampleRate
            return "  fake transcript  "
        }

        override fun release() {
            releaseCount += 1
        }
    }

    private fun serveBytes(bytes: ByteArray): HttpServer {
        val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        server.createContext("/model.tar.bz2") { exchange ->
            exchange.sendResponseHeaders(200, bytes.size.toLong())
            exchange.responseBody.use { it.write(bytes) }
        }
        server.start()
        return server
    }

    private fun testArchive(entries: Map<String, ByteArray>): ByteArray {
        val out = ByteArrayOutputStream()
        BZip2CompressorOutputStream(out).use { bzip ->
            TarArchiveOutputStream(bzip).use { tar ->
                entries.forEach { (name, bytes) ->
                    val entry = TarArchiveEntry("sherpa-onnx-whisper-tiny/$name")
                    entry.size = bytes.size.toLong()
                    tar.putArchiveEntry(entry)
                    tar.write(bytes)
                    tar.closeArchiveEntry()
                }
            }
        }
        return out.toByteArray()
    }
}
