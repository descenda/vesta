package org.des.vesta.platform

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.apache.commons.compress.archivers.tar.TarArchiveInputStream
import org.apache.commons.compress.compressors.bzip2.BZip2CompressorInputStream
import org.des.vesta.util.wavToMonoFloat
import java.io.BufferedInputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.InputStream
import java.io.OutputStream
import java.net.HttpURLConnection
import java.net.URL

private const val MODEL_ENCODER_FILE = "tiny-encoder.int8.onnx"
private const val MODEL_DECODER_FILE = "tiny-decoder.int8.onnx"
private const val MODEL_TOKENS_FILE = "tiny-tokens.txt"
private const val ARCHIVE_PART_PREFIX = "whisper-tiny-"
private const val ARCHIVE_PART_SUFFIX = ".tar.bz2.part"
private const val EXTRACTION_DIR_PREFIX = ".extracting-"
private const val MAX_MODEL_FILE_BYTES = 256L * 1024L * 1024L
private const val DOWNLOAD_USER_AGENT = "vesta"

private val MODEL_FILE_TARGETS = setOf(
    MODEL_ENCODER_FILE,
    MODEL_DECODER_FILE,
    MODEL_TOKENS_FILE
)

/** Platform-specific wrapper around a loaded sherpa-onnx recognizer. */
internal interface OnDeviceSpeechRecognizer {
    /** Runs blocking recognition on mono 16-bit float samples and returns text. */
    fun transcribe(samples: FloatArray, sampleRate: Int): String

    /** Frees native resources. Must not be called while [transcribe] is running. */
    fun release()
}

/**
 * Shared JVM implementation used by Android and desktop. Handles model
 * download/extraction, on-disk lifecycle and blocking sherpa-onnx inference
 * off the UI thread. The platform supplies the recognizer factory because the
 * Android AAR and desktop JAR expose different sherpa-onnx config APIs.
 */
