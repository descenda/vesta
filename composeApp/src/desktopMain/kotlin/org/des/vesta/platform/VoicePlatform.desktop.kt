package org.des.vesta.platform

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.des.vesta.util.MAX_VOICE_RECORDING_MS
import org.des.vesta.util.buildPcmWav
import org.des.vesta.util.parseWavDurationMs
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.util.concurrent.atomic.AtomicBoolean
import javax.sound.sampled.AudioFormat
import javax.sound.sampled.AudioInputStream
import javax.sound.sampled.AudioSystem
import javax.sound.sampled.Clip
import javax.sound.sampled.DataLine
import javax.sound.sampled.LineEvent
import javax.sound.sampled.TargetDataLine
import kotlin.math.min

private const val DESKTOP_VOICE_SAMPLE_RATE = 16_000

private class DesktopVoiceRecorderController(
    private val scope: CoroutineScope,
    private val onRecorded: (ByteArray) -> Unit,
    private val onError: () -> Unit
) : VoiceRecorderController {
    private val _isRecording = mutableStateOf(false)
    override val isRecording: State<Boolean> = _isRecording

    private val stopRequested = AtomicBoolean(false)
    private val cancelRequested = AtomicBoolean(false)
    private var job: Job? = null

    override fun start() {
        if (job?.isActive == true) return
        stopRequested.set(false)
        cancelRequested.set(false)
        _isRecording.value = true
        job = scope.launch {
            var failed = false
            var wav: ByteArray? = null
            withContext(ioDispatcher) {
                val opened = openTargetLine()
                if (opened == null) {
                    failed = true
                    return@withContext
                }
                val (line, format) = opened
                val out = ByteArrayOutputStream()
                val buffer = ByteArray(4096)
                val maxPcmBytes =
                    (format.sampleRate.toLong() * format.channels * 2L *
                        MAX_VOICE_RECORDING_MS / 1000L).toInt()
                try {
                    line.start()
                    while (!stopRequested.get() && out.size() < maxPcmBytes) {
                        val available = line.available()
                        if (available > 0) {
                            val toRead = min(buffer.size, available)
                            val read = line.read(buffer, 0, toRead)
                            if (read > 0) out.write(buffer, 0, read)
                        } else {
                            Thread.sleep(10L)
                        }
                    }
                } catch (e: Exception) {
                    failed = true
                } finally {
                    runCatching { line.stop() }
                    runCatching { line.close() }
                }
                if (!failed && out.size() > 0) {
                    wav = runCatching {
                        buildPcmWav(
                            pcm = out.toByteArray(),
                            sampleRate = format.sampleRate.toInt(),
                            channels = format.channels,
                            bitsPerSample = 16
                        )
                    }.getOrNull()
                    if (wav == null) failed = true
                } else if (out.size() <= 0) {
                    failed = true
                }
            }
            _isRecording.value = false
            if (cancelRequested.get()) return@launch
            if (failed) {
                onError()
            } else {
                val bytes = wav
                if (bytes != null) onRecorded(bytes) else onError()
            }
        }
    }

    private fun openTargetLine(): Pair<TargetDataLine, AudioFormat>? {
        for (rate in listOf(DESKTOP_VOICE_SAMPLE_RATE.toFloat(), 44_100f, 48_000f)) {
            val format = AudioFormat(rate, 16, 1, true, false)
            val info = DataLine.Info(TargetDataLine::class.java, format)
            if (!AudioSystem.isLineSupported(info)) continue
            val line = runCatching { AudioSystem.getLine(info) as TargetDataLine }.getOrNull()
                ?: continue
            val opened = runCatching { line.open(format) }.isSuccess
            if (opened) return line to format
            runCatching { line.close() }
        }
        return null
    }

    override fun stop() {
        if (!_isRecording.value) return
        stopRequested.set(true)
    }

    override fun cancel() {
        if (!_isRecording.value) return
        cancelRequested.set(true)
        stopRequested.set(true)
    }
}

@Composable
actual fun rememberVoiceRecorderController(
    onRecorded: (ByteArray) -> Unit,
    onPermissionDenied: () -> Unit,
    onError: () -> Unit
): VoiceRecorderController {
    @Suppress("UNUSED_PARAMETER")
    val permissionCallback = onPermissionDenied
    val scope = rememberCoroutineScope()
    val latestOnRecorded = rememberUpdatedState(onRecorded)
    val latestOnError = rememberUpdatedState(onError)
    val controller = remember(scope) {
        DesktopVoiceRecorderController(
            scope = scope,
            onRecorded = { latestOnRecorded.value(it) },
            onError = { latestOnError.value() }
        )
    }
    DisposableEffect(controller) {
        onDispose { controller.cancel() }
    }
    return controller
}

private data class OpenedClip(val clip: Clip, val durationMs: Long)

private class DesktopVoicePlayer : VoicePlayer {
    private val mainScope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private val ioScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _activeId = mutableStateOf<String?>(null)
    private val _isPlaying = mutableStateOf(false)
    private val _positionMs = mutableStateOf(0L)
    private val _durationMs = mutableStateOf(0L)
    private val _errorCounter = mutableStateOf(0)
    private val _failedId = mutableStateOf<String?>(null)