internal class JvmSpeechToTextEngine(
    private val modelDir: File,
    private val archiveUrl: String = WHISPER_TINY_ARCHIVE_URL,
    private val recognizerFactory: () -> OnDeviceSpeechRecognizer
) : SpeechToTextEngine {
    private val scope = CoroutineScope(SupervisorJob() + ioDispatcher)
    private val stateLock = Any()
    private val recognitionLock = Any()

    @Volatile
    private var generation: Long = 0L
    private var installJob: Job? = null
    private var recognizer: OnDeviceSpeechRecognizer? = null

    private val _modelState = MutableStateFlow<SpeechModelState>(SpeechModelState.NotInstalled)
    override val modelState: StateFlow<SpeechModelState> = _modelState.asStateFlow()

    init {
        runCatching {
            modelDir.mkdirs()
            cleanupInstallArtifacts()
            _modelState.value =
                if (modelFilesPresent()) SpeechModelState.Ready else SpeechModelState.NotInstalled
        }
    }

    override fun refreshModelState() {
        synchronized(stateLock) {
            when (_modelState.value) {
                is SpeechModelState.Downloading, is SpeechModelState.Installing -> Unit
                is SpeechModelState.Ready -> {
                    if (!modelFilesPresent()) {
                        _modelState.value = SpeechModelState.NotInstalled
                    }
                }
                else -> {
                    if (modelFilesPresent()) _modelState.value = SpeechModelState.Ready
                }
            }
        }
    }

    override fun installWhisperTiny() {
        synchronized(stateLock) {
            when (_modelState.value) {
                is SpeechModelState.Downloading,
                is SpeechModelState.Installing,
                is SpeechModelState.Ready -> return
                else -> Unit
            }
            installJob?.cancel()
            generation += 1
            val runGeneration = generation
            _modelState.value = SpeechModelState.Downloading(0L, WHISPER_TINY_ARCHIVE_BYTES)
            installJob = scope.launch { runInstall(runGeneration) }
        }
    }

    private suspend fun runInstall(runGeneration: Long) {
        val part = archivePartFile(runGeneration)
        val extractionDir = extractionDirectory(runGeneration)
        try {
            if (!isCurrent(runGeneration)) throw CancellationException()
            if (!modelDir.exists() && !modelDir.mkdirs()) {
                error("Could not create model directory")
            }
            synchronized(stateLock) {
                if (runGeneration != generation) throw CancellationException()
                releaseRecognizer()
                deleteModelFiles()
            }
            downloadArchive(part, runGeneration)
            if (!isCurrent(runGeneration)) throw CancellationException()
            synchronized(stateLock) {
                if (runGeneration != generation) throw CancellationException()
                _modelState.value = SpeechModelState.Installing
            }
            val extracted = extractToTemp(part, extractionDir, runGeneration)
            if (!isCurrent(runGeneration)) throw CancellationException()
            synchronized(stateLock) {
                if (runGeneration != generation) throw CancellationException()
                moveExtractedModels(extracted)
                if (!modelFilesPresent()) error("Model files are missing after install")
                _modelState.value = SpeechModelState.Ready
            }
        } catch (cancelled: CancellationException) {
            if (isCurrent(runGeneration)) {
                synchronized(stateLock) {
                    if (runGeneration == generation) {
                        cleanupInstallArtifacts()
                        deleteModelFiles()
                        _modelState.value = SpeechModelState.Failed
                    }
                }
            } else {
                runCatching { part.delete() }
            }
            throw cancelled
        } catch (error: Exception) {
            synchronized(stateLock) {
                if (runGeneration == generation) {
                    cleanupInstallArtifacts()
                    deleteModelFiles()
                    _modelState.value = SpeechModelState.Failed
                }
            }
        } finally {
            runCatching { part.delete() }
            runCatching { extractionDir.deleteRecursively() }
        }
    }

    private fun archivePartFile(runGeneration: Long): File =
        File(modelDir, "$ARCHIVE_PART_PREFIX$runGeneration$ARCHIVE_PART_SUFFIX")

    private fun extractionDirectory(runGeneration: Long): File =
        File(modelDir, "$EXTRACTION_DIR_PREFIX$runGeneration")

    private suspend fun downloadArchive(part: File, runGeneration: Long) {
        if (!isCurrent(runGeneration)) throw CancellationException()
        var connection: HttpURLConnection? = null
        try {
            currentCoroutineContext().ensureActive()
            val opened = URL(archiveUrl).openConnection() as HttpURLConnection
            connection = opened
            opened.connectTimeout = 30_000
            opened.readTimeout = 60_000
            opened.instanceFollowRedirects = true
            opened.setRequestProperty("User-Agent", DOWNLOAD_USER_AGENT)
            val responseCode = opened.responseCode
            if (responseCode !in 200..299) {
                throw IllegalStateException("Unexpected HTTP response: $responseCode")
            }
            val declaredTotal = opened.contentLengthLong
            val total = if (declaredTotal > 0L) declaredTotal else WHISPER_TINY_ARCHIVE_BYTES
            if (!isCurrent(runGeneration)) throw CancellationException()
            synchronized(stateLock) {
                if (runGeneration == generation) {
                    _modelState.value = SpeechModelState.Downloading(0L, total)
                }
            }
            val buffer = ByteArray(64 * 1024)
            var downloaded = 0L
            var lastReported = 0L
            opened.inputStream.use { input ->
                FileOutputStream(part).use { output ->
                    while (true) {
                        currentCoroutineContext().ensureActive()
                        if (!isCurrent(runGeneration)) throw CancellationException()
                        val read = input.read(buffer)
                        if (read < 0) break
                        output.write(buffer, 0, read)
                        downloaded += read
                        if (downloaded - lastReported >= 256L * 1024L) {
                            synchronized(stateLock) {
                                if (runGeneration == generation) {
                                    _modelState.value =
                                        SpeechModelState.Downloading(downloaded, total)
                                }
                            }
                            lastReported = downloaded
                        }
                    }
                    output.flush()
                }
            }
            if (!isCurrent(runGeneration)) throw CancellationException()
            synchronized(stateLock) {
                if (runGeneration == generation) {
                    _modelState.value = SpeechModelState.Downloading(downloaded, total)
                }
            }
        } finally {
            runCatching { connection?.disconnect() }
        }
    }

    private fun extractToTemp(
        archive: File,
        tempDir: File,
        runGeneration: Long
    ): Map<String, File> {
        tempDir.deleteRecursively()
        if (!tempDir.mkdirs()) error("Could not create model directory")
        val extracted = mutableMapOf<String, File>()
        try {
            TarArchiveInputStream(
                BZip2CompressorInputStream(BufferedInputStream(FileInputStream(archive)))
            ).use { tar ->
                val buffer = ByteArray(64 * 1024)
                while (true) {
                    if (!isCurrent(runGeneration)) throw CancellationException()
                    val entry = tar.nextEntry ?: break
                    if (!entry.isFile) continue
                    val name = entry.name.substringAfterLast('/')
                    if (name !in MODEL_FILE_TARGETS || name in extracted) continue
                    val outFile = File(tempDir, name)
                    FileOutputStream(outFile).use { output ->
                        copyEntryLimited(tar, output, buffer, runGeneration)
                    }
                    if (outFile.length() <= 0L) error("Extracted an empty model file")
                    extracted[name] = outFile
                    if (extracted.size == MODEL_FILE_TARGETS.size) break
                }
            }
        } catch (error: Throwable) {
            tempDir.deleteRecursively()
            throw error
        }
        if (extracted.keys != MODEL_FILE_TARGETS) {
            tempDir.deleteRecursively()
            error("Model archive is missing required files")
        }
        return extracted
    }

    private fun copyEntryLimited(
        input: InputStream,
        output: OutputStream,
        buffer: ByteArray,
        runGeneration: Long
    ) {
        var written = 0L
        while (true) {
            if (!isCurrent(runGeneration)) throw CancellationException()
            val read = input.read(buffer)
            if (read < 0) break
            written += read
            if (written > MAX_MODEL_FILE_BYTES) error("Model file is too large")
            output.write(buffer, 0, read)
        }
    }

    private fun moveExtractedModels(extracted: Map<String, File>) {
        MODEL_FILE_TARGETS.forEach { name ->
            val source = extracted.getValue(name)
            val destination = File(modelDir, name)
            if (destination.exists()) destination.delete()
            val moved = source.renameTo(destination) ||
                runCatching {
                    source.copyTo(destination, overwrite = true)
                    source.delete()
                    true
                }.getOrDefault(false)
            if (!moved || !destination.isFile || destination.length() <= 0L) {
                error("Could not install model file: $name")
            }
        }
    }

    override fun removeModel() {
        synchronized(stateLock) {
            generation += 1
            installJob?.cancel()
            installJob = null
            releaseRecognizer()
            cleanupInstallArtifacts()
            deleteModelFiles()
            _modelState.value = SpeechModelState.NotInstalled
        }
    }

    override suspend fun transcribeWav(wavBytes: ByteArray): String =
        withContext(ioDispatcher) {
            val (samples, sampleRate) = wavToMonoFloat(wavBytes)
                ?: throw IllegalArgumentException("Unsupported voice message audio")
            currentCoroutineContext().ensureActive()
            synchronized(recognitionLock) {
                // Check under the lock so a concurrent removeModel cannot delete
                // the files between validation and recognizer creation.
                if (!modelFilesPresent()) {
                    throw IllegalStateException("Speech model is not installed")
                }
                val active = recognizer ?: recognizerFactory().also { recognizer = it }
                try {
                    active.transcribe(samples, sampleRate).trim()
                } catch (error: Throwable) {
                    active.release()
                    if (recognizer === active) recognizer = null
                    throw error
                }
            }
        }

    private fun releaseRecognizer() {
        synchronized(recognitionLock) {
            val active = recognizer
            recognizer = null
            active?.let { runCatching { it.release() } }
        }
    }

    private fun modelFilesPresent(): Boolean = MODEL_FILE_TARGETS.all { name ->
        val file = File(modelDir, name)
        file.isFile && file.length() > 0L
    }

    private fun cleanupInstallArtifacts() {
        runCatching {
            modelDir.listFiles()?.forEach { entry ->
                val name = entry.name
                if ((name.startsWith(ARCHIVE_PART_PREFIX) && name.endsWith(ARCHIVE_PART_SUFFIX)) ||
                    name.startsWith(EXTRACTION_DIR_PREFIX)
                ) {
                    runCatching {
                        if (entry.isDirectory) entry.deleteRecursively() else entry.delete()
                    }
                }
            }
        }
    }

    private fun deleteModelFiles() {
        MODEL_FILE_TARGETS.forEach { name ->
            runCatching { File(modelDir, name).delete() }
        }
    }

    private fun isCurrent(runGeneration: Long): Boolean = generation == runGeneration
}