    override val activeId: State<String?> = _activeId
    override val isPlaying: State<Boolean> = _isPlaying
    override val positionMs: State<Long> = _positionMs
    override val durationMs: State<Long> = _durationMs
    override val errorCounter: State<Int> = _errorCounter
    override val failedId: State<String?> = _failedId

    private var clip: Clip? = null
    private var currentId: String? = null
    private var pollJob: Job? = null

    override fun toggle(messageId: String, wavBytes: ByteArray) {
        if (currentId == messageId) {
            val existing = clip ?: return
            if (_isPlaying.value) {
                runCatching { existing.stop() }
                _isPlaying.value = false
                stopPolling()
            } else {
                runCatching { existing.microsecondPosition = _positionMs.value * 1000L }
                val started = runCatching { existing.start() }.isSuccess
                if (started) {
                    _isPlaying.value = true
                    startPolling(messageId)
                } else {
                    failOnMain(messageId)
                }
            }
            return
        }

        releaseClipInternal()
        currentId = messageId
        _activeId.value = messageId
        _isPlaying.value = false
        _positionMs.value = 0L
        _durationMs.value = parseWavDurationMs(wavBytes)

        ioScope.launch {
            val opened = runCatching { openClip(wavBytes) }.getOrNull()
            mainScope.launch {
                if (currentId != messageId) {
                    if (opened != null) runCatching { opened.clip.close() }
                    return@launch
                }
                if (opened == null) {
                    failOnMain(messageId)
                    return@launch
                }
                clip = opened.clip
                _durationMs.value =
                    if (opened.durationMs > 0L) opened.durationMs
                    else parseWavDurationMs(wavBytes)
                opened.clip.addLineListener { event ->
                    if (event.type == LineEvent.Type.STOP) {
                        val activeClip = clip
                        if (activeClip === opened.clip &&
                            currentId == messageId &&
                            activeClip.microsecondLength > 0L &&
                            activeClip.microsecondPosition >=
                            activeClip.microsecondLength - 100_000L
                        ) {
                            mainScope.launch { finishOnMain(messageId) }
                        }
                    }
                }
                val started = runCatching { opened.clip.start() }.isSuccess
                if (!started) {
                    failOnMain(messageId)
                } else {
                    _isPlaying.value = true
                    startPolling(messageId)
                }
            }
        }
    }

    private fun openClip(wavBytes: ByteArray): OpenedClip? {
        val direct = tryOpenClip(wavBytes, transform = null)
        if (direct != null) return direct
        return tryOpenClip(wavBytes) { stream ->
            val target = AudioFormat(44_100f, 16, 2, true, false)
            AudioSystem.getAudioInputStream(target, stream)
        }
    }

    private fun tryOpenClip(
        wavBytes: ByteArray,
        transform: ((AudioInputStream) -> AudioInputStream)?
    ): OpenedClip? {
        var stream: AudioInputStream? = null
        var opened: Clip? = null
        return try {
            val base = AudioSystem.getAudioInputStream(ByteArrayInputStream(wavBytes))
            stream = if (transform != null) transform(base) else base
            val format = stream.format
            val info = DataLine.Info(Clip::class.java, format)
            if (!AudioSystem.isLineSupported(info)) {
                stream.close()
                return null
            }
            val line = AudioSystem.getLine(info) as Clip
            opened = line
            line.open(stream)
            val duration = if (line.microsecondLength > 0L) {
                line.microsecondLength / 1000L
            } else {
                parseWavDurationMs(wavBytes)
            }
            OpenedClip(line, duration)
        } catch (e: Exception) {
            if (opened != null) runCatching { opened.close() }
            null
        } finally {
            stream?.let { runCatching { it.close() } }
        }
    }

    private fun startPolling(messageId: String) {
        stopPolling()
        pollJob = mainScope.launch {
            while (isActive) {
                delay(80L)
                val activeClip = clip ?: break
                if (currentId != messageId) break
                val position = runCatching {
                    activeClip.microsecondPosition / 1000L
                }.getOrDefault(0L)
                _positionMs.value = position.coerceAtLeast(0L)
                if (_isPlaying.value &&
                    !activeClip.isRunning &&
                    activeClip.microsecondLength > 0L &&
                    activeClip.microsecondPosition >= activeClip.microsecondLength - 100_000L
                ) {
                    finishOnMain(messageId)
                    break
                }
            }
        }
    }

    private fun stopPolling() {
        pollJob?.cancel()
        pollJob = null
    }

    private fun releaseClipInternal() {
        stopPolling()
        val activeClip = clip
        clip = null
        if (activeClip != null) {
            runCatching { activeClip.stop() }
            runCatching { activeClip.close() }
        }
    }

    private fun resetState() {
        _activeId.value = null
        _isPlaying.value = false
        _positionMs.value = 0L
        _durationMs.value = 0L
    }

    private fun finishOnMain(messageId: String) {
        if (currentId != messageId) return
        releaseClipInternal()
        currentId = null
        resetState()
    }

    private fun failOnMain(messageId: String) {
        releaseClipInternal()
        currentId = null
        resetState()
        _failedId.value = messageId
        _errorCounter.value = _errorCounter.value + 1
    }

    override fun stop() {
        releaseClipInternal()
        currentId = null
        resetState()
    }
}

actual fun createVoicePlayer(): VoicePlayer = DesktopVoicePlayer()
